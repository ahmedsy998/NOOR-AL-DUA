package com.example.media

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.NoorDatabase
import com.example.data.remote.CatalogApiClient
import com.example.domain.model.DownloadStatus
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.SyncSegment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class AudioDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val recordingId = inputData.getString(KEY_RECORDING_ID)
            ?: return@withContext Result.failure()

        val db = NoorDatabase.getInstance(applicationContext)
        val catalogDao = db.catalogDao()
        val duaDao = db.duaDao()
        val reciterDao = db.reciterDao()
        val apiClient = CatalogApiClient()

        val recording = catalogDao.getById(recordingId) ?: return@withContext Result.failure()
        val cacheDir = File(applicationContext.filesDir, CACHE_FOLDER_NAME).apply { mkdirs() }
        val ext = recording.audioFormat.ifBlank { "mp3" }
        val finalFile = File(cacheDir, "$recordingId.$ext")
        val partFile = File(cacheDir, "$recordingId.part")

        if (finalFile.exists() && finalFile.length() > 1024L) {
            finalizeCachedFile(recordingId, finalFile, recording.duaId, recording.reciterId, db, apiClient)
            return@withContext Result.success()
        }

        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        catalogDao.updateDownloadState(
            id = recordingId,
            statusId = DownloadStatus.DOWNLOADING.id,
            downloadedBytes = existingBytes,
            totalBytes = recording.fileSizeBytes,
            localFilePath = null,
        )

        try {
            val reqBuilder = Request.Builder().url(recording.downloadUrl)
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }
            apiClient.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 416) {
                    // Range invalid or file complete; restart cleanly
                    partFile.delete()
                    return@withContext Result.retry()
                }
                if (!resp.isSuccessful) {
                    catalogDao.updateDownloadState(
                        id = recordingId,
                        statusId = DownloadStatus.FAILED.id,
                        downloadedBytes = existingBytes,
                        totalBytes = recording.fileSizeBytes,
                        localFilePath = null,
                    )
                    return@withContext Result.failure()
                }

                val isPartial = resp.code == 206
                val body = resp.body ?: throw IllegalStateException("استجابة فارغة")
                val contentLength = body.contentLength().coerceAtLeast(0L)
                val totalBytes = if (isPartial && contentLength > 0L) {
                    existingBytes + contentLength
                } else if (contentLength > 0L) {
                    contentLength
                } else {
                    recording.fileSizeBytes
                }

                var currentDownloaded = if (isPartial) existingBytes else 0L
                val buffer = ByteArray(8192)
                var lastEmitTime = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile, isPartial).use { output ->
                        while (true) {
                            if (isStopped) {
                                catalogDao.updateDownloadState(
                                    id = recordingId,
                                    statusId = DownloadStatus.PAUSED.id,
                                    downloadedBytes = currentDownloaded,
                                    totalBytes = totalBytes,
                                    localFilePath = null,
                                )
                                return@withContext Result.failure()
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            currentDownloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 250L) {
                                lastEmitTime = now
                                catalogDao.updateDownloadState(
                                    id = recordingId,
                                    statusId = DownloadStatus.DOWNLOADING.id,
                                    downloadedBytes = currentDownloaded,
                                    totalBytes = totalBytes,
                                    localFilePath = null,
                                )
                            }
                        }
                    }
                }

                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }

                val finalSize = finalFile.length()
                catalogDao.updateDownloadState(
                    id = recordingId,
                    statusId = DownloadStatus.COMPLETED.id,
                    downloadedBytes = finalSize,
                    totalBytes = finalSize,
                    localFilePath = finalFile.absolutePath,
                )

                finalizeCachedFile(recordingId, finalFile, recording.duaId, recording.reciterId, db, apiClient)
                Result.success()
            }
        } catch (ce: CancellationException) {
            val latest = catalogDao.getById(recordingId)
            if (latest?.downloadStatusId != DownloadStatus.NOT_DOWNLOADED.id) {
                catalogDao.updateDownloadState(
                    id = recordingId,
                    statusId = DownloadStatus.PAUSED.id,
                    downloadedBytes = if (partFile.exists()) partFile.length() else 0L,
                    totalBytes = recording.fileSizeBytes,
                    localFilePath = null,
                )
            }
            throw ce
        } catch (_: Throwable) {
            catalogDao.updateDownloadState(
                id = recordingId,
                statusId = DownloadStatus.FAILED.id,
                downloadedBytes = if (partFile.exists()) partFile.length() else 0L,
                totalBytes = recording.fileSizeBytes,
                localFilePath = null,
            )
            Result.failure()
        }
    }

    private suspend fun finalizeCachedFile(
        recordingId: String,
        localFile: File,
        duaId: String,
        reciterId: String,
        db: NoorDatabase,
        apiClient: CatalogApiClient,
    ) {
        val dua = db.duaDao().getById(duaId)
        val reciter = db.reciterDao().getById(reciterId)
        val analysis = AudioWaveformExtractor.analyzeAudio(applicationContext, Uri.fromFile(localFile))
        val realDuration = analysis.durationMs.coerceAtLeast(1_500L)

        var hasVerifiedWords = false
        val segments: List<SyncSegment> = if (
            dua != null && dua.surahNumber != null && dua.ayahNumber != null && reciter?.quranComReciterId != null
        ) {
            val spans = apiClient.fetchQuranComWordSpans(
                quranComReciterId = reciter.quranComReciterId,
                surah = dua.surahNumber,
                ayah = dua.ayahNumber,
            )
            if (spans.isNotEmpty()) {
                hasVerifiedWords = true
                SegmentationUtils.buildSegmentsFromQuranWordTimings(dua.text, spans, realDuration)
            } else {
                AudioAlignmentEngine.alignRecordingFromLocalFile(
                    context = applicationContext,
                    localFile = localFile,
                    duaText = dua.text,
                    durationMs = realDuration,
                )
            }
        } else if (dua != null) {
            AudioAlignmentEngine.alignRecordingFromLocalFile(
                context = applicationContext,
                localFile = localFile,
                duaText = dua.text,
                durationMs = realDuration,
            )
        } else {
            emptyList()
        }

        val finalSize = localFile.length()
        db.catalogDao().updateDownloadState(
            id = recordingId,
            statusId = DownloadStatus.COMPLETED.id,
            downloadedBytes = finalSize,
            totalBytes = finalSize,
            localFilePath = localFile.absolutePath,
        )
        db.catalogDao().updateAudioAnalysisAndSync(
            id = recordingId,
            durationMs = realDuration,
            waveformJson = json.encodeToString(ListSerializer(Float.serializer()), analysis.peaks),
            syncMetadataJson = json.encodeToString(ListSerializer(SyncSegment.serializer()), segments),
            hasVerifiedWords = hasVerifiedWords,
        )
    }

    companion object {
        const val KEY_RECORDING_ID = "recording_id"
        const val CACHE_FOLDER_NAME = "audio_cache"
    }
}
