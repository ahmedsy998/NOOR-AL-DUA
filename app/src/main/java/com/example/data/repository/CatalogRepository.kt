package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.CatalogDao
import com.example.data.local.CatalogRecordingEntity
import com.example.data.local.DuaDao
import com.example.data.local.ReciterDao
import com.example.data.local.SeedData
import com.example.data.remote.CatalogApiClient
import com.example.data.remote.CatalogRefreshResult
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.OnlineAudioRecording
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.SyncSegment
import com.example.media.AudioAlignmentEngine
import com.example.media.AudioWaveformExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

class CatalogRepository(
    private val context: Context,
    private val catalogDao: CatalogDao,
    private val duaDao: DuaDao,
    private val reciterDao: ReciterDao,
    private val apiClient: CatalogApiClient,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val allAvailableRecordings: Flow<List<OnlineAudioRecording>> =
        catalogDao.observeAllAvailable().map { list -> list.map { it.toDomain() } }

    val downloadedRecordings: Flow<List<OnlineAudioRecording>> =
        catalogDao.observeDownloaded().map { list -> list.map { it.toDomain() } }

    fun observeRecordingsForDua(duaId: String): Flow<List<OnlineAudioRecording>> =
        catalogDao.observeForDua(duaId).map { list -> list.map { it.toDomain() } }

    fun observeRecordingsForReciter(reciterId: String): Flow<List<OnlineAudioRecording>> =
        catalogDao.observeForReciter(reciterId).map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: String): OnlineAudioRecording? = catalogDao.getById(id)?.toDomain()

    suspend fun getByDuaAndReciter(duaId: String, reciterId: String): OnlineAudioRecording? =
        catalogDao.getByDuaAndReciter(duaId, reciterId)?.toDomain()

    suspend fun ensureSeeded() {
        val duas = duaDao.getAllOnce().ifEmpty {
            SeedData.initialDuas().also { duaDao.insertAllIgnore(it) }
        }
        val reciters = reciterDao.getAllOnce().ifEmpty {
            SeedData.initialReciters().also { reciterDao.insertAllIgnore(it) }
        }
        if (catalogDao.count() == 0) {
            catalogDao.insertAllIgnore(SeedData.initialCatalogRecordings(duas, reciters))
        }
    }

    /**
     * Dynamically refreshes the cloud catalog from HisnAlMuslim API + AlQuran.cloud editions.
     * Returns failure with clear error message if offline/unavailable (never invents fake recordings).
     */
    suspend fun refreshOnlineCatalog(): Result<CatalogRefreshResult> = withContext(Dispatchers.IO) {
        runCatching {
            val verifiedEditions = runCatching {
                apiClient.fetchVerifiedAlQuranArabicEditions()
            }.getOrDefault(emptySet())

            val (hisnDuas, hisnRecordings) = apiClient.fetchHisnAlMuslimCatalog(maxChapters = 30)
            if (hisnDuas.isNotEmpty()) {
                duaDao.insertAllIgnore(hisnDuas)
            }
            if (hisnRecordings.isNotEmpty()) {
                catalogDao.insertAllIgnore(hisnRecordings)
            }

            // Re-sync Quranic recordings for any reciters whose Islamic Network edition is verified active
            val now = System.currentTimeMillis()
            if (verifiedEditions.isNotEmpty()) {
                val reciters = reciterDao.getAllOnce()
                val inactiveEditions = reciters
                    .filter { !it.islamicNetworkEdition.isNullOrBlank() && it.islamicNetworkEdition !in verifiedEditions }
                    .map { it.id }
                    .toSet()
                if (inactiveEditions.isNotEmpty()) {
                    val existing = catalogDao.getAllCountAndVerify(inactiveEditions, now)
                    existing
                }
            }

            CatalogRefreshResult(
                syncedDuasCount = hisnDuas.size,
                syncedRecordingsCount = hisnRecordings.size,
                verifiedEditionsCount = verifiedEditions.size,
            )
        }
    }

    private suspend fun CatalogDao.getAllCountAndVerify(inactiveReciterIds: Set<String>, now: Long) {
        for (recId in inactiveReciterIds) {
            val list = getByReciterOnce(recId)
            for (item in list) {
                if (item.localFilePath.isNullOrBlank() && item.streamUrl.contains("cdn.islamic.network")) {
                    val (ok, _) = apiClient.verifyUrlAccessible(item.streamUrl)
                    updateAvailability(
                        id = item.id,
                        statusId = if (ok) AvailabilityStatus.AVAILABLE.id else AvailabilityStatus.UNAVAILABLE.id,
                        checkedAt = now,
                    )
                }
            }
        }
    }

    /**
     * Loads or computes independent synchronization metadata for a specific (dua, reciter) recording:
     * 1. If local file exists, ensures real duration/waveform + energy-aligned or Quran.com word segments.
     * 2. If Quran.com word timestamps are available online, fetches exact word spans and slices them.
     */
    suspend fun ensureRecordingSyncPrepared(recordingId: String): OnlineAudioRecording? = withContext(Dispatchers.IO) {
        val entity = catalogDao.getById(recordingId) ?: return@withContext null
        val dua = duaDao.getById(entity.duaId) ?: return@withContext entity.toDomain()
        val reciter = reciterDao.getById(entity.reciterId)

        var currentDuration = entity.durationMs
        var currentPeaks = runCatching {
            json.decodeFromString(ListSerializer(Float.serializer()), entity.waveformJson)
        }.getOrDefault(emptyList())
        var currentSegments = runCatching {
            json.decodeFromString(ListSerializer(SyncSegment.serializer()), entity.syncMetadataJson)
        }.getOrDefault(emptyList())
        var hasVerifiedWords = entity.hasVerifiedWordTimestamps

        val localFile = entity.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 1024L }
        if (localFile != null && (currentPeaks.isEmpty() || currentDuration <= 1_000L)) {
            val analysis = AudioWaveformExtractor.analyzeAudio(context, Uri.fromFile(localFile))
            currentDuration = analysis.durationMs.coerceAtLeast(1_500L)
            currentPeaks = analysis.peaks
        }

        // Try exact Quran.com word timestamps if Quranic dua & not yet fetched
        if (!hasVerifiedWords && dua.surahNumber != null && dua.ayahNumber != null && reciter?.quranComReciterId != null) {
            val spans = apiClient.fetchQuranComWordSpans(
                quranComReciterId = reciter.quranComReciterId,
                surah = dua.surahNumber,
                ayah = dua.ayahNumber,
            )
            if (spans.isNotEmpty()) {
                hasVerifiedWords = true
                val maxEnd = (spans.maxOf { it.second } - spans.minOf { it.first }).coerceAtLeast(1_500L)
                if (localFile == null && maxEnd > 1_000L) {
                    currentDuration = maxEnd
                }
                currentSegments = SegmentationUtils.buildSegmentsFromQuranWordTimings(
                    duaText = dua.text,
                    wordSpansZeroBased = spans,
                    fallbackDurationMs = currentDuration.coerceAtLeast(maxEnd),
                )
            }
        }

        // Fallback to local PCM pause/energy forced alignment if local file is available and no verified timestamps
        if (!hasVerifiedWords && localFile != null && (currentSegments.isEmpty() || currentSegments.all { it.words.isEmpty() })) {
            currentSegments = AudioAlignmentEngine.alignRecordingFromLocalFile(
                context = context,
                localFile = localFile,
                duaText = dua.text,
                durationMs = currentDuration.coerceAtLeast(2_000L),
            )
        }

        if (currentSegments.isEmpty()) {
            val est = currentDuration.coerceAtLeast(SeedData.estimateDurationMs(dua.text))
            currentDuration = est
            currentSegments = SegmentationUtils.segmentDuaText(dua.text, est)
        }

        catalogDao.updateAudioAnalysisAndSync(
            id = entity.id,
            durationMs = currentDuration,
            waveformJson = json.encodeToString(ListSerializer(Float.serializer()), currentPeaks),
            syncMetadataJson = json.encodeToString(ListSerializer(SyncSegment.serializer()), currentSegments),
            hasVerifiedWords = hasVerifiedWords,
        )

        catalogDao.getById(entity.id)?.toDomain()
    }

    private fun CatalogRecordingEntity.toDomain(): OnlineAudioRecording {
        val peaks = runCatching {
            json.decodeFromString(ListSerializer(Float.serializer()), waveformJson)
        }.getOrDefault(emptyList())
        val segments = runCatching {
            json.decodeFromString(ListSerializer(SyncSegment.serializer()), syncMetadataJson)
        }.getOrDefault(emptyList())

        return OnlineAudioRecording(
            id = id,
            duaId = duaId,
            reciterId = reciterId,
            reciterName = reciterName,
            reciterImageUrl = reciterImageUrl,
            duaTitle = duaTitle,
            duaCategoryId = duaCategoryId,
            streamUrl = streamUrl,
            downloadUrl = downloadUrl,
            durationMs = durationMs,
            audioFormat = audioFormat,
            fileSizeBytes = fileSizeBytes,
            language = language,
            licenseInfo = licenseInfo,
            providerName = providerName,
            availabilityStatusId = availabilityStatusId,
            downloadStatusId = downloadStatusId,
            downloadedBytes = downloadedBytes,
            localFilePath = localFilePath,
            waveformPeaks = peaks,
            syncSegments = segments,
            hasVerifiedWordTimestamps = hasVerifiedWordTimestamps,
            lastCheckedAt = lastCheckedAt,
        )
    }
}
