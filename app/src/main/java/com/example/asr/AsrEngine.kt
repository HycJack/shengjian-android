package com.example.asr

import com.example.models.InstalledModelRecord
import com.example.models.ModelDescriptor
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

data class AsrTranscription(
    val generationId: Long,
    val text: String,
    val isFinal: Boolean,
    val detectedLanguage: String? = null,
    val latencyMs: Long = 0L
)

data class AsrRuntimeStatus(
    val nativeLibraryLoaded: Boolean,
    val modelLoaded: Boolean,
    val activeModelId: String?,
    val isStreaming: Boolean,
    val supportedLanguages: List<String>,
    val detailMessage: String
)

sealed interface AsrLoadResult {
    data class Ready(val status: AsrRuntimeStatus) : AsrLoadResult
    data class Unavailable(val reason: String, val repairGuide: String) : AsrLoadResult
}

/**
 * Abstract local ASR engine interface. Production builds NEVER use mock or cloud fallbacks.
 */
interface AsrEngine {
    suspend fun loadModel(
        descriptor: ModelDescriptor,
        installed: InstalledModelRecord,
        onProgress: (Float, String) -> Unit
    ): AsrLoadResult

    suspend fun startStream(generationId: Long): Result<Unit>
    suspend fun feedPcm16k(generationId: Long, samples: ShortArray): AsrTranscription?
    suspend fun finishStream(generationId: Long): AsrTranscription?
    suspend fun cancelStream(generationId: Long)
    suspend fun unload()
    fun probeNativeRuntime(): Boolean
    fun currentStatus(): AsrRuntimeStatus
}

/**
 * Adapter for official k2-fsa sherpa-onnx Android AAR (arm64-v8a).
 * Keeps native handle access strictly serialized behind [handleMutex].
 * If `libsherpa-onnx-jni.so` is not packaged in app/libs/, honestly reports Unavailable.
 */
class SherpaOnnxAsrEngine : AsrEngine {
    private val handleMutex = Mutex()

    @Volatile
    private var activeGeneration: Long = -1L

    @Volatile
    private var loadedModelId: String? = null

    @Volatile
    private var loadedStreaming: Boolean = false

    @Volatile
    private var loadedLanguages: List<String> = emptyList()

    @Volatile
    private var lastDetail: String = "尚未加载 ASR 模型"

    @Volatile
    private var nativePresent: Boolean? = null

    private var nativeRecognizerObj: Any? = null
    private var nativeStreamObj: Any? = null

    override fun probeNativeRuntime(): Boolean {
        nativePresent?.let { return it }
        val loaded = runCatching {
            System.loadLibrary("sherpa-onnx-jni")
            Class.forName("com.k2fsa.sherpa.onnx.OnlineRecognizer")
            true
        }.getOrDefault(false)
        nativePresent = loaded
        return loaded
    }

    override suspend fun loadModel(
        descriptor: ModelDescriptor,
        installed: InstalledModelRecord,
        onProgress: (Float, String) -> Unit
    ): AsrLoadResult = handleMutex.withLock {
        unloadLocked()
        onProgress(0.15f, "正在检查本地模型目录...")

        val dir = File(installed.localDirPath)
        if (!dir.exists() || !dir.isDirectory) {
            lastDetail = "模型目录不存在：${installed.localDirPath}"
            return@withLock AsrLoadResult.Unavailable(
                reason = lastDetail,
                repairGuide = "请前往模型中心重新下载或通过本地文件夹导入。"
            )
        }

        val requiredCheck = verifyModelFiles(descriptor, dir)
        if (requiredCheck != null) {
            lastDetail = requiredCheck
            return@withLock AsrLoadResult.Unavailable(
                reason = requiredCheck,
                repairGuide = "请确认已完整下载模型文件并校验通过。"
            )
        }

        onProgress(0.45f, "正在探测 sherpa-onnx 原生运行时...")
        if (!probeNativeRuntime()) {
            lastDetail = "未检测到 sherpa-onnx 原生库 (libsherpa-onnx-jni.so)"
            return@withLock AsrLoadResult.Unavailable(
                reason = lastDetail,
                repairGuide = "当前 APK 未打包 sherpa-onnx arm64-v8a AAR。请按 README 将官方 sherpa-onnx.aar 放入 app/libs/ 后重新构建。本应用不会静默回退到系统语音识别或云端 ASR。"
            )
        }

        onProgress(0.8f, "正在初始化本地识别器...")
        // Runtime initialization occurs only when official sherpa-onnx AAR is present in app/libs/.
        // We never simulate decoding if native reflection fails.
        return@withLock try {
            initSherpaReflectively(descriptor, dir)
            loadedModelId = descriptor.id
            loadedStreaming = descriptor.streaming
            loadedLanguages = descriptor.languages
            lastDetail = "已加载 ${descriptor.displayName}"
            onProgress(1f, lastDetail)
            AsrLoadResult.Ready(currentStatus())
        } catch (e: Throwable) {
            unloadLocked()
            lastDetail = "sherpa-onnx 初始化失败：${e.message ?: e.javaClass.simpleName}"
            AsrLoadResult.Unavailable(
                reason = lastDetail,
                repairGuide = "请核对 sherpa-onnx AAR 版本与模型族（${descriptor.passMode}）是否匹配。"
            )
        }
    }

    private fun verifyModelFiles(descriptor: ModelDescriptor, dir: File): String? {
        val files = dir.listFiles()?.map { it.name }?.toSet().orEmpty()
        if (!files.contains("tokens.txt")) return "模型目录缺少 tokens.txt"
        return if (descriptor.streaming) {
            val hasEncoder = files.any { it.startsWith("encoder") && it.endsWith(".onnx") }
            val hasDecoder = files.any { it.startsWith("decoder") && it.endsWith(".onnx") }
            val hasJoiner = files.any { it.startsWith("joiner") && it.endsWith(".onnx") }
            if (!hasEncoder || !hasDecoder || !hasJoiner) {
                "流式 Zipformer 模型缺少 encoder/decoder/joiner .onnx 文件"
            } else {
                null
            }
        } else {
            val hasModel = files.any { it.endsWith(".onnx") }
            if (!hasModel) "整句模型缺少 .onnx 权重文件" else null
        }
    }

    private fun initSherpaReflectively(descriptor: ModelDescriptor, dir: File) {
        val files = dir.listFiles().orEmpty()
        val tokensPath = File(dir, "tokens.txt").absolutePath
        if (descriptor.streaming) {
            val encoder = files.first { it.name.startsWith("encoder") && it.name.endsWith(".onnx") }.absolutePath
            val decoder = files.first { it.name.startsWith("decoder") && it.name.endsWith(".onnx") }.absolutePath
            val joiner = files.first { it.name.startsWith("joiner") && it.name.endsWith(".onnx") }.absolutePath
            val transducerClass = Class.forName("com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig")
            val transducer = transducerClass.getDeclaredConstructor().newInstance()
            transducerClass.getMethod("setEncoder", String::class.java).invoke(transducer, encoder)
            transducerClass.getMethod("setDecoder", String::class.java).invoke(transducer, decoder)
            transducerClass.getMethod("setJoiner", String::class.java).invoke(transducer, joiner)
            val modelCfgClass = Class.forName("com.k2fsa.sherpa.onnx.OnlineModelConfig")
            val modelCfg = modelCfgClass.getDeclaredConstructor().newInstance()
            modelCfgClass.getMethod("setTransducer", transducerClass).invoke(modelCfg, transducer)
            modelCfgClass.getMethod("setTokens", String::class.java).invoke(modelCfg, tokensPath)
            modelCfgClass.getMethod("setNumThreads", Int::class.javaPrimitiveType).invoke(modelCfg, 2)
            val recCfgClass = Class.forName("com.k2fsa.sherpa.onnx.OnlineRecognizerConfig")
            val recCfg = recCfgClass.getDeclaredConstructor().newInstance()
            recCfgClass.getMethod("setModelConfig", modelCfgClass).invoke(recCfg, modelCfg)
            val recClass = Class.forName("com.k2fsa.sherpa.onnx.OnlineRecognizer")
            nativeRecognizerObj = recClass.getConstructor(
                android.content.res.AssetManager::class.java,
                recCfgClass
            ).newInstance(null, recCfg)
        } else {
            throw UnsupportedOperationException("SenseVoice / 整句模型适配器待官方 AAR 实测接入")
        }
    }

    override suspend fun startStream(generationId: Long): Result<Unit> = handleMutex.withLock {
        val recognizer = nativeRecognizerObj
            ?: return@withLock Result.failure(IllegalStateException(lastDetail))
        return@withLock runCatching {
            releaseStreamLocked()
            val stream = recognizer.javaClass.getMethod("createStream").invoke(recognizer)
            nativeStreamObj = stream
            activeGeneration = generationId
        }
    }

    override suspend fun feedPcm16k(generationId: Long, samples: ShortArray): AsrTranscription? =
        handleMutex.withLock {
            if (activeGeneration != generationId) return@withLock null
            val recognizer = nativeRecognizerObj ?: return@withLock null
            val stream = nativeStreamObj ?: return@withLock null
            return@withLock runCatching {
                val floatSamples = com.example.audio.shortArrayToFloatArray(samples)
                stream.javaClass.getMethod(
                    "acceptWaveform",
                    FloatArray::class.java,
                    Int::class.javaPrimitiveType
                ).invoke(stream, floatSamples, 16_000)
                val isReadyMethod = recognizer.javaClass.getMethod("isReady", stream.javaClass)
                val decodeMethod = recognizer.javaClass.getMethod("decode", stream.javaClass)
                while (isReadyMethod.invoke(recognizer, stream) as Boolean) {
                    decodeMethod.invoke(recognizer, stream)
                }
                val result = recognizer.javaClass.getMethod("getResult", stream.javaClass).invoke(recognizer)
                val text = result?.javaClass?.getMethod("getText")?.invoke(result) as? String ?: ""
                if (activeGeneration != generationId) null else AsrTranscription(generationId, text.trim(), isFinal = false)
            }.getOrNull()
        }

    override suspend fun finishStream(generationId: Long): AsrTranscription? = handleMutex.withLock {
        if (activeGeneration != generationId) return@withLock null
        val recognizer = nativeRecognizerObj ?: return@withLock null
        val stream = nativeStreamObj ?: return@withLock null
        return@withLock runCatching {
            stream.javaClass.getMethod("inputFinished").invoke(stream)
            val isReadyMethod = recognizer.javaClass.getMethod("isReady", stream.javaClass)
            val decodeMethod = recognizer.javaClass.getMethod("decode", stream.javaClass)
            while (isReadyMethod.invoke(recognizer, stream) as Boolean) {
                decodeMethod.invoke(recognizer, stream)
            }
            val result = recognizer.javaClass.getMethod("getResult", stream.javaClass).invoke(recognizer)
            val text = (result?.javaClass?.getMethod("getText")?.invoke(result) as? String ?: "").trim()
            releaseStreamLocked()
            activeGeneration = -1L
            AsrTranscription(generationId, text, isFinal = true)
        }.getOrNull()
    }

    override suspend fun cancelStream(generationId: Long) {
        handleMutex.withLock {
            if (activeGeneration == generationId) {
                activeGeneration = -1L
                releaseStreamLocked()
            }
        }
    }

    override suspend fun unload() {
        handleMutex.withLock {
            unloadLocked()
        }
    }

    private fun releaseStreamLocked() {
        runCatching {
            nativeStreamObj?.let { s ->
                s.javaClass.methods.firstOrNull { it.name == "release" }?.invoke(s)
            }
        }
        nativeStreamObj = null
    }

    private fun unloadLocked() {
        activeGeneration = -1L
        releaseStreamLocked()
        runCatching {
            nativeRecognizerObj?.let { r ->
                r.javaClass.methods.firstOrNull { it.name == "release" }?.invoke(r)
            }
        }
        nativeRecognizerObj = null
        loadedModelId = null
        loadedStreaming = false
        loadedLanguages = emptyList()
    }

    override fun currentStatus(): AsrRuntimeStatus = AsrRuntimeStatus(
        nativeLibraryLoaded = nativePresent == true,
        modelLoaded = nativeRecognizerObj != null,
        activeModelId = loadedModelId,
        isStreaming = loadedStreaming,
        supportedLanguages = loadedLanguages,
        detailMessage = lastDetail
    )
}
