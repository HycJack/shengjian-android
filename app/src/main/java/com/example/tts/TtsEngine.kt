package com.example.tts

import com.example.models.InstalledModelRecord
import com.example.models.ModelDescriptor
import com.example.models.ModelPathSecurity
import kotlinx.coroutines.CancellationException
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

data class ResolvedTtsFiles(
    val modelDir: File,
    val ggufFiles: List<File>,
    val configJson: File?,
    val voiceFile: File?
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
 * Resolves NeuTTS model files safely. Accepts both full HuggingFace directories (`config.json` +
 * `.gguf`) and standalone merged `.gguf` directories (such as reassembled `shengjian-live2d`
 * backbone/decoder weights), and validates optional `.mtv` voice files against path traversal.
 */
object TtsModelFileResolver {
    fun resolve(dir: File, voiceId: String? = null, extraVoiceDir: File? = null): Result<ResolvedTtsFiles> {
        if (!dir.exists() || !dir.isDirectory) {
            return Result.failure(IllegalArgumentException("TTS 模型目录不存在：${dir.path}"))
        }
        val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
        val ggufs = files.filter { it.name.endsWith(".gguf", ignoreCase = true) }.sortedBy { it.name }
        if (ggufs.isEmpty()) {
            return Result.failure(IllegalArgumentException("NeuTTS 目录缺少 .gguf 权重文件"))
        }
        val config = files.firstOrNull { it.name.equals("config.json", ignoreCase = true) }

        val voiceFile = if (!voiceId.isNullOrBlank()) {
            val safeName = if (voiceId.endsWith(".mtv", ignoreCase = true)) voiceId else "$voiceId.mtv"
            if (!ModelPathSecurity.isSafeRelativePath(safeName)) {
                return Result.failure(IllegalArgumentException("音色标识非法：$voiceId"))
            }
            val inModelDir = runCatching { ModelPathSecurity.resolveSafeChild(dir, safeName) }.getOrNull()
                ?.takeIf { it.exists() && it.isFile }
            val inExtraDir = extraVoiceDir?.let { vDir ->
                runCatching { ModelPathSecurity.resolveSafeChild(vDir, safeName) }.getOrNull()
                    ?.takeIf { it.exists() && it.isFile }
            }
            inModelDir ?: inExtraDir
        } else {
            null
        }

        return Result.success(
            ResolvedTtsFiles(
                modelDir = dir,
                ggufFiles = ggufs,
                configJson = config,
                voiceFile = voiceFile
            )
        )
    }
}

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

    suspend fun selectVoice(voiceId: String?, voiceDir: File? = null): Result<Unit> =
        Result.failure(UnsupportedOperationException("当前 TTS 引擎未实现音色切换"))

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
    private var loadedModelDir: File? = null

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
        val resolved = TtsModelFileResolver.resolve(dir, voiceId).getOrElse { err ->
            lastDetail = err.message ?: "TTS 模型目录无效"
            return@withLock TtsLoadResult.Unavailable(
                reason = lastDetail,
                licenseNote = descriptor.licenseSummary,
                repairGuide = "请在模型中心重新下载或导入包含 .gguf 权重的 NeuTTS 模型目录。"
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
            val handle = NeuTtsNativeBridge.nativeCreate(resolved.modelDir.absolutePath)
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

            // Explicitly load selected .mtv voice pack when present
            var appliedVoiceId: String? = null
            if (resolved.voiceFile != null) {
                val loadedVoice = NeuTtsNativeBridge.nativeLoadVoice(handle, resolved.voiceFile.absolutePath)
                if (loadedVoice) {
                    appliedVoiceId = voiceId
                } else {
                    lastDetail = "NeuTTS 已加载，但音色加载失败：${resolved.voiceFile.name}"
                }
            }

            nativeHandle = handle
            loadedModelDir = resolved.modelDir
            sampleRateHz = sr
            activeModelId = descriptor.id
            activeVoiceId = appliedVoiceId
            verifiedLangs = installed.verifiedLanguages
            if (appliedVoiceId != null || resolved.voiceFile == null) {
                val cfgTag = if (resolved.configJson != null) "" else " · 纯 GGUF"
                lastDetail = "NeuTTS 已就绪 (${sr} Hz$cfgTag)"
            }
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

    override suspend fun selectVoice(voiceId: String?, voiceDir: File?): Result<Unit> = handleMutex.withLock {
        val handle = nativeHandle
        val modelDir = loadedModelDir
        if (handle == 0L || modelDir == null) {
            return@withLock Result.failure(IllegalStateException("NeuTTS 尚未加载到内存"))
        }
        if (voiceId.isNullOrBlank()) {
            activeVoiceId = null
            return@withLock Result.success(Unit)
        }
        val resolved = TtsModelFileResolver.resolve(modelDir, voiceId, voiceDir).getOrElse {
            return@withLock Result.failure(it)
        }
        val voiceFile = resolved.voiceFile
            ?: return@withLock Result.failure(IllegalArgumentException("未找到音色文件：$voiceId.mtv"))
        val ok = runCatching {
            NeuTtsNativeBridge.nativeLoadVoice(handle, voiceFile.absolutePath)
        }.getOrDefault(false)
        if (!ok) {
            return@withLock Result.failure(IllegalStateException("nativeLoadVoice 返回失败：${voiceFile.name}"))
        }
        activeVoiceId = voiceId
        Result.success(Unit)
    }

    override suspend fun synthesizeStreaming(
        request: TtsSynthRequest,
        onPcmChunk: (sampleRateHz: Int, pcm: ShortArray) -> Boolean
    ): Result<Int> {
        val handle: Long
        val sr: Int
        handleMutex.withLock {
            handle = nativeHandle
            sr = sampleRateHz
            if (handle == 0L || sr <= 0) {
                return Result.failure(IllegalStateException(lastDetail))
            }
            activeGeneration.set(request.generationId)
            synthesisCallCounter.incrementAndGet()
        }

        // Release handleMutex around synthesis/playback so cancel() is never blocked
        return try {
            val lang = request.languageCode ?: "en"
            val pcm = NeuTtsNativeBridge.nativeSynthesizeChunk(handle, request.text, lang)
            if (activeGeneration.get() != request.generationId) {
                return Result.failure(CancellationException("TTS 已被打断"))
            }
            if (pcm == null || pcm.isEmpty()) {
                return Result.failure(IllegalStateException("NeuTTS 未返回有效音频"))
            }
            // Stream in ~40ms slices so UI cancellation stops playback immediately
            val sliceSize = maxOf(256, sr / 25)
            var offset = 0
            while (offset < pcm.size) {
                if (activeGeneration.get() != request.generationId) {
                    return Result.failure(CancellationException("TTS 已被打断"))
                }
                val end = minOf(offset + sliceSize, pcm.size)
                val slice = if (offset == 0 && end == pcm.size) pcm else pcm.copyOfRange(offset, end)
                if (!onPcmChunk(sr, slice)) {
                    return Result.failure(CancellationException("TTS 播放已中断"))
                }
                offset = end
            }
            Result.success(sr)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    override fun cancel(generationId: Long) {
        if (activeGeneration.compareAndSet(generationId, -1L)) {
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
        loadedModelDir = null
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
