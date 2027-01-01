package com.example.dub

import java.io.File

data class SentenceTake(
    val sentenceIndex: Int,
    val file: File,
    val durationMs: Long,
    val waveform: List<Float>,
    val updatedAtMs: Long
)

/**
 * Stores strictly ONE saved recording per sentence inside app-private storage:
 * `filesDir/dubbing_recordings/<passageId>/sentence_<index>.wav`.
 * Re-recording atomically overwrites the same path, guaranteeing zero duplicate takes.
 */
class RecordingRepository(private val rootDir: File) {

    fun passageDir(passageId: String): File = File(rootDir, passageId).also { it.mkdirs() }

    fun sentenceFile(passageId: String, sentenceIndex: Int): File =
        File(passageDir(passageId), "sentence_$sentenceIndex.wav")

    fun sentenceTempFile(passageId: String, sentenceIndex: Int): File =
        File(passageDir(passageId), "sentence_$sentenceIndex.wav.tmp")

    fun stitchedFile(passageId: String): File =
        File(passageDir(passageId), "full_dub_$passageId.wav")

    fun loadAllTakes(passageId: String, sentenceCount: Int): Map<Int, SentenceTake> {
        val result = linkedMapOf<Int, SentenceTake>()
        for (i in 0 until sentenceCount) {
            loadTake(passageId, i)?.let { result[i] = it }
        }
        return result
    }

    fun loadTake(passageId: String, sentenceIndex: Int): SentenceTake? {
        val f = sentenceFile(passageId, sentenceIndex)
        if (!f.exists() || f.length() <= WavCodec.HEADER_BYTES) return null
        val wav = WavCodec.readWav(f) ?: return null
        if (wav.pcm16Mono.isEmpty()) return null
        return SentenceTake(
            sentenceIndex = sentenceIndex,
            file = f,
            durationMs = wav.durationMs,
            waveform = WavCodec.extractWaveformBins(wav.pcm16Mono, bins = 36),
            updatedAtMs = f.lastModified()
        )
    }

    fun deleteTake(passageId: String, sentenceIndex: Int): Boolean {
        invalidateStitched(passageId)
        val f = sentenceFile(passageId, sentenceIndex)
        val tmp = sentenceTempFile(passageId, sentenceIndex)
        if (tmp.exists()) tmp.delete()
        return if (f.exists()) f.delete() else false
    }

    fun invalidateStitched(passageId: String) {
        val stitched = stitchedFile(passageId)
        if (stitched.exists()) stitched.delete()
    }

    fun stitchAll(passageId: String, sentenceCount: Int): Result<StitchedDubResult> {
        val map = (0 until sentenceCount).mapNotNull { i ->
            val f = sentenceFile(passageId, i)
            if (f.exists() && f.length() > WavCodec.HEADER_BYTES) i to f else null
        }.toMap()
        return WavCodec.stitchSentences(
            sentenceCount = sentenceCount,
            recordingFiles = map,
            outputFile = stitchedFile(passageId),
            sampleRateHz = WavCodec.DEFAULT_SAMPLE_RATE,
            gapMs = WavCodec.DEFAULT_GAP_MS
        )
    }
}
