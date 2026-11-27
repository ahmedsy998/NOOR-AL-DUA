package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.components.MainNavTab
import com.example.ui.components.NoorBottomNavBar
import com.example.ui.navigation.NoorRoute
import com.example.ui.screens.DuaDetailsScreen
import com.example.ui.screens.DuaLibraryScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RecitersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.SyncScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.NoorAlDuaTheme
import com.example.ui.theme.NoorColors
import com.example.ui.viewmodel.NoorMainViewModel
import com.example.ui.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as NoorAlDuaApp

        setContent {
            val mainVm: NoorMainViewModel = viewModel(
                factory = NoorMainViewModel.Factory(app.container, applicationContext)
            )
            val studioVm: StudioViewModel = viewModel(
                factory = StudioViewModel.Factory(app.container, applicationContext)
            )

            NoorAlDuaRoot(mainVm = mainVm, studioVm = studioVm)
        }
    }
}

@Composable
private fun NoorAlDuaRoot(
    mainVm: NoorMainViewModel,
    studioVm: StudioViewModel,
) {
    val settings by mainVm.settings.collectAsStateWithLifecycle()
    val themeMode = remember(settings.themeModeId) {
        AppThemeMode.entries.firstOrNull { it.id == settings.themeModeId } ?: AppThemeMode.LUXURY_NAVY
    }
    val isRtl = settings.languageCode == "ar"

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                studioVm.onAppPaused()
                mainVm.stopAudioPreview()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    NoorAlDuaTheme(
        themeMode = themeMode,
        isRtl = isRtl,
    ) {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        val allDuas by mainVm.allDuas.collectAsStateWithLifecycle()
        val recentDuas by mainVm.recentDuas.collectAsStateWithLifecycle()
        val allReciters by mainVm.allReciters.collectAsStateWithLifecycle()
        val allRecordings by mainVm.allRecordings.collectAsStateWithLifecycle()
        val downloadedRecordings by mainVm.downloadedRecordings.collectAsStateWithLifecycle()
        val isRefreshingCatalog by mainVm.isRefreshingCatalog.collectAsStateWithLifecycle()
        val catalogError by mainVm.catalogError.collectAsStateWithLifecycle()
        val allProjects by mainVm.allProjects.collectAsStateWithLifecycle()
        val allTemplates by mainVm.allTemplates.collectAsStateWithLifecycle()
        val allExports by mainVm.allExports.collectAsStateWithLifecycle()
        val storageStats by mainVm.storageStats.collectAsStateWithLifecycle()
        val previewRecordingKey by mainVm.previewPlayingKey.collectAsStateWithLifecycle()
        val playbackError by mainVm.playbackError.collectAsStateWithLifecycle()

        val activeProject by studioVm.project.collectAsStateWithLifecycle()
        val selectedTool by studioVm.selectedTool.collectAsStateWithLifecycle()
        val textTarget by studioVm.textTarget.collectAsStateWithLifecycle()
        val isPlaying by studioVm.isPlaying.collectAsStateWithLifecycle()
        val playbackPosMs by studioVm.playbackPositionMs.collectAsStateWithLifecycle()
        val canUndo by studioVm.canUndo.collectAsStateWithLifecycle()
        val canRedo by studioVm.canRedo.collectAsStateWithLifecycle()
        val isFullscreen by studioVm.isFullscreenPreview.collectAsStateWithLifecycle()
        val exportState by studioVm.exportState.collectAsStateWithLifecycle()

        val mainToast by mainVm.toastMessage.collectAsStateWithLifecycle()
        val studioToast by studioVm.statusBanner.collectAsStateWithLifecycle()

        LaunchedEffect(mainToast) {
            mainToast?.let {
                snackbarHostState.showSnackbar(it)
                mainVm.consumeToast()
            }
        }
        LaunchedEffect(studioToast) {
            studioToast?.let {
                snackbarHostState.showSnackbar(it)
                studioVm.consumeStatusBanner()
            }
        }
        LaunchedEffect(playbackError) {
            playbackError?.let {
                snackbarHostState.showSnackbar(it)
                mainVm.consumePlaybackError()
            }
        }

        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDest = backStackEntry?.destination
        val showBottomBar = when {
            currentDest == null -> false
            currentDest.hasRoute<NoorRoute.Home>() -> true
            currentDest.hasRoute<NoorRoute.DuaLibrary>() -> true
            currentDest.hasRoute<NoorRoute.Projects>() -> true
            currentDest.hasRoute<NoorRoute.Templates>() -> true
            currentDest.hasRoute<NoorRoute.Reciters>() -> {
                val route = runCatching { backStackEntry?.toRoute<NoorRoute.Reciters>() }.getOrNull()
                route?.fromSelectionFlow != true
            }
            else -> false
        }

        val currentTab = when {
            currentDest?.hasRoute<NoorRoute.DuaLibrary>() == true -> MainNavTab.LIBRARY
            currentDest?.hasRoute<NoorRoute.Reciters>() == true -> MainNavTab.RECITERS
            currentDest?.hasRoute<NoorRoute.Projects>() == true -> MainNavTab.PROJECTS
            currentDest?.hasRoute<NoorRoute.Templates>() == true -> MainNavTab.TEMPLATES
            else -> MainNavTab.HOME
        }

        Scaffold(
            containerColor = NoorColors.ObsidianBlack,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NoorColors.DeepSlateNavy,
                        contentColor = NoorColors.GoldLight,
                    )
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    NoorBottomNavBar(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            val target: NoorRoute = when (tab) {
                                MainNavTab.HOME -> NoorRoute.Home
                                MainNavTab.LIBRARY -> NoorRoute.DuaLibrary()
                                MainNavTab.RECITERS -> NoorRoute.Reciters(fromSelectionFlow = false)
                                MainNavTab.PROJECTS -> NoorRoute.Projects
                                MainNavTab.TEMPLATES -> NoorRoute.Templates
                            }
                            navController.navigate(target) {
                                popUpTo(NoorRoute.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = NoorRoute.Splash,
                ) {
                    composable<NoorRoute.Splash> {
                        SplashScreen(
                            onFinished = {
                                navController.navigate(NoorRoute.Home) {
                                    popUpTo(NoorRoute.Splash) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable<NoorRoute.Home> {
                        HomeScreen(
                            allDuas = allDuas,
                            recentProjects = allProjects,
                            onCreateNewVideo = {
                                navController.navigate(NoorRoute.DuaLibrary())
                            },
                            onOpenDuaLibrary = { catId ->
                                navController.navigate(NoorRoute.DuaLibrary(initialCategoryId = catId))
                            },
                            onOpenReciters = {
                                navController.navigate(NoorRoute.Reciters(fromSelectionFlow = false))
                            },
                            onOpenProjects = {
                                navController.navigate(NoorRoute.Projects)
                            },
                            onOpenTemplates = {
                                navController.navigate(NoorRoute.Templates)
                            },
                            onOpenSettings = {
                                navController.navigate(NoorRoute.Settings)
                            },
                            onOpenProject = { proj ->
                                studioVm.openExistingProject(proj)
                                navController.navigate(NoorRoute.Studio)
                            },
                        )
                    }

                    composable<NoorRoute.DuaLibrary> { entry ->
                        val args = entry.toRoute<NoorRoute.DuaLibrary>()
                        DuaLibraryScreen(
                            allDuas = allDuas,
                            recentDuas = recentDuas,
                            allRecordings = allRecordings,
                            initialCategoryId = args.initialCategoryId,
                            isRefreshingCatalog = isRefreshingCatalog,
                            catalogError = catalogError,
                            onRefreshCatalog = mainVm::refreshCatalog,
                            onDownloadCategory = mainVm::downloadCategory,
                            onSelectDua = { dua ->
                                navController.navigate(NoorRoute.DuaDetails(duaId = dua.id))
                            },
                            onToggleFavorite = mainVm::toggleDuaFavorite,
                            onSaveCustomDua = mainVm::saveCustomDua,
                            onDeleteCustomDua = mainVm::deleteCustomDua,
                            onImportTxt = mainVm::importDuasFromTxt,
                            onBack = if (navController.previousBackStackEntry != null && args.initialCategoryId != null) {
                                { navController.popBackStack() }
                            } else null,
                        )
                    }

                    composable<NoorRoute.DuaDetails> { entry ->
                        val args = entry.toRoute<NoorRoute.DuaDetails>()
                        val dua = allDuas.firstOrNull { it.id == args.duaId } ?: allDuas.firstOrNull()
                        if (dua != null) {
                            val availableForDua = allRecordings.filter { it.duaId == dua.id }
                            val preferredReciterId = dua.associatedReciterId ?: settings.defaultReciterId
                            val featuredRec = availableForDua.firstOrNull { it.reciterId == preferredReciterId }
                                ?: availableForDua.firstOrNull()
                            DuaDetailsScreen(
                                dua = dua,
                                availableRecordings = availableForDua,
                                featuredRecording = featuredRec,
                                isPreviewPlaying = featuredRec != null && previewRecordingKey == featuredRec.id,
                                onToggleFavorite = { mainVm.toggleDuaFavorite(dua) },
                                onPreviewRecording = mainVm::previewRecording,
                                onUseThisDua = {
                                    mainVm.stopAudioPreview()
                                    studioVm.startProjectFromDua(dua, settings, persist = true)
                                    navController.navigate(
                                        NoorRoute.Reciters(
                                            fromSelectionFlow = true,
                                            duaId = dua.id,
                                        )
                                    )
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }

                    composable<NoorRoute.Reciters> { entry ->
                        val args = entry.toRoute<NoorRoute.Reciters>()
                        val targetDua = args.duaId?.let { id -> allDuas.firstOrNull { it.id == id } }
                        RecitersScreen(
                            reciters = allReciters,
                            allRecordings = allRecordings,
                            downloadedRecordings = downloadedRecordings,
                            duaId = args.duaId,
                            duaTitle = targetDua?.title,
                            selectedRecordingId = activeProject?.audio?.recordingId,
                            selectedReciterId = activeProject?.audio?.reciterId,
                            playingRecordingId = previewRecordingKey,
                            fromSelectionFlow = args.fromSelectionFlow,
                            audioCacheBytes = storageStats.audioCacheBytes,
                            isRefreshingCatalog = isRefreshingCatalog,
                            catalogError = catalogError,
                            onRefreshCatalog = mainVm::refreshCatalog,
                            onSelectRecording = { rec ->
                                studioVm.applyRecordingToCurrentProject(rec)
                            },
                            onUseRecordingInStudio = { rec ->
                                val duaForRec = allDuas.firstOrNull { it.id == rec.duaId }
                                if (duaForRec != null && activeProject?.duaId != duaForRec.id) {
                                    studioVm.startProjectFromDua(duaForRec, settings, persist = true)
                                }
                                studioVm.applyRecordingToCurrentProject(rec)
                                mainVm.stopAudioPreview()
                                navController.navigate(NoorRoute.Studio)
                            },
                            onTogglePreviewRecording = mainVm::previewRecording,
                            onStopPreview = mainVm::stopAudioPreview,
                            onToggleFavoriteReciter = mainVm::toggleReciterFavorite,
                            onDownloadRecording = mainVm::downloadRecording,
                            onPauseDownload = mainVm::pauseDownload,
                            onResumeDownload = mainVm::resumeDownload,
                            onRetryDownload = mainVm::retryDownload,
                            onCancelDownload = mainVm::cancelDownload,
                            onDeleteDownloadedAudio = mainVm::deleteDownloadedAudio,
                            onDownloadReciter = mainVm::downloadReciter,
                            onClearAllAudioCache = mainVm::clearAllAudioCache,
                            onContinueToStudio = {
                                mainVm.stopAudioPreview()
                                navController.navigate(NoorRoute.Studio)
                            },
                            onBack = if (args.fromSelectionFlow) {
                                { navController.popBackStack() }
                            } else null,
                        )
                    }

                    composable<NoorRoute.Studio> {
                        val proj = activeProject
                        if (proj != null) {
                            StudioScreen(
                                project = proj,
                                selectedTool = selectedTool,
                                textTarget = textTarget,
                                isPlaying = isPlaying,
                                playbackPositionMs = playbackPosMs,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                isFullscreenPreview = isFullscreen,
                                templates = allTemplates,
                                viewModel = studioVm,
                                onOpenSync = { navController.navigate(NoorRoute.SyncEditor) },
                                onOpenExport = {
                                    studioVm.resetExportResult()
                                    navController.navigate(NoorRoute.Export)
                                },
                                onOpenReciterPicker = {
                                    studioVm.stopPlayback()
                                    navController.navigate(
                                        NoorRoute.Reciters(
                                            fromSelectionFlow = true,
                                            duaId = proj.duaId,
                                        )
                                    )
                                },
                                onSaveTemplate = { name, catId, desc ->
                                    mainVm.saveTemplateFromProject(name, catId, desc, proj)
                                },
                                onBack = {
                                    studioVm.stopPlayback()
                                    studioVm.saveNow(showToast = false)
                                    navController.popBackStack()
                                },
                            )
                        }
                    }

                    composable<NoorRoute.SyncEditor> {
                        val proj = activeProject
                        if (proj != null) {
                            SyncScreen(
                                project = proj,
                                isPlaying = isPlaying,
                                playbackPositionMs = playbackPosMs,
                                viewModel = studioVm,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }

                    composable<NoorRoute.Export> {
                        val proj = activeProject
                        if (proj != null) {
                            ExportScreen(
                                project = proj,
                                exportState = exportState,
                                playbackPositionMs = playbackPosMs,
                                isPlaying = isPlaying,
                                viewModel = studioVm,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }

                    composable<NoorRoute.Projects> {
                        ProjectsScreen(
                            projects = allProjects,
                            exports = allExports,
                            onCreateNew = { navController.navigate(NoorRoute.DuaLibrary()) },
                            onOpenProject = { proj ->
                                studioVm.openExistingProject(proj)
                                navController.navigate(NoorRoute.Studio)
                            },
                            onRenameProject = mainVm::renameProject,
                            onDuplicateProject = mainVm::duplicateProject,
                            onDeleteProject = mainVm::deleteProject,
                        )
                    }

                    composable<NoorRoute.Templates> {
                        TemplatesScreen(
                            templates = allTemplates,
                            onApplyTemplate = { tpl ->
                                studioVm.applyTemplate(tpl)
                                navController.navigate(NoorRoute.Studio)
                            },
                            onDuplicateTemplate = mainVm::duplicateTemplate,
                            onDeleteTemplate = mainVm::deleteTemplate,
                        )
                    }

                    composable<NoorRoute.Settings> {
                        SettingsScreen(
                            settings = settings,
                            reciters = allReciters,
                            storageStats = storageStats,
                            onUpdateSettings = mainVm::updateSettings,
                            onRefreshStorage = mainVm::refreshStorageStats,
                            onClearCache = mainVm::clearAppCache,
                            onClearAudioCache = mainVm::clearAllAudioCache,
                            onExportBackup = mainVm::exportBackup,
                            onRestoreBackup = mainVm::restoreBackup,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
