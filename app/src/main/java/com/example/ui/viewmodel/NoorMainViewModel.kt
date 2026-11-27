package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.domain.model.AppSettings
import com.example.domain.model.DuaItem
import com.example.domain.model.DuaSourceType
import com.example.domain.model.ExportHistoryItem
import com.example.domain.model.OnlineAudioRecording
import com.example.domain.model.ProjectConfig
import com.example.domain.model.ReciterItem
import com.example.domain.model.TemplateModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class StorageStats(
    val cacheBytes: Long = 0L,
    val audioCacheBytes: Long = 0L,
    val downloadedAudioCount: Int = 0,
    val exportedVideosBytes: Long = 0L,
    val exportedVideosCount: Int = 0,
)

class NoorMainViewModel(
    private val container: AppContainer,
    private val appContext: Context,
) : ViewModel() {

    val allDuas: StateFlow<List<DuaItem>> = container.duaRepository.allDuas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentDuas: StateFlow<List<DuaItem>> = container.duaRepository.recentDuas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReciters: StateFlow<List<ReciterItem>> = container.reciterRepository.allReciters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecordings: StateFlow<List<OnlineAudioRecording>> = container.catalogRepository.allAvailableRecordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedRecordings: StateFlow<List<OnlineAudioRecording>> = container.catalogRepository.downloadedRecordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProjects: StateFlow<List<ProjectConfig>> = container.projectRepository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTemplates: StateFlow<List<TemplateModel>> = container.templateRepository.allTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExports: StateFlow<List<ExportHistoryItem>> = container.projectRepository.allExports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = container.settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val previewPlayingKey: StateFlow<String?> = container.audioPlaybackEngine.previewPlayingId
    val playbackError: StateFlow<String?> = container.audioPlaybackEngine.playbackError

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isRefreshingCatalog = MutableStateFlow(false)
    val isRefreshingCatalog: StateFlow<Boolean> = _isRefreshingCatalog.asStateFlow()

    private val _catalogError = MutableStateFlow<String?>(null)
    val catalogError: StateFlow<String?> = _catalogError.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    init {
        refreshStorageStats()
        viewModelScope.launch {
            downloadedRecordings.collect {
                refreshStorageStats()
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun consumePlaybackError() {
        container.audioPlaybackEngine.clearPlaybackError()
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    // --- Cloud Audio Catalog ---
    fun refreshCatalog() {
        if (_isRefreshingCatalog.value) return
        viewModelScope.launch {
            _isRefreshingCatalog.value = true
            _catalogError.value = null
            container.catalogRepository.refreshOnlineCatalog()
                .onSuccess { res ->
                    _toastMessage.value = "تم تحديث المكتبة السحابية (${res.syncedRecordingsCount} تسجيل متاح)"
                }
                .onFailure { err ->
                    _catalogError.value = err.localizedMessage
                        ?: "تعذر الاتصال بمزود التلاوات السحابي — تحقق من الإنترنت وأعد المحاولة"
                }
            _isRefreshingCatalog.value = false
        }
    }

    // --- Dua Library actions ---
    fun toggleDuaFavorite(dua: DuaItem) {
        viewModelScope.launch {
            container.duaRepository.toggleFavorite(dua.id, dua.isFavorite)
        }
    }

    fun saveCustomDua(
        existingId: String? = null,
        title: String,
        text: String,
        categoryId: String,
        source: String,
        sourceType: DuaSourceType,
    ) {
        viewModelScope.launch {
            container.duaRepository.saveCustomDua(
                existingId = existingId,
                title = title,
                text = text,
                categoryId = categoryId,
                source = source,
                sourceTypeId = sourceType.id,
            )
            _toastMessage.value = if (existingId == null) "تمت إضافة الدعاء بنجاح" else "تم تحديث الدعاء"
        }
    }

    fun deleteCustomDua(id: String) {
        viewModelScope.launch {
            container.duaRepository.deleteCustomDua(id)
            _toastMessage.value = "تم حذف الدعاء"
        }
    }

    fun importDuasFromTxt(uri: Uri, categoryId: String) {
        viewModelScope.launch {
            container.duaRepository.importFromTxtUri(appContext, uri, categoryId)
                .onSuccess { imported ->
                    _toastMessage.value = "تم استيراد ${imported.size} دعاء بنجاح"
                }
                .onFailure {
                    _toastMessage.value = "تعذر استيراد الملف: ${it.localizedMessage}"
                }
        }
    }

    // --- Reciter & Online Recording actions ---
    fun toggleReciterFavorite(reciter: ReciterItem) {
        viewModelScope.launch {
            container.reciterRepository.toggleFavorite(reciter.id, reciter.isFavorite)
        }
    }

    fun previewRecording(recording: OnlineAudioRecording) {
        container.audioPlaybackEngine.previewReciterAudio(recording.id, recording.playableUri)
    }

    fun stopAudioPreview() {
        container.audioPlaybackEngine.stopReciterPreview()
    }

    // --- Download Manager actions ---
    fun downloadRecording(recordingId: String) {
        container.audioDownloadManager.enqueueDownload(recordingId)
        _toastMessage.value = "جاري تنزيل التلاوة في الخلفية"
    }

    fun downloadCategory(categoryId: String) {
        container.audioDownloadManager.downloadCategory(categoryId)
        _toastMessage.value = "تمت إضافة مقاطع التصنيف إلى قائمة التنزيل"
    }

    fun downloadReciter(reciterId: String) {
        container.audioDownloadManager.downloadReciter(reciterId)
        _toastMessage.value = "تمت إضافة تلاوات المقرئ إلى قائمة التنزيل"
    }

    fun pauseDownload(recordingId: String) {
        container.audioDownloadManager.pauseDownload(recordingId)
    }

    fun resumeDownload(recordingId: String) {
        container.audioDownloadManager.resumeDownload(recordingId)
    }

    fun retryDownload(recordingId: String) {
        container.audioDownloadManager.retryDownload(recordingId)
    }

    fun cancelDownload(recordingId: String) {
        container.audioDownloadManager.cancelDownload(recordingId)
    }

    fun deleteDownloadedAudio(recordingId: String) {
        container.audioDownloadManager.deleteDownloadedAudio(recordingId)
        _toastMessage.value = "تم حذف الملف الصوتي من الجهاز"
        refreshStorageStats()
    }

    fun clearAllAudioCache() {
        viewModelScope.launch {
            container.audioDownloadManager.clearAllDownloadedAudio()
            refreshStorageStats()
            _toastMessage.value = "تم حذف جميع الصوتيات المنزلة"
        }
    }

    // --- Project management actions ---
    fun renameProject(id: String, newName: String) {
        viewModelScope.launch {
            container.projectRepository.renameProject(id, newName)
            _toastMessage.value = "تم تغيير اسم المشروع"
        }
    }

    fun duplicateProject(id: String) {
        viewModelScope.launch {
            container.projectRepository.duplicateProject(id)
            _toastMessage.value = "تم تكرار المشروع"
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            container.projectRepository.deleteProject(id)
            _toastMessage.value = "تم حذف المشروع"
        }
    }

    // --- Template actions ---
    fun saveTemplateFromProject(name: String, categoryId: String, desc: String, project: ProjectConfig) {
        viewModelScope.launch {
            container.templateRepository.saveCustomTemplate(name, categoryId, desc, project)
            _toastMessage.value = "تم حفظ القالب في مكتبة القوالب"
        }
    }

    fun duplicateTemplate(template: TemplateModel) {
        viewModelScope.launch {
            container.templateRepository.duplicateTemplate(template)
            _toastMessage.value = "تم تكرار القالب"
        }
    }

    fun deleteTemplate(id: String) {
        viewModelScope.launch {
            container.templateRepository.deleteTemplate(id)
            _toastMessage.value = "تم حذف القالب"
        }
    }

    // --- Settings & Backup ---
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            container.settingsDataStore.updateSettings(transform)
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = withContext(Dispatchers.IO) {
                val cacheSize = dirSize(appContext.cacheDir)
                val audioBytes = container.audioDownloadManager.totalAudioCacheBytes()
                val audioCount = downloadedRecordings.value.size
                val exportDir = File(appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "NoorAlDua")
                val exportFiles = exportDir.listFiles()?.toList().orEmpty()
                StorageStats(
                    cacheBytes = cacheSize,
                    audioCacheBytes = audioBytes,
                    downloadedAudioCount = audioCount,
                    exportedVideosBytes = exportFiles.sumOf { it.length() },
                    exportedVideosCount = exportFiles.size,
                )
            }
            _storageStats.value = stats
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                appContext.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            }
            refreshStorageStats()
            _toastMessage.value = "تم تنظيف ذاكرة التخزين المؤقت"
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            container.projectRepository.exportBackupToUri(appContext, uri)
                .onSuccess { count ->
                    _toastMessage.value = "تم تصدير نسخة احتياطية لـ $count مشروع"
                }
                .onFailure {
                    _toastMessage.value = "تعذر تصدير النسخة الاحتياطية"
                }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            container.projectRepository.restoreBackupFromUri(appContext, uri)
                .onSuccess { count ->
                    _toastMessage.value = "تمت استعادة $count مشروع بنجاح"
                }
                .onFailure {
                    _toastMessage.value = "ملف النسخ الاحتياطي غير صالح"
                }
        }
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }

    class Factory(
        private val container: AppContainer,
        private val appContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NoorMainViewModel(container, appContext) as T
        }
    }
}
