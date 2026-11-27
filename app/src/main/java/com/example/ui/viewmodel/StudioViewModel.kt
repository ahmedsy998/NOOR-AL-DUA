package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.AudioConfig
import com.example.domain.model.BackgroundType
import com.example.domain.model.DuaCategory
import com.example.domain.model.DuaDisplayMode
import com.example.domain.model.DuaFontOption
import com.example.domain.model.DuaItem
import com.example.domain.model.OnlineAudioRecording
import com.example.domain.model.ProjectConfig
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.SyncSegment
import com.example.domain.model.TemplateModel
import com.example.domain.model.TextElementStyle
import com.example.domain.model.VideoQualityOption
import com.example.media.ExportCompletedResult
import com.example.media.ExportProgressUpdate
import com.example.media.ExportSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class StudioToolTab(val arabicLabel: String) {
    DESIGN("التصميم"),
    BACKGROUND("الخلفية"),
    TEXT("النص"),
    FONTS("الخطوط"),
    COLORS("الألوان"),
    SHADOW_OUTLINE("الظل والإطار"),
    ANIMATION("الحركة"),
    SIGNATURE("التوقيع"),
    AUDIO("الصوت"),
    SYNC("المزامنة"),
}

enum class TextTargetElement(val arabicLabel: String) {
    BODY("نص الدعاء"),
    TITLE("عنوان الدعاء"),
    SOURCE("المصدر"),
    SIGNATURE("التوقيع"),
}

data class ExportUiState(
    val settings: ExportSettings = ExportSettings(),
    val hardwareCapabilities: Map<VideoQualityOption, Boolean> = emptyMap(),
    val isExporting: Boolean = false,
    val progress: ExportProgressUpdate = ExportProgressUpdate(0f, ""),
    val completedResult: ExportCompletedResult? = null,
    val errorMessage: String? = null,
)

class StudioViewModel(
    private val container: AppContainer,
    private val appContext: Context,
) : ViewModel() {

    private val _project = MutableStateFlow<ProjectConfig?>(null)
    val project: StateFlow<ProjectConfig?> = _project.asStateFlow()

    private val _selectedTool = MutableStateFlow(StudioToolTab.DESIGN)
    val selectedTool: StateFlow<StudioToolTab> = _selectedTool.asStateFlow()

    private val _textTarget = MutableStateFlow(TextTargetElement.BODY)
    val textTarget: StateFlow<TextTargetElement> = _textTarget.asStateFlow()

    private val _isFullscreenPreview = MutableStateFlow(false)
    val isFullscreenPreview: StateFlow<Boolean> = _isFullscreenPreview.asStateFlow()

    private val _exportState = MutableStateFlow(ExportUiState())
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    val isPlaying: StateFlow<Boolean> = container.audioPlaybackEngine.isPlaying
    val playbackPositionMs: StateFlow<Long> = container.audioPlaybackEngine.positionMs

    private val undoStack = ArrayDeque<ProjectConfig>()
    private val redoStack = ArrayDeque<ProjectConfig>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var autoSaveJob: Job? = null
    private var exportJob: Job? = null

    init {
        restoreOrCreateInitialProject()
        refreshHardwareCapabilities()
        observeActiveRecordingUpdates()
    }

    private fun refreshHardwareCapabilities() {
        viewModelScope.launch(Dispatchers.Default) {
            val caps = container.videoExportEngine.detectHardwareCapabilities()
            _exportState.value = _exportState.value.copy(hardwareCapabilities = caps)
        }
    }

    private fun observeActiveRecordingUpdates() {
        viewModelScope.launch {
            container.catalogRepository.downloadedRecordings.collect { downloaded ->
                val cur = _project.value ?: return@collect
                val recId = cur.audio.recordingId ?: return@collect
                val match = downloaded.firstOrNull { it.id == recId } ?: return@collect
                val localPath = match.localFilePath ?: return@collect
                if (cur.audio.localCachePath != localPath || !cur.audio.isOfflineCached) {
                    val dur = match.durationMs.coerceAtLeast(2_000L)
                    val updated = cur.copy(
                        audio = cur.audio.copy(
                            localCachePath = localPath,
                            isOfflineCached = true,
                            totalDurationMs = dur,
                            trimEndMs = if (cur.audio.trimEndMs <= cur.audio.trimStartMs + 1_000L || cur.audio.trimEndMs == cur.audio.totalDurationMs) dur else cur.audio.trimEndMs.coerceAtMost(dur),
                            waveformPeaks = match.waveformPeaks.ifEmpty { cur.audio.waveformPeaks },
                        ),
                        segments = match.syncSegments.ifEmpty { cur.segments },
                    )
                    setProjectInternal(updated, pushUndo = false)
                    scheduleAutoSave()
                }
            }
        }
    }

    private fun restoreOrCreateInitialProject() {
        viewModelScope.launch {
            val activeId = container.settingsDataStore.activeProjectIdFlow.first()
            val restored = if (!activeId.isNullOrBlank()) {
                container.projectRepository.getById(activeId)
            } else {
                container.projectRepository.allProjects.first().firstOrNull()
            }

            if (restored != null) {
                setProjectInternal(restored, pushUndo = false)
            } else {
                val appSettings = container.settingsDataStore.settingsFlow.first()
                val duas = container.duaRepository.allDuas.first()
                val firstDua = duas.firstOrNull { it.id == "dua_rizq_1" } ?: duas.firstOrNull()
                if (firstDua != null) {
                    startProjectFromDua(firstDua, appSettings, persist = false)
                }
            }
        }
    }

    fun selectTool(tool: StudioToolTab) {
        _selectedTool.value = tool
    }

    fun selectTextTarget(target: TextTargetElement) {
        _textTarget.value = target
    }

    fun setFullscreenPreview(fullscreen: Boolean) {
        _isFullscreenPreview.value = fullscreen
    }

    fun consumeStatusBanner() {
        _statusBanner.value = null
    }

    fun startProjectFromDua(
        dua: DuaItem,
        appSettings: AppSettings? = null,
        persist: Boolean = true,
    ) {
        viewModelScope.launch {
            val s = appSettings ?: container.settingsDataStore.settingsFlow.first()
            container.duaRepository.markUsed(dua.id)

            val availableRecordings = container.catalogRepository.observeRecordingsForDua(dua.id).first()
            val preferredReciterId = dua.associatedReciterId ?: s.defaultReciterId
            val chosenRaw = availableRecordings.firstOrNull { it.reciterId == preferredReciterId }
                ?: availableRecordings.firstOrNull()
            val chosenPrepared = chosenRaw?.let {
                container.catalogRepository.ensureRecordingSyncPrepared(it.id) ?: it
            }

            val audioDuration = chosenPrepared?.durationMs?.takeIf { it > 1_000L } ?: 22_000L
            val fontOption = DuaFontOption.entries.firstOrNull { it.id == s.defaultFontId } ?: DuaFontOption.AMIRI
            val ratioOption = AspectRatioOption.entries.firstOrNull { it.id == s.defaultAspectRatioId } ?: AspectRatioOption.RATIO_9_16

            val initialSegments = chosenPrepared?.syncSegments?.takeIf { it.isNotEmpty() }
                ?: SegmentationUtils.segmentDuaText(dua.text, audioDuration)

            val newProject = ProjectConfig(
                id = UUID.randomUUID().toString(),
                name = "فيديو ${dua.title}",
                duaId = dua.id,
                duaTitle = dua.title,
                duaFullText = dua.text,
                duaSource = "المصدر: ${dua.source}",
                duaCategoryId = dua.categoryId,
                aspectRatio = ratioOption,
                displayMode = if (chosenPrepared?.hasVerifiedWordTimestamps == true) {
                    DuaDisplayMode.WORD_SYNC
                } else {
                    DuaDisplayMode.SYNCED_SEGMENTS
                },
                audio = AudioConfig(
                    recordingId = chosenPrepared?.id,
                    reciterId = chosenPrepared?.reciterId,
                    reciterName = chosenPrepared?.reciterName ?: "",
                    audioUri = chosenPrepared?.streamUrl ?: dua.associatedAudioUri,
                    localCachePath = chosenPrepared?.localFilePath,
                    isOfflineCached = chosenPrepared?.isDownloaded == true,
                    audioDisplayName = chosenPrepared?.let { "${it.reciterName} (${it.providerName})" } ?: "",
                    mainVolume = s.defaultMainVolume,
                    trimStartMs = 0L,
                    trimEndMs = audioDuration,
                    fadeInMs = s.defaultFadeInMs,
                    fadeOutMs = s.defaultFadeOutMs,
                    totalDurationMs = audioDuration,
                    waveformPeaks = chosenPrepared?.waveformPeaks.orEmpty(),
                ),
                signatureText = s.defaultSignature,
                segments = initialSegments,
            ).let { base ->
                base.copy(bodyStyle = base.bodyStyle.copy(font = fontOption))
            }

            undoStack.clear()
            redoStack.clear()
            updateUndoRedoFlags()
            setProjectInternal(newProject, pushUndo = false)
            if (persist) {
                saveNow()
            }
        }
    }

    fun openExistingProject(project: ProjectConfig) {
        container.audioPlaybackEngine.stopStudioPlayback()
        undoStack.clear()
        redoStack.clear()
        updateUndoRedoFlags()
        setProjectInternal(project, pushUndo = false)
        viewModelScope.launch {
            container.settingsDataStore.setActiveProjectId(project.id)
        }
    }

    fun applyRecordingToCurrentProject(recording: OnlineAudioRecording) {
        val current = _project.value ?: return
        val initDur = recording.durationMs.takeIf { it > 1_000L } ?: 22_000L
        val initSegments = recording.syncSegments.ifEmpty {
            SegmentationUtils.segmentDuaText(current.duaFullText, initDur)
        }
        updateProject { p ->
            p.copy(
                displayMode = if (recording.hasVerifiedWordTimestamps) DuaDisplayMode.WORD_SYNC else p.displayMode,
                audio = p.audio.copy(
                    recordingId = recording.id,
                    reciterId = recording.reciterId,
                    reciterName = recording.reciterName,
                    audioUri = recording.streamUrl,
                    localCachePath = recording.localFilePath,
                    isOfflineCached = recording.isDownloaded,
                    audioDisplayName = "${recording.reciterName} • ${recording.providerName}",
                    trimStartMs = 0L,
                    trimEndMs = initDur,
                    totalDurationMs = initDur,
                    waveformPeaks = recording.waveformPeaks,
                ),
                segments = initSegments,
            )
        }
        viewModelScope.launch {
            val prepared = container.catalogRepository.ensureRecordingSyncPrepared(recording.id) ?: recording
            container.duaRepository.associateAudio(current.duaId, prepared.reciterId, prepared.streamUrl)
            val latest = _project.value ?: return@launch
            if (latest.audio.recordingId == prepared.id) {
                val dur = prepared.durationMs.takeIf { it > 1_000L } ?: latest.audio.totalDurationMs
                val updated = latest.copy(
                    displayMode = if (prepared.hasVerifiedWordTimestamps) DuaDisplayMode.WORD_SYNC else latest.displayMode,
                    audio = latest.audio.copy(
                        localCachePath = prepared.localFilePath,
                        isOfflineCached = prepared.isDownloaded,
                        trimStartMs = 0L,
                        trimEndMs = dur,
                        totalDurationMs = dur,
                        waveformPeaks = prepared.waveformPeaks.ifEmpty { latest.audio.waveformPeaks },
                    ),
                    segments = prepared.syncSegments.ifEmpty { latest.segments },
                )
                setProjectInternal(updated, pushUndo = false)
                scheduleAutoSave()
            }
        }
        _statusBanner.value = "تم اختيار تلاوة ${recording.reciterName} وتجهيز المزامنة"
    }

    fun downloadCurrentProjectAudio() {
        val recId = _project.value?.audio?.recordingId ?: return
        container.audioDownloadManager.enqueueDownload(recId)
        _statusBanner.value = "جاري تنزيل التلاوة للاستخدام بدون إنترنت"
    }

    fun applyTemplate(template: TemplateModel) {
        val current = _project.value ?: ProjectConfig(
            id = UUID.randomUUID().toString(),
            name = "مشروع ${template.name}",
            duaId = "dua_rizq_1",
            duaTitle = "دعاء الرزق",
            duaFullText = "اللَّهُمَّ ارْزُقْنَا رِزْقًا حَلَالًا طَيِّبًا، وَسَعَةً فِي الْمَعَاشِ، وَبَارِكْ لَنَا فِي رِزْقِنَا، وَأَغْنِنَا بِفَضْلِكَ عَمَّنْ سِوَاكَ.",
            duaSource = "المصدر: من الأدعية المأثورة العامة",
            duaCategoryId = DuaCategory.RIZQ.id,
        )
        val updated = current.copy(
            aspectRatio = template.aspectRatio,
            textAnimation = template.textAnimation,
            background = template.background,
            titleStyle = template.titleStyle,
            bodyStyle = template.bodyStyle,
            sourceStyle = template.sourceStyle,
            signatureStyle = template.signatureStyle,
        )
        updateProject { updated }
        _statusBanner.value = "تم تطبيق قالب: ${template.name}"
    }

    fun pickBackgroundImage(uri: Uri) {
        tryPersistReadUri(uri)
        updateProject { p ->
            p.copy(
                background = p.background.copy(
                    type = BackgroundType.IMAGE_URI,
                    mediaUri = uri.toString(),
                    zoom = 1f,
                    panX = 0f,
                    panY = 0f,
                )
            )
        }
    }

    fun pickBackgroundVideo(uri: Uri) {
        tryPersistReadUri(uri)
        updateProject { p ->
            p.copy(
                background = p.background.copy(
                    type = BackgroundType.VIDEO_URI,
                    mediaUri = uri.toString(),
                    zoom = 1f,
                    panX = 0f,
                    panY = 0f,
                )
            )
        }
    }

    fun updateProject(transform: (ProjectConfig) -> ProjectConfig) {
        val current = _project.value ?: return
        val next = transform(current)
        if (next == current) return
        setProjectInternal(next, pushUndo = true)
        scheduleAutoSave()
    }

    fun updateSelectedTextStyle(transform: (TextElementStyle) -> TextElementStyle) {
        updateProject { p ->
            when (_textTarget.value) {
                TextTargetElement.BODY -> p.copy(bodyStyle = transform(p.bodyStyle))
                TextTargetElement.TITLE -> p.copy(titleStyle = transform(p.titleStyle))
                TextTargetElement.SOURCE -> p.copy(sourceStyle = transform(p.sourceStyle))
                TextTargetElement.SIGNATURE -> p.copy(signatureStyle = transform(p.signatureStyle))
            }
        }
    }

    fun currentTargetStyle(project: ProjectConfig): TextElementStyle = when (_textTarget.value) {
        TextTargetElement.BODY -> project.bodyStyle
        TextTargetElement.TITLE -> project.titleStyle
        TextTargetElement.SOURCE -> project.sourceStyle
        TextTargetElement.SIGNATURE -> project.signatureStyle
    }

    fun undo() {
        val current = _project.value ?: return
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(current)
        updateUndoRedoFlags()
        setProjectInternal(prev, pushUndo = false)
        scheduleAutoSave()
    }

    fun redo() {
        val current = _project.value ?: return
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(current)
        updateUndoRedoFlags()
        setProjectInternal(next, pushUndo = false)
        scheduleAutoSave()
    }

    private fun setProjectInternal(config: ProjectConfig, pushUndo: Boolean) {
        if (pushUndo) {
            _project.value?.let { prev ->
                if (undoStack.size >= 30) undoStack.removeFirst()
                undoStack.addLast(prev)
                redoStack.clear()
                updateUndoRedoFlags()
            }
        }
        _project.value = config
        container.audioPlaybackEngine.syncAudioConfig(config.audio)
    }

    private fun updateUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun saveNow(showToast: Boolean = false) {
        val current = _project.value ?: return
        viewModelScope.launch {
            val saved = container.projectRepository.saveProject(current)
            container.settingsDataStore.setActiveProjectId(saved.id)
            if (showToast) {
                _statusBanner.value = "تم حفظ المشروع بنجاح"
            }
        }
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(800L)
            saveNow(showToast = false)
        }
    }

    // --- Transport & Sync controls ---
    fun togglePlayPause() {
        val p = _project.value ?: return
        if (isPlaying.value) {
            container.audioPlaybackEngine.pauseStudio()
        } else {
            container.audioPlaybackEngine.playStudio(p.audio)
        }
    }

    fun stopPlayback() {
        container.audioPlaybackEngine.stopStudioPlayback()
    }

    fun seekTo(ms: Long) {
        container.audioPlaybackEngine.seekTo(ms)
    }

    fun previewSegment(segment: SyncSegment) {
        val p = _project.value ?: return
        container.audioPlaybackEngine.playStudio(p.audio, startFromMs = segment.startMs)
    }

    fun addSegment() {
        val p = _project.value ?: return
        val lastEnd = p.segments.maxOfOrNull { it.endMs } ?: p.audio.trimStartMs
        val maxEnd = p.audio.trimEndMs.coerceAtLeast(lastEnd + 3_000L)
        val start = lastEnd.coerceAtMost(maxEnd - 500L)
        val end = (lastEnd + 3_000L).coerceAtMost(maxEnd)
        val defaultText = "مقطع دعاء جديد"
        val newSeg = SyncSegment(
            id = UUID.randomUUID().toString(),
            text = defaultText,
            startMs = start,
            endMs = end,
            words = SegmentationUtils.buildWordTimestampsForSegment(defaultText, start, end),
        )
        updateProject { it.copy(segments = it.segments + newSeg) }
    }

    fun updateSegment(segment: SyncSegment) {
        val rebuilt = segment.copy(
            words = SegmentationUtils.buildWordTimestampsForSegment(
                segmentText = segment.text,
                startMs = segment.startMs,
                endMs = segment.endMs,
            )
        )
        updateProject { p ->
            p.copy(segments = p.segments.map { if (it.id == segment.id) rebuilt else it })
        }
    }

    fun deleteSegment(segmentId: String) {
        updateProject { p ->
            p.copy(segments = p.segments.filterNot { it.id == segmentId })
        }
    }

    fun autoSplitSegments() {
        val p = _project.value ?: return
        val dur = (p.audio.trimEndMs - p.audio.trimStartMs).coerceAtLeast(4_000L)
        val segs = SegmentationUtils.segmentDuaText(p.duaFullText, dur).map { seg ->
            val shiftedStart = seg.startMs + p.audio.trimStartMs
            val shiftedEnd = seg.endMs + p.audio.trimStartMs
            seg.copy(
                startMs = shiftedStart,
                endMs = shiftedEnd,
                words = seg.words.map { w ->
                    w.copy(
                        startMs = w.startMs + p.audio.trimStartMs,
                        endMs = w.endMs + p.audio.trimStartMs,
                    )
                },
            )
        }
        updateProject { it.copy(segments = segs) }
        _statusBanner.value = "تم تقسيم الدعاء إلى ${segs.size} مقاطع"
    }

    fun distributeSegmentsEvenly() {
        val p = _project.value ?: return
        val dur = (p.audio.trimEndMs - p.audio.trimStartMs).coerceAtLeast(4_000L)
        val segs = SegmentationUtils.redistributeEvenly(p.segments, dur).map { seg ->
            val shiftedStart = seg.startMs + p.audio.trimStartMs
            val shiftedEnd = seg.endMs + p.audio.trimStartMs
            seg.copy(
                startMs = shiftedStart,
                endMs = shiftedEnd,
                words = seg.words.map { w ->
                    w.copy(
                        startMs = w.startMs + p.audio.trimStartMs,
                        endMs = w.endMs + p.audio.trimStartMs,
                    )
                },
            )
        }
        updateProject { it.copy(segments = segs) }
        _statusBanner.value = "تم توزيع التوقيت بالتساوي"
    }

    // --- Export Controls ---
    fun updateExportSettings(transform: (ExportSettings) -> ExportSettings) {
        _exportState.value = _exportState.value.copy(
            settings = transform(_exportState.value.settings),
            completedResult = null,
            errorMessage = null,
        )
    }

    fun updateProjectAspectRatio(ratio: AspectRatioOption) {
        updateProject { it.copy(aspectRatio = ratio) }
    }

    fun startExport() {
        val current = _project.value ?: return
        if (_exportState.value.isExporting) return

        container.audioPlaybackEngine.pauseStudio()
        saveNow(showToast = false)

        exportJob = viewModelScope.launch {
            _exportState.value = _exportState.value.copy(
                isExporting = true,
                completedResult = null,
                errorMessage = null,
                progress = ExportProgressUpdate(0.01f, "بدء التصدير..."),
            )
            try {
                var exportProject = current
                val recId = current.audio.recordingId
                val hasLocal = current.audio.localCachePath?.let { File(it).exists() } == true
                if (!recId.isNullOrBlank() && !hasLocal) {
                    _exportState.value = _exportState.value.copy(
                        progress = ExportProgressUpdate(0.03f, "جاري تنزيل التلاوة قبل التصدير...")
                    )
                    val localFile = container.audioDownloadManager.ensureLocalFileForExport(recId)
                    val prepared = container.catalogRepository.getById(recId)
                    exportProject = current.copy(
                        audio = current.audio.copy(
                            localCachePath = localFile.absolutePath,
                            isOfflineCached = true,
                            totalDurationMs = prepared?.durationMs ?: current.audio.totalDurationMs,
                        )
                    )
                    setProjectInternal(exportProject, pushUndo = false)
                }

                val result = container.videoExportEngine.exportVideo(
                    project = exportProject,
                    settings = _exportState.value.settings,
                    onProgress = { prog ->
                        _exportState.value = _exportState.value.copy(progress = prog)
                    }
                )
                container.projectRepository.recordExport(result.historyItem)
                _exportState.value = _exportState.value.copy(
                    isExporting = false,
                    completedResult = result,
                )
            } catch (_: CancellationException) {
                _exportState.value = _exportState.value.copy(
                    isExporting = false,
                    progress = ExportProgressUpdate(0f, "تم إلغاء التصدير"),
                )
            } catch (t: Throwable) {
                _exportState.value = _exportState.value.copy(
                    isExporting = false,
                    errorMessage = t.localizedMessage ?: "حدث خطأ أثناء تصدير الفيديو",
                )
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
    }

    fun resetExportResult() {
        _exportState.value = _exportState.value.copy(
            completedResult = null,
            errorMessage = null,
        )
    }

    fun onAppPaused() {
        container.audioPlaybackEngine.onAppBackgrounded()
        saveNow(showToast = false)
    }

    private fun tryPersistReadUri(uri: Uri) {
        try {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        container.audioPlaybackEngine.stopStudioPlayback()
    }

    class Factory(
        private val container: AppContainer,
        private val appContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudioViewModel(container, appContext) as T
        }
    }
}
