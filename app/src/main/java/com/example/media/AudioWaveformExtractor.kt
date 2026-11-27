package com.example.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlin.math.abs
import kotlin.math.min

data class AudioAnalysisResult(
    val durationMs: Long,
    val peaks: List<Float>,
)

object AudioWaveformExtractor {

    fun analyzeAudio(context: Context, uri: Uri, targetBars: Int = 64): AudioAnalysisResult {
        val durationMs = extractDurationMs(context, uri)
        val peaks = extractPeaks(context, uri, durationMs, targetBars)
        return AudioAnalysisResult(
            durationMs = durationMs.coerceAtLeast(1_000L),
            peaks = peaks,
        )
    }

    fun extractDurationMs(context: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            raw?.toLongOrNull() ?: 15_000L
        } catch (_: Throwable) {
            15_000L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractPeaks(
        context: Context,
        uri: Uri,
        durationMs: Long,
        targetBars: Int,
    ): List<Float> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                return List(targetBars) { 0.25f }
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return List(targetBars) { 0.25f }
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            val buckets = FloatArray(targetBars)
            val bufferInfo = MediaCodec.BufferInfo()
            val safeDurationUs = (durationMs.coerceAtLeast(1_000L)) * 1_000L

            // Sample up to ~200 windows across the file so large MP3/WAV files finish in <300ms
            val sampleIntervalUs = (safeDurationUs / targetBars).coerceAtLeast(50_000L)
            var nextTargetSampleUs = 0L
            var inputDone = false
            var outputDone = false
            var iterations = 0

            while (!outputDone && iterations < 600) {
                iterations++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime
                                codec.queueInputBuffer(inIdx, 0, size, pts, 0)
                                nextTargetSampleUs += sampleIntervalUs
                                if (nextTargetSampleUs < safeDurationUs) {
                                    extractor.seekTo(nextTargetSampleUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                                    codec.flush()
                                } else {
                                    extractor.advance()
                                }
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5_000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        var maxAmp = 0
                        while (outBuf.remaining() >= 2) {
                            val lo = outBuf.get().toInt() and 0xFF
                            val hi = outBuf.get().toInt()
                            val sample = (hi shl 8) or lo
                            val a = abs(sample)
                            if (a > maxAmp) maxAmp = a
                        }
                        val barIdx = ((bufferInfo.presentationTimeUs.toDouble() / safeDurationUs) * targetBars)
                            .toInt()
                            .coerceIn(0, targetBars - 1)
                        val norm = (maxAmp / 32768f).coerceIn(0.08f, 1f)
                        if (norm > buckets[barIdx]) buckets[barIdx] = norm
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }

            // Fill any unsampled buckets smoothly from neighbors
            for (i in buckets.indices) {
                if (buckets[i] == 0f) {
                    val prev = if (i > 0) buckets[i - 1] else 0.25f
                    buckets[i] = (prev * 0.85f).coerceAtLeast(0.15f)
                }
            }
            buckets.toList()
        } catch (_: Throwable) {
            List(targetBars) { idx ->
                val center = 1f - abs((idx - targetBars / 2f) / (targetBars / 2f))
                (0.25f + center * 0.55f).coerceIn(0.15f, 0.95f)
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
