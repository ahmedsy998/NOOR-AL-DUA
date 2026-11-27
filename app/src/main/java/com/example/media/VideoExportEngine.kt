package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageFormat
import android.media.Image
import android.media.ImageReader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.domain.model.AudioQualityOption
import com.example.domain.model.BackgroundType
import com.example.domain.model.BitrateOption
import com.example.domain.model.ExportHistoryItem
import com.example.domain.model.FrameRateOption
import com.example.domain.model.ProjectConfig
import com.example.domain.model.VideoQualityOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

data class ExportSettings(
    val quality: VideoQualityOption = VideoQualityOption.P1080,
    val fps: FrameRateOption = FrameRateOption.FPS_30,
    val bitrate: BitrateOption = BitrateOption.HIGH,
    val audioQuality: AudioQualityOption = AudioQualityOption.AAC_192,
)

data class ExportProgressUpdate(
    val progress: Float,
    val stageArabic: String,
    val currentFrame: Int = 0,
    val totalFrames: Int = 0,
)

data class ExportCompletedResult(
    val historyItem: ExportHistoryItem,
    val galleryUri: Uri,
    val shareUri: Uri,
)

class VideoExportEngine(private val context: Context) {

    private val frameRenderer = FrameRenderer(context)

    fun detectHardwareCapabilities(): Map<VideoQualityOption, Boolean> {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        var maxW = 1920
        var maxH = 1080
        for (info in list.codecInfos) {
            if (!info.isEncoder) continue
            if (!info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }) continue
            val caps = runCatching { info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC) }.getOrNull() ?: continue
            val vc = caps.videoCapabilities ?: continue
            val w = vc.supportedWidths.upper
            val h = vc.supportedHeights.upper
            if (w * h > maxW * maxH) {
                maxW = w
                maxH = h
            }
        }
        val maxPixels = maxW.toLong() * maxH.toLong()
        return mapOf(
            VideoQualityOption.P720 to true,
            VideoQualityOption.P1080 to (maxPixels >= 1920L * 1080L),
            VideoQualityOption.P2K to (maxPixels >= 2560L * 1440L),
            VideoQualityOption.P4K to (maxPixels >= 3840L * 2160L),
        )
    }

    suspend fun exportVideo(
        project: ProjectConfig,
        settings: ExportSettings,
        onProgress: (ExportProgressUpdate) -> Unit,
    ): ExportCompletedResult = withContext(Dispatchers.Default) {
        val (width, height) = project.aspectRatio.resolution(settings.quality)
        val fps = settings.fps.fps
        val videoBitrate = settings.bitrate.computeVideoBitrate(settings.quality, fps)

        val trimStart = project.audio.trimStartMs.coerceAtLeast(0L)
        val trimEnd = project.audio.trimEndMs.coerceAtLeast(trimStart + 2_000L)
        val durationMs = (trimEnd - trimStart).coerceAtLeast(2_000L)
        val totalFrames = ((durationMs / 1000.0) * fps).roundToInt().coerceAtLeast(1)

        val tempDir = File(context.cacheDir, "exports_tmp").apply { mkdirs() }
        val tempMp4 = File(tempDir, "noor_export_${System.currentTimeMillis()}.mp4")

        var videoEncoder: MediaCodec? = null
        var audioEncoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var eglSurface: EglInputSurface? = null
        var staticBgBitmap: Bitmap? = null
        var videoBgDecoder: SequentialVideoBackgroundDecoder? = null
        var frameBitmap: Bitmap? = null

        try {
            onProgress(ExportProgressUpdate(0.02f, "جاري تجهيز الموارد والمشهد..."))

            if (project.background.type == BackgroundType.VIDEO_URI && !project.background.mediaUri.isNullOrBlank()) {
                videoBgDecoder = SequentialVideoBackgroundDecoder(
                    context = context,
                    uri = Uri.parse(project.background.mediaUri),
                    targetW = width,
                    targetH = height,
                )
            } else {
                staticBgBitmap = frameRenderer.loadStaticBackgroundBitmap(project, width, height)
            }

            // Prepare Audio PCM buffer (44100Hz Stereo 16-bit)
            onProgress(ExportProgressUpdate(0.08f, "جاري معالجة ومزج الصوت..."))
            val sampleRate = 44100
            val channels = 2
            val mixedPcm = prepareMixedPcm(project, trimStart, durationMs, sampleRate, channels)
            currentCoroutineContext().ensureActive()

            // Configure Video Encoder (H.264)
            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, videoBitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            videoEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            videoEncoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            eglSurface = EglInputSurface(videoEncoder.createInputSurface())
            videoEncoder.start()

            // Configure Audio Encoder (AAC)
            val audioFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, settings.audioQuality.bitrateBps)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            audioEncoder.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            audioEncoder.start()

            val activeMuxer = MediaMuxer(tempMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer

            val videoBufferInfo = MediaCodec.BufferInfo()
            val audioBufferInfo = MediaCodec.BufferInfo()
            var videoTrackIndex = -1
            var audioTrackIndex = -1
            var muxerStarted = false

            val pendingVideoSamples = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
            val pendingAudioSamples = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()

            fun tryStartMuxer() {
                if (!muxerStarted && videoTrackIndex >= 0 && audioTrackIndex >= 0) {
                    activeMuxer.start()
                    muxerStarted = true
                    for ((bytes, info) in pendingVideoSamples) {
                        activeMuxer.writeSampleData(videoTrackIndex, ByteBuffer.wrap(bytes), info)
                    }
                    pendingVideoSamples.clear()
                    for ((bytes, info) in pendingAudioSamples) {
                        activeMuxer.writeSampleData(audioTrackIndex, ByteBuffer.wrap(bytes), info)
                    }
                    pendingAudioSamples.clear()
                }
            }

            fun drainVideoEncoder(endOfStream: Boolean) {
                if (endOfStream) videoEncoder.signalEndOfInputStream()
                while (true) {
                    val outIdx = videoEncoder.dequeueOutputBuffer(videoBufferInfo, if (endOfStream) 10_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            videoTrackIndex = activeMuxer.addTrack(videoEncoder.outputFormat)
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val outBuf = videoEncoder.getOutputBuffer(outIdx)
                            if (outBuf != null && videoBufferInfo.size > 0 &&
                                (videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                            ) {
                                outBuf.position(videoBufferInfo.offset)
                                outBuf.limit(videoBufferInfo.offset + videoBufferInfo.size)
                                if (muxerStarted) {
                                    activeMuxer.writeSampleData(videoTrackIndex, outBuf, videoBufferInfo)
                                } else {
                                    val copy = ByteArray(videoBufferInfo.size)
                                    outBuf.get(copy)
                                    val infoCopy = MediaCodec.BufferInfo().apply {
                                        set(0, copy.size, videoBufferInfo.presentationTimeUs, videoBufferInfo.flags)
                                    }
                                    pendingVideoSamples.add(copy to infoCopy)
                                }
                            }
                            videoEncoder.releaseOutputBuffer(outIdx, false)
                            if ((videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            // Encode all audio PCM upfront or interleaved cleanly before/with video
            var audioOffsetBytes = 0
            var audioInputDone = false
            var audioOutputDone = false

            fun pumpAudio(endNow: Boolean) {
                while (!audioOutputDone) {
                    if (!audioInputDone) {
                        val inIdx = audioEncoder.dequeueInputBuffer(2_000)
                        if (inIdx >= 0) {
                            val inBuf = audioEncoder.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                if (audioOffsetBytes >= mixedPcm.size) {
                                    audioEncoder.queueInputBuffer(
                                        inIdx, 0, 0,
                                        (audioOffsetBytes / 4L) * 1_000_000L / sampleRate,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    audioInputDone = true
                                } else {
                                    val chunk = min(inBuf.capacity(), mixedPcm.size - audioOffsetBytes)
                                    inBuf.clear()
                                    inBuf.put(mixedPcm, audioOffsetBytes, chunk)
                                    val ptsUs = (audioOffsetBytes / 4L) * 1_000_000L / sampleRate
                                    audioEncoder.queueInputBuffer(inIdx, 0, chunk, ptsUs, 0)
                                    audioOffsetBytes += chunk
                                }
                            }
                        }
                    }

                    val outIdx = audioEncoder.dequeueOutputBuffer(audioBufferInfo, if (endNow) 5_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endNow) break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            audioTrackIndex = activeMuxer.addTrack(audioEncoder.outputFormat)
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val outBuf = audioEncoder.getOutputBuffer(outIdx)
                            if (outBuf != null && audioBufferInfo.size > 0 &&
                                (audioBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                            ) {
                                outBuf.position(audioBufferInfo.offset)
                                outBuf.limit(audioBufferInfo.offset + audioBufferInfo.size)
                                if (muxerStarted) {
                                    activeMuxer.writeSampleData(audioTrackIndex, outBuf, audioBufferInfo)
                                } else {
                                    val copy = ByteArray(audioBufferInfo.size)
                                    outBuf.get(copy)
                                    val infoCopy = MediaCodec.BufferInfo().apply {
                                        set(0, copy.size, audioBufferInfo.presentationTimeUs, audioBufferInfo.flags)
                                    }
                                    pendingAudioSamples.add(copy to infoCopy)
                                }
                            }
                            audioEncoder.releaseOutputBuffer(outIdx, false)
                            if ((audioBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                audioOutputDone = true
                            }
                        }
                    }
                    if (!endNow && audioTrackIndex >= 0 && muxerStarted) break
                }
            }

            // Prime audio track format first so muxer can start immediately
            while (audioTrackIndex < 0 && !audioOutputDone) {
                currentCoroutineContext().ensureActive()
                pumpAudio(endNow = false)
            }

            frameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(frameBitmap)

            for (frameIdx in 0 until totalFrames) {
                currentCoroutineContext().ensureActive()
                val relTimeMs = (frameIdx * 1000L) / fps
                val projectTimeMs = trimStart + relTimeMs
                val ptsNs = (frameIdx * 1_000_000_000L) / fps

                val bgBmp = videoBgDecoder?.frameAtTimeMs(relTimeMs) ?: staticBgBitmap
                frameRenderer.renderFrame(
                    canvas = canvas,
                    width = width,
                    height = height,
                    project = project,
                    timeMs = projectTimeMs,
                    backgroundBitmap = bgBmp,
                )

                eglSurface.renderBitmapFrame(frameBitmap, ptsNs)
                drainVideoEncoder(endOfStream = false)
                if (!audioOutputDone) pumpAudio(endNow = false)

                if (frameIdx % 4 == 0 || frameIdx == totalFrames - 1) {
                    val pct = 0.12f + 0.82f * ((frameIdx + 1).toFloat() / totalFrames)
                    onProgress(
                        ExportProgressUpdate(
                            progress = pct.coerceIn(0f, 0.95f),
                            stageArabic = "جاري تصيير الإطار ${frameIdx + 1} من $totalFrames",
                            currentFrame = frameIdx + 1,
                            totalFrames = totalFrames,
                        )
                    )
                }
            }

            onProgress(ExportProgressUpdate(0.96f, "جاري إنهاء وحفظ ملف الفيديو..."))
            drainVideoEncoder(endOfStream = true)
            pumpAudio(endNow = true)

            if (muxerStarted) {
                activeMuxer.stop()
            }
            activeMuxer.release()
            muxer = null

            // Save to Gallery + local FileProvider copy
            val safeFileName = "NoorAlDua_${System.currentTimeMillis()}.mp4"
            val exportCopyDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "NoorAlDua")
                .apply { mkdirs() }
            val localShareFile = File(exportCopyDir, safeFileName)
            tempMp4.copyTo(localShareFile, overwrite = true)

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                localShareFile,
            )

            val galleryUri = saveToMediaStoreGallery(tempMp4, safeFileName) ?: shareUri
            val sizeBytes = localShareFile.length()

            val historyItem = ExportHistoryItem(
                id = UUID.randomUUID().toString(),
                projectId = project.id,
                projectName = project.name,
                outputUri = galleryUri.toString(),
                filePath = localShareFile.absolutePath,
                qualityLabel = settings.quality.label,
                aspectRatioLabel = project.aspectRatio.label,
                fps = fps,
                fileSizeBytes = sizeBytes,
                exportedAt = System.currentTimeMillis(),
            )

            onProgress(ExportProgressUpdate(1f, "تم التصدير بنجاح!", totalFrames, totalFrames))
            ExportCompletedResult(
                historyItem = historyItem,
                galleryUri = galleryUri,
                shareUri = shareUri,
            )
        } catch (ce: CancellationException) {
            tempMp4.delete()
            throw ce
        } finally {
            runCatching { videoBgDecoder?.release() }
            runCatching { staticBgBitmap?.recycle() }
            runCatching { frameBitmap?.recycle() }
            runCatching { eglSurface?.release() }
            runCatching { videoEncoder?.stop() }
            runCatching { videoEncoder?.release() }
            runCatching { audioEncoder?.stop() }
            runCatching { audioEncoder?.release() }
            runCatching { muxer?.release() }
            runCatching { tempMp4.delete() }
        }
    }

    private fun saveToMediaStoreGallery(sourceFile: File, displayName: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NoorAlDua")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                resolver.openOutputStream(itemUri)?.use { out ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                itemUri
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun prepareMixedPcm(
        project: ProjectConfig,
        trimStartMs: Long,
        durationMs: Long,
        targetSampleRate: Int,
        targetChannels: Int,
    ): ByteArray {
        val totalSamples = ((durationMs / 1000.0) * targetSampleRate).toInt().coerceAtLeast(targetSampleRate)
        val totalShorts = totalSamples * targetChannels
        val mixBuffer = FloatArray(totalShorts)

        val effectiveMainUri = project.audio.localCachePath
            ?.takeIf { it.isNotBlank() && File(it).exists() && File(it).length() > 1024L }
            ?.let { Uri.fromFile(File(it)) }
            ?: project.audio.audioUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

        if (effectiveMainUri != null) {
            val mainShorts = decodeAudioToStereo44k(
                uri = effectiveMainUri,
                startMs = trimStartMs,
                durationMs = durationMs,
                targetRate = targetSampleRate,
                loop = false,
            )
            val count = min(mixBuffer.size, mainShorts.size)
            val vol = project.audio.mainVolume.coerceIn(0f, 1.5f)
            for (i in 0 until count) {
                mixBuffer[i] += mainShorts[i] * vol
            }
        }

        if (!project.audio.bgMusicUri.isNullOrBlank() && project.audio.bgMusicVolume > 0.01f) {
            val bgShorts = decodeAudioToStereo44k(
                uri = Uri.parse(project.audio.bgMusicUri),
                startMs = 0L,
                durationMs = durationMs,
                targetRate = targetSampleRate,
                loop = true,
            )
            val count = min(mixBuffer.size, bgShorts.size)
            val vol = project.audio.bgMusicVolume.coerceIn(0f, 1.5f)
            for (i in 0 until count) {
                mixBuffer[i] += bgShorts[i] * vol
            }
        }

        // Apply fade-in and fade-out envelope
        val fadeInSamples = ((project.audio.fadeInMs / 1000.0) * targetSampleRate).toInt().coerceAtLeast(0)
        val fadeOutSamples = ((project.audio.fadeOutMs / 1000.0) * targetSampleRate).toInt().coerceAtLeast(0)

        val outBytes = ByteArray(totalShorts * 2)
        val bb = ByteBuffer.wrap(outBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (sampleIdx in 0 until totalSamples) {
            val inGain = if (fadeInSamples > 0 && sampleIdx < fadeInSamples) {
                sampleIdx.toFloat() / fadeInSamples
            } else 1f
            val rem = totalSamples - 1 - sampleIdx
            val outGain = if (fadeOutSamples > 0 && rem < fadeOutSamples) {
                rem.toFloat() / fadeOutSamples
            } else 1f
            val env = (inGain * outGain).coerceIn(0f, 1f)

            for (ch in 0 until targetChannels) {
                val raw = (mixBuffer[sampleIdx * targetChannels + ch] * env)
                    .roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
                bb.putShort(raw)
            }
        }
        return outBytes
    }

    private fun decodeAudioToStereo44k(
        uri: Uri,
        startMs: Long,
        durationMs: Long,
        targetRate: Int,
        loop: Boolean,
    ): ShortArray {
        val targetSamples = ((durationMs / 1000.0) * targetRate).toInt().coerceAtLeast(1)
        val out = ShortArray(targetSamples * 2)
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var trackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                if ((fmt.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) {
                    trackIdx = i
                    format = fmt
                    break
                }
            }
            if (trackIdx < 0 || format == null) return out

            extractor.selectTrack(trackIdx)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return out
            var srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else targetRate
            var srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 2

            if (startMs > 0L) {
                extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val rawPcmStream = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val endUs = (startMs + durationMs + 500L) * 1000L

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        if (buf != null) {
                            val size = extractor.readSampleData(buf, 0)
                            val pts = extractor.sampleTime
                            if (size < 0 || (!loop && pts > endUs)) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 5_000)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val outFmt = codec.outputFormat
                    if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        srcRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0 && info.presentationTimeUs >= startMs * 1000L - 50_000L) {
                        val chunk = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(chunk)
                        rawPcmStream.write(chunk)
                        if (rawPcmStream.size() > targetSamples * 4 * (srcRate.toFloat() / targetRate + 1f)) {
                            inputDone = true
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }

            val rawBytes = rawPcmStream.toByteArray()
            val totalSrcShorts = rawBytes.size / 2
            val srcFrames = (totalSrcShorts / srcChannels.coerceAtLeast(1)).coerceAtLeast(1)
            val sb = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()

            for (i in 0 until targetSamples) {
                val mappedSrc = ((i.toLong() * srcRate) / targetRate).toInt()
                val frame = if (loop) mappedSrc % srcFrames else mappedSrc
                if (frame >= srcFrames) break
                val baseIdx = frame * srcChannels
                val left = sb.get(baseIdx.coerceIn(0, totalSrcShorts - 1))
                val right = if (srcChannels >= 2) {
                    sb.get((baseIdx + 1).coerceIn(0, totalSrcShorts - 1))
                } else {
                    left
                }
                out[i * 2] = left
                out[i * 2 + 1] = right
            }
        } catch (_: Throwable) {
            // Return silence if audio cannot be decoded
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
        return out
    }
}

/**
 * Provides video background frames sequentially (looping seamlessly when needed)
 * using MediaMetadataRetriever with frame caching for stable memory & zero frame drops.
 */
private class SequentialVideoBackgroundDecoder(
    context: Context,
    uri: Uri,
    private val targetW: Int,
    private val targetH: Int,
) {
    private val retriever = MediaMetadataRetriever()
    private val videoDurationMs: Long
    private var lastDecodedBucket = -1L
    private var cachedFrame: Bitmap? = null

    init {
        retriever.setDataSource(context, uri)
        val rawDur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        videoDurationMs = (rawDur?.toLongOrNull() ?: 10_000L).coerceAtLeast(1_000L)
    }

    fun frameAtTimeMs(timeMs: Long): Bitmap? {
        val loopedMs = timeMs % videoDurationMs
        // Quantize to ~33ms buckets (30fps) so 60fps export doesn't double-decode identical source frames
        val bucket = loopedMs / 33L
        if (bucket == lastDecodedBucket && cachedFrame != null) {
            return cachedFrame
        }
        val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            retriever.getScaledFrameAtTime(
                loopedMs * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST,
                targetW.coerceAtMost(1080),
                targetH.coerceAtMost(1920),
            )
        } else {
            retriever.getFrameAtTime(loopedMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
        }
        if (frame != null) {
            cachedFrame?.recycle()
            cachedFrame = frame
            lastDecodedBucket = bucket
        }
        return cachedFrame
    }

    fun release() {
        cachedFrame?.recycle()
        cachedFrame = null
        runCatching { retriever.release() }
    }
}
