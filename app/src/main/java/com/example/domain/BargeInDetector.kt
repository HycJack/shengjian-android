package com.example.domain

enum class BargeInSensitivity(
    val labelZh: String,
    val minActiveFrames: Int,
    val snrFactor: Float,
    val echoRatioThreshold: Float,
    val minAbsoluteRms: Float
) {
    ROBUST(
        labelZh = "更稳",
        minActiveFrames = 7, // ~140 ms sustained speech
        snrFactor = 3.2f,
        echoRatioThreshold = 1.65f,
        minAbsoluteRms = 0.048f
    ),
    BALANCED(
        labelZh = "均衡",
        minActiveFrames = 5, // ~100 ms sustained speech
        snrFactor = 2.6f,
        echoRatioThreshold = 1.38f,
        minAbsoluteRms = 0.035f
    ),
    SENSITIVE(
        labelZh = "更灵敏",
        minActiveFrames = 4, // ~80 ms sustained speech
        snrFactor = 2.1f,
        echoRatioThreshold = 1.18f,
        minAbsoluteRms = 0.025f
    );

    companion object {
        fun fromWire(value: String?): BargeInSensitivity =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BALANCED
    }
}

data class BargeInFrameMetrics(
    val micRms: Float,
    val zeroCrossingRate: Float,
    val playbackRefRms: Float,
    val isPlaybackActive: Boolean,
    val partialAsrWordCount: Int = 0
)

data class BargeInDecision(
    val triggered: Boolean,
    val speechCandidate: Boolean,
    val adaptiveThreshold: Float,
    val reason: String
)

/**
 * Multi-stage barge-in gate combining:
 * 1. Dynamic EMA noise floor tracking
 * 2. Playback reference echo-suppression ratio
 * 3. Onset stability & consecutive active frames (rejects taps, knocks, cough bursts)
 * 4. Zero-crossing-rate voicing window (filters pure clicks / broadband hiss)
 * 5. Optional ASR short-word confirmation
 */
class BargeInDetector(
    private var sensitivity: BargeInSensitivity = BargeInSensitivity.BALANCED,
    private var wordConfirmEnabled: Boolean = true
) {
    private var noiseFloorRms: Float = 0.012f
    private var consecutiveSpeechFrames: Int = 0
    private var cooldownFrames: Int = 0

    fun configure(sensitivity: BargeInSensitivity, wordConfirmEnabled: Boolean) {
        this.sensitivity = sensitivity
        this.wordConfirmEnabled = wordConfirmEnabled
    }

    fun reset() {
        consecutiveSpeechFrames = 0
        cooldownFrames = 0
    }

    fun currentNoiseFloor(): Float = noiseFloorRms

    fun processFrame(metrics: BargeInFrameMetrics): BargeInDecision {
        if (cooldownFrames > 0) {
            cooldownFrames--
            return BargeInDecision(false, false, computeThreshold(metrics), "冷却中")
        }

        val threshold = computeThreshold(metrics)
        // Voice-like ZCR band rejects harsh DC thumps (<0.01) and broadband hiss/cough noise (>0.42)
        val zcrVoiceLike = metrics.zeroCrossingRate in 0.01f..0.42f
        val aboveNoise = metrics.micRms >= threshold

        val echoCleared = if (metrics.isPlaybackActive && metrics.playbackRefRms > 0.01f) {
            metrics.micRms >= metrics.playbackRefRms * sensitivity.echoRatioThreshold
        } else {
            true
        }

        val candidate = aboveNoise && echoCleared && zcrVoiceLike

        if (candidate) {
            consecutiveSpeechFrames++
        } else {
            // Do NOT let loud coughs, taps, or TTS loudspeaker echo inflate the noise floor.
            if (metrics.micRms < noiseFloorRms) {
                noiseFloorRms = (noiseFloorRms * 0.94f + metrics.micRms * 0.06f).coerceIn(0.004f, 0.08f)
            } else if (!metrics.isPlaybackActive && zcrVoiceLike && metrics.micRms < noiseFloorRms * 2.2f) {
                noiseFloorRms = (noiseFloorRms * 0.97f + metrics.micRms * 0.03f).coerceIn(0.004f, 0.08f)
            }
            consecutiveSpeechFrames = (consecutiveSpeechFrames - 1).coerceAtLeast(0)
        }

        val sustained = consecutiveSpeechFrames >= sensitivity.minActiveFrames
        if (!sustained) {
            val reason = when {
                !aboveNoise -> "低于动态阈值"
                !echoCleared -> "疑似外放回声"
                !zcrVoiceLike -> "疑似敲击或噪声"
                else -> "起音确认中 ($consecutiveSpeechFrames/${sensitivity.minActiveFrames})"
            }
            return BargeInDecision(false, candidate, threshold, reason)
        }

        if (wordConfirmEnabled && metrics.partialAsrWordCount == 0 && consecutiveSpeechFrames < sensitivity.minActiveFrames + 6) {
            return BargeInDecision(false, true, threshold, "等待流式短词确认")
        }

        consecutiveSpeechFrames = 0
        cooldownFrames = 15 // ~300 ms debounce after interrupt
        return BargeInDecision(true, true, threshold, "确认用户插话")
    }

    private fun computeThreshold(metrics: BargeInFrameMetrics): Float {
        val base = maxOf(sensitivity.minAbsoluteRms, noiseFloorRms * sensitivity.snrFactor)
        return if (metrics.isPlaybackActive) {
            maxOf(base, metrics.playbackRefRms * sensitivity.echoRatioThreshold)
        } else {
            base
        }
    }
}
