package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.ExportDao
import com.example.data.local.ExportRecordEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.domain.model.ExportHistoryItem
import com.example.domain.model.ProjectConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class NoorBackupBundle(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val projects: List<ProjectConfig>,
)

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val exportDao: ExportDao,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    val allProjects: Flow<List<ProjectConfig>> = projectDao.observeAll().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { json.decodeFromString(ProjectConfig.serializer(), entity.configJson) }
                .getOrNull()
        }
    }

    val allExports: Flow<List<ExportHistoryItem>> = exportDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    fun observeExportsForProject(projectId: String): Flow<List<ExportHistoryItem>> =
        exportDao.observeForProject(projectId).map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: String): ProjectConfig? {
        val entity = projectDao.getById(id) ?: return null
        return runCatching { json.decodeFromString(ProjectConfig.serializer(), entity.configJson) }
            .getOrNull()
    }

    suspend fun saveProject(config: ProjectConfig): ProjectConfig {
        val updated = config.copy(updatedAt = System.currentTimeMillis())
        val entity = ProjectEntity(
            id = updated.id,
            name = updated.name,
            duaTitle = updated.duaTitle,
            categoryId = updated.duaCategoryId,
            aspectRatioId = updated.aspectRatio.id,
            reciterName = updated.audio.reciterName,
            configJson = json.encodeToString(ProjectConfig.serializer(), updated),
            updatedAt = updated.updatedAt,
            createdAt = updated.createdAt,
        )
        projectDao.upsert(entity)
        return updated
    }

    suspend fun renameProject(id: String, newName: String) {
        val existing = getById(id) ?: return
        saveProject(existing.copy(name = newName.trim().ifBlank { existing.name }))
    }

    suspend fun duplicateProject(id: String): ProjectConfig? {
        val existing = getById(id) ?: return null
        val now = System.currentTimeMillis()
        val copy = existing.copy(
            id = UUID.randomUUID().toString(),
            name = "${existing.name} (نسخة)",
            createdAt = now,
            updatedAt = now,
        )
        return saveProject(copy)
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteById(id)
    }

    suspend fun recordExport(item: ExportHistoryItem) {
        exportDao.insert(
            ExportRecordEntity(
                id = item.id,
                projectId = item.projectId,
                projectName = item.projectName,
                outputUri = item.outputUri,
                filePath = item.filePath,
                qualityLabel = item.qualityLabel,
                aspectRatioLabel = item.aspectRatioLabel,
                fps = item.fps,
                fileSizeBytes = item.fileSizeBytes,
                exportedAt = item.exportedAt,
            )
        )
    }

    suspend fun exportBackupToUri(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val projects = allProjects.first()
            val bundle = NoorBackupBundle(projects = projects)
            val serialized = json.encodeToString(NoorBackupBundle.serializer(), bundle)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("تعذر فتح ملف النسخ الاحتياطي")
            projects.size
        }
    }

    suspend fun restoreBackupFromUri(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: throw IllegalStateException("تعذر قراءة ملف النسخ الاحتياطي")
            val bundle = json.decodeFromString(NoorBackupBundle.serializer(), raw)
            bundle.projects.forEach { project ->
                saveProject(project)
            }
            bundle.projects.size
        }
    }

    private fun ExportRecordEntity.toDomain() = ExportHistoryItem(
        id = id,
        projectId = projectId,
        projectName = projectName,
        outputUri = outputUri,
        filePath = filePath,
        qualityLabel = qualityLabel,
        aspectRatioLabel = aspectRatioLabel,
        fps = fps,
        fileSizeBytes = fileSizeBytes,
        exportedAt = exportedAt,
    )
}
