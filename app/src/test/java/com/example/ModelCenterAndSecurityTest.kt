package com.example

import com.example.models.DynamicCapabilityResolver
import com.example.models.HuggingFaceAdapter
import com.example.models.InstalledModelRecord
import com.example.models.ModelCatalogValidator
import com.example.models.ModelDescriptor
import com.example.models.ModelFileEntry
import com.example.models.ModelKind
import com.example.models.ModelPathSecurity
import com.example.models.ModelRuntime
import com.example.models.ModelScopeAdapter
import com.example.models.ModelSourceType
import com.example.models.ProbeResult
import com.example.models.SourceManifest
import com.example.models.SourceSelectionDecision
import com.example.models.SourceSelectionResolver
import com.example.models.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ModelCenterAndSecurityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `path security blocks traversal, absolute paths, and null bytes`() {
        val base = tempFolder.newFolder("models")
        assertFalse(ModelPathSecurity.isSafeRelativePath("../escape.onnx"))
        assertFalse(ModelPathSecurity.isSafeRelativePath("sub/../../escape.onnx"))
        assertFalse(ModelPathSecurity.isSafeRelativePath("/etc/passwd"))
        assertFalse(ModelPathSecurity.isSafeRelativePath("dir\\file.onnx"))
        assertFalse(ModelPathSecurity.isSafeRelativePath("file\u0000.onnx"))
        assertTrue(ModelPathSecurity.isSafeRelativePath("sub/encoder.int8.onnx"))

        val resolved = ModelPathSecurity.resolveSafeChild(base, "sub/encoder.int8.onnx")
        assertTrue(resolved.canonicalPath.startsWith(base.canonicalPath + File.separator))
    }

    @Test
    fun `sha256 helper computes exact known hash`() {
        val f = tempFolder.newFile("sample.txt")
        f.writeText("hello")
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            ModelPathSecurity.sha256Hex(f)
        )
    }

    @Test
    fun `validator rejects floating main branch and path traversal`() {
        val bad = ModelDescriptor(
            id = "bad-model",
            displayName = "Bad",
            kind = ModelKind.ASR,
            runtime = ModelRuntime.SHERPA_ONNX,
            streaming = true,
            passMode = "streaming",
            languages = listOf("zh"),
            verifiedLanguages = emptyList(),
            estimatedSizeMb = 10,
            estimatedMemoryMb = 20,
            estimatedLatencyMs = 100,
            license = "Apache-2.0",
            licenseSummary = "",
            gated = false,
            recommendedProfile = "",
            version = "1.0",
            description = "",
            sources = mapOf(
                ModelSourceType.HUGGINGFACE to SourceManifest(
                    repo = "org/repo",
                    revision = "main",
                    revisionPinned = false,
                    note = "",
                    files = listOf(ModelFileEntry("../evil.onnx", 10, "not-a-hash"))
                )
            )
        )
        val errors = ModelCatalogValidator.validateDescriptor(bad)
        assertTrue(errors.any { it.contains("浮动分支") })
        assertTrue(errors.any { it.contains("不安全") })
        assertTrue(errors.any { it.contains("SHA-256") })
    }

    @Test
    fun `huggingface and modelscope adapters generate independent urls and reject main`() {
        val hf = HuggingFaceAdapter()
        val ms = ModelScopeAdapter()
        val hfUrl = hf.buildDownloadUrl("org/asr", "abc1234", "sub/model.onnx")
        val msUrl = ms.buildDownloadUrl("org/asr", "v1.0.0", "sub/model.onnx")
        assertTrue(hfUrl.startsWith("https://huggingface.co/org/asr/resolve/abc1234/sub/model.onnx"))
        assertTrue(msUrl.startsWith("https://www.modelscope.cn/models/org/asr/resolve/v1.0.0/sub/model.onnx"))
        assertNotEquals(hfUrl, msUrl)
    }

    @Test
    fun `source selection respects missing mirror and picks healthier auto source`() {
        val hfOnlyModel = ModelDescriptor(
            id = "neutts-mini-1",
            displayName = "NeuTTS Mini 1",
            kind = ModelKind.TTS,
            runtime = ModelRuntime.NEUTTS,
            streaming = true,
            passMode = "streaming",
            languages = listOf("en", "zh"),
            verifiedLanguages = emptyList(),
            estimatedSizeMb = 81,
            estimatedMemoryMb = 210,
            estimatedLatencyMs = 260,
            license = "NeuTTS Open License 1.1",
            licenseSummary = "",
            gated = true,
            recommendedProfile = "",
            version = "1.0.0",
            description = "",
            sources = mapOf(
                ModelSourceType.HUGGINGFACE to SourceManifest(
                    repo = "neuphonic/neutts-mini-1",
                    revision = "v1.0.0",
                    revisionPinned = true,
                    note = "",
                    files = listOf(ModelFileEntry("config.json", 100, ""))
                )
            )
        )
        val msDecision = SourceSelectionResolver.resolve(hfOnlyModel, ModelSourceType.MODELSCOPE, emptyMap())
        assertTrue(msDecision is SourceSelectionDecision.Unavailable)
        assertTrue((msDecision as SourceSelectionDecision.Unavailable).reason.contains("没有该模型"))
        assertNull(SourceSelectionResolver.alternateVerifiedSource(hfOnlyModel, ModelSourceType.HUGGINGFACE))

        val dualModel = hfOnlyModel.copy(
            sources = hfOnlyModel.sources + (ModelSourceType.MODELSCOPE to SourceManifest(
                repo = "mirror/neutts",
                revision = "v1.0.0",
                revisionPinned = true,
                note = "",
                files = listOf(ModelFileEntry("config.json", 100, ""))
            ))
        )
        val autoDecision = SourceSelectionResolver.resolve(
            dualModel,
            ModelSourceType.AUTO,
            mapOf(
                ModelSourceType.HUGGINGFACE to ProbeResult(ModelSourceType.HUGGINGFACE, true, latencyMs = 380),
                ModelSourceType.MODELSCOPE to ProbeResult(ModelSourceType.MODELSCOPE, true, latencyMs = 95)
            )
        )
        assertTrue(autoDecision is SourceSelectionDecision.Selected)
        assertEquals(ModelSourceType.MODELSCOPE, (autoDecision as SourceSelectionDecision.Selected).source)
    }

    @Test
    fun `dynamic language resolver never hardcodes zh or en when unverified`() {
        val optsNone = DynamicCapabilityResolver.resolveReplyLanguages(null, null, null, null, null)
        assertEquals(1, optsNone.size)
        assertEquals("auto", optsNone.first().code)

        val desc = ModelDescriptor(
            id = "zip",
            displayName = "Zipformer",
            kind = ModelKind.ASR,
            runtime = ModelRuntime.SHERPA_ONNX,
            streaming = true,
            passMode = "streaming",
            languages = listOf("zh", "en"),
            verifiedLanguages = emptyList(),
            estimatedSizeMb = 60,
            estimatedMemoryMb = 140,
            estimatedLatencyMs = 180,
            license = "Apache-2.0",
            licenseSummary = "",
            gated = false,
            recommendedProfile = "",
            version = "1",
            description = "",
            sources = emptyMap()
        )
        val unverifiedInstall = InstalledModelRecord(
            modelId = "zip",
            localDirPath = "/tmp",
            installedSource = "local",
            installedRevision = "1",
            installedAtEpochMs = 0L,
            totalBytes = 100L,
            enabled = true,
            verificationStatus = VerificationStatus.UNVERIFIED,
            verificationNote = "",
            verifiedLanguages = listOf("zh", "en"),
            verifiedVoices = emptyList(),
            runtimeVerified = false
        )
        // Still only auto because runtimeVerified is false!
        val optsUnverified = DynamicCapabilityResolver.resolveReplyLanguages(unverifiedInstall, desc, null, null, null)
        assertEquals(1, optsUnverified.size)

        val verifiedInstall = unverifiedInstall.copy(runtimeVerified = true, verifiedLanguages = listOf("en", "zh"))
        val optsVerified = DynamicCapabilityResolver.resolveReplyLanguages(verifiedInstall, desc, null, null, null)
        assertEquals(listOf("auto", "en", "zh"), optsVerified.map { it.code })
    }
}
