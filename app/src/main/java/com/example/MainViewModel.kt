package com.example

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.asr.AsrLoadResult
import com.example.asr.AsrStreamCoordinator
import com.example.data.AppSettings
import com.example.data.ChatMessageEntity
import com.example.data.ChatSessionEntity
import com.example.data.HistoryRepository
import com.example.domain.BargeInDetector
import com.example.domain.BargeInFrameMetrics
import com.example.domain.BargeInSensitivity
import com.example.domain.CoachPromptBuilder
import com.example.domain.ControlProtocolSanitizer
import com.example.domain.GenerationGate
import com.example.domain.SessionState
import com.example.domain.SpeechControlAction
import com.example.domain.SpeechControlClassifier
import com.example.domain.UnclearSpeechFilter
import com.example.domain.UtteranceSegmenter
import com.example.download.DownloadProgressRegistry
import com.example.download.ModelDownloadProgress
import com.example.llm.ChatTurnMessage
import com.example.llm.OpenAiConfigValidator
import com.example.llm.UrlValidationResult
import com.example.models.DynamicCapabilityResolver
import com.example.models.InstalledModelRecord
import com.example.models.LanguageOption
import com.example.models.ModelDescriptor
import com.example.models.ModelKind
import com.example.models.ModelSourceType
import com.example.models.ProbeResult
import com.example.models.SourceSelectionDecision
import com.example.models.SourceSelectionResolver
import com.example.models.VoicePackInfo
import com.example.tts.TtsLoadResult
import com.example.tts.TtsSynthRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.UUID

data class UiMessage(
    val id: String,
    val role: String, // "user" | "assistant" | "system_note"
    val text: String,
    val unclear: Boolean = false,
    val statusNote: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class ModelCenterState(
    val catalog: List<ModelDescriptor> = emptyList(),
    val probes: Map<ModelSourceType, ProbeResult> = emptyMap(),
    val isProbing: Boolean = false,
    val downloads: Map<String, ModelDownloadProgress> = emptyMap(),
    val availableSpaceMb: Long = 0L,
    val isMeteredNetwork: Boolean = false,
    val statusBanner: String = "",
    val nativeAsrPresent: Boolean = false,
    val nativeTtsPresent: Boolean = false
)

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val sessionState: SessionState = SessionState.MODEL_MISSING,
    val statusDetail: String = "尚未安装语音模型；可先在设置中配置 OpenAI 兼容接口进行文字对话。",
    val activeSessionId: String = UUID.randomUUID().toString(),
    val messages: List<UiMessage> = emptyList(),
    val partialCaption: String = "",
    val micLevel: Float = 0f,
    val playbackLevel: Float = 0f,
    val outputRouteLabel: String = "系统默认输出",
    val isVoiceSessionActive: Boolean = false,
    val availableLanguages: List<LanguageOption> = listOf(LanguageOption("auto", "自动", isAuto = true)),
    val availableVoices: List<VoicePackInfo> = emptyList(),
    val fetchedModels: List<String> = emptyList(),
    val isFetchingModels: Boolean = false,
    val apiStatusMessage: String = "",
    val savedApiKeyExists: Boolean = false,
    val hasHfToken: Boolean = false,
    val hasMsToken: Boolean = false,
    val asrNativeAvailable: Boolean = false,
    val ttsNativeAvailable: Boolean = false,
    val totalTtsCalls: Long = 0L,
    val modelCenter: ModelCenterState = ModelCenterState(),
    val savedSessions: List<ChatSessionEntity> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as ShengJianApp).container
    private val generationGate = GenerationGate()
    private val bargeInDetector = BargeInDetector()

    private val _sessionState = MutableStateFlow(SessionState.MODEL_MISSING)
    private val _statusDetail = MutableStateFlow("尚未安装语音模型；可先配置 OpenAI 兼容接口使用文字练习。")
    private val _messages = MutableStateFlow<List<UiMessage>>(emptyList())
    private val _partialCaption = MutableStateFlow("")
    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()
    val playbackLevel: StateFlow<Float> = container.audioPlayback.outputLevel

    private val _isVoiceActive = MutableStateFlow(false)
    private val _activeSessionId = MutableStateFlow(UUID.randomUUID().toString())
    private val _isReadOnlySession = MutableStateFlow(false)
    private val _fetchedModels = MutableStateFlow<List<String>>(emptyList())
    private val _isFetchingModels = MutableStateFlow(false)
    private val _apiStatusMessage = MutableStateFlow("")
    private val _probes = MutableStateFlow<Map<ModelSourceType, ProbeResult>>(emptyMap())
    private val _isProbing = MutableStateFlow(false)
    private val _modelBanner = MutableStateFlow("")
    private val _credentialTick = MutableStateFlow(0)
    private val _storageAndNetInfo = MutableStateFlow(0L to false)

    private var currentLlmJob: Job? = null
    private var currentTtsJob: Job? = null
    private var currentVoiceLoadJob: Job? = null
    private var consecutiveUnclearCount = 0
    private val probeClient = OkHttpClient()

    private val asrCoordinator = AsrStreamCoordinator(
        engine = container.asrEngine,
        scope = viewModelScope,
        dispatcher = Dispatchers.Default,
        onPartial = { genId, text ->
            if (generationGate.isCurrent(genId)) {
                _partialCaption.value = text
            }
        },
        onFinal = { genId, finalText ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                if (generationGate.isCurrent(genId)) {
                    _partialCaption.value = ""
                    sendUserMessage(finalText, fromVoice = true)
                }
            }
        },
        onError = { msg ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                _statusDetail.value = msg
            }
        }
    )

    private val _settings = container.preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _savedSessions = container.historyRepository.observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // High-frequency 50 Hz audio levels intentionally excluded from combine so StatFs/network/Keystore never churn per frame
    val uiState: StateFlow<MainUiState> = combine(
        combine(_settings, _sessionState, _statusDetail, _messages, _partialCaption) { s, st, d, m, p ->
            Tuple5(s, st, d, m, p)
        },
        combine(container.audioPlayback.outputRouteLabel, _isVoiceActive, _activeSessionId, _isReadOnlySession) { route, va, sid, ro ->
            Tuple4(route, va, sid, ro)
        },
        combine(_fetchedModels, _isFetchingModels, _apiStatusMessage, _probes, _isProbing) { fm, ifm, asm, pr, ipr ->
            Tuple5(fm, ifm, asm, pr, ipr)
        },
        combine(DownloadProgressRegistry.states, _modelBanner, _savedSessions, _credentialTick, _storageAndNetInfo) { dl, mb, ss, ct, sni ->
            Tuple5(dl, mb, ss, ct, sni)
        }
    ) { a, b, c, d ->
        val settings = a.first
        val installedAsr = settings.activeAsrModelId?.let { settings.installedModels[it] }
        val asrDesc = container.catalog.firstOrNull { it.id == settings.activeAsrModelId }
        val installedTts = settings.activeTtsModelId?.let { settings.installedModels[it] }
        val ttsDesc = container.catalog.firstOrNull { it.id == settings.activeTtsModelId }

        val dynamicLangs = DynamicCapabilityResolver.resolveReplyLanguages(
            installedAsr = installedAsr,
            asrDescriptor = asrDesc,
            installedTts = installedTts,
            ttsDescriptor = ttsDesc,
            selectedVoiceId = settings.activeVoiceId
        )
        val voices = DynamicCapabilityResolver.resolveAvailableVoices(installedTts, ttsDesc)
        val asrNative = container.asrEngine.probeNativeRuntime()
        val ttsNative = container.ttsEngine.probeNativeRuntime()

        MainUiState(
            settings = settings,
            sessionState = a.second,
            statusDetail = a.third,
            activeSessionId = b.third,
            messages = a.fourth,
            partialCaption = a.fifth,
            micLevel = 0f,
            playbackLevel = 0f,
            outputRouteLabel = b.first,
            isVoiceSessionActive = b.second,
            availableLanguages = dynamicLangs,
            availableVoices = voices,
            fetchedModels = c.first,
            isFetchingModels = c.second,
            apiStatusMessage = c.third,
            savedApiKeyExists = container.credentialStore.hasSavedLlmApiKey(),
            hasHfToken = container.credentialStore.getHubToken(ModelSourceType.HUGGINGFACE).isNotBlank(),
            hasMsToken = container.credentialStore.getHubToken(ModelSourceType.MODELSCOPE).isNotBlank(),
            asrNativeAvailable = asrNative,
            ttsNativeAvailable = ttsNative,
            totalTtsCalls = container.ttsEngine.totalSynthesisCalls(),
            modelCenter = ModelCenterState(
                catalog = container.catalog,
                probes = c.fourth,
                isProbing = c.fifth,
                downloads = d.first,
                availableSpaceMb = d.fifth.first,
                isMeteredNetwork = d.fifth.second,
                statusBanner = d.second,
                nativeAsrPresent = asrNative,
                nativeTtsPresent = ttsNative
            ),
            savedSessions = d.third
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState())

    init {
        refreshStorageAndNetworkInfo()
        container.audioPlayback.attachListeners(
            onFocusLost = {
                interruptCurrentOutput("音频焦点丢失，已停止播放")
            }
        )
        viewModelScope.launch {
            _settings.collect { settings ->
                bargeInDetector.configure(settings.bargeInSensitivity, settings.bargeInWordConfirm)
                if (!_isVoiceActive.value && _sessionState.value in setOf(SessionState.MODEL_MISSING, SessionState.IDLE, SessionState.MUTED)) {
                    refreshIdleSessionState(settings)
                }
            }
        }
    }

    fun refreshStorageAndNetworkInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            val spaceMb = container.downloadManager.availableStorageBytes() / (1024 * 1024)
            val metered = container.downloadManager.isMeteredNetwork()
            _storageAndNetInfo.value = spaceMb to metered
        }
    }

    private fun refreshIdleSessionState(settings: AppSettings) {
        val hasAsr = settings.activeAsrModelId?.let { settings.installedModels[it]?.enabled == true } == true
        when {
            settings.ttsMuted -> {
                _sessionState.value = SessionState.MUTED
                _statusDetail.value = "朗读已静音，仅保留字幕显示。"
            }
            !hasAsr -> {
                _sessionState.value = SessionState.MODEL_MISSING
                _statusDetail.value = "尚未安装语音模型；可前往模型中心下载/导入，或先用文字练习。"
            }
            else -> {
                _sessionState.value = SessionState.IDLE
                _statusDetail.value = "模型已安装，点击「开始连续对话」启动本地识别。"
            }
        }
    }

    fun onPermissionDenied() {
        _sessionState.value = SessionState.PERMISSION_REQUIRED
        _statusDetail.value = "麦克风权限被拒绝，语音对话不可用。可重试授权或使用文字输入。"
    }

    /**
     * Triggered ONLY after the user taps "开始连续对话" and grants RECORD_AUDIO.
     */
    fun startVoiceConversation() {
        val settings = _settings.value
        val asrRecord = settings.activeAsrModelId?.let { settings.installedModels[it] }
        val asrDesc = container.catalog.firstOrNull { it.id == settings.activeAsrModelId }

        if (asrRecord == null || !asrRecord.enabled || asrDesc == null) {
            _sessionState.value = SessionState.MODEL_MISSING
            _statusDetail.value = "尚未安装或启用 ASR 语音模型，请前往模型中心安装。"
            return
        }

        if (!container.audioCapture.hasRecordPermission()) {
            _sessionState.value = SessionState.PERMISSION_REQUIRED
            _statusDetail.value = "请先授予麦克风权限。"
            return
        }

        currentVoiceLoadJob?.cancel()
        currentVoiceLoadJob = viewModelScope.launch {
            _sessionState.value = SessionState.LOADING_MODEL
            _statusDetail.value = "正在加载本地 ASR 模型..."
            when (val res = container.asrEngine.loadModel(asrDesc, asrRecord) { _, msg ->
                _statusDetail.value = msg
            }) {
                is AsrLoadResult.Unavailable -> {
                    _isVoiceActive.value = false
                    _sessionState.value = SessionState.MODEL_UNAVAILABLE
                    _statusDetail.value = "${res.reason}。${res.repairGuide}"
                    return@launch
                }
                is AsrLoadResult.Ready -> {
                    // Also attempt TTS lazily if configured
                    val ttsRec = settings.activeTtsModelId?.let { settings.installedModels[it] }
                    val ttsDesc = container.catalog.firstOrNull { it.id == settings.activeTtsModelId }
                    if (ttsRec != null && ttsRec.enabled && ttsDesc != null) {
                        val ttsRes = container.ttsEngine.loadModel(ttsDesc, ttsRec, settings.activeVoiceId) { _, msg ->
                            _statusDetail.value = msg
                        }
                        if (ttsRes is TtsLoadResult.Unavailable) {
                            _statusDetail.value = "ASR 已就绪，但 TTS 不可用：${ttsRes.reason}"
                        }
                    }
                    if (!isActive) return@launch
                    startAudioCaptureLoop()
                }
            }
        }
    }

    private fun startAudioCaptureLoop() {
        val gen = generationGate.next()
        val settings = _settings.value
        val captureResult = container.audioCapture.start(
            scope = viewModelScope,
            onFrame = { frame ->
                _micLevel.value = frame.rmsNormalized
                if (_settings.value.bargeInEnabled &&
                    (_sessionState.value == SessionState.SPEAKING ||
                        _sessionState.value == SessionState.THINKING ||
                        _sessionState.value == SessionState.GENERATING)
                ) {
                    val decision = bargeInDetector.processFrame(
                        BargeInFrameMetrics(
                            micRms = frame.rmsNormalized,
                            zeroCrossingRate = frame.zeroCrossingRate,
                            playbackRefRms = container.audioPlayback.referenceBuffer.currentReferenceRms(),
                            isPlaybackActive = container.audioPlayback.referenceBuffer.isPlaying(),
                            partialAsrWordCount = _partialCaption.value.split(Regex("\\s+")).count { it.isNotBlank() }
                        )
                    )
                    if (decision.triggered) {
                        triggerBargeInWithPreRoll()
                    }
                } else if (_sessionState.value == SessionState.LISTENING) {
                    asrCoordinator.offerAudioFrame(
                        generationId = generationGate.currentId(),
                        samples = frame.pcm16k,
                        rmsNormalized = frame.rmsNormalized,
                        timestampMs = frame.timestampMs
                    )
                }
            },
            onError = { msg ->
                viewModelScope.launch(Dispatchers.Main.immediate) {
                    _statusDetail.value = msg
                    stopVoiceConversation()
                }
            }
        )

        captureResult.fold(
            onSuccess = { caps ->
                _isVoiceActive.value = true
                _sessionState.value = SessionState.LISTENING
                val fx = buildList {
                    if (caps.aecEnabled) add("AEC")
                    if (caps.nsEnabled) add("NS")
                    if (caps.agcEnabled) add("AGC")
                }.joinToString("/")
                _statusDetail.value = "正在听你说（${caps.sampleRateHz}Hz${if (fx.isNotEmpty()) " · $fx" else ""}）"
                asrCoordinator.startStream(gen)
            },
            onFailure = { err ->
                _isVoiceActive.value = false
                _sessionState.value = SessionState.MODEL_UNAVAILABLE
                _statusDetail.value = err.message ?: "无法启动麦克风"
            }
        )
        if (!settings.bargeInEnabled) {
            bargeInDetector.reset()
        }
    }

    private fun reArmListeningStream() {
        if (!_isVoiceActive.value) return
        val newGen = generationGate.next()
        _partialCaption.value = ""
        _sessionState.value = SessionState.LISTENING
        _statusDetail.value = "正在听你说"
        asrCoordinator.startStream(newGen)
    }

    private fun triggerBargeInWithPreRoll() {
        val preRoll = container.audioCapture.preRollBuffer.snapshotAndClear()
        val oldGen = generationGate.currentId()
        asrCoordinator.cancelStream(oldGen)
        interruptCurrentOutput("检测到开口插话，已打断并保留前 ${preRoll.size * 1000 / 16_000} ms 预录")
        val newGen = generationGate.next()
        // Enqueue Start(newGen, preRoll) BEFORE setting state to LISTENING so new frames never outrun pre-roll
        asrCoordinator.startStream(newGen, preRoll)
        _sessionState.value = SessionState.LISTENING
    }

    fun interruptCurrentOutput(reason: String = "已打断") {
        val oldGen = generationGate.currentId()
        generationGate.invalidate()
        currentLlmJob?.cancel()
        currentLlmJob = null
        currentTtsJob?.cancel()
        currentTtsJob = null
        asrCoordinator.cancelStream(oldGen)
        container.ttsEngine.cancel(oldGen)
        container.audioPlayback.stopAndFlush()
        bargeInDetector.reset()
        _sessionState.value = SessionState.INTERRUPTED
        _statusDetail.value = reason
    }

    fun stopVoiceConversation() {
        val oldGen = generationGate.currentId()
        generationGate.invalidate()
        currentVoiceLoadJob?.cancel()
        currentLlmJob?.cancel()
        currentTtsJob?.cancel()
        asrCoordinator.stopAll()
        container.ttsEngine.cancel(oldGen)
        container.audioCapture.stop()
        container.audioPlayback.stopAndFlush()
        _isVoiceActive.value = false
        _micLevel.value = 0f
        _partialCaption.value = ""
        viewModelScope.launch {
            container.asrEngine.cancelStream(oldGen)
        }
        refreshIdleSessionState(_settings.value)
    }

    fun onAppBackgrounded() {
        if (_isVoiceActive.value || _sessionState.value == SessionState.SPEAKING) {
            stopVoiceConversation()
        }
    }

    fun sendUserMessage(rawText: String, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        val settings = _settings.value
        val configKey = HistoryRepository.computeConfigKey(settings.openAiBaseUrl, settings.openAiModel)
        val sessionId = _activeSessionId.value

        // Immediate high-confidence explicit control phrase handling (with negation guard)
        when (SpeechControlClassifier.classify(text)) {
            SpeechControlAction.STOP_CURRENT_PLAYBACK -> {
                interruptCurrentOutput("已停止当前朗读")
                appendAndMaybePersist(settings, sessionId, configKey, "user", text, statusNote = "停止指令")
                return
            }
            SpeechControlAction.MUTE_SESSION -> {
                interruptCurrentOutput("已静音")
                viewModelScope.launch { container.preferences.updateMuted(true) }
                appendAndMaybePersist(settings, sessionId, configKey, "user", text, statusNote = "静音指令")
                return
            }
            SpeechControlAction.RESUME_SPEAKING -> {
                viewModelScope.launch { container.preferences.updateMuted(false) }
                _sessionState.value = SessionState.IDLE
                _statusDetail.value = "已恢复朗读（仅朗读后续新回复，不会重播旧内容）"
                appendAndMaybePersist(settings, sessionId, configKey, "user", text, statusNote = "恢复朗读")
                return
            }
            SpeechControlAction.NO_REPLY_THIS_TURN -> {
                interruptCurrentOutput("本轮只听不回复")
                _sessionState.value = SessionState.NO_REPLY_THIS_TURN
                _statusDetail.value = "本轮只听不回复，已保留你的文字。"
                appendAndMaybePersist(settings, sessionId, configKey, "user", text, statusNote = "只听不回复")
                return
            }
            else -> Unit
        }

        // Unclear speech gentle clarification (no hallucinated long answer!)
        if (fromVoice && UnclearSpeechFilter.isUnclear(text)) {
            consecutiveUnclearCount++
            val clarify = UnclearSpeechFilter.gentleClarification(consecutiveUnclearCount)
            appendAndMaybePersist(settings, sessionId, configKey, "user", text, unclear = true, statusNote = "没听清")
            appendAndMaybePersist(settings, sessionId, configKey, "assistant", clarify, unclear = true)
            _sessionState.value = SessionState.UNCLEAR_SPEECH
            _statusDetail.value = clarify
            return
        }
        consecutiveUnclearCount = 0

        // If user previously opened a read-only cross-config history session, isolate cleanly into a new session
        if (_isReadOnlySession.value) {
            _activeSessionId.value = UUID.randomUUID().toString()
            _messages.value = emptyList()
            _isReadOnlySession.value = false
        }

        val activeSessionId = _activeSessionId.value

        // Cancel any previous in-flight generation before starting a new turn
        val prevGen = generationGate.currentId()
        currentLlmJob?.cancel()
        currentTtsJob?.cancel()
        container.ttsEngine.cancel(prevGen)
        container.audioPlayback.stopAndFlush()

        val turnGen = generationGate.next()
        _partialCaption.value = ""
        appendAndMaybePersist(settings, activeSessionId, configKey, "user", text)

        if (settings.openAiBaseUrl.isBlank() || settings.openAiModel.isBlank()) {
            _sessionState.value = SessionState.NETWORK_ERROR
            _statusDetail.value = "请先在「设置」中配置 OpenAI 兼容 Base URL 和模型名。"
            return
        }

        _sessionState.value = SessionState.THINKING
        _statusDetail.value = "正在连接用户配置的 OpenAI 兼容接口..."

        val assistantMsgId = UUID.randomUUID().toString()
        val rawAccumulated = StringBuilder()

        val systemPrompt = CoachPromptBuilder.buildSystemPrompt(
            scenario = settings.scenario,
            turnGoal = settings.turnGoal,
            replyLanguage = settings.replyLanguage,
            availableLanguages = uiState.value.availableLanguages,
            consecutiveUnclear = consecutiveUnclearCount
        )

        val historyMessages = buildList {
            add(ChatTurnMessage("system", systemPrompt))
            _messages.value
                .filter { it.role == "user" || it.role == "assistant" }
                .takeLast(12)
                .forEach { add(ChatTurnMessage(it.role, it.text)) }
        }

        currentLlmJob = viewModelScope.launch {
            val apiKey = container.credentialStore.getLlmApiKey()
            var bubbleAdded = false
            val result = container.openAiClient.streamChatCompletion(
                baseUrl = settings.openAiBaseUrl,
                apiKey = apiKey,
                model = settings.openAiModel,
                allowLanHttp = settings.allowLanHttp,
                messages = historyMessages,
                onDelta = { delta ->
                    if (!generationGate.isCurrent(turnGen)) return@streamChatCompletion
                    rawAccumulated.append(delta)
                    val sanitized = ControlProtocolSanitizer.sanitize(rawAccumulated.toString())
                    if (sanitized.displayText.isNotEmpty()) {
                        _sessionState.value = SessionState.GENERATING
                        _statusDetail.value = "生成中..."
                        if (!bubbleAdded) {
                            bubbleAdded = true
                            _messages.value = _messages.value + UiMessage(
                                id = assistantMsgId,
                                role = "assistant",
                                text = sanitized.displayText
                            )
                        } else {
                            _messages.value = _messages.value.map { msg ->
                                if (msg.id == assistantMsgId) msg.copy(text = sanitized.displayText) else msg
                            }
                        }
                    }
                }
            )

            if (!generationGate.isCurrent(turnGen)) return@launch

            result.fold(
                onSuccess = { fullRaw ->
                    val sanitized = ControlProtocolSanitizer.sanitize(fullRaw)
                    if (sanitized.controlDirective == SpeechControlAction.NO_REPLY_THIS_TURN) {
                        _sessionState.value = SessionState.NO_REPLY_THIS_TURN
                        _statusDetail.value = "本轮不回复，已跳过语音合成。"
                        return@fold
                    }
                    if (sanitized.controlDirective == SpeechControlAction.STOP_CURRENT_PLAYBACK) {
                        _sessionState.value = SessionState.INTERRUPTED
                        _statusDetail.value = "已停止朗读。"
                        return@fold
                    }
                    if (sanitized.displayText.isNotEmpty()) {
                        if (!bubbleAdded) {
                            _messages.value = _messages.value + UiMessage(
                                id = assistantMsgId,
                                role = "assistant",
                                text = sanitized.displayText
                            )
                        }
                        viewModelScope.launch {
                            container.historyRepository.recordMessage(
                                persistEnabled = settings.historyEnabled,
                                sessionId = activeSessionId,
                                sessionTitle = text,
                                role = "assistant",
                                text = sanitized.displayText,
                                scenario = settings.scenario,
                                language = settings.replyLanguage,
                                configKey = configKey
                            )
                        }
                        if (sanitized.shouldSpeak && !settings.ttsMuted) {
                            speakReplyIfAvailable(turnGen, sanitized.displayText, settings)
                        } else if (_isVoiceActive.value) {
                            reArmListeningStream()
                        } else {
                            refreshIdleSessionState(settings)
                        }
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    _sessionState.value = SessionState.NETWORK_ERROR
                    _statusDetail.value = err.message ?: "请求失败"
                    _messages.value = _messages.value + UiMessage(
                        id = UUID.randomUUID().toString(),
                        role = "system_note",
                        text = "请求失败：${err.message ?: "网络或接口异常"}"
                    )
                }
            )
        }
    }

    private fun speakReplyIfAvailable(turnGen: Long, text: String, settings: AppSettings) {
        val ttsStatus = container.ttsEngine.currentStatus()
        if (!ttsStatus.modelLoaded) {
            // Honest: keep text reply visible without pretending TTS spoke
            if (_isVoiceActive.value) {
                reArmListeningStream()
                _statusDetail.value = "文字已生成（本地 NeuTTS 尚未就绪，未播放语音）"
            } else {
                _sessionState.value = SessionState.IDLE
                _statusDetail.value = "文字已生成（本地 NeuTTS 尚未就绪，未播放语音）"
            }
            return
        }
        val segments = UtteranceSegmenter.splitIntoSegments(
            cleanText = text,
            preferredLanguage = settings.replyLanguage,
            verifiedTtsLanguages = ttsStatus.verifiedLanguages.toSet()
        )
        currentTtsJob = viewModelScope.launch(Dispatchers.IO) {
            _sessionState.value = SessionState.SPEAKING
            _statusDetail.value = "正在本地朗读..."
            val prepared = container.audioPlayback.prepareStream(
                generationId = turnGen,
                sampleRateHz = ttsStatus.sampleRateHz,
                experimentalSpeed = settings.speechRate
            )
            if (!prepared) {
                _statusDetail.value = "无法初始化 AudioTrack 播放"
                return@launch
            }
            for (seg in segments) {
                if (!generationGate.isCurrent(turnGen)) break
                val res = container.ttsEngine.synthesizeStreaming(
                    TtsSynthRequest(
                        generationId = turnGen,
                        text = seg.text,
                        languageCode = seg.languageCode,
                        voiceId = settings.activeVoiceId,
                        experimentalSpeed = settings.speechRate
                    ),
                    onPcmChunk = { _, pcm ->
                        if (!generationGate.isCurrent(turnGen)) false
                        else container.audioPlayback.writePcm(turnGen, pcm)
                    }
                )
                if (res.isFailure) break
            }
            if (generationGate.isCurrent(turnGen)) {
                container.audioPlayback.stopAndFlush()
                if (_isVoiceActive.value) {
                    reArmListeningStream()
                } else {
                    _sessionState.value = SessionState.IDLE
                    _statusDetail.value = "待机"
                }
            }
        }
    }

    private fun appendAndMaybePersist(
        settings: AppSettings,
        sessionId: String,
        configKey: String,
        role: String,
        text: String,
        unclear: Boolean = false,
        statusNote: String = ""
    ) {
        _messages.value = _messages.value + UiMessage(
            id = UUID.randomUUID().toString(),
            role = role,
            text = text,
            unclear = unclear,
            statusNote = statusNote
        )
        viewModelScope.launch {
            container.historyRepository.recordMessage(
                persistEnabled = settings.historyEnabled,
                sessionId = sessionId,
                sessionTitle = text,
                role = role,
                text = text,
                scenario = settings.scenario,
                language = settings.replyLanguage,
                configKey = configKey,
                unclear = unclear,
                statusNote = statusNote
            )
        }
    }

    // ---- History actions ----

    fun startNewSession() {
        interruptCurrentOutput("已开启新会话")
        _activeSessionId.value = UUID.randomUUID().toString()
        _isReadOnlySession.value = false
        _messages.value = emptyList()
        _partialCaption.value = ""
        consecutiveUnclearCount = 0
        refreshIdleSessionState(_settings.value)
    }

    fun loadSavedSession(session: ChatSessionEntity) {
        viewModelScope.launch {
            val settings = _settings.value
            val currentConfig = HistoryRepository.computeConfigKey(settings.openAiBaseUrl, settings.openAiModel)
            val isCrossConfig = session.configKey != currentConfig
            val rows: List<ChatMessageEntity> = container.historyRepository.loadIsolatedContext(
                sessionId = session.id,
                configKey = if (!isCrossConfig) currentConfig else session.configKey
            )
            _activeSessionId.value = session.id
            _isReadOnlySession.value = isCrossConfig
            _messages.value = rows.map {
                UiMessage(it.id, it.role, it.text, it.unclear, it.statusNote, it.createdAtMs)
            }
            if (isCrossConfig) {
                _statusDetail.value = "提示：此历史属于不同接口配置，仅供只读回看；发送新消息会自动开启新上下文以免污染。"
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            container.historyRepository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                startNewSession()
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            container.historyRepository.clearAll()
            startNewSession()
        }
    }

    // ---- Settings & OpenAI actions ----

    fun saveOpenAiSettings(baseUrl: String, model: String, allowLanHttp: Boolean, apiKey: String?, persistKey: Boolean) {
        viewModelScope.launch {
            container.preferences.updateOpenAiConfig(baseUrl, model, allowLanHttp)
            if (apiKey != null) {
                container.credentialStore.setLlmApiKey(apiKey, persistKey)
                _credentialTick.value++
            }
            val validation = OpenAiConfigValidator.validateAndNormalize(baseUrl, allowLanHttp)
            _apiStatusMessage.value = when (validation) {
                is UrlValidationResult.Invalid -> validation.error
                is UrlValidationResult.Valid -> {
                    val warn = validation.endpoints.warnings.joinToString(" ")
                    if (warn.isNotEmpty()) "已保存。$warn" else "已保存接口配置"
                }
            }
        }
    }

    fun clearLlmApiKey() {
        container.credentialStore.clearLlmApiKey()
        _credentialTick.value++
        _apiStatusMessage.value = "已清除 API Key"
    }

    fun fetchModels(baseUrl: String, apiKeyInput: String, allowLanHttp: Boolean) {
        val effectiveKey = apiKeyInput.ifBlank { container.credentialStore.getLlmApiKey() }
        viewModelScope.launch {
            _isFetchingModels.value = true
            _apiStatusMessage.value = "正在拉取 /models..."
            container.openAiClient.fetchModels(baseUrl, effectiveKey, allowLanHttp).fold(
                onSuccess = { list ->
                    _fetchedModels.value = list
                    _apiStatusMessage.value = "拉取成功，共 ${list.size} 个模型"
                },
                onFailure = { err ->
                    _apiStatusMessage.value = err.message ?: "拉取失败（仍可手动填写模型名）"
                }
            )
            _isFetchingModels.value = false
        }
    }

    fun testOpenAiConnection(baseUrl: String, apiKeyInput: String, model: String, allowLanHttp: Boolean) {
        val effectiveKey = apiKeyInput.ifBlank { container.credentialStore.getLlmApiKey() }
        viewModelScope.launch {
            _isFetchingModels.value = true
            _apiStatusMessage.value = "正在测试连接..."
            container.openAiClient.testConnection(baseUrl, effectiveKey, model, allowLanHttp).fold(
                onSuccess = { msg -> _apiStatusMessage.value = msg },
                onFailure = { err -> _apiStatusMessage.value = err.message ?: "连接失败" }
            )
            _isFetchingModels.value = false
        }
    }

    fun updateCoachPrefs(scenario: String, goal: String, replyLanguage: String) {
        viewModelScope.launch {
            container.preferences.updateCoachConfig(scenario, goal, replyLanguage)
        }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch {
            container.preferences.updateSpeechRate(rate)
        }
    }

    fun updateBargeIn(enabled: Boolean, sensitivity: BargeInSensitivity, wordConfirm: Boolean) {
        viewModelScope.launch {
            container.preferences.updateBargeIn(enabled, sensitivity, wordConfirm)
        }
    }

    fun toggleMute() {
        val target = !_settings.value.ttsMuted
        if (target) interruptCurrentOutput("已静音")
        viewModelScope.launch {
            container.preferences.updateMuted(target)
        }
    }

    fun toggleHistoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferences.updateHistoryEnabled(enabled)
        }
    }

    // ---- Model Center actions ----

    fun setPreferredSource(source: ModelSourceType) {
        viewModelScope.launch {
            container.preferences.updatePreferredSource(source)
        }
    }

    fun probeModelSources() {
        viewModelScope.launch {
            _isProbing.value = true
            _modelBanner.value = "正在分别探测 HuggingFace 与 ModelScope 连通性..."
            val hf = container.hfAdapter.probeHealth(probeClient)
            val ms = container.msAdapter.probeHealth(probeClient)
            _probes.value = mapOf(
                ModelSourceType.HUGGINGFACE to hf,
                ModelSourceType.MODELSCOPE to ms
            )
            _modelBanner.value = "探测完成：HF ${if (hf.available) "${hf.latencyMs}ms" else hf.errorKind.labelZh} · MS ${if (ms.available) "${ms.latencyMs}ms" else ms.errorKind.labelZh}"
            _isProbing.value = false
        }
    }

    fun saveHubToken(source: ModelSourceType, token: String, persist: Boolean) {
        container.credentialStore.setHubToken(source, token, persist)
        _credentialTick.value++
        _modelBanner.value = "已更新 ${source.labelZh} Access Token（与 LLM API Key 隔离存储）"
    }

    fun clearHubToken(source: ModelSourceType) {
        container.credentialStore.clearHubToken(source)
        _credentialTick.value++
        _modelBanner.value = "已清除 ${source.labelZh} Access Token"
    }

    fun consentAndStartDownload(model: ModelDescriptor, explicitSource: ModelSourceType? = null) {
        viewModelScope.launch {
            container.preferences.recordLicenseConsent(model.id)
            val chosen = explicitSource ?: when (val dec = SourceSelectionResolver.resolve(
                model = model,
                preferred = _settings.value.preferredModelSource,
                probes = _probes.value
            )) {
                is SourceSelectionDecision.Selected -> {
                    _modelBanner.value = dec.reason
                    dec.source
                }
                is SourceSelectionDecision.Unavailable -> {
                    _modelBanner.value = dec.reason
                    return@launch
                }
            }
            if (model.manifestFor(chosen) == null) {
                _modelBanner.value = "此来源（${chosen.labelZh}）没有该模型，不能假装镜像。"
                return@launch
            }
            container.downloadManager.enqueueDownload(model, chosen)
        }
    }

    fun pauseDownload(modelId: String) = container.downloadManager.pauseDownload(modelId)

    fun cancelDownload(modelId: String) = container.downloadManager.cancelAndClean(modelId)

    fun importLocalModelFolder(model: ModelDescriptor, uri: Uri) {
        viewModelScope.launch {
            container.preferences.recordLicenseConsent(model.id)
            _modelBanner.value = "正在将本地文件夹复制并校验到应用私有目录..."
            container.downloadManager.importLocalFolder(model, uri).fold(
                onSuccess = { rec ->
                    container.preferences.upsertInstalledModel(rec)
                    activateModelIfEmpty(model, rec)
                    _modelBanner.value = "导入成功：${model.displayName}（${rec.verificationStatus.labelZh}）"
                },
                onFailure = { err ->
                    _modelBanner.value = "导入失败：${err.message ?: "无法读取文件"}"
                }
            )
        }
    }

    private suspend fun activateModelIfEmpty(model: ModelDescriptor, record: InstalledModelRecord) {
        val s = _settings.value
        when (model.kind) {
            ModelKind.ASR -> if (s.activeAsrModelId == null) {
                container.preferences.updateActiveModels(record.modelId, s.activeTtsModelId, s.activeVoiceId)
            }
            ModelKind.TTS -> if (s.activeTtsModelId == null) {
                container.preferences.updateActiveModels(s.activeAsrModelId, record.modelId, s.activeVoiceId)
            }
            ModelKind.VOICE -> Unit
        }
    }

    fun toggleModelEnabled(record: InstalledModelRecord) {
        viewModelScope.launch {
            container.preferences.upsertInstalledModel(record.copy(enabled = !record.enabled))
        }
    }

    fun selectActiveModel(model: ModelDescriptor) {
        val s = _settings.value
        viewModelScope.launch {
            when (model.kind) {
                ModelKind.ASR -> container.preferences.updateActiveModels(model.id, s.activeTtsModelId, s.activeVoiceId)
                ModelKind.TTS -> container.preferences.updateActiveModels(s.activeAsrModelId, model.id, s.activeVoiceId)
                ModelKind.VOICE -> {
                    container.preferences.updateActiveModels(s.activeAsrModelId, s.activeTtsModelId, model.id)
                    if (container.ttsEngine.currentStatus().modelLoaded) {
                        val voiceDir = s.installedModels[model.id]?.localDirPath?.let { java.io.File(it) }
                        container.ttsEngine.selectVoice(model.id, voiceDir).onFailure { err ->
                            _modelBanner.value = "切换音色失败：${err.message}"
                            return@launch
                        }
                    }
                }
            }
            _modelBanner.value = "已切换当前${model.kind.labelZh}：${model.displayName}"
        }
    }

    fun reVerifyModel(model: ModelDescriptor, record: InstalledModelRecord) {
        viewModelScope.launch {
            val source = ModelSourceType.fromWire(record.installedSource)
            val manifest = model.manifestFor(source)
            val (status, note) = container.downloadManager.verifyDirectoryAgainstManifest(
                java.io.File(record.localDirPath),
                manifest
            )
            container.preferences.upsertInstalledModel(
                record.copy(verificationStatus = status, verificationNote = note)
            )
            _modelBanner.value = "校验结果：${status.labelZh} — $note"
        }
    }

    fun testVoiceModel(model: ModelDescriptor) {
        viewModelScope.launch {
            val status = container.ttsEngine.currentStatus()
            if (!status.nativeLibraryLoaded) {
                _modelBanner.value = "无法试音：未检测到 libneutts_jni.so（不会静默使用系统 TextToSpeech）"
            } else if (!status.modelLoaded) {
                _modelBanner.value = "模型尚未加载到内存，请先启用并启动会话检查"
            } else {
                speakReplyIfAvailable(generationGate.next(), "Hello, nice to meet you!", _settings.value)
            }
        }
    }

    fun deleteInstalledModel(modelId: String) {
        viewModelScope.launch {
            container.downloadManager.deleteInstalledModelFiles(modelId)
            container.preferences.removeInstalledModel(modelId)
            if (_settings.value.activeAsrModelId == modelId) container.asrEngine.unload()
            if (_settings.value.activeTtsModelId == modelId) container.ttsEngine.unload()
            refreshStorageAndNetworkInfo()
            _modelBanner.value = "已删除模型文件并释放空间"
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopVoiceConversation()
        container.audioPlayback.detachListeners()
        container.audioPlayback.release()
    }
}

private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
