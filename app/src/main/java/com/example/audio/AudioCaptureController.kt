package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioCaptureFrame(
    val pcm16k: ShortArray,
    val rmsNormalized: Float,
    val dbfs: Float,
    val zeroCrossingRate: Float,
    val timestampMs: Long
)

data class AudioCaptureCapabilities(
    val sampleRateHz: Int,
    val aecEnabled: Boolean,
    val nsEnabled: Boolean,
    val agcEnabled: Boolean,
    val resampledTo16k: Boolean
)

/**
 * Native Android microphone capture via AudioRecord (VOICE_COMMUNICATION) with platform
 * AEC / NS / AGC when available. Never writes audio/PCM to disk or logs.
 */
class AudioCaptureController(private val context: Context) {
    private var audioRecord: AudioRecord? = null
    private var aec: AcousticEchoCanceler? = null
    private var ns: NoiseSuppressor? = null
    private var agc: AutomaticGainControl? = null
    private var readJob: Job? = null

    val preRollBuffer = PreRollRingBuffer(PcmResampler.TARGET_ASR_SAMPLE_RATE, durationMs = 800)

    @Volatile
    var isCapturing: Boolean = false
        private set

    fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start(
        scope: CoroutineScope,
        onFrame: (AudioCaptureFrame) -> Unit,
        onError: (String) -> Unit
    ): Result<AudioCaptureCapabilities> {
        if (!hasRecordPermission()) {
            return Result.failure(SecurityException("尚未授予麦克风权限"))
        }
        if (isCapturing) {
            stop()
        }

        val candidateRates = listOf(16_000, 48_000, 44_100, 32_000)
        var selectedRate = 0
        var minBuf = 0
        var record: AudioRecord? = null

        for (rate in candidateRates) {
            val buf = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (buf <= 0) continue
            val candidate = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(buf * 2, rate / 5) // ~200 ms buffer
                )
            }.getOrNull()
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                selectedRate = rate
                minBuf = buf
                record = candidate
                break
            } else {
                candidate?.release()
            }
        }

        if (record == null || selectedRate == 0) {
            return Result.failure(IllegalStateException("无法初始化麦克风 AudioRecord"))
        }

        val sessionId = record.audioSessionId
        var aecOn = false
        var nsOn = false
        var agcOn = false

        runCatching {
            if (AcousticEchoCanceler.isAvailable()) {
                aec = AcousticEchoCanceler.create(sessionId)?.apply {
                    enabled = true
                    aecOn = enabled
                }
            }
        }
        runCatching {
            if (NoiseSuppressor.isAvailable()) {
                ns = NoiseSuppressor.create(sessionId)?.apply {
                    enabled = true
                    nsOn = enabled
                }
            }
        }
        runCatching {
            if (AutomaticGainControl.isAvailable()) {
                agc = AutomaticGainControl.create(sessionId)?.apply {
                    enabled = true
                    agcOn = enabled
                }
            }
        }

        preRollBuffer.clear()
        audioRecord = record
        return try {
            record.startRecording()
            isCapturing = true

            val frameSamples = (selectedRate * 20) / 1000 // 20 ms chunks
            val rawBuffer = ShortArray(maxOf(frameSamples, minBuf / 4))

            readJob = scope.launch(Dispatchers.IO) {
                while (isActive && isCapturing) {
                    val read = try {
                        record.read(rawBuffer, 0, frameSamples.coerceAtMost(rawBuffer.size))
                    } catch (e: Exception) {
                        onError("麦克风读取中断: ${e.javaClass.simpleName}")
                        break
                    }
                    if (read > 0) {
                        val pcm16k = PcmResampler.resample(
                            input = rawBuffer,
                            inputLength = read,
                            inputRate = selectedRate,
                            outputRate = PcmResampler.TARGET_ASR_SAMPLE_RATE
                        )
                        preRollBuffer.write(pcm16k)
                        val rms = AudioLevelMeter.rmsNormalized(pcm16k)
                        onFrame(
                            AudioCaptureFrame(
                                pcm16k = pcm16k,
                                rmsNormalized = rms,
                                dbfs = AudioLevelMeter.dbfs(rms),
                                zeroCrossingRate = AudioLevelMeter.zeroCrossingRate(pcm16k),
                                timestampMs = System.currentTimeMillis()
                            )
                        )
                    } else if (read == AudioRecord.ERROR_INVALID_OPERATION || read == AudioRecord.ERROR_DEAD_OBJECT) {
                        onError("麦克风设备已断开或失效 ($read)")
                        break
                    }
                }
            }

            Result.success(
                AudioCaptureCapabilities(
                    sampleRateHz = selectedRate,
                    aecEnabled = aecOn,
                    nsEnabled = nsOn,
                    agcEnabled = agcOn,
                    resampledTo16k = selectedRate != PcmResampler.TARGET_ASR_SAMPLE_RATE
                )
            )
        } catch (e: Exception) {
            stop()
            Result.failure(IllegalStateException("启动录音失败: ${e.javaClass.simpleName}"))
        }
    }

    fun stop() {
        isCapturing = false
        readJob?.cancel()
        readJob = null
        runCatching { aec?.release() }
        aec = null
        runCatching { ns?.release() }
        ns = null
        runCatching { agc?.release() }
        agc = null
        runCatching {
            audioRecord?.let { rec ->
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
                rec.release()
            }
        }
        audioRecord = null
    }
}
