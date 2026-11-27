package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "duas")
data class DuaEntity(
    @PrimaryKey val id: String,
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
    val createdAt: Long = 0L,
)

@Entity(tableName = "reciters")
data class ReciterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bioOrStyle: String,
    val imageUrl: String? = null,
    val providerName: String = "المكتبة السحابية المعتمدة",
    val language: String = "ar",
    val quranComReciterId: Int? = null,
    val islamicNetworkEdition: String? = null,
    val everyAyahFolder: String? = null,
    val isBuiltIn: Boolean,
    val isFavorite: Boolean,
    val audioUri: String?,
    val audioFileName: String?,
    val audioSourceTypeId: String,
    val durationMs: Long,
    val waveformJson: String,
)

@Entity(
    tableName = "catalog_recordings",
    indices = [
        Index(value = ["duaId"]),
        Index(value = ["reciterId"]),
        Index(value = ["duaCategoryId"]),
        Index(value = ["downloadStatusId"]),
    ],
)
data class CatalogRecordingEntity(
    @PrimaryKey val id: String,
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
    val availabilityStatusId: String = "available",
    val downloadStatusId: String = "not_downloaded",
    val downloadedBytes: Long = 0L,
    val localFilePath: String? = null,
    val waveformJson: String = "[]",
    val syncMetadataJson: String = "[]",
    val hasVerifiedWordTimestamps: Boolean = false,
    val lastCheckedAt: Long = 0L,
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val duaTitle: String,
    val categoryId: String,
    val aspectRatioId: String,
    val reciterName: String,
    val configJson: String,
    val updatedAt: Long,
    val createdAt: Long,
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val categoryId: String,
    val description: String,
    val isBuiltIn: Boolean,
    val configJson: String,
    val createdAt: Long,
)

@Entity(tableName = "export_records")
data class ExportRecordEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val projectName: String,
    val outputUri: String,
    val filePath: String,
    val qualityLabel: String,
    val aspectRatioLabel: String,
    val fps: Int,
    val fileSizeBytes: Long,
    val exportedAt: Long,
)
