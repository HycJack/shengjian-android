package com.example.dub

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min

/**
 * Streaming AudioTrack WAV player supporting single-sentence replay and full stitched dubbing
 * playback with exact millisecond seeking, pause/resume, and real PCM output amplitude.
 */
class WavAudioPlayer {
    private val playGen = AtomicLong(0L)
    private val isPaused = AtomicBoolean(false)
    private val seekRequestSample = AtomicInteger(-1)
    private var playJob: Job? = null

    private var cachedWav: WavData? = null
    private var cachedFilePath: String? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _outputLevel = MutableStateFlow(0f)
    val outputLevel: StateFlow<Float> = _outputLevel.asStateFlow()

    fun play(
        scope: CoroutineScope,
        file: File,
        startPositionMs: Long = 0L,
        onCompleted: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        stop()
        val myGen = playGen.incrementAndGet()
        isPaused.set(false)
        seekRequestSample.set(-1)

        playJob = scope.launch(Dispatchers.IO) {
            val wav = if (cachedFilePath == file.absolutePath && cachedWav != null) {
                cachedWav
            } else {
                WavCodec.readWav(file)?.also {
                    cachedFilePath = file.absolutePath
                    cachedWav = it
                }
            }
            if (wav == null || wav.pcm16Mono.isEmpty()) {
                scope.launch(Dispatchers.Main.immediate) { onError("无法读取录音文件") }
                return@launch
            }

            val sr = wav.sampleRateHz
            val totalSamples = wav.pcm16Mono.size
            _durationMs.value = wav.durationMs
            val startSample = ((startPositionMs.coerceIn(0L, wav.durationMs) * sr) / 1000L).toInt()
                .coerceIn(0, totalSamples - 1)
            _positionMs.value = (startSample * 1000L) / sr

            val minBuf = AudioTrack.getMinBufferSize(
                sr,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sr)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf * 2, 8192))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrElse {
                scope.launch(Dispatchers.Main.immediate) { onError("播放器初始化失败：${it.message}") }
                return@launch
            }

            var cursor = startSample
            val chunkSize = maxOf(256, sr / 25) // ~40 ms frames for smooth UI sync & fast stop
            var finishedNaturally = false

            try {
                track.play()
                _isPlaying.value = true

                while (isActive && playGen.get() == myGen && cursor < totalSamples) {
                    val reqSeek = seekRequestSample.getAndSet(-1)
                    if (reqSeek >= 0) {
                        cursor = reqSeek.coerceIn(0, totalSamples - 1)
                        _positionMs.value = (cursor * 1000L) / sr
                        runCatching { track.flush() }
                    }
                    if (isPaused.get()) {
                        _outputLevel.value = 0f
                        Thread.sleep(25L)
                        continue
                    }

                    val count = min(chunkSize, totalSamples - cursor)
                    val rms = WavCodec.rmsNormalized(wav.pcm16Mono.copyOfRange(cursor, cursor + count))
                    _outputLevel.value = (rms * 4.5f).coerceIn(0f, 1f)

                    var written = 0
                    var idleRetries = 0
                    while (written < count && isActive && playGen.get() == myGen && !isPaused.get()) {
                        val n = track.write(
                            wav.pcm16Mono,
                            cursor + written,
                            count - written,
                            AudioTrack.WRITE_NON_BLOCKING
                        )
                        if (n > 0) {
                            written += n
                            idleRetries = 0
                        } else if (n == 0) {
                            idleRetries++
                            if (idleRetries > 120) break
                            Thread.sleep(5L)
                        } else {
                            break
                        }
                    }

                    cursor += written
                    _positionMs.value = (cursor * 1000L) / sr
                }
                finishedNaturally = playGen.get() == myGen && cursor >= totalSamples
            } catch (_: InterruptedException) {
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
                if (playGen.get() == myGen) {
                    _isPlaying.value = false
                    _outputLevel.value = 0f
                    if (finishedNaturally) {
                        _positionMs.value = wav.durationMs
                    }
                }
            }

            if (finishedNaturally) {
                scope.launch(Dispatchers.Main.immediate) { onCompleted() }
            }
        }
    }

    fun pause() {
        isPaused.set(true)
        _isPlaying.value = false
        _outputLevel.value = 0f
    }

    fun resume() {
        isPaused.set(false)
        _isPlaying.value = true
    }

    fun seekToMs(ms: Long) {
        val wav = cachedWav ?: return
        val clamped = ms.coerceIn(0L, wav.durationMs)
        val sample = ((clamped * wav.sampleRateHz) / 1000L).toInt().coerceIn(0, wav.pcm16Mono.lastIndex.coerceAtLeast(0))
        seekRequestSample.set(sample)
        _positionMs.value = clamped
    }

    fun stop() {
        playGen.incrementAndGet()
        isPaused.set(false)
        seekRequestSample.set(-1)
        playJob?.cancel()
        playJob = null
        _isPlaying.value = false
        _outputLevel.value = 0f
        _positionMs.value = 0L
    }

    fun clearCache() {
        cachedWav = null
        cachedFilePath = null
    }
}
