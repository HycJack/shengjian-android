package com.example.asr

import com.example.audio.shortArrayToFloatArrayInto
import com.example.models.InstalledModelRecord
import com.example.models.ModelDescriptor
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.lang.reflect.Method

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

data class ResolvedAsrFiles(
    val tokensFile: File,
    val encoderFile: File? = null,
    val decoderFile: File? = null,
    val joinerFile: File? = null,
    val singleModelFile: File? = null
)

sealed interface AsrLoadResult {
    data class Ready(val status: AsrRuntimeStatus) : AsrLoadResult
    data class Unavailable(val reason: String, val repairGuide: String) : AsrLoadResult
}

/**
 * Resolves sherpa-onnx ASR model files in [dir], supporting both upstream names
 * (`encoder-*.onnx`, `tokens.txt`) and `shengjian-live2d` names (`bilingual-encoder.onnx`,
 * `bilingual-tokens.txt`).
 */
object AsrModelFileResolver {
    fun resolve(dir: File, streaming: Boolean): Result<ResolvedAsrFiles> {
        if (!dir.exists() || !dir.isDirectory) {
            return Result.failure(IllegalArgumentException("模型目录不存在：${dir.path}"))
        }
        val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
        val tokens = files.firstOrNull {
            val n = it.name.lowercase()
            n == "tokens.txt" || n.endsWith("-tokens.txt") || n.endsWith("_tokens.txt")
        } ?: return Result.failure(IllegalArgumentException("模型目录缺少 tokens.txt（或 *-tokens.txt）"))

        return if (streaming) {
            val encoder = files.firstOrNull { matchesRole(it.name, "encoder") }
            val decoder = files.firstOrNull { matchesRole(it.name, "decoder") }
            val joiner = files.firstOrNull { matchesRole(it.name, "joiner") }
            if (encoder == null || decoder == null || joiner == null) {
                Result.failure(
                    IllegalArgumentException("流式 Zipformer 模型缺少 encoder/decoder/joiner .onnx 文件")
                )
            } else {
                Result.success(
                    ResolvedAsrFiles(
                        tokensFile = tokens,
                        encoderFile = encoder,
                        decoderFile = decoder,
                        joinerFile = joiner
                    )
                )
            }
        } else {
            val model = files.firstOrNull { it.name.endsWith(".onnx", ignoreCase = true) }
                ?: return Result.failure(IllegalArgumentException("整句模型缺少 .onnx 权重文件"))
            Result.success(ResolvedAsrFiles(tokensFile = tokens, singleModelFile = model))
        }
    }

    private fun matchesRole(fileName: String, role: String): Boolean {
        val n = fileName.lowercase()
        if (!n.endsWith(".onnx")) return false
        return n.startsWith(role) || n.contains("-$role") || n.contains("_$role")
    }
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
    suspend fun isEndpoint(generationId: Long): Boolean = false
    suspend fun finishStream(generationId: Long): AsrTranscription?
    suspend fun cancelStream(generationId: Long)
    suspend fun unload()
    fun probeNativeRuntime(): Boolean
    fun currentStatus(): AsrRuntimeStatus
}

private class SherpaReflectionHandles(
    val createStream: Method,
    val isReady: Method,
    val decode: Method,
    val getResult: Method,
    val getResultText: Method,
    val isEndpoint: Method?,
    val acceptWaveform: Method,
    val inputFinished: Method,
    val releaseStream: Method?,
    val releaseRecognizer: Method?
)

/**
 * Adapter for official k2-fsa sherpa-onnx Android AAR (arm64-v8a).
 * Keeps native handle access strictly serialized behind [handleMutex], caches reflected methods
 * once at model load, and reuses float scratch arrays to avoid per-frame GC churn.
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
    private var handles: SherpaReflectionHandles? = null
    private var floatScratch: FloatArray = FloatArray(1600)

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
        val resolved = AsrModelFileResolver.resolve(dir, descriptor.streaming).getOrElse { err ->
            lastDetail = err.message ?: "模型目录无效"
            return@withLock AsrLoadResult.Unavailable(
                reason = lastDetail,
                repairGuide = "请前往模型中心重新下载或通过本地文件夹导入完整模型。"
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
        return@withLock try {
            initSherpaReflectively(descriptor, resolved)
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

    private fun initSherpaReflectively(descriptor: ModelDescriptor, resolved: ResolvedAsrFiles) {
        if (!descriptor.streaming) {
            throw UnsupportedOperationException("SenseVoice / 整句模型适配器待官方 AAR 实测接入")
        }
        val encoder = requireNotNull(resolved.encoderFile).absolutePath
        val decoder = requireNotNull(resolved.decoderFile).absolutePath
        val joiner = requireNotNull(resolved.joinerFile).absolutePath
        val tokensPath = resolved.tokensFile.absolutePath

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
        // Enable built-in endpointing when supported by the bundled sherpa-onnx AAR
        runCatching {
            recCfgClass.getMethod("setEnableEndpoint", Boolean::class.javaPrimitiveType)
                .invoke(recCfg, true)
        }

        val recClass = Class.forName("com.k2fsa.sherpa.onnx.OnlineRecognizer")
        val recognizer = recClass.getConstructor(
            android.content.res.AssetManager::class.java,
            recCfgClass
        ).newInstance(null, recCfg)

        val streamClass = Class.forName("com.k2fsa.sherpa.onnx.OnlineStream")
        val resultClass = Class.forName("com.k2fsa.sherpa.onnx.OnlineRecognizerResult")

        handles = SherpaReflectionHandles(
            createStream = recClass.getMethod("createStream"),
            isReady = recClass.getMethod("isReady", streamClass),
            decode = recClass.getMethod("decode", streamClass),
            getResult = recClass.getMethod("getResult", streamClass),
            getResultText = resultClass.getMethod("getText"),
            isEndpoint = runCatching { recClass.getMethod("isEndpoint", streamClass) }.getOrNull(),
            acceptWaveform = streamClass.getMethod(
                "acceptWaveform",
                FloatArray::class.java,
                Int::class.javaPrimitiveType
            ),
            inputFinished = streamClass.getMethod("inputFinished"),
            releaseStream = streamClass.methods.firstOrNull { it.name == "release" },
            releaseRecognizer = recClass.methods.firstOrNull { it.name == "release" }
        )
        nativeRecognizerObj = recognizer
    }

    override suspend fun startStream(generationId: Long): Result<Unit> = handleMutex.withLock {
        val recognizer = nativeRecognizerObj
        val h = handles
        if (recognizer == null || h == null) {
            return@withLock Result.failure(IllegalStateException(lastDetail))
        }
        return@withLock runCatching {
            releaseStreamLocked()
            val stream = h.createStream.invoke(recognizer)
            nativeStreamObj = stream
            activeGeneration = generationId
        }
    }

    override suspend fun feedPcm16k(generationId: Long, samples: ShortArray): AsrTranscription? =
        handleMutex.withLock {
            if (activeGeneration != generationId || samples.isEmpty()) return@withLock null
            val recognizer = nativeRecognizerObj ?: return@withLock null
            val stream = nativeStreamObj ?: return@withLock null
            val h = handles ?: return@withLock null
            return@withLock runCatching {
                val inputArray = if (samples.size == floatScratch.size) {
                    shortArrayToFloatArrayInto(samples, floatScratch)
                    floatScratch
                } else {
                    FloatArray(samples.size).also {
                        shortArrayToFloatArrayInto(samples, it)
                        if (samples.size > floatScratch.size) {
                            floatScratch = FloatArray(samples.size)
                        }
                    }
                }
                h.acceptWaveform.invoke(stream, inputArray, 16_000)
                while (h.isReady.invoke(recognizer, stream) as Boolean) {
                    h.decode.invoke(recognizer, stream)
                }
                val result = h.getResult.invoke(recognizer, stream)
                val text = (result?.let { h.getResultText.invoke(it) } as? String ?: "").trim()
                if (activeGeneration != generationId) null else AsrTranscription(generationId, text, isFinal = false)
            }.getOrNull()
        }

    override suspend fun isEndpoint(generationId: Long): Boolean = handleMutex.withLock {
        if (activeGeneration != generationId) return@withLock false
        val recognizer = nativeRecognizerObj ?: return@withLock false
        val stream = nativeStreamObj ?: return@withLock false
        val endpointMethod = handles?.isEndpoint ?: return@withLock false
        return@withLock runCatching {
            endpointMethod.invoke(recognizer, stream) as Boolean
        }.getOrDefault(false)
    }

    override suspend fun finishStream(generationId: Long): AsrTranscription? = handleMutex.withLock {
        if (activeGeneration != generationId) return@withLock null
        val recognizer = nativeRecognizerObj ?: return@withLock null
        val stream = nativeStreamObj ?: return@withLock null
        val h = handles ?: return@withLock null
        return@withLock runCatching {
            h.inputFinished.invoke(stream)
            while (h.isReady.invoke(recognizer, stream) as Boolean) {
                h.decode.invoke(recognizer, stream)
            }
            val result = h.getResult.invoke(recognizer, stream)
            val text = (result?.let { h.getResultText.invoke(it) } as? String ?: "").trim()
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
            val s = nativeStreamObj
            if (s != null) {
                handles?.releaseStream?.invoke(s)
            }
        }
        nativeStreamObj = null
    }

    private fun unloadLocked() {
        activeGeneration = -1L
        releaseStreamLocked()
        runCatching {
            val r = nativeRecognizerObj
            if (r != null) {
                handles?.releaseRecognizer?.invoke(r)
            }
        }
        nativeRecognizerObj = null
        handles = null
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
