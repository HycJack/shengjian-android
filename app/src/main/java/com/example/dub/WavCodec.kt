package com.example.dub

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class WavData(
    val sampleRateHz: Int,
    val pcm16Mono: ShortArray
) {
    val durationMs: Long
        get() = if (sampleRateHz <= 0) 0L else (pcm16Mono.size * 1000L) / sampleRateHz
}

data class TimelineSegment(
    val sentenceIndex: Int,
    val startMs: Long,
    val endMs: Long,
    val isRecorded: Boolean
)

data class StitchedDubResult(
    val outputFile: File,
    val sampleRateHz: Int,
    val totalDurationMs: Long,
    val segments: List<TimelineSegment>,
    val recordedCount: Int
)

/**
 * Pure-Kotlin 16-bit mono RIFF/WAVE encoder, decoder, waveform analyzer, and seamless stitcher.
 * Testable directly on the JVM with zero native dependencies.
 */
object WavCodec {
    const val DEFAULT_SAMPLE_RATE = 16_000
    const val HEADER_BYTES = 44
    const val DEFAULT_GAP_MS = 380

    fun encodePcm16MonoWav(pcm: ShortArray, sampleRateHz: Int = DEFAULT_SAMPLE_RATE): ByteArray {
        val dataSize = pcm.size * 2
        val totalSize = HEADER_BYTES + dataSize
        val buf = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        writeHeader(buf, dataSize, sampleRateHz)
        for (sample in pcm) {
            buf.putShort(sample)
        }
        return buf.array()
    }

    fun writeWavAtomically(target: File, pcm: ShortArray, sampleRateHz: Int = DEFAULT_SAMPLE_RATE) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(encodePcm16MonoWav(pcm, sampleRateHz))
            out.fd.sync()
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    /**
     * Patches the RIFF & data chunk sizes in an existing WAV file created by streaming writes.
     */
    fun finalizeStreamingWav(tempFile: File, target: File, dataBytes: Long, sampleRateHz: Int = DEFAULT_SAMPLE_RATE) {
        RandomAccessFile(tempFile, "rw").use { raf ->
            val header = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN)
            writeHeader(header, dataBytes.toInt(), sampleRateHz)
            raf.seek(0L)
            raf.write(header.array())
        }
        if (target.exists()) target.delete()
        if (!tempFile.renameTo(target)) {
            tempFile.copyTo(target, overwrite = true)
            tempFile.delete()
        }
    }

    fun writePlaceholderHeader(sampleRateHz: Int = DEFAULT_SAMPLE_RATE): ByteArray {
        val buf = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        writeHeader(buf, 0, sampleRateHz)
        return buf.array()
    }

    private fun writeHeader(buf: ByteBuffer, dataSizeBytes: Int, sampleRateHz: Int) {
        val byteRate = sampleRateHz * 2 // mono 16-bit
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataSizeBytes)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16) // PCM fmt chunk size
        buf.putShort(1) // AudioFormat = PCM
        buf.putShort(1) // NumChannels = Mono
        buf.putInt(sampleRateHz)
        buf.putInt(byteRate)
        buf.putShort(2) // BlockAlign = 2
        buf.putShort(16) // BitsPerSample = 16
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataSizeBytes)
    }

    fun readWav(file: File): WavData? {
        if (!file.exists() || !file.isFile || file.length() < HEADER_BYTES) return null
        return runCatching {
            val bytes = file.readBytes()
            decodeWavBytes(bytes)
        }.getOrNull()
    }

    fun decodeWavBytes(bytes: ByteArray): WavData? {
        if (bytes.size < HEADER_BYTES) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null

        var offset = 12
        var sampleRate = DEFAULT_SAMPLE_RATE
        var channels = 1
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(offset + 4)
            if (chunkSize < 0) return null
            val bodyStart = offset + 8
            if (chunkId == "fmt " && bodyStart + 16 <= bytes.size) {
                channels = buf.getShort(bodyStart + 2).toInt()
                sampleRate = buf.getInt(bodyStart + 4)
                bitsPerSample = buf.getShort(bodyStart + 14).toInt()
            } else if (chunkId == "data") {
                dataOffset = bodyStart
                dataSize = min(chunkSize, bytes.size - bodyStart)
                break
            }
            val padded = if (chunkSize % 2 == 1) chunkSize + 1 else chunkSize
            offset = bodyStart + padded
        }

        if (dataOffset < 0 || bitsPerSample != 16 || channels < 1 || sampleRate <= 0) return null
        val frameCount = dataSize / (2 * channels)
        val pcm = ShortArray(frameCount)
        var pos = dataOffset
        for (i in 0 until frameCount) {
            if (channels == 1) {
                pcm[i] = buf.getShort(pos)
                pos += 2
            } else {
                var sum = 0
                for (c in 0 until channels) {
                    sum += buf.getShort(pos).toInt()
                    pos += 2
                }
                pcm[i] = (sum / channels).toShort()
            }
        }
        return WavData(sampleRateHz = sampleRate, pcm16Mono = pcm)
    }

    fun readDurationMs(file: File): Long {
        if (!file.exists() || !file.isFile || file.length() < HEADER_BYTES) return 0L
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(HEADER_BYTES)
                if (raf.read(header) < HEADER_BYTES) return 0L
                val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                val riff = String(header, 0, 4, Charsets.US_ASCII)
                val wave = String(header, 8, 4, Charsets.US_ASCII)
                if (riff != "RIFF" || wave != "WAVE") return 0L
                val channels = max(1, buf.getShort(22).toInt())
                val sampleRate = buf.getInt(24)
                val bits = buf.getShort(34).toInt()
                val byteRate = sampleRate * channels * (bits / 8)
                if (byteRate <= 0) return 0L
                val dataBytes = max(0L, file.length() - HEADER_BYTES)
                (dataBytes * 1000L) / byteRate
            }
        }.getOrDefault(0L)
    }

    /**
     * Extracts [bins] normalized amplitude bars (0.08..1.0) directly from real PCM samples.
     */
    fun extractWaveformBins(pcm: ShortArray, bins: Int = 40): List<Float> {
        if (pcm.isEmpty() || bins <= 0) return List(bins.coerceAtLeast(0)) { 0.1f }
        val step = max(1, pcm.size / bins)
        val raw = FloatArray(bins)
        var maxPeak = 0.001f
        for (b in 0 until bins) {
            val start = b * step
            val end = min(pcm.size, start + step)
            if (start >= pcm.size) break
            var peak = 0
            for (i in start until end) {
                val v = abs(pcm[i].toInt())
                if (v > peak) peak = v
            }
            val norm = peak / 32768f
            raw[b] = norm
            if (norm > maxPeak) maxPeak = norm
        }
        return List(bins) { idx ->
            (raw[idx] / maxPeak).coerceIn(0.08f, 1f)
        }
    }

    fun rmsNormalized(samples: ShortArray, count: Int = samples.size): Float {
        val len = min(count, samples.size)
        if (len <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until len) {
            val n = samples[i] / 32768.0
            sumSq += n * n
        }
        return sqrt(sumSq / len).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Stitches all recorded sentence WAV files in order into a single continuous WAV dubbing track,
     * inserting a natural [gapMs] pause between consecutive recorded sentences, and returning exact
     * millisecond timeline segments for synchronized storyboard playback.
     */
    fun stitchSentences(
        sentenceCount: Int,
        recordingFiles: Map<Int, File>,
        outputFile: File,
        sampleRateHz: Int = DEFAULT_SAMPLE_RATE,
        gapMs: Int = DEFAULT_GAP_MS
    ): Result<StitchedDubResult> {
        val recordedPairs = (0 until sentenceCount).mapNotNull { idx ->
            val file = recordingFiles[idx]
            val wav = file?.let { readWav(it) }
            if (wav != null && wav.pcm16Mono.isNotEmpty()) idx to wav else null
        }
        if (recordedPairs.isEmpty()) {
            return Result.failure(IllegalStateException("请先至少录制 1 句话再合成配音"))
        }

        val gapSamples = ((sampleRateHz.toLong() * gapMs) / 1000L).toInt().coerceAtLeast(0)
        val segments = mutableListOf<TimelineSegment>()
        val pcmBytesOut = ByteArrayOutputStream()
        var cursorSamples = 0L

        recordedPairs.forEachIndexed { pos, (sentenceIdx, wav) ->
            val startMs = (cursorSamples * 1000L) / sampleRateHz
            val samples = if (wav.sampleRateHz == sampleRateHz) {
                wav.pcm16Mono
            } else {
                resampleLinear(wav.pcm16Mono, wav.sampleRateHz, sampleRateHz)
            }
            val chunkBuf = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) chunkBuf.putShort(s)
            pcmBytesOut.write(chunkBuf.array())
            cursorSamples += samples.size

            // Add natural breathing gap after each sentence except the very last
            if (pos < recordedPairs.lastIndex && gapSamples > 0) {
                pcmBytesOut.write(ByteArray(gapSamples * 2))
                cursorSamples += gapSamples
            }
            val endMs = (cursorSamples * 1000L) / sampleRateHz
            segments += TimelineSegment(
                sentenceIndex = sentenceIdx,
                startMs = startMs,
                endMs = endMs,
                isRecorded = true
            )
        }

        val allPcmBytes = pcmBytesOut.toByteArray()
        val header = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        writeHeader(header, allPcmBytes.size, sampleRateHz)

        outputFile.parentFile?.mkdirs()
        val tmp = File(outputFile.parentFile, "${outputFile.name}.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(header.array())
            out.write(allPcmBytes)
            out.fd.sync()
        }
        if (outputFile.exists()) outputFile.delete()
        if (!tmp.renameTo(outputFile)) {
            tmp.copyTo(outputFile, overwrite = true)
            tmp.delete()
        }

        val totalDurationMs = (cursorSamples * 1000L) / sampleRateHz
        return Result.success(
            StitchedDubResult(
                outputFile = outputFile,
                sampleRateHz = sampleRateHz,
                totalDurationMs = totalDurationMs,
                segments = segments,
                recordedCount = recordedPairs.size
            )
        )
    }

    private fun resampleLinear(input: ShortArray, srcRate: Int, dstRate: Int): ShortArray {
        if (input.isEmpty() || srcRate == dstRate) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = max(1, (input.size / ratio).toInt())
        return ShortArray(outLen) { i ->
            val pos = i * ratio
            val idx = pos.toInt()
            val frac = pos - idx
            val s0 = input[min(idx, input.lastIndex)].toDouble()
            val s1 = input[min(idx + 1, input.lastIndex)].toDouble()
            (s0 + (s1 - s0) * frac).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
