package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DuaDisplayMode
import com.example.domain.model.ProjectConfig
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.SyncSegment
import com.example.ui.components.AudioWaveformView
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.NoorTopBar
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun SyncScreen(
    project: ProjectConfig,
    isPlaying: Boolean,
    playbackPositionMs: Long,
    viewModel: StudioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    var editingSegment by remember { mutableStateOf<SyncSegment?>(null) }

    val startMs = project.audio.trimStartMs
    val endMs = project.audio.trimEndMs.coerceAtLeast(startMs + 1_000L)
    val totalMs = (endMs - startMs).coerceAtLeast(1_000L)
    val relPos = (playbackPositionMs - startMs).coerceIn(0L, totalMs)
    val progress = (relPos.toFloat() / totalMs).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding(),
    ) {
        NoorTopBar(
            title = "مزامنة الدعاء",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { viewModel.autoSplitSegments() },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoFixHigh,
                        contentDescription = "تقسيم تلقائي",
                        tint = palette.accent,
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
        ) {
            // Audio Waveform + Play/Pause matching reference
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.accent, CircleShape)
                        .clickable { viewModel.togglePlayPause() }
                        .testTag("sync_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = palette.accentLight,
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    AudioWaveformView(
                        peaks = project.audio.waveformPeaks,
                        progressFraction = progress,
                        onSeekFraction = { frac ->
                            viewModel.seekTo(startMs + (frac * totalMs).toLong())
                        },
                        barHeight = 52.dp,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${formatDurationMs(relPos)} / ${formatDurationMs(totalMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
                if (project.audio.reciterName.isNotBlank()) {
                    Text(
                        text = project.audio.reciterName,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentLight,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(DuaDisplayMode.entries) { mode ->
                    val active = project.displayMode == mode
                    FilterChip(
                        selected = active,
                        onClick = { viewModel.updateProject { it.copy(displayMode = mode) } },
                        label = { Text(mode.arabicName, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = Color(0xFF1A1204),
                            containerColor = palette.surface,
                            labelColor = palette.textSecondary,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Numbered Segment List matching reference (1, 2, 3, 4 with pencil & time range)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                itemsIndexed(project.segments, key = { _, seg -> seg.id }) { idx, segment ->
                    val isCurrent = playbackPositionMs in segment.startMs..segment.endMs
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.previewSegment(segment) }
                            .testTag("sync_segment_$idx"),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface,
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) palette.accent else palette.border,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { editingSegment = segment },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "تعديل المقطع",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val wordIdx = if (isCurrent && project.displayMode == DuaDisplayMode.WORD_SYNC) {
                                        SegmentationUtils.activeWordIndex(segment, playbackPositionMs)
                                    } else -1
                                    val segAnnotated = remember(segment.text, wordIdx, isCurrent) {
                                        buildAnnotatedString {
                                            append(segment.text)
                                            if (wordIdx >= 0) {
                                                val matches = Regex("\\S+").findAll(segment.text).toList()
                                                val clamped = wordIdx.coerceAtMost(matches.lastIndex)
                                                matches.forEachIndexed { mIdx, m ->
                                                    if (mIdx <= clamped) {
                                                        addStyle(
                                                            SpanStyle(color = Color(0xFFF6D98B), fontWeight = FontWeight.Bold),
                                                            m.range.first,
                                                            m.range.last + 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = segAnnotated,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 18.sp,
                                        color = if (isCurrent) palette.accentLight else palette.textPrimary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${formatDurationMs(segment.startMs)} - ${formatDurationMs(segment.endMs)} • ${segment.words.size.coerceAtLeast(1)} كلمة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) palette.accent else palette.surfaceElevated),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrent) Color(0xFF1A1204) else palette.textSecondary,
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            // Quick Sync Timing Bar for current audio position
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val s = playbackPositionMs.coerceAtMost(segment.endMs - 400L)
                                        viewModel.updateSegment(segment.copy(startMs = s))
                                    },
                                    modifier = Modifier.weight(1f).height(34.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.accent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("البداية هنا", fontSize = 11.sp, color = palette.textPrimary)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val e = playbackPositionMs.coerceAtLeast(segment.startMs + 400L)
                                        viewModel.updateSegment(segment.copy(endMs = e))
                                    },
                                    modifier = Modifier.weight(1f).height(34.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.accent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("النهاية هنا", fontSize = 11.sp, color = palette.textPrimary)
                                }
                                if (project.segments.size > 1) {
                                    IconButton(
                                        onClick = { viewModel.deleteSegment(segment.id) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "حذف المقطع",
                                            tint = NoorColors.CrimsonDanger,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Actions matching reference: "+ إضافة مقطع" & "تشغيل المعاينة"
            Column(
                modifier = Modifier.padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { viewModel.addSegment() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sync_add_segment"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = palette.accentLight)
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة مقطع", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }

                GoldPrimaryButton(
                    text = if (isPlaying) "إيقاف المعاينة" else "تشغيل المعاينة",
                    icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    onClick = { viewModel.togglePlayPause() },
                    testTag = "sync_preview_button",
                )
            }
        }
    }

    editingSegment?.let { seg ->
        EditSegmentDialog(
            segment = seg,
            maxDurationMs = endMs,
            onDismiss = { editingSegment = null },
            onSave = { updated ->
                viewModel.updateSegment(updated)
                editingSegment = null
            },
        )
    }
}

@Composable
private fun EditSegmentDialog(
    segment: SyncSegment,
    maxDurationMs: Long,
    onDismiss: () -> Unit,
    onSave: (SyncSegment) -> Unit,
) {
    val palette = LocalNoorPalette.current
    var text by remember { mutableStateOf(segment.text) }
    var startMs by remember { mutableLongStateOf(segment.startMs) }
    var endMs by remember { mutableLongStateOf(segment.endMs) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("تعديل المقطع والتوقيت", color = palette.accentLight, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("نص المقطع") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("البداية: ${formatDurationMs(startMs)}", color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { startMs = (startMs - 500L).coerceAtLeast(0L) }) { Text("-0.5ث") }
                        TextButton(onClick = { startMs = (startMs + 500L).coerceAtMost(endMs - 500L) }) { Text("+0.5ث") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("النهاية: ${formatDurationMs(endMs)}", color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { endMs = (endMs - 500L).coerceAtLeast(startMs + 500L) }) { Text("-0.5ث") }
                        TextButton(onClick = { endMs = (endMs + 500L).coerceAtMost(maxDurationMs.coerceAtLeast(endMs + 5000L)) }) { Text("+0.5ث") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = { onSave(segment.copy(text = text.trim(), startMs = startMs, endMs = endMs)) },
            ) {
                Text("حفظ", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = palette.textSecondary) }
        },
    )
}
