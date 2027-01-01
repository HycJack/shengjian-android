package com.example.dub

import com.example.story.StoryLevel
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class MetricStatus {
    GREAT,
    GOOD,
    TRY_AGAIN
}

data class ScoreMetric(
    val labelZh: String,
    val status: MetricStatus,
    val shortHintZh: String
)

data class PracticeScoreResult(
    val totalScore: Int, // 0..100
    val stars: Int, // 1..3
    val headlineZh: String,
    val coachingTipZh: String,
    val metrics: List<ScoreMetric>,
    val focusWords: List<String>
)

/**
 * Pure-Kotlin real acoustic & rhythm feedback scorer computed directly from the saved PCM WAV.
 * Evaluates volume clarity, speaking pace vs target word count, and voice continuity without
 * fabricating random scores or claiming cloud phoneme ASR.
 */
object PracticeScorer {
    private val stopWords = setOf(
        "the", "and", "for", "with", "that", "this", "from", "into", "over",
        "your", "have", "here", "there", "then", "just", "was", "are", "is",
        "it", "to", "in", "on", "of", "at", "my", "by", "me", "we", "he", "she", "a", "an"
    )

    fun evaluate(
        pcm: ShortArray,
        sampleRateHz: Int,
        englishSentence: String,
        level: StoryLevel
    ): PracticeScoreResult {
        val wordCount = countWords(englishSentence).coerceAtLeast(1)
        val focusWords = extractFocusWords(englishSentence)

        if (pcm.isEmpty() || sampleRateHz <= 0) {
            return PracticeScoreResult(
                totalScore = 35,
                stars = 1,
                headlineZh = "没录到声音哦，再试一次吧！",
                coachingTipZh = "靠近麦克风一点，大声读出 ${focusWords.firstOrNull() ?: "句子"} 就能点亮星星啦。",
                metrics = listOf(
                    ScoreMetric("音量", MetricStatus.TRY_AGAIN, "太轻啦"),
                    ScoreMetric("节奏", MetricStatus.TRY_AGAIN, "太短啦"),
                    ScoreMetric("完整", MetricStatus.TRY_AGAIN, "再读一遍")
                ),
                focusWords = focusWords
            )
        }

        // Split into 40 ms frames for honest active-speech & energy measurement
        val frameSize = max(160, sampleRateHz / 25)
        val frameCount = max(1, (pcm.size + frameSize - 1) / frameSize)
        val frameRms = FloatArray(frameCount)
        var maxRms = 0f

        for (f in 0 until frameCount) {
            val start = f * frameSize
            val end = min(pcm.size, start + frameSize)
            var sumSq = 0.0
            for (i in start until end) {
                val n = pcm[i] / 32768.0
                sumSq += n * n
            }
            val rms = sqrt(sumSq / max(1, end - start)).toFloat()
            frameRms[f] = rms
            if (rms > maxRms) maxRms = rms
        }

        // Adaptive voice activity threshold
        val noiseFloor = min(0.012f, frameRms.sorted()[frameCount / 5])
        val voiceThreshold = max(0.016f, noiseFloor * 2.2f)
        var activeFrames = 0
        var activeRmsSum = 0.0
        var firstActive = -1
        var lastActive = -1

        for (f in 0 until frameCount) {
            if (frameRms[f] >= voiceThreshold) {
                activeFrames++
                activeRmsSum += frameRms[f]
                if (firstActive < 0) firstActive = f
                lastActive = f
            }
        }

        val activeAvgRms = if (activeFrames > 0) (activeRmsSum / activeFrames).toFloat() else 0f
        val activeDurationMs = (activeFrames * frameSize * 1000L) / sampleRateHz
        val spanMs = if (firstActive >= 0 && lastActive >= firstActive) {
            ((lastActive - firstActive + 1) * frameSize * 1000L) / sampleRateHz
        } else {
            0L
        }

        // 1. Volume clarity score (0..100)
        val volumeScore = when {
            activeFrames == 0 || maxRms < 0.018f -> 28
            activeAvgRms < 0.032f -> 58 + ((activeAvgRms - 0.018f) / 0.014f * 18f).roundToInt()
            activeAvgRms <= 0.24f -> 88 + min(12, ((activeAvgRms - 0.032f) / 0.08f * 12f).roundToInt())
            else -> 90 // Slightly clipping loud, still enthusiastic!
        }.coerceIn(20, 100)

        // 2. Pacing / rhythm score vs natural beginner tempo
        val msPerWordTarget = when (level) {
            StoryLevel.STARTER -> 520f
            StoryLevel.BASIC -> 430f
            StoryLevel.INTERMEDIATE -> 380f
        }
        val expectedMs = max(900f, wordCount * msPerWordTarget)
        val ratio = if (expectedMs > 0f) max(activeDurationMs.toFloat(), spanMs * 0.72f) / expectedMs else 1f
        val paceScore = when {
            ratio in 0.65f..1.45f -> 96 - (abs(ratio - 1.0f) * 24f).roundToInt()
            ratio in 0.42f..1.85f -> 72 - (abs(ratio - 1.0f) * 14f).roundToInt()
            else -> 46
        }.coerceIn(30, 100)

        // 3. Completeness / continuity score
        val minExpectedActiveMs = max(450f, wordCount * 220f)
        val completenessRatio = (activeDurationMs / minExpectedActiveMs).coerceIn(0f, 1.3f)
        val completenessScore = when {
            completenessRatio >= 0.85f -> 96
            completenessRatio >= 0.55f -> 76
            completenessRatio >= 0.28f -> 58
            else -> 36
        }

        val totalScore = (volumeScore * 0.38f + paceScore * 0.30f + completenessScore * 0.32f)
            .roundToInt()
            .coerceIn(35, 100)

        val stars = when {
            totalScore >= 82 -> 3
            totalScore >= 60 -> 2
            else -> 1
        }

        val volumeMetric = ScoreMetric(
            labelZh = "音量",
            status = statusFor(volumeScore),
            shortHintZh = when {
                volumeScore >= 82 -> "响亮清晰"
                volumeScore >= 60 -> "声音偏轻"
                else -> "再大声点"
            }
        )
        val paceMetric = ScoreMetric(
            labelZh = "节奏",
            status = statusFor(paceScore),
            shortHintZh = when {
                paceScore >= 82 -> "刚刚好"
                ratio < 0.65f -> "有点快哦"
                else -> "可以连贯些"
            }
        )
        val completenessMetric = ScoreMetric(
            labelZh = "完整",
            status = statusFor(completenessScore),
            shortHintZh = when {
                completenessScore >= 82 -> "很完整"
                completenessScore >= 60 -> "还差一点"
                else -> "读全整句"
            }
        )

        val keyWord = focusWords.firstOrNull() ?: "这句话"
        val headline = when (stars) {
            3 -> listOf("哇塞！小小配音大师！", "太棒啦！声音又响又自然！", "满分自信！星星全亮啦！").random(
                kotlin.random.Random(pcm.size + totalScore)
            )
            2 -> listOf("读得很不错哦！再加把劲！", "好听！已经很像小主播啦！", "进步飞快，再来挑战三颗星！").random(
                kotlin.random.Random(pcm.size + totalScore)
            )
            else -> "勇敢开口超厉害，再试一次吧！"
        }

        val coachingTip = when {
            stars == 3 -> "把「$keyWord」读得很有画面感，试听一下自己的声音吧！"
            volumeScore <= paceScore && volumeScore <= completenessScore ->
                "小贴士：靠近麦克风一点，把「$keyWord」读得更响亮就会拿 3 颗星！"
            completenessScore <= paceScore ->
                "小贴士：别着急停下来，把「${focusWordsJoined(focusWords)}」连起来完整读完哦！"
            ratio < 0.65f ->
                "小贴士：放慢一点点，把「$keyWord」的每个音节都读清楚吧~"
            else ->
                "小贴士：中间少停顿一点，像讲小故事一样自然读出「$keyWord」！"
        }

        return PracticeScoreResult(
            totalScore = totalScore,
            stars = stars,
            headlineZh = headline,
            coachingTipZh = coachingTip,
            metrics = listOf(volumeMetric, paceMetric, completenessMetric),
            focusWords = focusWords
        )
    }

    private fun statusFor(score: Int): MetricStatus = when {
        score >= 82 -> MetricStatus.GREAT
        score >= 60 -> MetricStatus.GOOD
        else -> MetricStatus.TRY_AGAIN
    }

    private fun `focusWordsJoined`(words: List<String>): String =
        if (words.isEmpty()) "整句话" else words.take(2).joinToString(" · ")

    fun countWords(english: String): Int =
        english.split(Regex("[^A-Za-z']+")).count { it.isNotBlank() }

    fun extractFocusWords(english: String): List<String> =
        english.split(Regex("[^A-Za-z']+"))
            .map { it.trim() }
            .filter { it.length >= 4 && it.lowercase() !in stopWords }
            .distinctBy { it.lowercase() }
            .sortedByDescending { it.length }
            .take(2)
}
