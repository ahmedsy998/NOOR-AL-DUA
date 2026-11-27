package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.ProjectConfig
import com.example.domain.model.TemplateCategory
import com.example.domain.model.TemplateModel
import com.example.ui.components.AudioWaveformView
import com.example.ui.components.LivePreviewCanvas
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors
import com.example.ui.viewmodel.StudioToolTab
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.TextTargetElement

@Composable
fun StudioScreen(
    project: ProjectConfig,
    selectedTool: StudioToolTab,
    textTarget: TextTargetElement,
    isPlaying: Boolean,
    playbackPositionMs: Long,
    canUndo: Boolean,
    canRedo: Boolean,
    isFullscreenPreview: Boolean,
    templates: List<TemplateModel>,
    viewModel: StudioViewModel,
    onOpenSync: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenReciterPicker: () -> Unit,
    onSaveTemplate: (name: String, categoryId: String, desc: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    var showSaveTemplateDialog by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { viewModel.pickBackgroundImage(it) } }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { viewModel.pickBackgroundVideo(it) } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Studio Top Action Bar matching Tasneem / reference: Back | Undo/Redo | Fullscreen | Save | Export
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = palette.textPrimary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.saveNow(showToast = true) }
                        .testTag("studio_save_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = "حفظ",
                            tint = Color(0xFF1A1204),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "حفظ",
                            color = Color(0xFF1A1204),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.undo() },
                    enabled = canUndo,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "تراجع",
                        tint = if (canUndo) palette.textPrimary else palette.textSecondary.copy(alpha = 0.3f),
                    )
                }
                IconButton(
                    onClick = { viewModel.redo() },
                    enabled = canRedo,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "إعادة",
                        tint = if (canRedo) palette.textPrimary else palette.textSecondary.copy(alpha = 0.3f),
                    )
                }
                IconButton(
                    onClick = { viewModel.setFullscreenPreview(true) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = "ملء الشاشة",
                        tint = palette.textPrimary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.accent),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenExport)
                        .testTag("studio_export_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FileDownload,
                            contentDescription = "تصدير",
                            tint = palette.accentLight,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "تصدير",
                            color = palette.accentLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // Responsive Adaptive Workspace: Side-by-side in wide/landscape mode (matching reference), stacked in portrait
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val isWide = maxWidth >= 600.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left/Right Tool Rail matching reference landscape view
                    LazyColumn(
                        modifier = Modifier
                            .width(118.dp)
                            .fillMaxHeight()
                            .background(palette.surface)
                            .border(1.dp, palette.border),
                        contentPadding = PaddingValues(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(StudioToolTab.entries) { tab ->
                            ToolTabPill(
                                tab = tab,
                                selected = tab == selectedTool,
                                onClick = { viewModel.selectTool(tab) },
                            )
                        }
                    }

                    // Center Live Preview + Timeline
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(10.dp),
                    ) {
                        LivePreviewCanvas(
                            project = project,
                            currentTimeMs = playbackPositionMs,
                            isPlaying = isPlaying,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        StudioTimelineBar(
                            project = project,
                            playbackPositionMs = playbackPositionMs,
                            isPlaying = isPlaying,
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onStop = { viewModel.stopPlayback() },
                            onSeek = { viewModel.seekTo(it) },
                            onOpenSync = onOpenSync,
                        )
                    }

                    // Tool Inspector Pane
                    Box(
                        modifier = Modifier
                            .width(280.dp)
                            .fillMaxHeight()
                            .background(palette.surface)
                            .border(1.dp, palette.border),
                    ) {
                        StudioToolInspector(
                            tool = selectedTool,
                            project = project,
                            textTarget = textTarget,
                            templates = templates,
                            viewModel = viewModel,
                            onPickImage = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickVideo = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onOpenReciterPicker = onOpenReciterPicker,
                            onDownloadProjectAudio = { viewModel.downloadCurrentProjectAudio() },
                            onOpenSyncScreen = onOpenSync,
                            onSaveAsTemplate = { showSaveTemplateDialog = true },
                        )
                    }
                }
            } else {
                // Portrait Compact Workspace
                Column(modifier = Modifier.fillMaxSize()) {
                    LivePreviewCanvas(
                        project = project,
                        currentTimeMs = playbackPositionMs,
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )

                    StudioTimelineBar(
                        project = project,
                        playbackPositionMs = playbackPositionMs,
                        isPlaying = isPlaying,
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onStop = { viewModel.stopPlayback() },
                        onSeek = { viewModel.seekTo(it) },
                        onOpenSync = onOpenSync,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )

                    // Horizontal Tool Tabs
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.surface)
                            .border(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(StudioToolTab.entries) { tab ->
                            ToolTabPill(
                                tab = tab,
                                selected = tab == selectedTool,
                                onClick = { viewModel.selectTool(tab) },
                            )
                        }
                    }

                    // Active Tool Inspector Panel
                    Box(
                        modifier = Modifier
                            .weight(0.36f)
                            .fillMaxWidth()
                            .background(palette.surface),
                    ) {
                        StudioToolInspector(
                            tool = selectedTool,
                            project = project,
                            textTarget = textTarget,
                            templates = templates,
                            viewModel = viewModel,
                            onPickImage = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickVideo = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onOpenReciterPicker = onOpenReciterPicker,
                            onDownloadProjectAudio = { viewModel.downloadCurrentProjectAudio() },
                            onOpenSyncScreen = onOpenSync,
                            onSaveAsTemplate = { showSaveTemplateDialog = true },
                        )
                    }
                }
            }
        }
    }

    if (isFullscreenPreview) {
        Dialog(
            onDismissRequest = { viewModel.setFullscreenPreview(false) },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(16.dp),
            ) {
                LivePreviewCanvas(
                    project = project,
                    currentTimeMs = playbackPositionMs,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadiusDp = 12,
                )
                IconButton(
                    onClick = { viewModel.setFullscreenPreview(false) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = Color.White)
                }
                IconButton(
                    onClick = { viewModel.togglePlayPause() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(NoorColors.GoldPrimary),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل",
                        tint = Color(0xFF1A1204),
                    )
                }
            }
        }
    }

    if (showSaveTemplateDialog) {
        SaveTemplateDialog(
            onDismiss = { showSaveTemplateDialog = false },
            onSave = { name, catId, desc ->
                onSaveTemplate(name, catId, desc)
                showSaveTemplateDialog = false
            },
        )
    }
}

@Composable
private fun StudioTimelineBar(
    project: ProjectConfig,
    playbackPositionMs: Long,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    val startMs = project.audio.trimStartMs
    val endMs = project.audio.trimEndMs.coerceAtLeast(startMs + 1_000L)
    val totalMs = (endMs - startMs).coerceAtLeast(1_000L)
    val relPos = (playbackPositionMs - startMs).coerceIn(0L, totalMs)
    val progress = (relPos.toFloat() / totalMs).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Transport Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDurationMs(relPos),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "إيقاف",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable(onClick = onTogglePlay)
                        .testTag("studio_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = Color(0xFF1A1204),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Text(
                        text = project.aspectRatio.label,
                        fontSize = 11.sp,
                        color = palette.accentLight,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = formatDurationMs(totalMs),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
        }

        // Segment Track Pills (Dua Text Track)
        if (project.segments.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(project.segments, key = { it.id }) { seg ->
                    val isActive = playbackPositionMs in seg.startMs..seg.endMs
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isActive) palette.accent.copy(alpha = 0.35f)
                                else palette.surfaceElevated
                            )
                            .border(
                                1.dp,
                                if (isActive) palette.accent else palette.border,
                                RoundedCornerShape(6.dp),
                            )
                            .clickable { onSeek(seg.startMs) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = seg.text,
                            fontSize = 10.sp,
                            color = if (isActive) palette.accentLight else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(86.dp),
                        )
                    }
                }
            }
        }

        // Audio Waveform Scrubber Track
        AudioWaveformView(
            peaks = project.audio.waveformPeaks,
            progressFraction = progress,
            onSeekFraction = { frac ->
                onSeek(startMs + (frac * totalMs).toLong())
            },
            barHeight = 36.dp,
        )
    }
}

@Composable
private fun ToolTabPill(
    tab: StudioToolTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalNoorPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accent else palette.surfaceElevated)
            .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("studio_tab_${tab.name.lowercase()}"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = tab.arabicLabel,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF1A1204) else palette.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun SaveTemplateDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, categoryId: String, desc: String) -> Unit,
) {
    val palette = LocalNoorPalette.current
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var catId by remember { mutableStateOf(TemplateCategory.ELEGANT_GOLD.id) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("حفظ كقالب جديد", color = palette.accentLight, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم القالب") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("وصف مختصر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TemplateCategory.entries) { cat ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (catId == cat.id) palette.accent else palette.surfaceElevated)
                                .clickable { catId = cat.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = cat.arabicName,
                                fontSize = 11.sp,
                                color = if (catId == cat.id) Color(0xFF1A1204) else palette.textPrimary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name, catId, desc) }) {
                Text("حفظ", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = palette.textSecondary) }
        },
    )
}
