package com.example

import com.example.audio.PcmResampler
import com.example.audio.PreRollRingBuffer
import com.example.data.HistoryRepository
import com.example.domain.BargeInDetector
import com.example.domain.BargeInFrameMetrics
import com.example.domain.BargeInSensitivity
import com.example.domain.ControlProtocolSanitizer
import com.example.domain.GenerationGate
import com.example.domain.SpeechControlAction
import com.example.domain.SpeechControlClassifier
import com.example.domain.UnclearSpeechFilter
import com.example.domain.UtteranceSegmenter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachDomainAndAudioTest {

    @Test
    fun `speech control classifier respects negation and style directives`() {
        assertEquals(SpeechControlAction.NONE, SpeechControlClassifier.classify("不要停，继续说"))
        assertEquals(SpeechControlAction.NONE, SpeechControlClassifier.classify("Don't stop, keep talking"))
        assertEquals(SpeechControlAction.STYLE_DIRECTIVE, SpeechControlClassifier.classify("用英文说"))
        assertEquals(SpeechControlAction.STYLE_DIRECTIVE, SpeechControlClassifier.classify("慢一点"))
        assertEquals(SpeechControlAction.STYLE_DIRECTIVE, SpeechControlClassifier.classify("别说中文"))
        assertEquals(SpeechControlAction.STOP_CURRENT_PLAYBACK, SpeechControlClassifier.classify("别说了"))
        assertEquals(SpeechControlAction.STOP_CURRENT_PLAYBACK, SpeechControlClassifier.classify("Stop talking"))
        assertEquals(SpeechControlAction.NO_REPLY_THIS_TURN, SpeechControlClassifier.classify("不用回复，只听就好"))
        assertEquals(SpeechControlAction.NO_REPLY_THIS_TURN, SpeechControlClassifier.classify("Don't reply"))
        assertEquals(SpeechControlAction.MUTE_SESSION, SpeechControlClassifier.classify("静音"))
        assertEquals(SpeechControlAction.RESUME_SPEAKING, SpeechControlClassifier.classify("恢复朗读"))
    }

    @Test
    fun `control protocol sanitizer strips think tags and control tokens`() {
        val out1 = ControlProtocolSanitizer.sanitize("<think>internal reasoning</think>[[CTRL:NO_REPLY]]")
        assertFalse(out1.shouldSpeak)
        assertEquals(SpeechControlAction.NO_REPLY_THIS_TURN, out1.controlDirective)
        assertEquals("", out1.displayText)

        val out2 = ControlProtocolSanitizer.sanitize("<think>unfinished")
        assertEquals("", out2.displayText)

        val out3 = ControlProtocolSanitizer.sanitize("Great job! Try: I took a taxi. {\"should_speak\":true}")
        assertTrue(out3.shouldSpeak)
        assertEquals("Great job! Try: I took a taxi.", out3.displayText)
    }

    @Test
    fun `unclear filter catches fillers and keeps real speech`() {
        assertTrue(UnclearSpeechFilter.isUnclear(""))
        assertTrue(UnclearSpeechFilter.isUnclear("嗯"))
        assertTrue(UnclearSpeechFilter.isUnclear("uh..."))
        assertTrue(UnclearSpeechFilter.isUnclear("啊啊啊啊"))
        assertFalse(UnclearSpeechFilter.isUnclear("我想练英语，I want to improve my speaking"))
        assertFalse(UnclearSpeechFilter.isUnclear("我昨天去了 airport，然后 took a taxi。"))
    }

    @Test
    fun `utterance segmenter preserves ordered sentences and constrains verified languages`() {
        val segments = UtteranceSegmenter.splitIntoSegments(
            cleanText = "说得不错！Try saying: I took a taxi. What did you do next?",
            preferredLanguage = "auto",
            verifiedTtsLanguages = setOf("zh", "en")
        )
        assertEquals(3, segments.size)
        assertEquals("zh", segments[0].languageCode)
        assertEquals("en", segments[1].languageCode)
        assertEquals("en", segments[2].languageCode)

        // Falls back to verified language if detected language isn't verified
        val constrained = UtteranceSegmenter.splitIntoSegments(
            cleanText = "こんにちは",
            preferredLanguage = "auto",
            verifiedTtsLanguages = setOf("en")
        )
        assertEquals("en", constrained.first().languageCode)
    }

    @Test
    fun `generation gate drops stale callbacks after invalidation`() {
        val gate = GenerationGate()
        val oldGen = gate.next()
        assertTrue(gate.isCurrent(oldGen))
        gate.invalidate()
        assertFalse(gate.isCurrent(oldGen))
        val newGen = gate.next()
        assertTrue(gate.isCurrent(newGen))
        assertFalse(gate.isCurrent(oldGen))
    }

    @Test
    fun `barge-in detector rejects taps and echo, triggers on sustained speech`() {
        val detector = BargeInDetector(BargeInSensitivity.BALANCED, wordConfirmEnabled = false)

        // 1. Short loud tap (2 frames) must NOT trigger
        val tap1 = detector.processFrame(BargeInFrameMetrics(0.18f, 0.08f, 0.02f, isPlaybackActive = true))
        val tap2 = detector.processFrame(BargeInFrameMetrics(0.18f, 0.08f, 0.02f, isPlaybackActive = true))
        assertFalse(tap1.triggered)
        assertFalse(tap2.triggered)

        // 2. High-frequency cough/hiss (ZCR > 0.42) must NOT trigger
        detector.reset()
        repeat(8) {
            val hiss = detector.processFrame(BargeInFrameMetrics(0.20f, 0.65f, 0.01f, isPlaybackActive = false))
            assertFalse(hiss.triggered)
        }

        // 3. Loudspeaker echo below ratio must NOT trigger
        detector.reset()
        repeat(8) {
            val echo = detector.processFrame(BargeInFrameMetrics(0.08f, 0.12f, 0.08f, isPlaybackActive = true))
            assertFalse(echo.triggered)
        }

        // 4. Sustained real user speech clearly above echo ratio MUST trigger
        detector.reset()
        var triggered = false
        repeat(8) {
            val res = detector.processFrame(BargeInFrameMetrics(0.16f, 0.12f, 0.05f, isPlaybackActive = true))
            if (res.triggered) triggered = true
        }
        assertTrue(triggered)
    }

    @Test
    fun `pre-roll ring buffer preserves opening samples and resampler converts 48k to 16k`() {
        val ring = PreRollRingBuffer(sampleRate = 16_000, durationMs = 800)
        val firstChunk = ShortArray(1000) { (it + 1).toShort() }
        val secondChunk = ShortArray(12_400) { 42 }
        ring.write(firstChunk)
        ring.write(secondChunk)
        val snap = ring.snapshot()
        assertEquals(12_800, snap.size)
        assertEquals(800, ring.durationMs())
        // Oldest 600 samples rolled off; first remaining sample is 601
        assertEquals(601.toShort(), snap[0])

        val input48k = ShortArray(4800) { 1000 }
        val out16k = PcmResampler.resample(input48k, input48k.size, 48_000, 16_000)
        assertEquals(1600, out16k.size)
        assertEquals(1000.toShort(), out16k[800])
    }

    @Test
    fun `history config key isolates different backends`() {
        val k1 = HistoryRepository.computeConfigKey("https://api.openai.com/v1", "gpt-4o-mini")
        val k2 = HistoryRepository.computeConfigKey("http://192.168.1.10:11434/v1", "qwen2.5:7b")
        assertNotEquals(k1, k2)
        assertEquals(k1, HistoryRepository.computeConfigKey("https://API.OPENAI.COM/v1", "gpt-4o-mini"))
    }
}
