package com.example.tts

import com.example.models.InstalledModelRecord
import com.example.models.ModelDescriptor
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.atomic.AtomicLong

data class TtsRuntimeStatus(
    val nativeLibraryLoaded: Boolean,
    val modelLoaded: Boolean,
    val activeModelId: String?,
    val activeVoiceId: String?,
    val sampleRateHz: Int,
    val verifiedLanguages: List<String>,
    val detailMessage: String
)

sealed interface TtsLoadResult {
    data class Ready(val status: TtsRuntimeStatus) : TtsLoadResult
    data class Unavailable(val reason: String, val licenseNote: String, val repairGuide: String) : TtsLoadResult
}

data class TtsSynthRequest(
    val generationId: Long,
    val text: String,
    val languageCode: String?,
    val voiceId: String?,
    val experimentalSpeed: Float
)

/**
 * JNI bridge matching the official NeuTTS C API (`neutts.h`) contract.
 * No prebuilt `libneutts_jni.so` is bundled in this repo or APK.
 */
object NeuTtsNativeBridge {
    private var loaded: Boolean? = null

    fun ensureLibraryLoaded(): Boolean {
        loaded?.let { return it }
        val ok = runCatching {
            System.loadLibrary("neutts_jni")
            true
        }.getOrDefault(false)
        loaded = ok
        return ok
    }

    external fun nativeCreate(modelDir: String): Long
    external fun nativeDestroy(handle: Long)
    external fun nativeGetSampleRate(handle: Long): Int
    external fun nativeLoadVoice(handle: Long, voicePath: String): Boolean
    external fun nativeSynthesizeChunk(
        handle: Long,
        text: String,
        languageCode: String
    ): ShortArray?
    external fun nativeCancel(handle: Long)
}

interface TtsEngine {
    suspend fun loadModel(
        descriptor: ModelDescriptor,
        installed: InstalledModelRecord,
        voiceId: String?,
        onProgress: (Float, String) -> Unit
    ): TtsLoadResult

    /**
     * Synthesizes [request] and streams PCM chunks to [onPcmChunk].
     * Returns actual sample rate used, or failure if runtime/model unavailable or cancelled.
     * Tracks invocation count so automated checks can verify no-reply requests produce ZERO TTS calls.
     */
    suspend fun synthesizeStreaming(
        request: TtsSynthRequest,
        onPcmChunk: (sampleRateHz: Int, pcm: ShortArray) -> Boolean
    ): Result<Int>

    fun cancel(generationId: Long)
    suspend fun unload()
    fun probeNativeRuntime(): Boolean
    fun currentStatus(): TtsRuntimeStatus
    fun totalSynthesisCalls(): Long
}

/**
 * NeuTTS Mini 1 native C++/ggml adapter.
 * Strictly NEVER falls back to Android system TextToSpeech or cloud TTS.
 */
class NeuTtsEngine : TtsEngine {
    private val handleMutex = Mutex()
    private val synthesisCallCounter = AtomicLong(0L)
    private val activeGeneration = AtomicLong(-1L)

    @Volatile
    private var nativeHandle: Long = 0L

    @Volatile
    private var sampleRateHz: Int = 0

    @Volatile
    private var activeModelId: String? = null

    @Volatile
    private var activeVoiceId: String? = null

    @Volatile
    private var verifiedLangs: List<String> = emptyList()

    @Volatile
    private var lastDetail: String = "尚未加载 NeuTTS 模型"

    override fun probeNativeRuntime(): Boolean = NeuTtsNativeBridge.ensureLibraryLoaded()

    override suspend fun loadModel(
        descriptor: ModelDescriptor,
        installed: InstalledModelRecord,
        voiceId: String?,
        onProgress: (Float, String) -> Unit
    ): TtsLoadResult = handleMutex.withLock {
        unloadLocked()
        onProgress(0.15f, "正在校验本地 NeuTTS 文件...")

        val dir = File(installed.localDirPath)
        if (!dir.exists() || !dir.isDirectory) {
            lastDetail = "TTS 模型目录不存在"
            return@withLock TtsLoadResult.Unavailable(
                reason = lastDetail,
                licenseNote = descriptor.licenseSummary,
                repairGuide = "请在模型中心重新下载或导入 NeuTTS Mini 1。"
            )
        }

        val files = dir.listFiles()?.map { it.name }?.toSet().orEmpty()
        if (!files.contains("config.json") || files.none { it.endsWith(".gguf") }) {
            lastDetail = "NeuTTS 目录缺少 config.json 或 .gguf 权重文件"
            return@withLock TtsLoadResult.Unavailable(
                reason = lastDetail,
                licenseNote = descriptor.licenseSummary,
                repairGuide = "请确认模型文件完整并通过 SHA-256 校验。"
            )
        }

        onProgress(0.5f, "正在探测 NeuTTS 原生 C++/ggml 运行时...")
        if (!probeNativeRuntime()) {
            lastDetail = "未检测到 NeuTTS 原生库 (libneutts_jni.so)"
            return@withLock TtsLoadResult.Unavailable(
                reason = lastDetail,
                licenseNote = descriptor.licenseSummary,
                repairGuide = "当前构建环境未提供 NDK/CMake 与 libneutts_jni.so。请按 README 编译官方 neutts.h C++/ggml Android 库并放入 app/src/main/jniLibs/arm64-v8a/。本应用不会静默回退到系统 TextToSpeech。"
            )
        }

        return@withLock try {
            val handle = NeuTtsNativeBridge.nativeCreate(dir.absolutePath)
            if (handle == 0L) {
                lastDetail = "NeuTTS nativeCreate 返回空句柄"
                return@withLock TtsLoadResult.Unavailable(
                    reason = lastDetail,
                    licenseNote = descriptor.licenseSummary,
                    repairGuide = "请检查模型文件版本与 NeuTTS runtime 是否兼容。"
                )
            }
            val sr = NeuTtsNativeBridge.nativeGetSampleRate(handle)
            if (sr <= 0) {
                NeuTtsNativeBridge.nativeDestroy(handle)
                lastDetail = "NeuTTS runtime 返回了无效采样率: $sr"
                return@withLock TtsLoadResult.Unavailable(
                    reason = lastDetail,
                    licenseNote = descriptor.licenseSummary,
                    repairGuide = "采样率必须由 runtime 显式提供，已拒绝猜测。"
                )
            }
            nativeHandle = handle
            sampleRateHz = sr
            activeModelId = descriptor.id
            activeVoiceId = voiceId
            verifiedLangs = installed.verifiedLanguages
            lastDetail = "NeuTTS 已就绪 (${sr} Hz)"
            onProgress(1f, lastDetail)
            TtsLoadResult.Ready(currentStatus())
        } catch (e: Throwable) {
            unloadLocked()
            lastDetail = "NeuTTS 加载异常：${e.message ?: e.javaClass.simpleName}"
            TtsLoadResult.Unavailable(
                reason = lastDetail,
                licenseNote = descriptor.licenseSummary,
                repairGuide = "请核对 libneutts_jni.so 的 16 KB page-size 对齐和 ABI (arm64-v8a)。"
            )
        }
    }

    override suspend fun synthesizeStreaming(
        request: TtsSynthRequest,
        onPcmChunk: (sampleRateHz: Int, pcm: ShortArray) -> Boolean
    ): Result<Int> = handleMutex.withLock {
        val handle = nativeHandle
        if (handle == 0L || sampleRateHz <= 0) {
            return@withLock Result.failure(IllegalStateException(lastDetail))
        }
        activeGeneration.set(request.generationId)
        synthesisCallCounter.incrementAndGet()
        return@withLock try {
            val lang = request.languageCode ?: "en"
            val pcm = NeuTtsNativeBridge.nativeSynthesizeChunk(handle, request.text, lang)
            if (activeGeneration.get() != request.generationId) {
                return@withLock Result.failure(kotlinx.coroutines.CancellationException("TTS 已被打断"))
            }
            if (pcm == null || pcm.isEmpty()) {
                return@withLock Result.failure(IllegalStateException("NeuTTS 未返回有效音频"))
            }
            onPcmChunk(sampleRateHz, pcm)
            Result.success(sampleRateHz)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    override fun cancel(generationId: Long) {
        if (activeGeneration.get() == generationId) {
            activeGeneration.set(-1L)
            val handle = nativeHandle
            if (handle != 0L) {
                runCatching { NeuTtsNativeBridge.nativeCancel(handle) }
            }
        }
    }

    override suspend fun unload() {
        handleMutex.withLock { unloadLocked() }
    }

    private fun unloadLocked() {
        activeGeneration.set(-1L)
        if (nativeHandle != 0L) {
            runCatching { NeuTtsNativeBridge.nativeDestroy(nativeHandle) }
        }
        nativeHandle = 0L
        sampleRateHz = 0
        activeModelId = null
        activeVoiceId = null
        verifiedLangs = emptyList()
    }

    override fun currentStatus(): TtsRuntimeStatus = TtsRuntimeStatus(
        nativeLibraryLoaded = probeNativeRuntime(),
        modelLoaded = nativeHandle != 0L,
        activeModelId = activeModelId,
        activeVoiceId = activeVoiceId,
        sampleRateHz = sampleRateHz,
        verifiedLanguages = verifiedLangs,
        detailMessage = lastDetail
    )

    override fun totalSynthesisCalls(): Long = synthesisCallCounter.get()
}
