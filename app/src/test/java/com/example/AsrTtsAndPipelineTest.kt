package com.example

import com.example.asr.AsrEngine
import com.example.asr.AsrLoadResult
import com.example.asr.AsrModelFileResolver
import com.example.asr.AsrRuntimeStatus
import com.example.asr.AsrStreamCoordinator
import com.example.asr.AsrTranscription
import com.example.asr.SherpaOnnxAsrEngine
import com.example.audio.AudioLevelMeter
import com.example.audio.PcmResampler
import com.example.audio.PreRollRingBuffer
import com.example.audio.StreamingEndpointDetector
import com.example.audio.shortArrayToFloatArrayInto
import com.example.models.InstalledModelRecord
import com.example.models.ModelDescriptor
import com.example.models.ModelKind
import com.example.models.ModelRuntime
import com.example.models.VerificationStatus
import com.example.tts.NeuTtsEngine
import com.example.tts.TtsModelFileResolver
import com.example.tts.TtsSynthRequest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalCoroutinesApi::class)
class AsrTtsAndPipelineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    // ---- 1. ASR Model File Resolver & Honest Unavailable Behavior ----

    @Test
    fun asrResolver_supportsBilingualNamingFromShengjianLive2d() {
        val dir = tempFolder.newFolder("asr_bilingual")
        File(dir, "bilingual-tokens.txt").writeText("a 0\nb 1\n")
        File(dir, "bilingual-encoder.onnx").writeBytes(byteArrayOf(1))
        File(dir, "bilingual-decoder.onnx").writeBytes(byteArrayOf(2))
        File(dir, "bilingual-joiner.onnx").writeBytes(byteArrayOf(3))

        val res = AsrModelFileResolver.resolve(dir, streaming = true)
        assertTrue("Expected bilingual naming to resolve: $res", res.isSuccess)
        val resolved = res.getOrThrow()
        assertEquals("bilingual-tokens.txt", resolved.tokensFile.name)
        assertEquals("bilingual-encoder.onnx", resolved.encoderFile?.name)
        assertEquals("bilingual-decoder.onnx", resolved.decoderFile?.name)
        assertEquals("bilingual-joiner.onnx", resolved.joinerFile?.name)
    }

    @Test
    fun asrResolver_supportsUpstreamSherpaEpochNaming() {
        val dir = tempFolder.newFolder("asr_upstream")
        File(dir, "tokens.txt").writeText("a 0\n")
        File(dir, "encoder-epoch-99-avg-1.onnx").writeBytes(byteArrayOf(1))
        File(dir, "decoder-epoch-99-avg-1.onnx").writeBytes(byteArrayOf(2))
        File(dir, "joiner-epoch-99-avg-1.onnx").writeBytes(byteArrayOf(3))

        val res = AsrModelFileResolver.resolve(dir, streaming = true)
        assertTrue(res.isSuccess)
        val resolved = res.getOrThrow()
        assertEquals("tokens.txt", resolved.tokensFile.name)
        assertEquals("encoder-epoch-99-avg-1.onnx", resolved.encoderFile?.name)
        assertEquals("decoder-epoch-99-avg-1.onnx", resolved.decoderFile?.name)
        assertEquals("joiner-epoch-99-avg-1.onnx", resolved.joinerFile?.name)
    }

    @Test
    fun asrResolver_rejectsIncompleteStreamingAndMissingTokens() {
        val missingJoiner = tempFolder.newFolder("asr_missing_joiner")
        File(missingJoiner, "tokens.txt").writeText("a 0\n")
        File(missingJoiner, "encoder.onnx").writeBytes(byteArrayOf(1))
        File(missingJoiner, "decoder.onnx").writeBytes(byteArrayOf(2))
        assertTrue(AsrModelFileResolver.resolve(missingJoiner, streaming = true).isFailure)

        val missingTokens = tempFolder.newFolder("asr_missing_tokens")
        File(missingTokens, "encoder.onnx").writeBytes(byteArrayOf(1))
        File(missingTokens, "decoder.onnx").writeBytes(byteArrayOf(2))
        File(missingTokens, "joiner.onnx").writeBytes(byteArrayOf(3))
        assertTrue(AsrModelFileResolver.resolve(missingTokens, streaming = true).isFailure)

        val batchDir = tempFolder.newFolder("asr_batch")
        File(batchDir, "tokens.txt").writeText("a 0\n")
        File(batchDir, "model.int8.onnx").writeBytes(byteArrayOf(1))
        val batchRes = AsrModelFileResolver.resolve(batchDir, streaming = false)
        assertTrue(batchRes.isSuccess)
        assertEquals("model.int8.onnx", batchRes.getOrThrow().singleModelFile?.name)
    }

    @Test
    fun sherpaEngine_reportsHonestUnavailableWithoutNativeLib() = runTest {
        val dir = tempFolder.newFolder("asr_valid_no_so")
        File(dir, "bilingual-tokens.txt").writeText("a 0\n")
        File(dir, "bilingual-encoder.onnx").writeBytes(byteArrayOf(1))
        File(dir, "bilingual-decoder.onnx").writeBytes(byteArrayOf(2))
        File(dir, "bilingual-joiner.onnx").writeBytes(byteArrayOf(3))

        val engine = SherpaOnnxAsrEngine()
        assertFalse(engine.probeNativeRuntime())
        val loadRes = engine.loadModel(dummyAsrDescriptor(), dummyInstalled(dir, "asr-test"), { _, _ -> })
        assertTrue(loadRes is AsrLoadResult.Unavailable)
        val unavailable = loadRes as AsrLoadResult.Unavailable
        assertTrue(unavailable.reason.contains("sherpa-onnx"))
        assertTrue(engine.startStream(1L).isFailure)
        assertFalse(engine.isEndpoint(1L))
        assertNull(engine.feedPcm16k(1L, ShortArray(320)))
    }

    // ---- 2. TTS Model File Resolver & Honest Unavailable Behavior ----

    @Test
    fun ttsResolver_acceptsGgufOnlyAndFullDirsAndSafeVoices() {
        val ggufOnly = tempFolder.newFolder("tts_gguf_only")
        File(ggufOnly, "neutts-backbone.gguf").writeBytes(byteArrayOf(1))
        File(ggufOnly, "neutts-decoder.gguf").writeBytes(byteArrayOf(2))
        File(ggufOnly, "mei.mtv").writeBytes(byteArrayOf(3))

        val res = TtsModelFileResolver.resolve(ggufOnly, voiceId = "mei")
        assertTrue("Expected standalone GGUF dir to succeed: $res", res.isSuccess)
        val resolved = res.getOrThrow()
        assertEquals(2, resolved.ggufFiles.size)
        assertNull(resolved.configJson)
        assertEquals("mei.mtv", resolved.voiceFile?.name)

        // Full directory with config.json and external voice pack dir
        val fullDir = tempFolder.newFolder("tts_full")
        val voiceDir = tempFolder.newFolder("tts_voice_pack")
        File(fullDir, "model.gguf").writeBytes(byteArrayOf(1))
        File(fullDir, "config.json").writeText("{}")
        File(voiceDir, "amelia.mtv").writeBytes(byteArrayOf(4))

        val fullRes = TtsModelFileResolver.resolve(fullDir, voiceId = "amelia.mtv", extraVoiceDir = voiceDir)
        assertTrue(fullRes.isSuccess)
        assertNotNull(fullRes.getOrThrow().configJson)
        assertEquals("amelia.mtv", fullRes.getOrThrow().voiceFile?.name)
    }

    @Test
    fun ttsResolver_blocksPathTraversalAndMissingGguf() {
        val dir = tempFolder.newFolder("tts_sec")
        File(dir, "neutts-backbone.gguf").writeBytes(byteArrayOf(1))

        assertTrue(TtsModelFileResolver.resolve(dir, voiceId = "../secret").isFailure)
        assertTrue(TtsModelFileResolver.resolve(dir, voiceId = "/etc/passwd").isFailure)
        assertTrue(TtsModelFileResolver.resolve(dir, voiceId = "voices/../../evil.mtv").isFailure)

        val emptyDir = tempFolder.newFolder("tts_empty")
        File(emptyDir, "config.json").writeText("{}")
        assertTrue(TtsModelFileResolver.resolve(emptyDir).isFailure)
    }

    @Test
    fun neuTtsEngine_reportsHonestUnavailableWithoutNativeLib() = runTest {
        val dir = tempFolder.newFolder("tts_valid_no_so")
        File(dir, "neutts-backbone.gguf").writeBytes(byteArrayOf(1))
        File(dir, "neutts-decoder.gguf").writeBytes(byteArrayOf(2))

        val engine = NeuTtsEngine()
        assertFalse(engine.probeNativeRuntime())
        val loadRes = engine.loadModel(dummyTtsDescriptor(), dummyInstalled(dir, "neutts-test"), null) { _, _ -> }
        assertTrue(loadRes is com.example.tts.TtsLoadResult.Unavailable)
        val unavail = loadRes as com.example.tts.TtsLoadResult.Unavailable
        assertTrue(unavail.reason.contains("libneutts_jni.so"))

        assertTrue(engine.selectVoice("mei", dir).isFailure)
        val synthRes = engine.synthesizeStreaming(
            TtsSynthRequest(1L, "Hello", "en", null, 1.0f),
            onPcmChunk = { _, _ -> true }
        )
        assertTrue(synthRes.isFailure)
        assertEquals(0L, engine.totalSynthesisCalls())
    }

    // ---- 3. DSP: Anti-Aliasing Resampler, PreRoll, Endpoint Detector ----

    @Test
    fun pcmResampler_attenuatesHighFrequencyAliasingWhenDownsampling48kTo16k() {
        val n = 4800 // 100 ms @ 48 kHz
        val tone1k = sinePcm(sampleRate = 48_000, freqHz = 1_000.0, length = n, amp = 0.5)
        val tone12k = sinePcm(sampleRate = 48_000, freqHz = 12_000.0, length = n, amp = 0.5)

        val out1k = PcmResampler.resample(tone1k, tone1k.size, 48_000, 16_000)
        val out12k = PcmResampler.resample(tone12k, tone12k.size, 48_000, 16_000)

        assertEquals(1600, out1k.size)
        assertEquals(1600, out12k.size)

        val rms1k = AudioLevelMeter.rmsNormalized(out1k)
        val rms12k = AudioLevelMeter.rmsNormalized(out12k)
        assertTrue("Expected 1kHz speech tone preserved (rms=$rms1k)", rms1k > 0.25f)
        assertTrue("Expected 12kHz Nyquist-aliasing tone strongly attenuated (12k=$rms12k vs 1k=$rms1k)", rms12k < rms1k * 0.45f)
    }

    @Test
    fun streamingEndpointDetector_handlesSilenceTapSpeechAndMaxCap() {
        val det = StreamingEndpointDetector(
            speechThresholdRms = 0.022f,
            minSpeechMs = 220L,
            trailingSilenceMs = 920L,
            maxUtteranceMs = 5_000L
        )
        // Pure silence never triggers
        var t = 0L
        repeat(100) {
            assertFalse(det.onFrame(0.005f, t))
            t += 20L
        }
        assertFalse(det.hasActiveSpeech())

        // Short isolated click (80 ms) is discarded silently after 400 ms silence
        repeat(4) {
            assertFalse(det.onFrame(0.08f, t))
            t += 20L
        }
        repeat(25) {
            assertFalse(det.onFrame(0.003f, t))
            t += 20L
        }
        assertFalse(det.hasActiveSpeech())

        // Sustained speech (300 ms) + trailing silence (920 ms) triggers endpoint
        repeat(15) {
            assertFalse(det.onFrame(0.07f, t))
            t += 20L
        }
        assertTrue(det.hasActiveSpeech())
        var triggered = false
        for (i in 0..55) {
            if (det.onFrame(0.004f, t)) {
                triggered = true
                break
            }
            t += 20L
        }
        assertTrue("Expected trailing silence to trigger finalization", triggered)
        assertFalse(det.hasActiveSpeech())

        // Continuous speech hits max utterance cap
        var hitCap = false
        for (i in 0..270) {
            if (det.onFrame(0.06f, t)) {
                hitCap = true
                break
            }
            t += 20L
        }
        assertTrue("Expected maxUtteranceMs cap to trigger finalization", hitCap)
    }

    @Test
    fun preRollSnapshotAndClear_returnsFifoAndEmptiesBuffer() {
        val buf = PreRollRingBuffer(sampleRate = 16_000, durationMs = 600)
        val input = ShortArray(320) { (it + 1).toShort() }
        buf.write(input)
        val snap = buf.snapshotAndClear()
        assertArrayEquals(input, snap)
        assertEquals(0, buf.currentSampleCount())
        assertEquals(0, buf.snapshot().size)
    }

    @Test
    fun shortArrayToFloatArrayInto_normalizesAccurately() {
        val src = shortArrayOf(0, 16384, -16384, Short.MAX_VALUE, Short.MIN_VALUE)
        val dst = FloatArray(src.size)
        shortArrayToFloatArrayInto(src, dst)
        assertEquals(0f, dst[0], 1e-5f)
        assertEquals(0.5f, dst[1], 1e-5f)
        assertEquals(-0.5f, dst[2], 1e-5f)
        assertTrue(dst[3] in 0.999f..1f)
        assertEquals(-1f, dst[4], 1e-5f)
    }

    // ---- 4. AsrStreamCoordinator Serialized Streaming Pipeline ----

    @Test
    fun coordinator_ordersStartAndPreRollBeforeFramesAndAutoFinalizesOnSilence() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fake = FakeAsrEngine(partialText = "hello coach", finalText = "  hello coach  ")
        val partials = mutableListOf<Pair<Long, String>>()
        val finals = mutableListOf<Pair<Long, String>>()
        val errors = mutableListOf<String>()

        val coordinator = AsrStreamCoordinator(
            engine = fake,
            scope = this,
            dispatcher = dispatcher,
            onPartial = { gen, txt -> partials += gen to txt },
            onFinal = { gen, txt -> finals += gen to txt },
            onError = { errors += it }
        )

        val preRoll = ShortArray(640) { 100 }
        val speechFrame = ShortArray(320) { 200 }
        val silenceFrame = ShortArray(320) { 0 }

        coordinator.startStream(10L, preRoll)
        var t = 0L
        repeat(15) {
            coordinator.offerAudioFrame(10L, speechFrame, rmsNormalized = 0.08f, timestampMs = t)
            t += 20L
        }
        repeat(55) {
            coordinator.offerAudioFrame(10L, silenceFrame, rmsNormalized = 0.002f, timestampMs = t)
            t += 20L
        }
        advanceUntilIdle()

        assertTrue("Unexpected errors: $errors", errors.isEmpty())
        assertEquals("start:10", fake.events.first())
        assertEquals("feed:10:${preRoll.size}", fake.events[1])
        assertEquals("feed:10:${speechFrame.size}", fake.events[2])
        assertTrue(fake.events.contains("finish:10"))
        assertTrue(partials.isNotEmpty())
        assertEquals(listOf(10L to "hello coach"), finals)
        coordinator.stopAll()
    }

    @Test
    fun coordinator_honorsEngineNativeEndpointOnlyAfterActiveSpeech() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fake = FakeAsrEngine(partialText = "order latte", finalText = "order latte", endpointOnCall = 5)
        val finals = mutableListOf<Pair<Long, String>>()

        val coordinator = AsrStreamCoordinator(
            engine = fake,
            scope = this,
            dispatcher = dispatcher,
            onPartial = { _, _ -> },
            onFinal = { gen, txt -> finals += gen to txt }
        )

        coordinator.startStream(2L)
        var t = 0L
        // Pure silence frames — engine.isEndpoint must NOT trigger empty finalization
        repeat(10) {
            coordinator.offerAudioFrame(2L, ShortArray(320), rmsNormalized = 0.001f, timestampMs = t)
            t += 20L
        }
        advanceUntilIdle()
        assertTrue("Silence must not trigger engine endpoint finalization", finals.isEmpty())

        // Now deliver sustained speech (>220 ms + 5 endpoint checks) so engine.isEndpoint finalizes immediately
        repeat(20) {
            coordinator.offerAudioFrame(2L, ShortArray(320) { 1000 }, rmsNormalized = 0.09f, timestampMs = t)
            t += 20L
        }
        advanceUntilIdle()
        assertEquals(listOf(2L to "order latte"), finals)
        coordinator.stopAll()
    }

    @Test
    fun coordinator_cancelDropsStaleCallbacksAndStartFailureReportsError() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fake = FakeAsrEngine(partialText = "stale", finalText = "stale")
        val partials = mutableListOf<Pair<Long, String>>()
        val finals = mutableListOf<Pair<Long, String>>()
        val errors = mutableListOf<String>()

        val coordinator = AsrStreamCoordinator(
            engine = fake,
            scope = this,
            dispatcher = dispatcher,
            onPartial = { gen, txt -> partials += gen to txt },
            onFinal = { gen, txt -> finals += gen to txt },
            onError = { errors += it }
        )

        coordinator.startStream(7L)
        coordinator.offerAudioFrame(7L, ShortArray(320) { 500 }, 0.09f, 0L)
        coordinator.cancelStream(7L)
        coordinator.offerAudioFrame(7L, ShortArray(320) { 500 }, 0.09f, 20L)
        advanceUntilIdle()

        assertTrue("Cancelled gen must not emit partial", partials.isEmpty())
        assertTrue("Cancelled gen must not emit final", finals.isEmpty())
        assertTrue(fake.events.contains("cancel:7"))

        // Start failure surfaces cleanly via onError
        fake.failStart = true
        coordinator.startStream(8L)
        advanceUntilIdle()
        assertEquals(1, errors.size)
        assertTrue(errors[0].contains("native boom"))
        coordinator.stopAll()
    }

    // ---- Helpers ----

    private class FakeAsrEngine(
        private val partialText: String,
        private val finalText: String,
        private val endpointOnCall: Int = Int.MAX_VALUE
    ) : AsrEngine {
        val events = mutableListOf<String>()
        var failStart = false
        private var endpointChecks = 0

        override suspend fun loadModel(
            descriptor: ModelDescriptor,
            installed: InstalledModelRecord,
            onProgress: (Float, String) -> Unit
        ): AsrLoadResult = AsrLoadResult.Ready(currentStatus())

        override suspend fun startStream(generationId: Long): Result<Unit> {
            events += "start:$generationId"
            return if (failStart) Result.failure(IllegalStateException("native boom")) else Result.success(Unit)
        }

        override suspend fun feedPcm16k(generationId: Long, samples: ShortArray): AsrTranscription {
            events += "feed:$generationId:${samples.size}"
            return AsrTranscription(generationId, partialText, isFinal = false)
        }

        override suspend fun isEndpoint(generationId: Long): Boolean {
            endpointChecks++
            return endpointChecks >= endpointOnCall
        }

        override suspend fun finishStream(generationId: Long): AsrTranscription {
            events += "finish:$generationId"
            return AsrTranscription(generationId, finalText, isFinal = true)
        }

        override suspend fun cancelStream(generationId: Long) {
            events += "cancel:$generationId"
        }

        override suspend fun unload() {}
        override fun probeNativeRuntime(): Boolean = true
        override fun currentStatus(): AsrRuntimeStatus = AsrRuntimeStatus(
            nativeLibraryLoaded = true,
            modelLoaded = true,
            activeModelId = "fake",
            isStreaming = true,
            supportedLanguages = listOf("zh", "en"),
            detailMessage = "fake"
        )
    }

    private fun sinePcm(sampleRate: Int, freqHz: Double, length: Int, amp: Double): ShortArray =
        ShortArray(length) { i ->
            val v = sin(2.0 * PI * freqHz * i / sampleRate) * amp * Short.MAX_VALUE
            v.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

    private fun dummyAsrDescriptor() = ModelDescriptor(
        id = "asr-test",
        displayName = "Test ASR",
        kind = ModelKind.ASR,
        runtime = ModelRuntime.SHERPA_ONNX,
        streaming = true,
        passMode = "streaming",
        languages = listOf("zh", "en"),
        verifiedLanguages = emptyList(),
        estimatedSizeMb = 60,
        estimatedMemoryMb = 120,
        estimatedLatencyMs = 150,
        license = "Apache-2.0",
        licenseSummary = "Apache-2.0",
        gated = false,
        recommendedProfile = "test",
        version = "1.0",
        description = "test",
        sources = emptyMap()
    )

    private fun dummyTtsDescriptor() = ModelDescriptor(
        id = "neutts-test",
        displayName = "Test NeuTTS",
        kind = ModelKind.TTS,
        runtime = ModelRuntime.NEUTTS,
        streaming = true,
        passMode = "streaming",
        languages = listOf("en"),
        verifiedLanguages = emptyList(),
        estimatedSizeMb = 80,
        estimatedMemoryMb = 200,
        estimatedLatencyMs = 300,
        license = "NeuTTS",
        licenseSummary = "Test license",
        gated = false,
        recommendedProfile = "test",
        version = "1.0",
        description = "test",
        sources = emptyMap()
    )

    private fun dummyInstalled(dir: File, id: String) = InstalledModelRecord(
        modelId = id,
        localDirPath = dir.absolutePath,
        installedSource = "local",
        installedRevision = "test",
        installedAtEpochMs = 0L,
        totalBytes = 100L,
        enabled = true,
        verificationStatus = VerificationStatus.UNVERIFIED,
        verificationNote = "",
        verifiedLanguages = emptyList(),
        verifiedVoices = emptyList(),
        runtimeVerified = false
    )
}
