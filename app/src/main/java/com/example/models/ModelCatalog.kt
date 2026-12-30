package com.example.models

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

enum class ModelKind(val wireName: String, val labelZh: String) {
    ASR("asr", "语音识别 (ASR)"),
    TTS("tts", "语音合成 (TTS)"),
    VOICE("voice", "音色/语音包");

    companion object {
        fun fromWire(value: String): ModelKind =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: ASR
    }
}

enum class ModelRuntime(val wireName: String, val labelZh: String) {
    SHERPA_ONNX("sherpa-onnx", "sherpa-onnx"),
    NEUTTS("neutts", "NeuTTS (ggml/C++)");

    companion object {
        fun fromWire(value: String): ModelRuntime =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: SHERPA_ONNX
    }
}

enum class ModelSourceType(val wireName: String, val labelZh: String) {
    AUTO("auto", "自动"),
    HUGGINGFACE("huggingface", "HuggingFace"),
    MODELSCOPE("modelscope", "ModelScope");

    companion object {
        fun fromWire(value: String): ModelSourceType =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: AUTO
    }
}

enum class VerificationStatus(val labelZh: String) {
    NOT_INSTALLED("未安装"),
    PENDING_HASH_PIN("待固定校验值"),
    UNVERIFIED("未校验"),
    VERIFIED("已校验"),
    FAILED("校验失败")
}

data class ModelFileEntry(
    val path: String,
    val sizeBytes: Long = 0L,
    val sha256: String = ""
) {
    val hasValidPinnedHash: Boolean
        get() = sha256.length == 64 && sha256.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
}

data class SourceManifest(
    val repo: String,
    val revision: String,
    val revisionPinned: Boolean,
    val note: String,
    val files: List<ModelFileEntry>
) {
    val isFloatingBranch: Boolean
        get() = revision.equals("main", ignoreCase = true) ||
            revision.equals("master", ignoreCase = true) ||
            revision.equals("HEAD", ignoreCase = true) ||
            revision.isBlank()

    val hasAllHashesPinned: Boolean
        get() = files.isNotEmpty() && files.all { it.hasValidPinnedHash }
}

data class VoicePackInfo(
    val id: String,
    val displayName: String,
    val languages: List<String>,
    val verified: Boolean,
    val sourceNote: String
)

data class ModelDescriptor(
    val id: String,
    val displayName: String,
    val kind: ModelKind,
    val runtime: ModelRuntime,
    val streaming: Boolean,
    val passMode: String,
    val languages: List<String>,
    val verifiedLanguages: List<String>,
    val estimatedSizeMb: Int,
    val estimatedMemoryMb: Int,
    val estimatedLatencyMs: Int,
    val license: String,
    val licenseSummary: String,
    val gated: Boolean,
    val recommendedProfile: String,
    val version: String,
    val description: String,
    val sources: Map<ModelSourceType, SourceManifest>,
    val voices: List<VoicePackInfo> = emptyList()
) {
    val modeLabelZh: String
        get() = if (streaming) "流式 (streaming)" else "整句终审 (batch/final-pass)"

    fun manifestFor(source: ModelSourceType): SourceManifest? = sources[source]
}

data class InstalledModelRecord(
    val modelId: String,
    val localDirPath: String,
    val installedSource: String,
    val installedRevision: String,
    val installedAtEpochMs: Long,
    val totalBytes: Long,
    val enabled: Boolean,
    val verificationStatus: VerificationStatus,
    val verificationNote: String,
    val verifiedLanguages: List<String>,
    val verifiedVoices: List<String>,
    val runtimeVerified: Boolean = false
)

data class LanguageOption(
    val code: String,
    val labelZh: String,
    val isAuto: Boolean = false,
    val verifiedForAsr: Boolean = false,
    val verifiedForTts: Boolean = false
)

object ModelPathSecurity {
    private val safeSegmentRegex = Regex("^[A-Za-z0-9._-]+$")

    /**
     * Rejects absolute paths, parent traversal segments, backslashes, or null bytes.
     */
    fun isSafeRelativePath(relativePath: String): Boolean {
        if (relativePath.isBlank()) return false
        if (relativePath.startsWith("/") || relativePath.startsWith("\\")) return false
        if (relativePath.contains('\u0000') || relativePath.contains('\\')) return false
        if (relativePath.contains("://")) return false
        val segments = relativePath.split('/')
        return segments.all { seg ->
            seg.isNotEmpty() && seg != "." && seg != ".." && !seg.contains("..")
        }
    }

    /**
     * Resolves [relativePath] under [baseDir] and verifies canonical confinement.
     */
    fun resolveSafeChild(baseDir: File, relativePath: String): File {
        require(isSafeRelativePath(relativePath)) { "不安全的模型文件路径: $relativePath" }
        val baseCanonical = baseDir.canonicalFile
        val targetCanonical = File(baseCanonical, relativePath).canonicalFile
        val basePrefix = if (baseCanonical.path.endsWith(File.separator)) {
            baseCanonical.path
        } else {
            baseCanonical.path + File.separator
        }
        require(targetCanonical.path.startsWith(basePrefix)) {
            "检测到路径穿越风险，已拒绝访问: $relativePath"
        }
        return targetCanonical
    }

    fun isSafeModelId(modelId: String): Boolean =
        modelId.isNotBlank() && modelId.length <= 96 && safeSegmentRegex.matches(modelId)

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

object ModelCatalogValidator {
    fun validateDescriptor(descriptor: ModelDescriptor): List<String> {
        val errors = mutableListOf<String>()
        if (!ModelPathSecurity.isSafeModelId(descriptor.id)) {
            errors += "模型 ID 非法: ${descriptor.id}"
        }
        if (descriptor.license.isBlank()) {
            errors += "缺少许可名称"
        }
        if (descriptor.version.isBlank()) {
            errors += "缺少固定版本号"
        }
        if (descriptor.languages.isEmpty()) {
            errors += "缺少语言能力清单"
        }
        descriptor.sources.forEach { (sourceType, manifest) ->
            if (sourceType == ModelSourceType.AUTO) {
                errors += "sources 不能使用 auto 作为键"
            }
            if (manifest.repo.isBlank() || !manifest.repo.contains("/")) {
                errors += "${sourceType.labelZh} 仓库格式非法: ${manifest.repo}"
            }
            if (manifest.isFloatingBranch) {
                errors += "${sourceType.labelZh} 不允许使用浮动分支 (${manifest.revision})"
            }
            manifest.files.forEach { file ->
                if (!ModelPathSecurity.isSafeRelativePath(file.path)) {
                    errors += "${sourceType.labelZh} 文件路径不安全: ${file.path}"
                }
                if (file.sha256.isNotEmpty() && !file.hasValidPinnedHash) {
                    errors += "${sourceType.labelZh} SHA-256 格式非法: ${file.path}"
                }
            }
        }
        return errors
    }

    fun parseCatalogJson(jsonString: String): List<ModelDescriptor> {
        val root = JSONObject(jsonString)
        val arr = root.getJSONArray("models")
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(parseDescriptor(obj))
            }
        }
    }

    private fun parseDescriptor(obj: JSONObject): ModelDescriptor {
        val sourcesObj = obj.optJSONObject("sources") ?: JSONObject()
        val sourcesMap = linkedMapOf<ModelSourceType, SourceManifest>()
        val keys = sourcesObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val type = when (key.lowercase()) {
                "huggingface" -> ModelSourceType.HUGGINGFACE
                "modelscope" -> ModelSourceType.MODELSCOPE
                else -> continue
            }
            val sObj = sourcesObj.getJSONObject(key)
            val filesArr = sObj.optJSONArray("files") ?: JSONArray()
            val files = buildList {
                for (j in 0 until filesArr.length()) {
                    val fObj = filesArr.getJSONObject(j)
                    add(
                        ModelFileEntry(
                            path = fObj.getString("path"),
                            sizeBytes = fObj.optLong("sizeBytes", 0L),
                            sha256 = fObj.optString("sha256", "")
                        )
                    )
                }
            }
            sourcesMap[type] = SourceManifest(
                repo = sObj.getString("repo"),
                revision = sObj.optString("revision", ""),
                revisionPinned = sObj.optBoolean("revisionPinned", false),
                note = sObj.optString("note", ""),
                files = files
            )
        }

        val voicesArr = obj.optJSONArray("voices") ?: JSONArray()
        val voices = buildList {
            for (j in 0 until voicesArr.length()) {
                val vObj = voicesArr.getJSONObject(j)
                add(
                    VoicePackInfo(
                        id = vObj.getString("id"),
                        displayName = vObj.getString("displayName"),
                        languages = vObj.optJSONArray("languages").toStringList(),
                        verified = vObj.optBoolean("verified", false),
                        sourceNote = vObj.optString("sourceNote", "")
                    )
                )
            }
        }

        return ModelDescriptor(
            id = obj.getString("id"),
            displayName = obj.getString("displayName"),
            kind = ModelKind.fromWire(obj.getString("kind")),
            runtime = ModelRuntime.fromWire(obj.getString("runtime")),
            streaming = obj.optBoolean("streaming", false),
            passMode = obj.optString("passMode", if (obj.optBoolean("streaming", false)) "streaming" else "batch"),
            languages = obj.optJSONArray("languages").toStringList(),
            verifiedLanguages = obj.optJSONArray("verifiedLanguages").toStringList(),
            estimatedSizeMb = obj.optInt("estimatedSizeMb", 0),
            estimatedMemoryMb = obj.optInt("estimatedMemoryMb", 0),
            estimatedLatencyMs = obj.optInt("estimatedLatencyMs", 0),
            license = obj.optString("license", ""),
            licenseSummary = obj.optString("licenseSummary", ""),
            gated = obj.optBoolean("gated", false),
            recommendedProfile = obj.optString("recommendedProfile", ""),
            version = obj.optString("version", ""),
            description = obj.optString("description", ""),
            sources = sourcesMap,
            voices = voices
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val v = optString(i)
                if (v.isNotBlank()) add(v)
            }
        }
    }
}

/**
 * Dynamically derives UI language options strictly from installed & verified model metadata.
 * Never hardcodes Chinese/English as available when no verified voice/model supports them.
 */
object DynamicCapabilityResolver {
    private val displayLabels = mapOf(
        "zh" to "中文 (zh)",
        "en" to "English (en)",
        "fr" to "Français (fr)",
        "de" to "Deutsch (de)",
        "es" to "Español (es)",
        "pt" to "Português (pt)",
        "it" to "Italiano (it)",
        "ko" to "한국어 (ko)",
        "ja" to "日本語 (ja)",
        "yue" to "粤语 (yue)"
    )

    fun labelFor(code: String): String = displayLabels[code.lowercase()] ?: code

    fun resolveReplyLanguages(
        installedAsr: InstalledModelRecord?,
        asrDescriptor: ModelDescriptor?,
        installedTts: InstalledModelRecord?,
        ttsDescriptor: ModelDescriptor?,
        selectedVoiceId: String?
    ): List<LanguageOption> {
        val verifiedAsrLangs = if (installedAsr != null && installedAsr.enabled && installedAsr.runtimeVerified && asrDescriptor != null) {
            installedAsr.verifiedLanguages.filter { it in asrDescriptor.languages }.toSet()
        } else {
            emptySet()
        }

        val voiceAllowedLangs = if (ttsDescriptor != null && selectedVoiceId != null) {
            ttsDescriptor.voices.firstOrNull { it.id == selectedVoiceId }
                ?.takeIf { it.verified }
                ?.languages
                ?.toSet()
        } else {
            null
        }

        val verifiedTtsLangs = if (installedTts != null && installedTts.enabled && installedTts.runtimeVerified && ttsDescriptor != null) {
            val base = installedTts.verifiedLanguages.filter { it in ttsDescriptor.languages }.toSet()
            if (voiceAllowedLangs != null) base.intersect(voiceAllowedLangs) else base
        } else {
            emptySet()
        }

        val combined = (verifiedAsrLangs + verifiedTtsLangs).sorted()
        return buildList {
            add(LanguageOption(code = "auto", labelZh = "自动（随当前已验证能力）", isAuto = true))
            combined.forEach { code ->
                add(
                    LanguageOption(
                        code = code,
                        labelZh = labelFor(code),
                        verifiedForAsr = code in verifiedAsrLangs,
                        verifiedForTts = code in verifiedTtsLangs
                    )
                )
            }
        }
    }

    fun resolveAvailableVoices(
        installedTts: InstalledModelRecord?,
        ttsDescriptor: ModelDescriptor?
    ): List<VoicePackInfo> {
        if (installedTts == null || !installedTts.enabled || ttsDescriptor == null) return emptyList()
        return ttsDescriptor.voices.map { voice ->
            voice.copy(verified = voice.verified && voice.id in installedTts.verifiedVoices)
        }
    }
}
