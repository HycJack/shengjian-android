package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/**
 * Native Android AudioTrack playback manager with AudioFocus handling, route change monitoring,
 * playback reference tracking for echo-aware barge-in, and immediate generation-gated cancel.
 */
class AudioPlaybackController(
    context: Context,
    val referenceBuffer: PlaybackReferenceBuffer = PlaybackReferenceBuffer()
) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val lock = Any()
    private var audioTrack: AudioTrack? = null
    private var currentSampleRate: Int = 0
    private var focusRequest: AudioFocusRequest? = null
    private val activeGeneration = AtomicLong(0L)

    private val _outputLevel = MutableStateFlow(0f)
    val outputLevel: StateFlow<Float> = _outputLevel.asStateFlow()

    private val _outputRouteLabel = MutableStateFlow("系统默认输出")
    val outputRouteLabel: StateFlow<String> = _outputRouteLabel.asStateFlow()

    private var onFocusLostCallback: (() -> Unit)? = null
    private var deviceCallbackRegistered = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                stopAndFlush()
                onFocusLostCallback?.invoke()
            }
        }
    }

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshRouteLabel()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshRouteLabel()
        }
    }

    fun attachListeners(onFocusLost: () -> Unit) {
        onFocusLostCallback = onFocusLost
        if (!deviceCallbackRegistered) {
            audioManager?.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
            deviceCallbackRegistered = true
        }
        refreshRouteLabel()
    }

    fun detachListeners() {
        stopAndFlush()
        if (deviceCallbackRegistered) {
            runCatching { audioManager?.unregisterAudioDeviceCallback(deviceCallback) }
            deviceCallbackRegistered = false
        }
        onFocusLostCallback = null
    }

    fun prepareStream(generationId: Long, sampleRateHz: Int, experimentalSpeed: Float): Boolean {
        if (sampleRateHz <= 0) return false
        activeGeneration.set(generationId)
        requestAudioFocus()
        synchronized(lock) {
            if (audioTrack == null || currentSampleRate != sampleRateHz) {
                releaseTrackLocked()
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRateHz,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) return false
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRateHz)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(maxOf(minBuf * 2, sampleRateHz / 5 * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                audioTrack = track
                currentSampleRate = sampleRateHz
            }
            applySpeedLocked(experimentalSpeed)
            runCatching { audioTrack?.play() }
        }
        return true
    }

    /**
     * Writes PCM samples only if [generationId] still matches the active turn.
     * Uses non-blocking writes in a brief poll loop so [stopAndFlush] is never blocked behind
     * a full AudioTrack buffer.
     */
    fun writePcm(generationId: Long, samples: ShortArray): Boolean {
        if (activeGeneration.get() != generationId || samples.isEmpty()) return false
        val rms = AudioLevelMeter.rmsNormalized(samples)
        _outputLevel.value = rms
        referenceBuffer.onPlaybackChunk(samples)

        var offset = 0
        var emptyWrites = 0
        while (offset < samples.size) {
            if (activeGeneration.get() != generationId) return false
            val written = synchronized(lock) {
                if (activeGeneration.get() != generationId) return false
                val track = audioTrack ?: return false
                track.write(samples, offset, samples.size - offset, AudioTrack.WRITE_NON_BLOCKING)
            }
            when {
                written > 0 -> {
                    offset += written
                    emptyWrites = 0
                }
                written == 0 -> {
                    emptyWrites++
                    if (emptyWrites > 200) return false
                    try {
                        Thread.sleep(5L)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        return false
                    }
                }
                else -> return false
            }
        }
        return true
    }

    fun applySpeedLocked(speed: Float) {
        val clamped = speed.coerceIn(0.6f, 1.4f)
        runCatching {
            audioTrack?.let { track ->
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    val params = PlaybackParams().setSpeed(clamped).setPitch(1.0f)
                    track.playbackParams = params
                }
            }
        }
    }

    /**
     * Immediately halts AudioTrack output, flushes buffered samples, and invalidates the active turn.
     */
    fun stopAndFlush() {
        activeGeneration.incrementAndGet()
        referenceBuffer.onPlaybackStopped()
        _outputLevel.value = 0f
        synchronized(lock) {
            audioTrack?.let { track ->
                runCatching {
                    track.pause()
                    track.flush()
                }
            }
        }
        abandonAudioFocus()
    }

    fun release() {
        stopAndFlush()
        synchronized(lock) {
            releaseTrackLocked()
        }
    }

    private fun releaseTrackLocked() {
        runCatching { audioTrack?.release() }
        audioTrack = null
        currentSampleRate = 0
    }

    private fun requestAudioFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
        focusRequest = req
        runCatching { audioManager?.requestAudioFocus(req) }
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { req ->
            runCatching { audioManager?.abandonAudioFocusRequest(req) }
        }
        focusRequest = null
    }

    private fun refreshRouteLabel() {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        val label = when {
            devices.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO } ->
                "蓝牙音频"
            devices.any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_USB_HEADSET } ->
                "有线/USB 耳机"
            devices.any { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER } ->
                "手机扬声器"
            else -> "系统默认输出"
        }
        _outputRouteLabel.value = label
    }
}
