package com.example.media

import android.content.Context
import android.net.Uri
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.CatalogDao
import com.example.data.local.DuaDao
import com.example.data.local.ReciterDao
import com.example.data.remote.CatalogApiClient
import com.example.domain.model.DownloadStatus
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.SyncSegment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class AudioDownloadManager(
    private val context: Context,
    private val catalogDao: CatalogDao,
    private val duaDao: DuaDao,
    private val reciterDao: ReciterDao,
    private val apiClient: CatalogApiClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun cacheDir(): File = File(context.filesDir, AudioDownloadWorker.CACHE_FOLDER_NAME).apply { mkdirs() }

    private fun workName(recordingId: String) = "noor_audio_dl_$recordingId"

    fun enqueueDownload(recordingId: String) {
        scope.launch {
            val rec = catalogDao.getById(recordingId) ?: return@launch
            if (rec.downloadStatusId == DownloadStatus.COMPLETED.id &&
                !rec.localFilePath.isNullOrBlank() &&
                File(rec.localFilePath).exists()
            ) {
                return@launch
            }
            catalogDao.updateDownloadState(
                id = recordingId,
                statusId = DownloadStatus.QUEUED.id,
                downloadedBytes = rec.downloadedBytes,
                totalBytes = rec.fileSizeBytes,
                localFilePath = null,
            )
            val request = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
                .setInputData(workDataOf(AudioDownloadWorker.KEY_RECORDING_ID to recordingId))
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .addTag("noor_audio_downloads")
                .build()

            workManager.enqueueUniqueWork(
                workName(recordingId),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    fun downloadCategory(categoryId: String) {
        scope.launch {
            val list = catalogDao.getByCategoryOnce(categoryId)
            list.filter { it.downloadStatusId != DownloadStatus.COMPLETED.id }
                .forEach { enqueueDownload(it.id) }
        }
    }

    fun downloadReciter(reciterId: String) {
        scope.launch {
            val list = catalogDao.getByReciterOnce(reciterId)
            list.filter { it.downloadStatusId != DownloadStatus.COMPLETED.id }
                .forEach { enqueueDownload(it.id) }
        }
    }

    fun pauseDownload(recordingId: String) {
        workManager.cancelUniqueWork(workName(recordingId))
        scope.launch {
            val partFile = File(cacheDir(), "$recordingId.part")
            val bytes = if (partFile.exists()) partFile.length() else 0L
            val rec = catalogDao.getById(recordingId)
            catalogDao.updateDownloadState(
                id = recordingId,
                statusId = DownloadStatus.PAUSED.id,
                downloadedBytes = bytes,
                totalBytes = rec?.fileSizeBytes ?: 0L,
                localFilePath = null,
            )
        }
    }

    fun resumeDownload(recordingId: String) {
        enqueueDownload(recordingId)
    }

    fun retryDownload(recordingId: String) {
        enqueueDownload(recordingId)
    }

    fun cancelDownload(recordingId: String) {
        workManager.cancelUniqueWork(workName(recordingId))
        scope.launch {
            File(cacheDir(), "$recordingId.part").delete()
            val rec = catalogDao.getById(recordingId)
            rec?.localFilePath?.let { File(it).delete() }
            catalogDao.clearDownloadRecord(recordingId)
        }
    }

    fun deleteDownloadedAudio(recordingId: String) {
        workManager.cancelUniqueWork(workName(recordingId))
        scope.launch {
            val rec = catalogDao.getById(recordingId)
            rec?.localFilePath?.let { File(it).delete() }
            File(cacheDir(), "$recordingId.part").delete()
            catalogDao.clearDownloadRecord(recordingId)
        }
    }

    suspend fun clearAllDownloadedAudio() = withContext(Dispatchers.IO) {
        workManager.cancelAllWorkByTag("noor_audio_downloads")
        cacheDir().listFiles()?.forEach { it.deleteRecursively() }
        catalogDao.clearAllDownloads()
    }

    fun totalAudioCacheBytes(): Long {
        val dir = cacheDir()
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    /**
     * Ensures an online recording is cached locally in private storage before H.264/AAC MP4 export.
     */
    suspend fun ensureLocalFileForExport(recordingId: String): File = withContext(Dispatchers.IO) {
        val rec = catalogDao.getById(recordingId)
            ?: throw IllegalStateException("التسجيل الصوتي غير موجود في المكتبة")
        val existingPath = rec.localFilePath
        if (!existingPath.isNullOrBlank()) {
            val existingFile = File(existingPath)
            if (existingFile.exists() && existingFile.length() > 1024L) {
                return@withContext existingFile
            }
        }

        val dir = cacheDir()
        val ext = rec.audioFormat.ifBlank { "mp3" }
        val finalFile = File(dir, "$recordingId.$ext")
        if (finalFile.exists() && finalFile.length() > 1024L) {
            return@withContext finalFile
        }

        val partFile = File(dir, "$recordingId.part")
        val req = Request.Builder().url(rec.downloadUrl).build()
        apiClient.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("تعذر تنزيل الصوت للتصدير (${resp.code}). تحقق من الاتصال بالإنترنت.")
            }
            val body = resp.body ?: throw IllegalStateException("ملف الصوت غير متاح على الخادم")
            body.byteStream().use { input ->
                FileOutputStream(partFile, false).use { out ->
                    input.copyTo(out)
                }
            }
        }
        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
        }

        val analysis = AudioWaveformExtractor.analyzeAudio(context, Uri.fromFile(finalFile))
        val dua = duaDao.getById(rec.duaId)
        val reciter = reciterDao.getById(rec.reciterId)
        val dur = analysis.durationMs.coerceAtLeast(1_500L)
        var verifiedWords = false
        val segments: List<SyncSegment> = if (
            dua != null && dua.surahNumber != null && dua.ayahNumber != null && reciter?.quranComReciterId != null
        ) {
            val spans = apiClient.fetchQuranComWordSpans(reciter.quranComReciterId, dua.surahNumber, dua.ayahNumber)
            if (spans.isNotEmpty()) {
                verifiedWords = true
                SegmentationUtils.buildSegmentsFromQuranWordTimings(dua.text, spans, dur)
            } else {
                AudioAlignmentEngine.alignRecordingFromLocalFile(context, finalFile, dua.text, dur)
            }
        } else if (dua != null) {
            AudioAlignmentEngine.alignRecordingFromLocalFile(context, finalFile, dua.text, dur)
        } else emptyList()

        val size = finalFile.length()
        catalogDao.updateDownloadState(
            id = recordingId,
            statusId = DownloadStatus.COMPLETED.id,
            downloadedBytes = size,
            totalBytes = size,
            localFilePath = finalFile.absolutePath,
        )
        catalogDao.updateAudioAnalysisAndSync(
            id = recordingId,
            durationMs = dur,
            waveformJson = json.encodeToString(ListSerializer(Float.serializer()), analysis.peaks),
            syncMetadataJson = json.encodeToString(ListSerializer(SyncSegment.serializer()), segments),
            hasVerifiedWords = verifiedWords,
        )
        finalFile
    }
}
