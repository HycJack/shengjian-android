package com.example.audio

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure Kotlin PCM DSP helpers (16-bit mono). Tested directly on JVM.
 */
object AudioLevelMeter {
    fun rmsNormalized(samples: ShortArray, count: Int = samples.size): Float {
        if (count <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until count) {
            val norm = samples[i] / 32768.0
            sumSq += norm * norm
        }
        return sqrt(sumSq / count).toFloat().coerceIn(0f, 1f)
    }

    fun dbfs(rmsNormalized: Float): Float {
        if (rmsNormalized <= 1e-6f) return -96f
        return (20.0 * log10(rmsNormalized.toDouble())).toFloat().coerceIn(-96f, 0f)
    }

    fun zeroCrossingRate(samples: ShortArray, count: Int = samples.size): Float {
        if (count < 2) return 0f
        var crossings = 0
        for (i in 1 until count) {
            val prev = samples[i - 1]
            val curr = samples[i]
            if ((prev >= 0 && curr < 0) || (prev < 0 && curr >= 0)) crossings++
        }
        return crossings.toFloat() / (count - 1)
    }
}

object PcmResampler {
    const val TARGET_ASR_SAMPLE_RATE = 16_000

    /**
     * Resamples mono 16-bit PCM from [inputRate] to [outputRate].
     * When downsampling (e.g., 48k -> 16k), applies a windowed box/triangular anti-aliasing
     * low-pass filter before linear interpolation to suppress high-frequency folding artifacts.
     */
    fun resample(
        input: ShortArray,
        inputLength: Int,
        inputRate: Int,
        outputRate: Int = TARGET_ASR_SAMPLE_RATE
    ): ShortArray {
        if (inputLength <= 0) return ShortArray(0)
        if (inputRate == outputRate) return input.copyOf(inputLength)

        val ratio = inputRate.toDouble() / outputRate.toDouble()
        val outLength = max(1, (inputLength / ratio).toInt())
        val output = ShortArray(outLength)

        if (inputRate > outputRate) {
            // Triangle-weighted anti-aliasing kernel spanning ±ratio samples
            val halfSpan = max(1, ratio.toInt())
            val maxIdx = inputLength - 1
            for (i in 0 until outLength) {
                val center = i * ratio
                val lo = max(0, center.toInt() - halfSpan)
                val hi = min(maxIdx, center.toInt() + halfSpan)
                var weightedSum = 0.0
                var weightTotal = 0.0
                for (j in lo..hi) {
                    val dist = abs(j - center)
                    val w = max(0.0, 1.0 - dist / (halfSpan + 0.5))
                    if (w > 0.0) {
                        weightedSum += input[j] * w
                        weightTotal += w
                    }
                }
                val sample = if (weightTotal > 0.0) weightedSum / weightTotal else 0.0
                output[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        } else {
            for (i in 0 until outLength) {
                val srcPos = i * ratio
                val idx = srcPos.toInt()
                val frac = srcPos - idx
                val s0 = input[min(idx, inputLength - 1)].toDouble()
                val s1 = input[min(idx + 1, inputLength - 1)].toDouble()
                output[i] = (s0 + (s1 - s0) * frac).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return output
    }
}

/**
 * Lightweight pure-Kotlin streaming endpoint detector mirroring shengjian-live2d's ASR turn pacing:
 * - Waits for sustained voiced speech before arming trailing silence finalization.
 * - Finalizes after [trailingSilenceMs] (default 920 ms) of low energy, or at [maxUtteranceMs] (28 s).
 * - Suppresses empty clicks/background noise so stray taps never fire bogus LLM requests.
 */
class StreamingEndpointDetector(
    private val speechThresholdRms: Float = 0.022f,
    private val minSpeechMs: Long = 220L,
    private val trailingSilenceMs: Long = 920L,
    private val maxUtteranceMs: Long = 28_000L
) {
    private var inSpeech = false
    private var speechStartMs = 0L
    private var voicedAccumMs = 0L
    private var silenceStartMs = -1L
    private var lastFrameMs = -1L

    fun onFrame(rmsNormalized: Float, nowMs: Long): Boolean {
        val dtMs = if (lastFrameMs >= 0L) (nowMs - lastFrameMs).coerceIn(0L, 200L) else 20L
        lastFrameMs = nowMs

        val isVoiced = rmsNormalized >= speechThresholdRms
        if (isVoiced) {
            if (!inSpeech) {
                inSpeech = true
                speechStartMs = nowMs
                voicedAccumMs = dtMs
                silenceStartMs = -1L
            } else {
                voicedAccumMs += dtMs
                silenceStartMs = -1L
            }
        } else if (inSpeech) {
            if (silenceStartMs < 0L) {
                silenceStartMs = nowMs
            } else if (voicedAccumMs >= minSpeechMs && (nowMs - silenceStartMs) >= trailingSilenceMs) {
                reset()
                return true
            } else if (voicedAccumMs < minSpeechMs && (nowMs - silenceStartMs) >= 400L) {
                // Short isolated tap/click — discard silently
                reset()
                return false
            }
        }

        if (inSpeech && voicedAccumMs >= minSpeechMs && (nowMs - speechStartMs) >= maxUtteranceMs) {
            reset()
            return true
        }
        return false
    }

    fun hasActiveSpeech(): Boolean = inSpeech && voicedAccumMs >= minSpeechMs

    fun reset() {
        inSpeech = false
        speechStartMs = 0L
        voicedAccumMs = 0L
        silenceStartMs = -1L
        lastFrameMs = -1L
    }
}

/**
 * Circular PCM pre-roll buffer (600–1000 ms default 800 ms @ 16 kHz) so barge-in preserves
 * opening words instead of clipping them after trigger confirmation.
 */
class PreRollRingBuffer(
    val sampleRate: Int = PcmResampler.TARGET_ASR_SAMPLE_RATE,
    durationMs: Int = 800
) {
    private val capacitySamples = (sampleRate * durationMs.coerceIn(600, 1000)) / 1000
    private val buffer = ShortArray(capacitySamples)
    private var writePos = 0
    private var filled = 0

    @Synchronized
    fun write(samples: ShortArray, count: Int = samples.size) {
        val len = count.coerceIn(0, samples.size)
        for (i in 0 until len) {
            buffer[writePos] = samples[i]
            writePos = (writePos + 1) % capacitySamples
            if (filled < capacitySamples) filled++
        }
    }

    @Synchronized
    fun snapshotAndClear(): ShortArray {
        val out = snapshotInternal()
        clearInternal()
        return out
    }

    @Synchronized
    fun snapshot(): ShortArray = snapshotInternal()

    private fun snapshotInternal(): ShortArray {
        val out = ShortArray(filled)
        val start = if (filled < capacitySamples) 0 else writePos
        for (i in 0 until filled) {
            out[i] = buffer[(start + i) % capacitySamples]
        }
        return out
    }

    @Synchronized
    fun clear() = clearInternal()

    private fun clearInternal() {
        writePos = 0
        filled = 0
        buffer.fill(0)
    }

    @Synchronized
    fun currentSampleCount(): Int = filled

    @Synchronized
    fun durationMs(): Int = (filled * 1000L / sampleRate).toInt()
}

/**
 * Keeps a short sliding reference of recently played TTS PCM RMS so the barge-in detector
 * can distinguish real user speech from loudspeaker echo.
 */
class PlaybackReferenceBuffer {
    @Volatile
    private var recentRms: Float = 0f

    @Volatile
    private var lastUpdateMs: Long = 0L

    @Volatile
    private var activePlayback: Boolean = false

    fun onPlaybackChunk(samples: ShortArray, count: Int = samples.size, nowMs: Long = System.currentTimeMillis()) {
        activePlayback = true
        val chunkRms = AudioLevelMeter.rmsNormalized(samples, count)
        // Hold peak briefly to account for acoustic path delay
        recentRms = max(chunkRms, recentRms * 0.72f)
        lastUpdateMs = nowMs
    }

    fun onPlaybackStopped() {
        activePlayback = false
        recentRms = 0f
        lastUpdateMs = 0L
    }

    fun currentReferenceRms(nowMs: Long = System.currentTimeMillis()): Float {
        if (!activePlayback) return 0f
        val ageMs = nowMs - lastUpdateMs
        return when {
            ageMs <= 220L -> recentRms
            ageMs <= 500L -> recentRms * (1f - (ageMs - 220f) / 280f).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    fun isPlaying(): Boolean = activePlayback
}

fun shortArrayToFloatArray(samples: ShortArray): FloatArray =
    FloatArray(samples.size).also { shortArrayToFloatArrayInto(samples, it) }

fun shortArrayToFloatArrayInto(samples: ShortArray, target: FloatArray) {
    val len = min(samples.size, target.size)
    for (i in 0 until len) {
        target[i] = samples[i] / 32768.0f
    }
}

fun peakAmplitude(samples: ShortArray, count: Int = samples.size): Float {
    var peak = 0
    for (i in 0 until min(count, samples.size)) {
        val v = abs(samples[i].toInt())
        if (v > peak) peak = v
    }
    return (peak / 32768f).coerceIn(0f, 1f)
}
