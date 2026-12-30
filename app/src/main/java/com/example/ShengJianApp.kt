package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import com.example.asr.AsrEngine
import com.example.asr.SherpaOnnxAsrEngine
import com.example.audio.AudioCaptureController
import com.example.audio.AudioPlaybackController
import com.example.data.AppPreferencesRepository
import com.example.data.HistoryDatabase
import com.example.data.HistoryRepository
import com.example.data.SecureCredentialStore
import com.example.download.ModelDownloadManager
import com.example.llm.OpenAiClient
import com.example.models.HuggingFaceAdapter
import com.example.models.ModelCatalogValidator
import com.example.models.ModelDescriptor
import com.example.models.ModelScopeAdapter
import com.example.tts.NeuTtsEngine
import com.example.tts.TtsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val credentialStore = SecureCredentialStore(application)
    val preferences = AppPreferencesRepository(application)
    val historyDatabase = HistoryDatabase.getInstance(application)
    val historyRepository = HistoryRepository(historyDatabase.historyDao())
    val openAiClient = OpenAiClient()
    val hfAdapter = HuggingFaceAdapter()
    val msAdapter = ModelScopeAdapter()
    val downloadManager = ModelDownloadManager(application, credentialStore)
    val audioCapture = AudioCaptureController(application)
    val audioPlayback = AudioPlaybackController(application)
    val asrEngine: AsrEngine = SherpaOnnxAsrEngine()
    val ttsEngine: TtsEngine = NeuTtsEngine()

    val catalog: List<ModelDescriptor> by lazy {
        runCatching {
            val raw = application.assets.open("model_catalog.json").bufferedReader().use { it.readText() }
            ModelCatalogValidator.parseCatalogJson(raw)
        }.getOrDefault(emptyList())
    }
}

class ShengJianApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        ) {
            container.audioCapture.stop()
            container.audioPlayback.stopAndFlush()
            container.appScope.launch {
                container.asrEngine.unload()
                container.ttsEngine.unload()
            }
        }
    }
}
