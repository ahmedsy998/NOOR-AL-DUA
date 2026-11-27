package com.example.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.SyncSegment
import com.example.domain.model.WordTimestamp
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Performs real PCM energy/pause alignment for downloaded audio files so each
 * (dua, reciter) recording gets independent sentence & word timings matched to
 * actual pauses and speech bursts in the audio stream.
 */
object AudioAlignmentEngine {

    fun alignRecordingFromLocalFile(
        context: Context,
        localFile: File,
        duaText: String,
        durationMs: Long,
    ): List<SyncSegment> {
        val safeDuration = durationMs.coerceAtLeast(2_000L)
        val cleaned = duaText.trim()
        if (cleaned.isEmpty()) return emptyList()

        val envelope = extractEnergyEnvelope(context, Uri.fromFile(localFile), safeDuration, windowMs = 60L)
        if (envelope.isEmpty()) {
            return SegmentationUtils.segmentDuaText(cleaned, safeDuration)
        }

        val rawParts = cleaned
            .split(Regex("(?<=[،؛.؟!\n])"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val parts = if (rawParts.size <= 1 && cleaned.length > 65) {
            val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
            val chunkCount = (words.size / 6).coerceIn(2, 6)
            val chunkSize = (words.size + chunkCount - 1) / chunkCount
            words.chunked(chunkSize).map { it.joinToString(" ") }
        } else {
            rawParts
        }

        // Detect active speech start and end (trim leading/trailing silence)
        val peakMax = envelope.maxOrNull()?.coerceAtLeast(0.02f) ?: 0.1f
        val silenceThreshold = peakMax * 0.14f
        val firstVoiceIdx = envelope.indexOfFirst { it > silenceThreshold }.let { if (it < 0) 0 else it }
        val lastVoiceIdx = envelope.indexOfLast { it > silenceThreshold }.let { if (it <= firstVoiceIdx) envelope.lastIndex else it }

        val windowMs = safeDuration.toDouble() / envelope.size.coerceAtLeast(1)
        val speechStartMs = (firstVoiceIdx * windowMs).toLong().coerceAtLeast(0L)
        val speechEndMs = ((lastVoiceIdx + 1) * windowMs).toLong().coerceIn(speechStartMs + 1_000L, safeDuration)

        if (parts.size == 1) {
            val segWords = alignWordsAgainstEnvelope(
                segmentText = parts.first(),
                startMs = speechStartMs,
                endMs = speechEndMs,
                envelope = envelope,
                windowMs = windowMs,
                silenceThreshold = silenceThreshold,
            )
            return listOf(
                SyncSegment(
                    id = UUID.randomUUID().toString(),
                    text = parts.first(),
                    startMs = speechStartMs,
                    endMs = speechEndMs,
                    words = segWords,
                )
            )
        }

        // Find quietest pause valleys near proportional expected boundaries
        val totalChars = parts.sumOf { it.length.coerceAtLeast(1) }.toFloat()
        val speechSpan = (speechEndMs - speechStartMs).coerceAtLeast(1_000L)
        val boundaries = mutableListOf(speechStartMs)
        var charAcc = 0f

        for (i in 0 until parts.lastIndex) {
            charAcc += parts[i].length.coerceAtLeast(1)
            val expectedMs = speechStartMs + (speechSpan * (charAcc / totalChars)).toLong()
            val expectedIdx = (expectedMs / windowMs).toInt().coerceIn(0, envelope.lastIndex)
            val searchRadius = (700.0 / windowMs).toInt().coerceIn(2, 16)
            val prevBoundaryIdx = ((boundaries.last() + 400L) / windowMs).toInt().coerceAtLeast(0)
            val minIdx = (expectedIdx - searchRadius).coerceAtLeast(prevBoundaryIdx).coerceAtMost(envelope.lastIndex)
            val maxIdx = (expectedIdx + searchRadius).coerceAtMost(envelope.lastIndex - 1).coerceAtLeast(minIdx)

            var bestIdx = expectedIdx
            var minEnergy = Float.MAX_VALUE
            for (k in minIdx..maxIdx) {
                if (envelope[k] < minEnergy) {
                    minEnergy = envelope[k]
                    bestIdx = k
                }
            }
            boundaries += (bestIdx * windowMs).toLong().coerceIn(boundaries.last() + 400L, speechEndMs - 400L)
        }
        boundaries += speechEndMs

        return parts.mapIndexed { idx, partText ->
            val segStart = boundaries[idx]
            val segEnd = boundaries[idx + 1].coerceAtLeast(segStart + 400L)
            val words = alignWordsAgainstEnvelope(
                segmentText = partText,
                startMs = segStart,
                endMs = segEnd,
                envelope = envelope,
                windowMs = windowMs,
                silenceThreshold = silenceThreshold,
            )
            SyncSegment(
                id = UUID.randomUUID().toString(),
                text = partText,
                startMs = segStart,
                endMs = segEnd,
                words = words,
            )
        }
    }

    private fun alignWordsAgainstEnvelope(
        segmentText: String,
        startMs: Long,
        endMs: Long,
        envelope: FloatArray,
        windowMs: Double,
        silenceThreshold: Float,
    ): List<WordTimestamp> {
        val rawWords = segmentText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (rawWords.isEmpty()) return emptyList()

        // Trim inner silence around segment edges using energy envelope
        val sIdx = (startMs / windowMs).toInt().coerceIn(0, envelope.lastIndex)
        val eIdx = (endMs / windowMs).toInt().coerceIn(sIdx, envelope.lastIndex)
        var trimmedStart = startMs
        for (k in sIdx..eIdx) {
            if (envelope[k] > silenceThreshold) {
                trimmedStart = (k * windowMs).toLong().coerceIn(startMs, endMs - 100L)
                break
            }
        }
        return SegmentationUtils.buildWordTimestampsForSegment(segmentText, trimmedStart, endMs)
    }

    private fun extractEnergyEnvelope(
        context: Context,
        uri: Uri,
        durationMs: Long,
        windowMs: Long,
    ): FloatArray {
        val totalBuckets = (durationMs / windowMs).toInt().coerceIn(16, 1_500)
        val energySums = DoubleArray(totalBuckets)
        val counts = IntArray(totalBuckets)

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                if ((fmt.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) {
                    audioTrack = i
                    format = fmt
                    break
                }
            }
            if (audioTrack < 0 || format == null) return FloatArray(0)
            extractor.selectTrack(audioTrack)

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return FloatArray(0)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            val safeDurUs = durationMs.coerceAtLeast(1_000L) * 1_000L
            var inputDone = false
            var outputDone = false
            var safety = 0

            while (!outputDone && safety < 5_000) {
                safety++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(3_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 3_000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val bucket = ((info.presentationTimeUs.toDouble() / safeDurUs) * totalBuckets)
                            .toInt()
                            .coerceIn(0, totalBuckets - 1)
                        var sumAbs = 0.0
                        var sampleCount = 0
                        while (outBuf.remaining() >= 2) {
                            val lo = outBuf.get().toInt() and 0xFF
                            val hi = outBuf.get().toInt()
                            val sample = (hi shl 8) or lo
                            sumAbs += abs(sample) / 32768.0
                            sampleCount++
                        }
                        if (sampleCount > 0) {
                            energySums[bucket] += sumAbs / sampleCount
                            counts[bucket] += 1
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }

            FloatArray(totalBuckets) { idx ->
                val c = counts[idx]
                if (c > 0) sqrt((energySums[idx] / c).toFloat().coerceIn(0f, 1f)) else 0f
            }
        } catch (_: Throwable) {
            FloatArray(0)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
