package com.example

import android.app.Application
import com.example.data.local.NoorDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.CatalogApiClient
import com.example.data.repository.CatalogRepository
import com.example.data.repository.DuaRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ReciterRepository
import com.example.data.repository.TemplateRepository
import com.example.media.AudioDownloadManager
import com.example.media.AudioPlaybackEngine
import com.example.media.VideoExportEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: NoorDatabase = NoorDatabase.getInstance(application)
    val settingsDataStore = SettingsDataStore(application)
    val catalogApiClient = CatalogApiClient()
    val duaRepository = DuaRepository(database.duaDao())
    val reciterRepository = ReciterRepository(database.reciterDao())
    val catalogRepository = CatalogRepository(
        context = application,
        catalogDao = database.catalogDao(),
        duaDao = database.duaDao(),
        reciterDao = database.reciterDao(),
        apiClient = catalogApiClient,
    )
    val audioDownloadManager = AudioDownloadManager(
        context = application,
        catalogDao = database.catalogDao(),
        duaDao = database.duaDao(),
        reciterDao = database.reciterDao(),
        apiClient = catalogApiClient,
    )
    val projectRepository = ProjectRepository(database.projectDao(), database.exportDao())
    val templateRepository = TemplateRepository(database.templateDao())
    val audioPlaybackEngine = AudioPlaybackEngine(application)
    val videoExportEngine = VideoExportEngine(application)
}

class NoorAlDuaApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.duaRepository.ensureSeeded()
            container.reciterRepository.ensureSeeded()
            container.catalogRepository.ensureSeeded()
            container.templateRepository.ensureSeeded()
        }
    }
}
