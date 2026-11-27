package com.example.data.repository

import com.example.data.local.ReciterDao
import com.example.data.local.ReciterEntity
import com.example.data.local.SeedData
import com.example.domain.model.ReciterItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

class ReciterRepository(private val reciterDao: ReciterDao) {

    private val json = Json { ignoreUnknownKeys = true }

    val allReciters: Flow<List<ReciterItem>> = reciterDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureSeeded() {
        if (reciterDao.count() == 0) {
            reciterDao.insertAllIgnore(SeedData.initialReciters())
        }
    }

    suspend fun getById(id: String): ReciterItem? = reciterDao.getById(id)?.toDomain()

    suspend fun toggleFavorite(id: String, current: Boolean) {
        reciterDao.setFavorite(id, !current)
    }

    private fun ReciterEntity.toDomain(): ReciterItem {
        val peaks = runCatching {
            json.decodeFromString(ListSerializer(Float.serializer()), waveformJson)
        }.getOrDefault(emptyList())
        return ReciterItem(
            id = id,
            name = name,
            bioOrStyle = bioOrStyle,
            imageUrl = imageUrl,
            providerName = providerName,
            language = language,
            quranComReciterId = quranComReciterId,
            islamicNetworkEdition = islamicNetworkEdition,
            everyAyahFolder = everyAyahFolder,
            isBuiltIn = isBuiltIn,
            isFavorite = isFavorite,
            audioUri = audioUri,
            audioFileName = audioFileName,
            audioSourceTypeId = audioSourceTypeId,
            durationMs = durationMs,
            waveformPeaks = peaks,
        )
    }
}
