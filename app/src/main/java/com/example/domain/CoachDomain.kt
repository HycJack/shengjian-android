package com.example.domain

import com.example.models.LanguageOption

enum class SessionState(val labelZh: String) {
    PERMISSION_REQUIRED("未授权麦克风"),
    MODEL_MISSING("模型未安装"),
    DOWNLOADING("下载中"),
    LOADING_MODEL("加载模型中"),
    IDLE("待机"),
    LISTENING("正在听你说"),
    THINKING("思考中"),
    GENERATING("生成中"),
    SPEAKING("朗读中"),
    INTERRUPTED("已打断"),
    UNCLEAR_SPEECH("没听清，请再说一次"),
    MODEL_UNAVAILABLE("模型不可用"),
    NETWORK_ERROR("网络错误"),
    MUTED("已静音"),
    NO_REPLY_THIS_TURN("本轮只听不回复")
}

enum class SpeechControlAction {
    NONE,
    STOP_CURRENT_PLAYBACK,
    NO_REPLY_THIS_TURN,
    MUTE_SESSION,
    RESUME_SPEAKING,
    STYLE_DIRECTIVE // e.g., "用英文说", "慢一点", "别说中文"
}

/**
 * High-confidence explicit control phrase classifier with negation guards.
 * Never misclassifies "不要停，继续说" or "用英文说" / "慢一点" / "别说中文" as stop/mute.
 */
object SpeechControlClassifier {
    private val negationStopPatterns = listOf(
        "不要停", "别停", "继续说", "不用停", "don't stop", "keep going", "keep talking"
    )
    private val styleDirectivePatterns = listOf(
        "用英文", "用英语", "说英文", "说英语", "别说中文", "不要说中文",
        "慢一点", "慢点", "说慢", "快一点", "in english", "speak english", "slower", "no chinese"
    )
    private val stopCurrentPatterns = listOf(
        "别说了", "停止朗读", "停下", "安静", "先别说", "闭嘴",
        "stop talking", "stop speaking", "be quiet", "shut up"
    )
    private val noReplyPatterns = listOf(
        "不用回复", "别回复", "不要回复", "只听", "别回我", "不用回",
        "don't reply", "do not reply", "just listen", "no reply"
    )
    private val mutePatterns = listOf(
        "静音", "关闭朗读", "mute"
    )
    private val resumePatterns = listOf(
        "恢复朗读", "取消静音", "可以说话了", "unmute", "resume speaking"
    )

    fun classify(rawInput: String): SpeechControlAction {
        val text = rawInput.trim().lowercase().replace(Regex("[，。！？,.!?]+$"), "")
        if (text.isEmpty()) return SpeechControlAction.NONE

        // Check negations first so "不要停，继续说" is NEVER treated as stop!
        if (negationStopPatterns.any { text.contains(it) }) {
            return SpeechControlAction.NONE
        }

        // Check style/language/speed directives before mute/stop so "别说中文" isn't muted!
        if (styleDirectivePatterns.any { text.contains(it) }) {
            return SpeechControlAction.STYLE_DIRECTIVE
        }

        if (resumePatterns.any { text == it || (text.length <= 12 && text.contains(it)) }) {
            return SpeechControlAction.RESUME_SPEAKING
        }

        if (noReplyPatterns.any { text.contains(it) }) {
            return SpeechControlAction.NO_REPLY_THIS_TURN
        }

        if (mutePatterns.any { text == it || (text.length <= 10 && text.contains(it)) }) {
            return SpeechControlAction.MUTE_SESSION
        }

        if (stopCurrentPatterns.any { text == it || (text.length <= 12 && text.contains(it)) }) {
            return SpeechControlAction.STOP_CURRENT_PLAYBACK
        }

        return SpeechControlAction.NONE
    }
}

data class SanitizedModelOutput(
    val displayText: String,
    val shouldSpeak: Boolean,
    val controlDirective: SpeechControlAction
)

/**
 * Strips `<think>...</think>`, reasoning remnants, and strict fallback control tokens
 * BEFORE text reaches UI bubbles or TTS synthesis.
 */
object ControlProtocolSanitizer {
    const val TOKEN_NO_REPLY = "[[CTRL:NO_REPLY]]"
    const val TOKEN_STOP_TTS = "[[CTRL:STOP_TTS]]"

    private val thinkTagRegex = Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE)
    private val ctrlRegex = Regex("""\[\[CTRL:[A-Z_]+]]""")
    private val jsonCtrlRegex = Regex("""\{\s*"should_speak"\s*:\s*(true|false)[^}]*}""")

    fun sanitize(raw: String): SanitizedModelOutput {
        var working = thinkTagRegex.replace(raw, "")
        // Handle unclosed streaming <think> prefix
        val unclosedThinkIdx = working.indexOf("<think>", ignoreCase = true)
        if (unclosedThinkIdx >= 0) {
            working = working.substring(0, unclosedThinkIdx)
        }

        var shouldSpeak = true
        var directive = SpeechControlAction.NONE

        if (working.contains(TOKEN_NO_REPLY)) {
            shouldSpeak = false
            directive = SpeechControlAction.NO_REPLY_THIS_TURN
        }
        if (working.contains(TOKEN_STOP_TTS)) {
            shouldSpeak = false
            directive = SpeechControlAction.STOP_CURRENT_PLAYBACK
        }

        val jsonMatch = jsonCtrlRegex.find(working)
        if (jsonMatch != null && jsonMatch.groupValues[1].equals("false", true)) {
            shouldSpeak = false
            directive = SpeechControlAction.NO_REPLY_THIS_TURN
        }

        val clean = working
            .replace(ctrlRegex, "")
            .replace(jsonCtrlRegex, "")
            .trim()

        return SanitizedModelOutput(
            displayText = clean,
            shouldSpeak = shouldSpeak && clean.isNotEmpty(),
            controlDirective = directive
        )
    }
}

/**
 * High-confidence filter for empty/filler/garbled speech fragments so the app gently asks
 * for clarification instead of hallucinating a long answer.
 */
object UnclearSpeechFilter {
    private val fillers = setOf(
        "嗯", "呃", "啊", "哦", "唔", "额", "那个", "um", "uh", "hmm", "er", "ah"
    )
    private val punctuationOnlyRegex = Regex("""^[\s\p{P}\p{S}]+$""")

    fun isUnclear(transcript: String): Boolean {
        val clean = transcript.trim().lowercase().replace(Regex("[，。！？,.!?…~]+"), "").trim()
        if (clean.isEmpty()) return true
        if (punctuationOnlyRegex.matches(transcript)) return true
        if (clean in fillers) return true
        if (clean.length == 1 && clean[0] !in 'a'..'z') return true
        // Repeated single symbol / gibberish check
        if (clean.length >= 4 && clean.toSet().size == 1) return true
        return false
    }

    fun gentleClarification(consecutiveUnclearCount: Int): String = when {
        consecutiveUnclearCount <= 1 -> "没太听清，你刚才想说什么呀？"
        consecutiveUnclearCount == 2 -> "还是有点模糊，可以放慢一点再说一遍吗？"
        else -> "我没听太清楚，你可以再说一次，或者直接用文字发给我哦。"
    }
}

data class SpeechSegment(
    val text: String,
    val languageCode: String
)

/**
 * Splits assistant output into clean, ordered sentences for sequential TTS synthesis
 * with zero duplication or dropped segments. Language selection is strictly constrained to
 * verified installed TTS languages.
 */
object UtteranceSegmenter {
    private val sentenceBoundaryRegex = Regex("""(?<=[。！？!?；;\n])|(?<=\.)\s+""")

    fun splitIntoSegments(
        cleanText: String,
        preferredLanguage: String,
        verifiedTtsLanguages: Set<String>
    ): List<SpeechSegment> {
        val normalized = cleanText.trim()
        if (normalized.isEmpty()) return emptyList()

        val parts = normalized.split(sentenceBoundaryRegex)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        return parts.map { part ->
            val lang = if (preferredLanguage != "auto" && preferredLanguage in verifiedTtsLanguages) {
                preferredLanguage
            } else {
                detectSegmentLanguage(part, verifiedTtsLanguages)
            }
            SpeechSegment(text = part, languageCode = lang)
        }
    }

    private fun detectSegmentLanguage(segment: String, verifiedTtsLanguages: Set<String>): String {
        val hasCjk = segment.any { it.code in 0x4E00..0x9FFF }
        val hasKana = segment.any { it.code in 0x3040..0x30FF }
        val hasHangul = segment.any { it.code in 0xAC00..0xD7AF }
        val hasLatin = segment.any { it in 'a'..'z' || it in 'A'..'Z' }

        val guessed = when {
            hasKana -> "ja"
            hasHangul -> "ko"
            hasCjk && !hasLatin -> "zh"
            hasLatin && !hasCjk -> "en"
            hasCjk && hasLatin -> {
                val cjkCount = segment.count { it.code in 0x4E00..0x9FFF }
                val latinCount = segment.count { it in 'a'..'z' || it in 'A'..'Z' }
                if (cjkCount >= latinCount / 2) "zh" else "en"
            }
            else -> "en"
        }

        return when {
            verifiedTtsLanguages.isEmpty() -> guessed
            guessed in verifiedTtsLanguages -> guessed
            else -> verifiedTtsLanguages.first()
        }
    }
}

object CoachPromptBuilder {
    fun buildSystemPrompt(
        scenario: String,
        turnGoal: String,
        replyLanguage: String,
        availableLanguages: List<LanguageOption>,
        consecutiveUnclear: Int
    ): String {
        val langNote = when (replyLanguage) {
            "auto" -> {
                val supported = availableLanguages.filterNot { it.isAuto }.joinToString("/") { it.code }
                if (supported.isNotEmpty()) {
                    "回复语言：自动匹配用户意图（当前已验证语音支持：$supported）。"
                } else {
                    "回复语言：自动（默认自然中英混用，当前仅文字模式）。"
                }
            }
            else -> "回复语言优先使用：$replyLanguage。"
        }

        val unclearHint = if (consecutiveUnclear > 0) {
            "如果这句话仍然不清楚，请只用一句温和的话请对方重复，不要猜或编造。"
        } else {
            ""
        }

        return """
你是一位温柔、耐心的英语口语陪练（声间），不是百科聊天工具。
当前练习场景：$scenario
本轮目标：$turnGoal
$langNote
行为规范：
1. 回答简短、口语化，通常不超过 3 句、约 360 个字符，一次只问一个问题。
2. 若用户有语法或表达问题，先简短鼓励，再给一个自然替换说法，最后给一个可马上跟说的小问题。
3. 不做权威考试评分，不编造分数，只提供温和建议。
4. 如果用户明确说“不用回复/只听”，只输出 ${ControlProtocolSanitizer.TOKEN_NO_REPLY}。
5. 如果用户明确说“别说了/安静”，只输出 ${ControlProtocolSanitizer.TOKEN_STOP_TTS}。
6. 不要输出思考过程、Markdown 标题或 JSON。
$unclearHint
""".trimIndent()
    }
}

/**
 * Monotonic generation ID gate preventing stale ASR/LLM/TTS callbacks from polluting newer turns.
 */
class GenerationGate {
    private val counter = java.util.concurrent.atomic.AtomicLong(0L)

    fun next(): Long = counter.incrementAndGet()

    fun invalidate() {
        counter.incrementAndGet()
    }

    fun currentId(): Long = counter.get()

    fun isCurrent(id: Long): Boolean = id == counter.get()
}
