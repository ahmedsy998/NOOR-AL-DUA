package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.DuaDao
import com.example.data.local.DuaEntity
import com.example.data.local.SeedData
import com.example.domain.model.DuaCategory
import com.example.domain.model.DuaItem
import com.example.domain.model.DuaSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class DuaRepository(private val duaDao: DuaDao) {

    val allDuas: Flow<List<DuaItem>> = duaDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val recentDuas: Flow<List<DuaItem>> = duaDao.observeRecent().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureSeeded() {
        val seed = SeedData.initialDuas()
        if (duaDao.count() < seed.size) {
            duaDao.insertAllIgnore(seed)
        }
    }

    suspend fun getById(id: String): DuaItem? = duaDao.getById(id)?.toDomain()

    suspend fun toggleFavorite(id: String, current: Boolean) {
        duaDao.setFavorite(id, !current)
    }

    suspend fun markUsed(id: String) {
        duaDao.markUsed(id, System.currentTimeMillis())
    }

    suspend fun associateAudio(duaId: String, reciterId: String?, audioUri: String?) {
        duaDao.updateAudioAssociation(duaId, reciterId, audioUri)
    }

    suspend fun saveCustomDua(
        existingId: String? = null,
        title: String,
        text: String,
        categoryId: String,
        source: String,
        sourceTypeId: String = DuaSourceType.GENERAL.id,
    ): DuaItem {
        val now = System.currentTimeMillis()
        val entity = DuaEntity(
            id = existingId ?: "custom_${UUID.randomUUID()}",
            title = title.trim(),
            text = text.trim(),
            categoryId = categoryId,
            source = source.trim().ifBlank { "دعاء مخصص" },
            sourceTypeId = sourceTypeId,
            isFavorite = false,
            isCustom = true,
            createdAt = now,
        )
        duaDao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun deleteCustomDua(id: String) {
        duaDao.deleteById(id)
    }

    suspend fun importFromTxtUri(
        context: Context,
        uri: Uri,
        defaultCategoryId: String = DuaCategory.MISCELLANEOUS.id,
    ): Result<List<DuaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }?.trim() ?: throw IllegalStateException("تعذر قراءة الملف النصي")

            if (content.isBlank()) throw IllegalStateException("الملف النصي فارغ")

            val blocks = content
                .split(Regex("\\n\\s*---\\s*\\n|\\n\\s*\\n"))
                .map { it.trim() }
                .filter { it.isNotBlank() }

            blocks.mapIndexed { idx, block ->
                val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
                val title = if (lines.size >= 2 && lines.first().length <= 50) {
                    lines.first()
                } else {
                    "دعاء مستورد ${idx + 1}"
                }
                val body = if (lines.size >= 2 && lines.first().length <= 50) {
                    lines.drop(1).joinToString("\n")
                } else {
                    block
                }
                saveCustomDua(
                    title = title,
                    text = body,
                    categoryId = defaultCategoryId,
                    source = "ملف نصي مستورد",
                    sourceTypeId = DuaSourceType.GENERAL.id,
                )
            }
        }
    }

    private fun DuaEntity.toDomain() = DuaItem(
        id = id,
        title = title,
        text = text,
        categoryId = categoryId,
        source = source,
        sourceTypeId = sourceTypeId,
        isFavorite = isFavorite,
        isCustom = isCustom,
        associatedReciterId = associatedReciterId,
        associatedAudioUri = associatedAudioUri,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        globalAyahNumber = globalAyahNumber,
        hisnChapterId = hisnChapterId,
        lastUsedAt = lastUsedAt,
        createdAt = createdAt,
    )
}
