package com.example.dub

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real Android AudioRecord wrapper capturing 16 kHz 16-bit mono PCM directly into a temp WAV,
 * emitting live RMS amplitude for waveform feedback, and atomically committing to a single
 * per-sentence WAV file on stop.
 */
class SentenceAudioRecorder(private val context: Context) {
    private val sampleRate = WavCodec.DEFAULT_SAMPLE_RATE
    private val isRecordingFlag = AtomicBoolean(false)
    private var recordJob: Job? = null
    private var activeTempFile: File? = null
    private var activeTargetFile: File? = null

    private val _liveLevel = MutableStateFlow(0f)
    val liveLevel: StateFlow<Float> = _liveLevel.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun startRecording(
        scope: CoroutineScope,
        tempFile: File,
        targetFile: File,
        maxDurationMs: Long = 30_000L,
        onSaved: (File) -> Unit,
        onError: (String) -> Unit
    ): Result<Unit> {
        if (!hasMicPermission()) {
            return Result.failure(SecurityException("请先授予麦克风权限"))
        }
        cancelRecording()

        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            return Result.failure(IllegalStateException("当前设备不支持 16kHz 单声道录音"))
        }
        val bufBytes = maxOf(minBuf * 2, 6400)
        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufBytes
            )
        }.getOrElse {
            return Result.failure(IllegalStateException("无法打开麦克风：${it.message}"))
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return Result.failure(IllegalStateException("麦克风初始化失败"))
        }

        tempFile.parentFile?.mkdirs()
        if (tempFile.exists()) tempFile.delete()
        activeTempFile = tempFile
        activeTargetFile = targetFile
        isRecordingFlag.set(true)
        _liveLevel.value = 0f
        _elapsedMs.value = 0L

        recorder.startRecording()

        recordJob = scope.launch(Dispatchers.IO) {
            val shortBuf = ShortArray(640) // 40 ms @ 16 kHz
            val byteBuf = ByteBuffer.allocate(shortBuf.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            var totalDataBytes = 0L
            val startedAtMs = System.currentTimeMillis()
            var succeeded = false

            try {
                BufferedOutputStream(FileOutputStream(tempFile)).use { out ->
                    out.write(WavCodec.writePlaceholderHeader(sampleRate))
                    while (isActive && isRecordingFlag.get()) {
                        val read = recorder.read(shortBuf, 0, shortBuf.size)
                        if (read > 0) {
                            byteBuf.clear()
                            for (i in 0 until read) {
                                byteBuf.putShort(shortBuf[i])
                            }
                            out.write(byteBuf.array(), 0, read * 2)
                            totalDataBytes += read * 2L
                            val rms = WavCodec.rmsNormalized(shortBuf, read)
                            // Boost gently so normal speech gives crisp visual bars
                            _liveLevel.value = (rms * 4.2f).coerceIn(0f, 1f)
                            val elapsed = System.currentTimeMillis() - startedAtMs
                            _elapsedMs.value = elapsed
                            if (elapsed >= maxDurationMs) {
                                isRecordingFlag.set(false)
                            }
                        } else if (read < 0) {
                            break
                        }
                    }
                    out.flush()
                }
                succeeded = totalDataBytes >= (sampleRate * 2L) / 5L // at least ~200 ms of audio
            } catch (e: Throwable) {
                isRecordingFlag.set(false)
                scope.launch(Dispatchers.Main.immediate) {
                    onError("录音失败：${e.message ?: "未知错误"}")
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                _liveLevel.value = 0f
            }

            if (succeeded && tempFile.exists()) {
                WavCodec.finalizeStreamingWav(tempFile, targetFile, totalDataBytes, sampleRate)
                activeTempFile = null
                activeTargetFile = null
                scope.launch(Dispatchers.Main.immediate) { onSaved(targetFile) }
            } else {
                if (tempFile.exists()) tempFile.delete()
                activeTempFile = null
                activeTargetFile = null
                scope.launch(Dispatchers.Main.immediate) {
                    onError("录音时间太短，请再试一次（至少约 0.3 秒）")
                }
            }
        }
        return Result.success(Unit)
    }

    fun stopAndCommit() {
        isRecordingFlag.set(false)
    }

    fun cancelRecording() {
        isRecordingFlag.set(false)
        recordJob?.cancel()
        recordJob = null
        activeTempFile?.let { if (it.exists()) it.delete() }
        activeTempFile = null
        activeTargetFile = null
        _liveLevel.value = 0f
        _elapsedMs.value = 0L
    }
}
