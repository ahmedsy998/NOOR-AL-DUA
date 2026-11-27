package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.AudioQualityOption
import com.example.domain.model.BitrateOption
import com.example.domain.model.FrameRateOption
import com.example.domain.model.ProjectConfig
import com.example.domain.model.VideoQualityOption
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LivePreviewCanvas
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorTopBar
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors
import com.example.ui.viewmodel.ExportUiState
import com.example.ui.viewmodel.StudioViewModel
import kotlin.math.roundToInt

@Composable
fun ExportScreen(
    project: ProjectConfig,
    exportState: ExportUiState,
    playbackPositionMs: Long,
    isPlaying: Boolean,
    viewModel: StudioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    val context = LocalContext.current
    val settings = exportState.settings

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding(),
    ) {
        NoorTopBar(
            title = "تصدير الفيديو",
            onBack = {
                if (!exportState.isExporting) onBack()
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Live Preview Miniature Card matching reference
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clickable { viewModel.togglePlayPause() },
                contentAlignment = Alignment.Center,
            ) {
                LivePreviewCanvas(
                    project = project,
                    currentTimeMs = playbackPositionMs,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadiusDp = 16,
                )
            }

            // Video Quality Selector: 720p | 1080p | 2K | 4K
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "جودة الفيديو",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoQualityOption.entries.forEach { q ->
                        val supported = exportState.hardwareCapabilities[q] ?: (q != VideoQualityOption.P4K)
                        val selected = settings.quality == q
                        ExportPill(
                            label = if (q == VideoQualityOption.P4K && !supported) "4K (غير مدعوم)" else q.label,
                            selected = selected,
                            enabled = supported && !exportState.isExporting,
                            onClick = { viewModel.updateExportSettings { it.copy(quality = q) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Aspect Ratio Selector: 9:16 | 16:9 | 1:1
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نسبة الأبعاد",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AspectRatioOption.entries.forEach { ratio ->
                        val selected = project.aspectRatio == ratio
                        ExportPill(
                            label = ratio.label,
                            selected = selected,
                            enabled = !exportState.isExporting,
                            onClick = { viewModel.updateProjectAspectRatio(ratio) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Frame Rate Selector: 24 | 30 | 60
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "معدل الإطارات",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FrameRateOption.entries.forEach { fps ->
                        val selected = settings.fps == fps
                        ExportPill(
                            label = fps.label,
                            selected = selected,
                            enabled = !exportState.isExporting,
                            onClick = { viewModel.updateExportSettings { it.copy(fps = fps) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Video Bitrate & Audio Quality
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "معدل البت (H.264)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BitrateOption.entries.forEach { br ->
                        ExportPill(
                            label = br.arabicLabel,
                            selected = settings.bitrate == br,
                            enabled = !exportState.isExporting,
                            onClick = { viewModel.updateExportSettings { it.copy(bitrate = br) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "جودة الصوت (AAC)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AudioQualityOption.entries.forEach { aq ->
                        ExportPill(
                            label = aq.label,
                            selected = settings.audioQuality == aq,
                            enabled = !exportState.isExporting,
                            onClick = { viewModel.updateExportSettings { it.copy(audioQuality = aq) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Progress Card when Exporting
            if (exportState.isExporting) {
                NoorCard(highlighted = true) {
                    val pct = (exportState.progress.progress * 100).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = exportState.progress.stageArabic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentLight,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { exportState.progress.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = palette.accent,
                        trackColor = palette.surfaceElevated,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { viewModel.cancelExport() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NoorColors.CrimsonDanger),
                    ) {
                        Icon(Icons.Filled.Cancel, contentDescription = null, tint = NoorColors.CrimsonDanger)
                        Spacer(Modifier.width(6.dp))
                        Text("إلغاء التصدير", color = NoorColors.CrimsonDanger, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Error Banner
            exportState.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NoorColors.CrimsonDanger.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NoorColors.CrimsonDanger),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        color = NoorColors.CrimsonDanger,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            // Completion Card with Open in Gallery & Share Video
            exportState.completedResult?.let { done ->
                NoorCard(highlighted = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = NoorColors.EmeraldSuccess,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "تم حفظ الفيديو في المعرض بنجاح!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "${done.historyItem.qualityLabel} • ${done.historyItem.aspectRatioLabel} • ${done.historyItem.fps}fps",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(done.galleryUri, "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(viewIntent) }
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.accent),
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فتح في المعرض", color = palette.accentLight, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, done.shareUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة الفيديو"))
                                }
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مشاركة الفيديو", color = palette.textPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            GoldPrimaryButton(
                text = if (exportState.isExporting) "جاري التصدير..." else "تصدير الفيديو",
                icon = Icons.Filled.FileDownload,
                enabled = !exportState.isExporting,
                onClick = { viewModel.startExport() },
                testTag = "start_export_button",
            )
        }
    }
}

@Composable
private fun ExportPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    selected -> palette.accent
                    else -> palette.surface
                }
            )
            .border(
                1.dp,
                when {
                    selected -> palette.accent
                    else -> palette.border
                },
                RoundedCornerShape(12.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                !enabled -> palette.textSecondary.copy(alpha = 0.4f)
                selected -> Color(0xFF1A1204)
                else -> palette.textPrimary
            },
            maxLines = 1,
        )
    }
}
