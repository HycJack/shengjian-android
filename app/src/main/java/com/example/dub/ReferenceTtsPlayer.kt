package com.example.dub

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/**
 * Plays pre-generated high-quality NeuTTS Mini 1 (amelia.mtv) reference audio bundled offline in
 * `assets/tts/<storyId>/<sentenceIndex>.m4a`, with automatic fallback to system TextToSpeech
 * if an asset file is ever missing.
 */
class ReferenceTtsPlayer(
    context: Context,
    private val mainScope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _speakingIndex = MutableStateFlow<Int?>(null)
    val speakingIndex: StateFlow<Int?> = _speakingIndex.asStateFlow()

    init {
        // Initialize system TTS lazily/silently strictly as a fallback safety net.
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val ukRes = engine.setLanguage(Locale.UK)
                    if (ukRes == TextToSpeech.LANG_MISSING_DATA || ukRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.US)
                    }
                    engine.setSpeechRate(0.84f)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            mainScope.launch(Dispatchers.Main.immediate) { _speakingIndex.value = null }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainScope.launch(Dispatchers.Main.immediate) { _speakingIndex.value = null }
                        }
                    })
                    isTtsReady = true
                }
            }
        }
    }

    fun speakSentence(
        storyId: String,
        sentenceIndex: Int,
        englishText: String,
        speechRate: Float = 0.84f,
        assetSpeed: Float = 1.0f,
        toggleIfSame: Boolean = true,
        onUnavailable: (String) -> Unit = {}
    ) {
        if (toggleIfSame && _speakingIndex.value == sentenceIndex) {
            stop()
            return
        }
        stop()

        // 1. Primary: play bundled NeuTTS Mini 1 offline audio clip from assets/tts/
        val assetPath = assetPathFor(storyId, sentenceIndex)
        val playedFromAsset = playBundledAsset(assetPath, sentenceIndex, assetSpeed)
        if (playedFromAsset) return

        // 2. Fallback: system Android TextToSpeech if asset is unavailable
        val engine = tts
        if (!isTtsReady || engine == null) {
            onUnavailable("暂时无法播放范读音频，仍可正常录音与试听。")
            return
        }
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.2f))
        _speakingIndex.value = sentenceIndex
        val res = engine.speak(englishText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        if (res != TextToSpeech.SUCCESS) {
            _speakingIndex.value = null
            onUnavailable("暂时无法播放范读，请检查系统文字转语音设置。")
        }
    }

    private fun playBundledAsset(assetPath: String, sentenceIndex: Int, speed: Float): Boolean {
        return runCatching {
            val afd = appContext.assets.openFd(assetPath)
            val player = MediaPlayer()
            afd.use { fd ->
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                player.prepare()
            }
            val safeSpeed = speed.coerceIn(0.75f, 1.25f)
            if (safeSpeed != 1.0f) {
                runCatching {
                    player.playbackParams = PlaybackParams().setSpeed(safeSpeed).setPitch(1.0f)
                }
            }
            player.setOnCompletionListener {
                mainScope.launch(Dispatchers.Main.immediate) {
                    if (mediaPlayer === it) {
                        releaseMediaPlayer()
                        _speakingIndex.value = null
                    }
                }
            }
            player.setOnErrorListener { mp, _, _ ->
                mainScope.launch(Dispatchers.Main.immediate) {
                    if (mediaPlayer === mp) {
                        releaseMediaPlayer()
                        _speakingIndex.value = null
                    }
                }
                true
            }
            mediaPlayer = player
            _speakingIndex.value = sentenceIndex
            player.start()
            true
        }.getOrElse {
            releaseMediaPlayer()
            false
        }
    }

    private fun releaseMediaPlayer() {
        val player = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            if (player.isPlaying) player.stop()
        }
        runCatching {
            player.reset()
            player.release()
        }
    }

    fun stop() {
        releaseMediaPlayer()
        runCatching { tts?.stop() }
        _speakingIndex.value = null
    }

    fun release() {
        releaseMediaPlayer()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isTtsReady = false
        _speakingIndex.value = null
    }

    companion object {
        fun assetPathFor(storyId: String, sentenceIndex: Int): String =
            "tts/$storyId/$sentenceIndex.m4a"
    }
}
