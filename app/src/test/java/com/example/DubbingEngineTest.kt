package com.example

import com.example.dub.AchievementCatalog
import com.example.dub.AchievementStats
import com.example.dub.DailyWordCatalog
import com.example.dub.PracticeScorer
import com.example.dub.RecordingRepository
import com.example.dub.WavCodec
import com.example.story.StoryArtTheme
import com.example.story.StoryCatalog
import com.example.story.StoryLevel
import com.example.ui.formatSecondsShort
import com.example.ui.formatTimeMs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

class DubbingEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun wavCodec_roundTripEncodeDecodePreservesSamplesAndDuration() {
        val sr = 16_000
        val pcm = sineWave(sr, freqHz = 440.0, durationMs = 500, amp = 0.6)
        val encoded = WavCodec.encodePcm16MonoWav(pcm, sr)
        assertEquals(WavCodec.HEADER_BYTES + pcm.size * 2, encoded.size)

        val decoded = WavCodec.decodeWavBytes(encoded)
        assertNotNull(decoded)
        assertEquals(sr, decoded!!.sampleRateHz)
        assertEquals(500L, decoded.durationMs)
        assertArrayEquals(pcm, decoded.pcm16Mono)

        assertNull(WavCodec.decodeWavBytes(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun wavCodec_streamingFinalizeWritesValidHeaderAndDuration() {
        val tmp = File(tempFolder.root, "stream.wav.tmp")
        val target = File(tempFolder.root, "stream.wav")
        val sr = 16_000
        val pcm = sineWave(sr, freqHz = 523.25, durationMs = 250, amp = 0.5)
        tmp.outputStream().use { out ->
            out.write(WavCodec.writePlaceholderHeader(sr))
            val bytes = ByteArray(pcm.size * 2)
            for (i in pcm.indices) {
                bytes[i * 2] = (pcm[i].toInt() and 0xFF).toByte()
                bytes[i * 2 + 1] = ((pcm[i].toInt() shr 8) and 0xFF).toByte()
            }
            out.write(bytes)
        }
        WavCodec.finalizeStreamingWav(tmp, target, (pcm.size * 2).toLong(), sr)
        assertFalse(tmp.exists())
        assertTrue(target.exists())
        assertEquals(250L, WavCodec.readDurationMs(target))
        assertArrayEquals(pcm, WavCodec.readWav(target)!!.pcm16Mono)
    }

    @Test
    fun wavCodec_extractWaveformBinsReturnsNormalizedRealBars() {
        val silentThenLoud = ShortArray(1600) { i ->
            if (i < 800) 0 else (sin(2.0 * PI * 440.0 * i / 16_000.0) * 16_000).toInt().toShort()
        }
        val bins = WavCodec.extractWaveformBins(silentThenLoud, bins = 20)
        assertEquals(20, bins.size)
        assertTrue("First half should be near-silent floor", bins.take(8).all { it <= 0.1f })
        assertTrue("Second half should have loud peak near 1.0", bins.drop(12).maxOrNull()!! > 0.9f)
    }

    @Test
    fun wavCodec_stitchSentencesInsertsGapsAndComputesExactTimeline() {
        val dir = tempFolder.newFolder("stitch")
        val s0 = File(dir, "s0.wav")
        val s2 = File(dir, "s2.wav")
        val out = File(dir, "full.wav")

        val pcm0 = sineWave(16_000, 330.0, durationMs = 400, amp = 0.5)
        val pcm2 = sineWave(16_000, 660.0, durationMs = 600, amp = 0.5)
        WavCodec.writeWavAtomically(s0, pcm0, 16_000)
        WavCodec.writeWavAtomically(s2, pcm2, 16_000)

        // Sentence 1 deliberately skipped to verify partial-dubbing preview
        val res = WavCodec.stitchSentences(
            sentenceCount = 3,
            recordingFiles = mapOf(0 to s0, 2 to s2),
            outputFile = out,
            sampleRateHz = 16_000,
            gapMs = 300
        )
        assertTrue(res.isSuccess)
        val stitched = res.getOrThrow()
        assertEquals(2, stitched.recordedCount)
        assertEquals(1300L, stitched.totalDurationMs) // 400 + 300 + 600
        assertEquals(listOf(0, 2), stitched.segments.map { it.sentenceIndex })
        assertEquals(0L, stitched.segments[0].startMs)
        assertEquals(700L, stitched.segments[0].endMs)
        assertEquals(700L, stitched.segments[1].startMs)
        assertEquals(1300L, stitched.segments[1].endMs)

        val decoded = WavCodec.readWav(out)!!
        assertEquals(1300L, decoded.durationMs)
    }

    @Test
    fun wavCodec_stitchSentencesFailsWhenNothingRecorded() {
        val out = File(tempFolder.root, "empty.wav")
        val res = WavCodec.stitchSentences(
            sentenceCount = 8,
            recordingFiles = emptyMap(),
            outputFile = out
        )
        assertTrue(res.isFailure)
    }

    @Test
    fun recordingRepository_enforcesOneTakePerSentenceAndInvalidatesStitchedOnChange() {
        val repo = RecordingRepository(tempFolder.newFolder("repo"))
        val passageId = "the_blue_umbrella"

        // Save take 1 for sentence 0 (300 ms)
        val f0 = repo.sentenceFile(passageId, 0)
        WavCodec.writeWavAtomically(f0, sineWave(16_000, 400.0, 300, 0.5))
        assertEquals(1, repo.loadAllTakes(passageId, 8).size)
        assertEquals(300L, repo.loadTake(passageId, 0)?.durationMs)

        // Stitch once
        val stitch1 = repo.stitchAll(passageId, 8)
        assertTrue(stitch1.isSuccess)
        assertTrue(repo.stitchedFile(passageId).exists())

        // Re-record sentence 0 (600 ms) — MUST overwrite strictly in place
        WavCodec.writeWavAtomically(f0, sineWave(16_000, 500.0, 600, 0.5))
        repo.invalidateStitched(passageId)
        assertFalse(repo.stitchedFile(passageId).exists())
        val wavFiles = repo.passageDir(passageId).listFiles()?.filter { it.name.startsWith("sentence_") && it.name.endsWith(".wav") }.orEmpty()
        assertEquals(1, wavFiles.size)
        assertEquals(600L, repo.loadTake(passageId, 0)?.durationMs)

        // Delete removes take
        assertTrue(repo.deleteTake(passageId, 0))
        assertTrue(repo.loadAllTakes(passageId, 8).isEmpty())
    }

    @Test
    fun storyCatalog_hasLeveledMultiStoryLibraryWithStarterFirst() {
        val stories = StoryCatalog.stories
        assertEquals(64, stories.size)
        assertEquals(stories.size, stories.map { it.id }.distinct().size)
        val starters = stories.filter { it.level == StoryLevel.STARTER }
        val basics = stories.filter { it.level == StoryLevel.BASIC }
        val intermediates = stories.filter { it.level == StoryLevel.INTERMEDIATE }
        assertEquals(33, starters.size)
        assertEquals(22, basics.size)
        assertEquals(9, intermediates.size)
        assertTrue(stories.first().level == StoryLevel.STARTER)
        assertTrue(starters.all { it.level.recommendedTtsRate < basics.first().level.recommendedTtsRate })
        assertTrue(basics.first().level.recommendedTtsRate < intermediates.first().level.recommendedTtsRate)

        stories.forEach { story ->
            assertTrue(story.id.isNotBlank())
            assertTrue(story.titleEn.isNotBlank())
            assertTrue(story.titleZh.isNotBlank())
            assertTrue(
                "Story ${story.id} must have bitmap or vector art",
                story.coverRes != 0 || story.coverArtTheme != StoryArtTheme.NONE
            )
            assertTrue(story.sentences.size >= 5)
            story.sentences.forEachIndexed { idx, s ->
                assertEquals(idx, s.index)
                assertTrue(s.english.isNotBlank())
                assertTrue(s.chinese.isNotBlank())
                assertTrue(s.sceneLabel.isNotBlank())
                assertTrue(s.speakingTip.isNotBlank())
                assertTrue(
                    "Sentence $idx of ${story.id} must have bitmap or vector art",
                    s.imageRes != 0 || s.artTheme != StoryArtTheme.NONE
                )
            }
        }
        assertEquals(1000L, DubbingViewModel.AUTO_READ_DELAY_MS)
    }

    @Test
    fun practiceScorer_evaluatesSilenceRushedAndClearSpeechHonestly() {
        val sentence = "Look at this happy yellow duck."
        val sr = 16_000

        // 1. Silent PCM -> 1 star + volume hint
        val silent = ShortArray(sr * 2)
        val silentScore = PracticeScorer.evaluate(silent, sr, sentence, StoryLevel.STARTER)
        assertEquals(1, silentScore.stars)
        assertTrue(silentScore.totalScore < 60)
        assertTrue(silentScore.focusWords.isNotEmpty())

        // 2. Very short rushed burst -> lower than balanced clear take
        val rushed = sineWave(sr, freqHz = 240.0, durationMs = 450, amp = 0.28)
        val rushedScore = PracticeScorer.evaluate(rushed, sr, sentence, StoryLevel.STARTER)
        assertTrue(rushedScore.stars in 1..2)
        assertTrue(rushedScore.coachingTipZh.isNotBlank())

        // 3. Clear balanced 3.0s speech-level signal -> 3 stars + encouraging headline
        val balanced = sineWave(sr, freqHz = 220.0, durationMs = 3_000, amp = 0.18)
        val clearScore = PracticeScorer.evaluate(balanced, sr, sentence, StoryLevel.STARTER)
        assertEquals(3, clearScore.stars)
        assertTrue(clearScore.totalScore >= 82)
        assertEquals(3, clearScore.metrics.size)
        assertTrue(clearScore.focusWords.any { it.equals("yellow", ignoreCase = true) || it.equals("happy", ignoreCase = true) })
    }

    @Test
    fun achievementCatalog_unlocksBadgesBasedOnRealStats() {
        assertEquals(12, AchievementCatalog.allBadges.size)
        assertEquals(12, AchievementCatalog.allBadges.map { it.id }.distinct().size)

        // Empty stats -> zero badges unlocked
        val empty = AchievementCatalog.evaluateAll(AchievementStats())
        assertTrue(empty.none { it.unlocked })

        // First take + score 96 -> first_take, score_85, score_95 unlocked
        val firstHigh = AchievementCatalog.evaluateAll(
            AchievementStats(
                totalRecordedSentences = 1,
                bestSentenceScore = 96
            )
        ).associateBy { it.badge.id }
        assertTrue(firstHigh.getValue("first_take").unlocked)
        assertTrue(firstHigh.getValue("score_85").unlocked)
        assertTrue(firstHigh.getValue("score_95").unlocked)
        assertFalse(firstHigh.getValue("first_story").unlocked)

        // 5 Starter stories complete -> first_story, stories_3, stories_5, starter_5 unlocked
        val starterDone = AchievementCatalog.evaluateAll(
            AchievementStats(
                totalRecordedSentences = 25,
                completedStoryCount = 5,
                completedStarterCount = 5,
                threeStarSentencesCount = 5
            )
        ).associateBy { it.badge.id }
        assertTrue(starterDone.getValue("first_story").unlocked)
        assertTrue(starterDone.getValue("stories_3").unlocked)
        assertTrue(starterDone.getValue("stories_5").unlocked)
        assertTrue(starterDone.getValue("starter_5").unlocked)
        assertTrue(starterDone.getValue("three_stars_5").unlocked)
        assertFalse(starterDone.getValue("all_levels").unlocked)

        // All 3 levels complete -> all_levels unlocked
        val allLevels = AchievementCatalog.evaluateAll(
            AchievementStats(
                totalRecordedSentences = 18,
                completedStoryCount = 3,
                completedStarterCount = 1,
                completedBasicCount = 1,
                completedIntermediateCount = 1
            )
        ).associateBy { it.badge.id }
        assertTrue(allLevels.getValue("all_levels").unlocked)
        assertEquals(3, allLevels.getValue("all_levels").current)
    }

    @Test
    fun dailyWordCatalog_resolvesAllWordsAndBuildsValidQuizRound() {
        val allWords = DailyWordCatalog.allWords
        assertEquals(36, allWords.size)
        assertEquals(36, allWords.map { it.word.lowercase() }.distinct().size)

        allWords.forEach { item ->
            assertTrue("Word '${item.word}' missing from example '${item.exampleEn}'", item.blankedExampleEn().contains("_____"))
            assertTrue(item.meaningZh.isNotBlank())
            assertTrue(item.exampleZh.isNotBlank())
        }

        // Deterministic daily set of 5 distinct words
        val dayA = DailyWordCatalog.dailyWordsFor("2027-01-01")
        val dayARepeat = DailyWordCatalog.dailyWordsFor("2027-01-01")
        assertEquals(5, dayA.size)
        assertEquals(dayA.map { it.word }, dayARepeat.map { it.word })

        val questions = DailyWordCatalog.buildRoundQuestions(dayA, seed = 42)
        assertEquals(5, questions.size)
        questions.forEachIndexed { idx, q ->
            assertEquals(idx, q.questionIndex)
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.map { it.displayLabel }.distinct().size)
            assertEquals(1, q.options.count { it.isCorrect })
        }
    }

    @Test
    fun formatHelpers_formatTimeAndDurationCleanly() {
        assertEquals("00:00.0", formatTimeMs(0L))
        assertEquals("00:04.2", formatTimeMs(4_250L))
        assertEquals("01:05.9", formatTimeMs(65_900L))
        assertEquals("3.4s", formatSecondsShort(3_400L))
    }

    private fun sineWave(sampleRate: Int, freqHz: Double, durationMs: Int, amp: Double): ShortArray {
        val len = (sampleRate * durationMs) / 1000
        return ShortArray(len) { i ->
            (sin(2.0 * PI * freqHz * i / sampleRate) * amp * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
