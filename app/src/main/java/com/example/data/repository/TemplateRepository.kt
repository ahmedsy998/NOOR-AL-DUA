package com.example.data.repository

import com.example.data.local.SeedData
import com.example.data.local.TemplateDao
import com.example.data.local.TemplateEntity
import com.example.domain.model.ProjectConfig
import com.example.domain.model.TemplateModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.util.UUID

class TemplateRepository(private val templateDao: TemplateDao) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val allTemplates: Flow<List<TemplateModel>> = templateDao.observeAll().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { json.decodeFromString(TemplateModel.serializer(), entity.configJson) }
                .getOrNull()
        }
    }

    suspend fun ensureSeeded() {
        if (templateDao.count() == 0) {
            templateDao.insertAllIgnore(SeedData.initialTemplates())
        }
    }

    suspend fun saveCustomTemplate(
        name: String,
        categoryId: String,
        description: String,
        project: ProjectConfig,
    ): TemplateModel {
        val model = TemplateModel(
            id = "tpl_custom_${UUID.randomUUID()}",
            name = name.trim(),
            categoryId = categoryId,
            description = description.trim().ifBlank { "قالب مخصص من الاستوديو" },
            isBuiltIn = false,
            aspectRatio = project.aspectRatio,
            textAnimation = project.textAnimation,
            background = project.background,
            titleStyle = project.titleStyle,
            bodyStyle = project.bodyStyle,
            sourceStyle = project.sourceStyle,
            signatureStyle = project.signatureStyle,
        )
        templateDao.upsert(
            TemplateEntity(
                id = model.id,
                name = model.name,
                categoryId = model.categoryId,
                description = model.description,
                isBuiltIn = false,
                configJson = json.encodeToString(TemplateModel.serializer(), model),
                createdAt = System.currentTimeMillis(),
            )
        )
        return model
    }

    suspend fun duplicateTemplate(template: TemplateModel): TemplateModel {
        val copy = template.copy(
            id = "tpl_copy_${UUID.randomUUID()}",
            name = "${template.name} (نسخة)",
            isBuiltIn = false,
        )
        templateDao.upsert(
            TemplateEntity(
                id = copy.id,
                name = copy.name,
                categoryId = copy.categoryId,
                description = copy.description,
                isBuiltIn = false,
                configJson = json.encodeToString(TemplateModel.serializer(), copy),
                createdAt = System.currentTimeMillis(),
            )
        )
        return copy
    }

    suspend fun deleteTemplate(id: String) {
        templateDao.deleteById(id)
    }
}
