package com.example.domain.model

import kotlinx.serialization.Serializable

enum class DuaCategory(
    val id: String,
    val arabicTitle: String,
    val previewDrawableKey: String,
) {
    MORNING("morning", "أدعية الصباح", "sunrise"),
    EVENING("evening", "أدعية المساء", "sunset"),
    RIZQ("rizq", "أدعية الرزق", "gold"),
    FARAJ("faraj", "أدعية الفرج", "arch"),
    HEALING("healing", "أدعية الشفاء", "arch"),
    ISTIGHFAR("istighfar", "أدعية الاستغفار", "sunset"),
    REPENTANCE("repentance", "أدعية التوبة", "splash"),
    FORGIVENESS("forgiveness", "أدعية المغفرة", "sunset"),
    PARENTS("parents", "أدعية الوالدين", "sunrise"),
    CHILDREN("children", "أدعية الأبناء", "sunrise"),
    TRAVEL("travel", "أدعية السفر", "sunrise"),
    PROTECTION("protection", "أدعية الحفظ والتحصين", "splash"),
    NEED("need", "أدعية قضاء الحاجة", "arch"),
    FRIDAY("friday", "أدعية يوم الجمعة", "sunset"),
    RAMADAN("ramadan", "أدعية رمضان", "splash"),
    LAYLAT_AL_QADR("laylat_al_qadr", "أدعية ليلة القدر", "splash"),
    RAIN("rain", "أدعية المطر", "sunrise"),
    PATIENCE("patience", "أدعية الصبر والثبات", "arch"),
    GUIDANCE("guidance", "أدعية الهداية", "gold"),
    WORRY_RELIEF("worry_relief", "أدعية تفريج الهم", "arch"),
    MISCELLANEOUS("miscellaneous", "أدعية متنوعة", "arch");

    companion object {
        fun fromId(id: String): DuaCategory =
            entries.firstOrNull { it.id == id } ?: MISCELLANEOUS
    }
}

enum class DuaSourceType(val id: String, val arabicLabel: String) {
    QURAN("quran", "آية قرآنية"),
    PROPHETIC_SUNNAH("sunnah", "حديث نبوي مأثور"),
    HISN_AL_MUSLIM("hisn", "حصن المسلم"),
    GENERAL("general", "دعاء مأثور عام");

    companion object {
        fun fromId(id: String): DuaSourceType =
            entries.firstOrNull { it.id == id } ?: GENERAL
    }
}

@Serializable
data class DuaItem(
    val id: String,
    val title: String,
    val text: String,
    val categoryId: String,
    val source: String,
    val sourceTypeId: String,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val associatedReciterId: String? = null,
    val associatedAudioUri: String? = null,
    val surahNumber: Int? = null,
    val ayahNumber: Int? = null,
    val globalAyahNumber: Int? = null,
    val hisnChapterId: Int? = null,
    val lastUsedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val category: DuaCategory get() = DuaCategory.fromId(categoryId)
    val sourceType: DuaSourceType get() = DuaSourceType.fromId(sourceTypeId)
}

enum class AudioSourceType(val id: String) {
    NONE("none"),
    CLOUD_CATALOG("cloud_catalog"),
    OFFLINE_CACHE("offline_cache");

    companion object {
        fun fromId(id: String): AudioSourceType =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class AvailabilityStatus(val id: String, val arabicLabel: String) {
    AVAILABLE("available", "متاح للبث والتنزيل"),
    OFFLINE_CACHED("offline_cached", "محفوظ للعمل بدون إنترنت"),
    UNAVAILABLE("unavailable", "غير متاح حالياً");

    companion object {
        fun fromId(id: String): AvailabilityStatus =
            entries.firstOrNull { it.id == id } ?: AVAILABLE
    }
}

enum class DownloadStatus(val id: String, val arabicLabel: String) {
    NOT_DOWNLOADED("not_downloaded", "غير محمّل"),
    QUEUED("queued", "في قائمة الانتظار"),
    DOWNLOADING("downloading", "جاري التنزيل"),
    PAUSED("paused", "متوقف مؤقتاً"),
    COMPLETED("completed", "تم التنزيل"),
    FAILED("failed", "فشل التنزيل");

    companion object {
        fun fromId(id: String): DownloadStatus =
            entries.firstOrNull { it.id == id } ?: NOT_DOWNLOADED
    }
}

@Serializable
data class ReciterItem(
    val id: String,
    val name: String,
    val bioOrStyle: String = "",
    val imageUrl: String? = null,
    val providerName: String = "المكتبة السحابية المعتمدة",
    val language: String = "ar",
    val quranComReciterId: Int? = null,
    val islamicNetworkEdition: String? = null,
    val everyAyahFolder: String? = null,
    val isBuiltIn: Boolean = true,
    val isFavorite: Boolean = false,
    val audioUri: String? = null,
    val audioFileName: String? = null,
    val audioSourceTypeId: String = AudioSourceType.CLOUD_CATALOG.id,
    val durationMs: Long = 0L,
    val waveformPeaks: List<Float> = emptyList(),
) {
    val hasAudio: Boolean get() = !audioUri.isNullOrBlank()
    val audioSourceType: AudioSourceType get() = AudioSourceType.fromId(audioSourceTypeId)
}

@Serializable
data class OnlineAudioRecording(
    val id: String,
    val duaId: String,
    val reciterId: String,
    val reciterName: String,
    val reciterImageUrl: String? = null,
    val duaTitle: String,
    val duaCategoryId: String,
    val streamUrl: String,
    val downloadUrl: String,
    val durationMs: Long = 0L,
    val audioFormat: String = "mp3",
    val fileSizeBytes: Long = 0L,
    val language: String = "ar",
    val licenseInfo: String = "",
    val providerName: String = "",
    val availabilityStatusId: String = AvailabilityStatus.AVAILABLE.id,
    val downloadStatusId: String = DownloadStatus.NOT_DOWNLOADED.id,
    val downloadedBytes: Long = 0L,
    val localFilePath: String? = null,
    val waveformPeaks: List<Float> = emptyList(),
    val syncSegments: List<SyncSegment> = emptyList(),
    val hasVerifiedWordTimestamps: Boolean = false,
    val lastCheckedAt: Long = 0L,
) {
    val availabilityStatus: AvailabilityStatus get() = AvailabilityStatus.fromId(availabilityStatusId)
    val downloadStatus: DownloadStatus get() = DownloadStatus.fromId(downloadStatusId)
    val isDownloaded: Boolean
        get() = downloadStatus == DownloadStatus.COMPLETED && !localFilePath.isNullOrBlank()
    val downloadProgress: Float
        get() = if (fileSizeBytes > 0L) (downloadedBytes.toFloat() / fileSizeBytes).coerceIn(0f, 1f) else 0f
    val playableUri: String
        get() = if (isDownloaded && !localFilePath.isNullOrBlank()) {
            "file://$localFilePath"
        } else {
            streamUrl
        }
}
