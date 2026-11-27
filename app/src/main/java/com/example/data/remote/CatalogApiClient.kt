package com.example.data.remote

import com.example.data.local.CatalogRecordingEntity
import com.example.data.local.DuaEntity
import com.example.data.local.SeedData
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.DownloadStatus
import com.example.domain.model.DuaCategory
import com.example.domain.model.DuaSourceType
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.SyncSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CatalogRefreshResult(
    val syncedDuasCount: Int,
    val syncedRecordingsCount: Int,
    val verifiedEditionsCount: Int,
)

class CatalogApiClient(
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun verifyUrlAccessible(url: String): Pair<Boolean, Long> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(url).head().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val len = resp.header("Content-Length")?.toLongOrNull() ?: 0L
                    true to len
                } else {
                    false to 0L
                }
            }
        }.getOrElse { false to 0L }
    }

    /**
     * Fetches exact word-level timestamps ([startMs, endMs] pairs per word) from Quran.com API v4
     * for a given Quran.com reciter ID and (surah, ayah).
     */
    suspend fun fetchQuranComWordSpans(
        quranComReciterId: Int,
        surah: Int,
        ayah: Int,
    ): List<Pair<Long, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.quran.com/api/v4/chapter_recitations/$quranComReciterId/$surah?segments=true"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            } ?: return@runCatching emptyList()

            parseQuranComTimestamps(body, surah, ayah)
        }.getOrElse { emptyList() }
    }

    /**
     * Pure JSON parser exposed for deterministic unit testing.
     */
    fun parseQuranComTimestamps(jsonBody: String, surah: Int, ayah: Int): List<Pair<Long, Long>> {
        val root = runCatching { json.parseToJsonElement(jsonBody).jsonObject }.getOrNull() ?: return emptyList()
        val audioFile = root["audio_file"]?.jsonObject ?: return emptyList()
        val timestamps = audioFile["timestamps"]?.jsonArray ?: return emptyList()
        val targetKey = "$surah:$ayah"

        for (entryEl in timestamps) {
            val entry = runCatching { entryEl.jsonObject }.getOrNull() ?: continue
            if (entry["verse_key"]?.jsonPrimitive?.contentOrNull == targetKey) {
                val segs = entry["segments"]?.jsonArray ?: return emptyList()
                val spans = mutableListOf<Pair<Long, Long>>()
                for (tupleEl in segs) {
                    val tuple = runCatching { tupleEl.jsonArray }.getOrNull() ?: continue
                    if (tuple.size >= 3) {
                        val s = tuple[1].jsonPrimitive.longOrNull ?: -1L
                        val e = tuple[2].jsonPrimitive.longOrNull ?: -1L
                        if (s >= 0L && e > s) {
                            spans += s to e
                        }
                    }
                }
                return spans
            }
        }
        return emptyList()
    }

    /**
     * Fetches live Arabic audio editions from AlQuran.cloud to verify active CDN editions.
     */
    suspend fun fetchVerifiedAlQuranArabicEditions(): Set<String> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://api.alquran.cloud/v1/edition/format/audio")
            .header("Accept", "application/json")
            .build()
        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("تعذر الاتصال بمزود التلاوات (${resp.code})")
            resp.body?.string() ?: throw IllegalStateException("استجابة فارغة من الخادم")
        }
        val root = JSONObject(body)
        val data = root.optJSONArray("data") ?: return@withContext emptySet()
        val editions = mutableSetOf<String>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            if (item.optString("language") == "ar") {
                val id = item.optString("identifier")
                if (id.isNotBlank()) editions += id
            }
        }
        editions
    }

    /**
     * Fetches authentic Prophetic Adhkar & Duas + verified MP3 audio URLs from Hisn al-Muslim JSON API.
     */
    suspend fun fetchHisnAlMuslimCatalog(maxChapters: Int = 28): Pair<List<DuaEntity>, List<CatalogRecordingEntity>> =
        withContext(Dispatchers.IO) {
            val indexReq = Request.Builder()
                .url("https://www.hisnmuslim.com/api/ar/husn_ar.json")
                .header("Accept", "application/json")
                .build()
            val indexBody = httpClient.newCall(indexReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("تعذر الوصول إلى مصدر حصن المسلم (${resp.code})")
                resp.body?.string() ?: throw IllegalStateException("بيانات حصن المسلم فارغة")
            }

            val root = JSONObject(indexBody)
            val chaptersArray = root.optJSONArray("العربية")
                ?: root.keys().asSequence().mapNotNull { root.optJSONArray(it) }.firstOrNull()
                ?: JSONArray()

            val duasOut = mutableListOf<DuaEntity>()
            val recordingsOut = mutableListOf<CatalogRecordingEntity>()
            var countChapters = 0

            for (i in 0 until chaptersArray.length()) {
                if (countChapters >= maxChapters) break
                val chObj = chaptersArray.optJSONObject(i) ?: continue
                val chapterId = chObj.optInt("ID", -1)
                val chapterTitle = chObj.optString("TITLE").trim()
                val chapterAudio = normalizeHttpsUrl(chObj.optString("AUDIO_URL"))
                val chapterJsonUrl = normalizeHttpsUrl(chObj.optString("TEXT"))
                if (chapterId <= 0 || chapterTitle.isBlank()) continue

                val category = mapHisnChapterToCategory(chapterTitle, chapterId)

                // Add chapter-level MP3 if chapter URL is valid or inspect individual items inside chapter JSON
                if (chapterJsonUrl.isNotBlank()) {
                    val itemsFetched = runCatching {
                        fetchHisnChapterItems(chapterId, chapterTitle, chapterJsonUrl, category)
                    }.getOrNull()
                    if (itemsFetched != null && itemsFetched.first.isNotEmpty()) {
                        duasOut += itemsFetched.first
                        recordingsOut += itemsFetched.second
                        countChapters++
                        continue
                    }
                }

                // Fallback: chapter entry itself if chapter audio is present
                if (chapterAudio.isNotBlank()) {
                    val duaId = "hisn_ch_$chapterId"
                    duasOut += DuaEntity(
                        id = duaId,
                        title = chapterTitle,
                        text = chapterTitle,
                        categoryId = category.id,
                        source = "حصن المسلم - باب $chapterTitle",
                        sourceTypeId = DuaSourceType.HISN_AL_MUSLIM.id,
                        hisnChapterId = chapterId,
                        createdAt = System.currentTimeMillis() - chapterId * 100L,
                    )
                    val estDur = 22_000L
                    recordingsOut += CatalogRecordingEntity(
                        id = "${duaId}__reciter_durayhim",
                        duaId = duaId,
                        reciterId = "reciter_durayhim",
                        reciterName = "حمد الدريهم",
                        duaTitle = chapterTitle,
                        duaCategoryId = category.id,
                        streamUrl = chapterAudio,
                        downloadUrl = chapterAudio,
                        durationMs = estDur,
                        audioFormat = "mp3",
                        licenseInfo = "حصن المسلم - مكتبة صوتية مجانية معتمدة",
                        providerName = "HisnAlMuslim.com",
                        availabilityStatusId = AvailabilityStatus.AVAILABLE.id,
                        downloadStatusId = DownloadStatus.NOT_DOWNLOADED.id,
                        syncMetadataJson = "[]",
                        lastCheckedAt = System.currentTimeMillis(),
                    )
                    countChapters++
                }
            }

            duasOut to recordingsOut
        }

    private fun fetchHisnChapterItems(
        chapterId: Int,
        chapterTitle: String,
        chapterJsonUrl: String,
        category: DuaCategory,
    ): Pair<List<DuaEntity>, List<CatalogRecordingEntity>> {
        val req = Request.Builder().url(chapterJsonUrl).header("Accept", "application/json").build()
        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList<DuaEntity>() to emptyList()
            resp.body?.string()
        } ?: return emptyList<DuaEntity>() to emptyList()

        val root = JSONObject(body)
        val itemsArr = root.optJSONArray(chapterTitle)
            ?: root.keys().asSequence().mapNotNull { root.optJSONArray(it) }.firstOrNull()
            ?: return emptyList<DuaEntity>() to emptyList()

        val duas = mutableListOf<DuaEntity>()
        val recs = mutableListOf<CatalogRecordingEntity>()

        for (j in 0 until itemsArr.length().coerceAtMost(4)) {
            val item = itemsArr.optJSONObject(j) ?: continue
            val itemId = item.optInt("ID", -1)
            val text = item.optString("ARABIC_TEXT").trim()
            val audioUrl = normalizeHttpsUrl(item.optString("AUDIO"))
            if (text.isBlank()) continue

            val duaId = "hisn_${chapterId}_${if (itemId > 0) itemId else j + 1}"
            val itemTitle = if (itemsArr.length() == 1) chapterTitle else "$chapterTitle (${j + 1})"
            val estDur = SeedData.estimateDurationMs(text)
            val segments = SegmentationUtils.segmentDuaText(text, estDur)

            duas += DuaEntity(
                id = duaId,
                title = itemTitle,
                text = text,
                categoryId = category.id,
                source = "حصن المسلم - $chapterTitle",
                sourceTypeId = DuaSourceType.HISN_AL_MUSLIM.id,
                hisnChapterId = chapterId,
                createdAt = System.currentTimeMillis() - (chapterId * 100L + j),
            )

            if (audioUrl.isNotBlank()) {
                recs += CatalogRecordingEntity(
                    id = "${duaId}__reciter_durayhim",
                    duaId = duaId,
                    reciterId = "reciter_durayhim",
                    reciterName = "حمد الدريهم",
                    duaTitle = itemTitle,
                    duaCategoryId = category.id,
                    streamUrl = audioUrl,
                    downloadUrl = audioUrl,
                    durationMs = estDur,
                    audioFormat = "mp3",
                    licenseInfo = "حصن المسلم - مكتبة صوتية معتمدة",
                    providerName = "HisnAlMuslim.com",
                    availabilityStatusId = AvailabilityStatus.AVAILABLE.id,
                    downloadStatusId = DownloadStatus.NOT_DOWNLOADED.id,
                    syncMetadataJson = json.encodeToString(ListSerializer(SyncSegment.serializer()), segments),
                    lastCheckedAt = System.currentTimeMillis(),
                )
            }
        }
        return duas to recs
    }

    private fun normalizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://")) {
            "https://" + trimmed.removePrefix("http://")
        } else {
            trimmed
        }
    }

    fun mapHisnChapterToCategory(title: String, chapterId: Int): DuaCategory {
        return when {
            title.contains("الصباح") || chapterId == 27 -> DuaCategory.MORNING
            title.contains("المساء") || chapterId == 28 -> DuaCategory.EVENING
            title.contains("السفر") || title.contains("الركوب") || chapterId in 92..101 -> DuaCategory.TRAVEL
            title.contains("المريض") || title.contains("المرض") || title.contains("وجع") || chapterId in 47..49 -> DuaCategory.HEALING
            title.contains("الكرب") || title.contains("الهم") || title.contains("الحزن") || chapterId in 34..35 -> DuaCategory.WORRY_RELIEF
            title.contains("الاستغفار") || title.contains("التوبة") || chapterId == 129 -> DuaCategory.ISTIGHFAR
            title.contains("الدين") || title.contains("الرزق") || chapterId == 44 -> DuaCategory.RIZQ
            title.contains("المطر") || title.contains("الرعد") || title.contains("الريح") || chapterId in 57..63 -> DuaCategory.RAIN
            title.contains("الاستخارة") || title.contains("الحاجة") || chapterId == 74 -> DuaCategory.NEED
            title.contains("الصائم") || title.contains("الإفطار") || title.contains("الهلال") -> DuaCategory.RAMADAN
            title.contains("الشيطان") || title.contains("وسوسة") || title.contains("المولود") -> DuaCategory.PROTECTION
            title.contains("مصيبة") -> DuaCategory.PATIENCE
            else -> DuaCategory.MISCELLANEOUS
        }
    }
}
