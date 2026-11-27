package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DuaDao {
    @Query("SELECT * FROM duas ORDER BY isCustom DESC, createdAt DESC")
    fun observeAll(): Flow<List<DuaEntity>>

    @Query("SELECT * FROM duas WHERE lastUsedAt > 0 ORDER BY lastUsedAt DESC LIMIT 12")
    fun observeRecent(): Flow<List<DuaEntity>>

    @Query("SELECT * FROM duas WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DuaEntity?

    @Query("SELECT * FROM duas")
    suspend fun getAllOnce(): List<DuaEntity>

    @Query("SELECT COUNT(*) FROM duas")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DuaEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<DuaEntity>)

    @Query("UPDATE duas SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE duas SET lastUsedAt = :timestamp WHERE id = :id")
    suspend fun markUsed(id: String, timestamp: Long)

    @Query("UPDATE duas SET associatedReciterId = :reciterId, associatedAudioUri = :audioUri WHERE id = :id")
    suspend fun updateAudioAssociation(id: String, reciterId: String?, audioUri: String?)

    @Query("DELETE FROM duas WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ReciterDao {
    @Query("SELECT * FROM reciters ORDER BY isBuiltIn DESC, isFavorite DESC, name ASC")
    fun observeAll(): Flow<List<ReciterEntity>>

    @Query("SELECT * FROM reciters")
    suspend fun getAllOnce(): List<ReciterEntity>

    @Query("SELECT * FROM reciters WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReciterEntity?

    @Query("SELECT COUNT(*) FROM reciters")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ReciterEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<ReciterEntity>)

    @Query("UPDATE reciters SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM reciters WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_recordings WHERE availabilityStatusId != 'unavailable' ORDER BY duaTitle ASC")
    fun observeAllAvailable(): Flow<List<CatalogRecordingEntity>>

    @Query("SELECT * FROM catalog_recordings WHERE duaId = :duaId AND availabilityStatusId != 'unavailable' ORDER BY reciterName ASC")
    fun observeForDua(duaId: String): Flow<List<CatalogRecordingEntity>>

    @Query("SELECT * FROM catalog_recordings WHERE reciterId = :reciterId AND availabilityStatusId != 'unavailable' ORDER BY duaTitle ASC")
    fun observeForReciter(reciterId: String): Flow<List<CatalogRecordingEntity>>

    @Query("SELECT * FROM catalog_recordings WHERE downloadStatusId = 'completed' AND localFilePath IS NOT NULL ORDER BY duaTitle ASC")
    fun observeDownloaded(): Flow<List<CatalogRecordingEntity>>

    @Query("SELECT * FROM catalog_recordings WHERE duaCategoryId = :categoryId AND availabilityStatusId != 'unavailable'")
    suspend fun getByCategoryOnce(categoryId: String): List<CatalogRecordingEntity>

    @Query("SELECT * FROM catalog_recordings WHERE reciterId = :reciterId AND availabilityStatusId != 'unavailable'")
    suspend fun getByReciterOnce(reciterId: String): List<CatalogRecordingEntity>

    @Query("SELECT * FROM catalog_recordings WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CatalogRecordingEntity?

    @Query("SELECT * FROM catalog_recordings WHERE duaId = :duaId AND reciterId = :reciterId LIMIT 1")
    suspend fun getByDuaAndReciter(duaId: String, reciterId: String): CatalogRecordingEntity?

    @Query("SELECT COUNT(*) FROM catalog_recordings")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CatalogRecordingEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<CatalogRecordingEntity>)

    @Query(
        """
        UPDATE catalog_recordings
        SET downloadStatusId = :statusId,
            downloadedBytes = :downloadedBytes,
            fileSizeBytes = CASE WHEN :totalBytes > 0 THEN :totalBytes ELSE fileSizeBytes END,
            localFilePath = :localFilePath,
            availabilityStatusId = CASE WHEN :statusId = 'completed' THEN 'offline_cached' ELSE 'available' END
        WHERE id = :id
        """
    )
    suspend fun updateDownloadState(
        id: String,
        statusId: String,
        downloadedBytes: Long,
        totalBytes: Long,
        localFilePath: String?,
    )

    @Query(
        """
        UPDATE catalog_recordings
        SET durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END,
            waveformJson = :waveformJson,
            syncMetadataJson = :syncMetadataJson,
            hasVerifiedWordTimestamps = :hasVerifiedWords
        WHERE id = :id
        """
    )
    suspend fun updateAudioAnalysisAndSync(
        id: String,
        durationMs: Long,
        waveformJson: String,
        syncMetadataJson: String,
        hasVerifiedWords: Boolean,
    )

    @Query("UPDATE catalog_recordings SET availabilityStatusId = :statusId, lastCheckedAt = :checkedAt WHERE id = :id")
    suspend fun updateAvailability(id: String, statusId: String, checkedAt: Long)

    @Query(
        """
        UPDATE catalog_recordings
        SET downloadStatusId = 'not_downloaded',
            downloadedBytes = 0,
            localFilePath = NULL,
            availabilityStatusId = 'available'
        WHERE id = :id
        """
    )
    suspend fun clearDownloadRecord(id: String)

    @Query(
        """
        UPDATE catalog_recordings
        SET downloadStatusId = 'not_downloaded',
            downloadedBytes = 0,
            localFilePath = NULL,
            availabilityStatusId = 'available'
        WHERE downloadStatusId = 'completed'
        """
    )
    suspend fun clearAllDownloads()
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY isBuiltIn DESC, createdAt DESC")
    fun observeAll(): Flow<List<TemplateEntity>>

    @Query("SELECT COUNT(*) FROM templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(template: TemplateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<TemplateEntity>)

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExportDao {
    @Query("SELECT * FROM export_records ORDER BY exportedAt DESC")
    fun observeAll(): Flow<List<ExportRecordEntity>>

    @Query("SELECT * FROM export_records WHERE projectId = :projectId ORDER BY exportedAt DESC")
    fun observeForProject(projectId: String): Flow<List<ExportRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ExportRecordEntity)

    @Query("DELETE FROM export_records WHERE id = :id")
    suspend fun deleteById(id: String)
}
