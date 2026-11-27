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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.DownloadStatus
import com.example.domain.model.OnlineAudioRecording
import com.example.domain.model.ReciterItem
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.NoorTopBar
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors

private enum class ReciterFilterTab(val label: String) {
    ALL("الكل"),
    FAVORITE("مفضل"),
    CLOUD("المكتبة السحابية"),
    DOWNLOADED("التنزيلات"),
}

@Composable
fun RecitersScreen(
    reciters: List<ReciterItem>,
    allRecordings: List<OnlineAudioRecording>,
    downloadedRecordings: List<OnlineAudioRecording>,
    duaId: String?,
    duaTitle: String?,
    selectedRecordingId: String?,
    selectedReciterId: String?,
    playingRecordingId: String?,
    fromSelectionFlow: Boolean,
    audioCacheBytes: Long,
    isRefreshingCatalog: Boolean,
    catalogError: String?,
    onRefreshCatalog: () -> Unit,
    onSelectRecording: (OnlineAudioRecording) -> Unit,
    onUseRecordingInStudio: (OnlineAudioRecording) -> Unit,
    onTogglePreviewRecording: (OnlineAudioRecording) -> Unit,
    onStopPreview: () -> Unit,
    onToggleFavoriteReciter: (ReciterItem) -> Unit,
    onDownloadRecording: (String) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onRetryDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteDownloadedAudio: (String) -> Unit,
    onDownloadReciter: (String) -> Unit,
    onClearAllAudioCache: () -> Unit,
    onContinueToStudio: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    var activeTab by rememberSaveable { mutableStateOf(ReciterFilterTab.ALL) }
    var expandedReciterId by rememberSaveable { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }

    val reciterById = remember(reciters) { reciters.associateBy { it.id } }
    val recordingsForDua = remember(allRecordings, duaId) {
        if (duaId == null) emptyList() else allRecordings.filter { it.duaId == duaId }
    }
    val recordingsByReciter = remember(allRecordings) {
        allRecordings.groupBy { it.reciterId }
    }

    val visibleTabs = remember(duaId) {
        if (duaId != null) {
            listOf(ReciterFilterTab.ALL, ReciterFilterTab.FAVORITE, ReciterFilterTab.DOWNLOADED)
        } else {
            ReciterFilterTab.entries
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .then(if (fromSelectionFlow) Modifier.navigationBarsPadding() else Modifier),
    ) {
        NoorTopBar(
            title = if (duaId != null) "اختيار القارئ للدعاء" else "المقرئون والتلاوات السحابية",
            onBack = onBack,
            actions = {
                if (isRefreshingCatalog) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .size(20.dp),
                    )
                } else {
                    IconButton(
                        onClick = onRefreshCatalog,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reciters_refresh_catalog"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "تحديث المكتبة السحابية",
                            tint = palette.accent,
                        )
                    }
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
            if (duaId != null && !duaTitle.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = duaTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (recordingsForDua.isNotEmpty()) {
                                    "متاح ${recordingsForDua.size} قارئ للبث الفوري أو التنزيل"
                                } else {
                                    "اختر تلاوة أو استمر بالتصميم النصي للدعاء"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // Segmented Filter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visibleTabs.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) palette.accent else palette.surface)
                            .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(12.dp))
                            .clickable { activeTab = tab }
                            .padding(vertical = 10.dp)
                            .testTag("reciters_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (tab == ReciterFilterTab.DOWNLOADED && downloadedRecordings.isNotEmpty()) {
                                "${tab.label} (${downloadedRecordings.size})"
                            } else {
                                tab.label
                            },
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color(0xFF1A1204) else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Offline Cache Storage Indicator Strip
            val mb = audioCacheBytes / (1024f * 1024f)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "التنزيلات المحلية: ${downloadedRecordings.size} مقطع (${"%.2f".format(mb)} MB)",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                    if (downloadedRecordings.isNotEmpty()) {
                        TextButton(
                            onClick = onClearAllAudioCache,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "حذف جميع التنزيلات",
                                tint = NoorColors.CrimsonDanger,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("حذف الكل", fontSize = 12.sp, color = NoorColors.CrimsonDanger)
                        }
                    }
                }
            }

            if (catalogError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NoorColors.CrimsonDanger.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NoorColors.CrimsonDanger.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = catalogError,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRefreshCatalog) {
                            Text("إعادة المحاولة", color = palette.accentLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (duaId != null) {
                // Tasneem Selection Flow: Show verified recordings for this Dua
                val filteredRecordings = remember(recordingsForDua, activeTab, reciterById) {
                    when (activeTab) {
                        ReciterFilterTab.FAVORITE -> recordingsForDua.filter { reciterById[it.reciterId]?.isFavorite == true }
                        ReciterFilterTab.DOWNLOADED -> recordingsForDua.filter { it.isDownloaded }
                        else -> recordingsForDua
                    }
                }

                if (filteredRecordings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "لا توجد تسجيلات صوتية متاحة في هذا الفلتر",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textSecondary,
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onRefreshCatalog,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, palette.accent),
                            ) {
                                Text("تحديث من المكتبة السحابية", color = palette.accentLight)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(filteredRecordings, key = { it.id }) { rec ->
                            val reciter = reciterById[rec.reciterId]
                            RecordingCard(
                                recording = rec,
                                isSelected = rec.id == selectedRecordingId || (selectedRecordingId == null && rec.reciterId == selectedReciterId),
                                isPlaying = playingRecordingId == rec.id,
                                isReciterFavorite = reciter?.isFavorite == true,
                                showDuaTitle = false,
                                onSelect = { onSelectRecording(rec) },
                                onTogglePlay = { onTogglePreviewRecording(rec) },
                                onToggleFavorite = reciter?.let { { onToggleFavoriteReciter(it) } },
                                onDownload = { onDownloadRecording(rec.id) },
                                onPauseDownload = { onPauseDownload(rec.id) },
                                onResumeDownload = { onResumeDownload(rec.id) },
                                onRetryDownload = { onRetryDownload(rec.id) },
                                onCancelDownload = { onCancelDownload(rec.id) },
                                onDeleteDownload = { onDeleteDownloadedAudio(rec.id) },
                            )
                        }
                    }
                }
            } else if (activeTab == ReciterFilterTab.DOWNLOADED) {
                // Downloaded Offline Audio Library
                if (downloadedRecordings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "لا توجد تلاوات منزلة حالياً. يمكنك تنزيل أي تلاوة للعمل بدون إنترنت.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textSecondary,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(downloadedRecordings, key = { it.id }) { rec ->
                            val reciter = reciterById[rec.reciterId]
                            RecordingCard(
                                recording = rec,
                                isSelected = rec.id == selectedRecordingId,
                                isPlaying = playingRecordingId == rec.id,
                                isReciterFavorite = reciter?.isFavorite == true,
                                showDuaTitle = true,
                                onSelect = { onUseRecordingInStudio(rec) },
                                onTogglePlay = { onTogglePreviewRecording(rec) },
                                onToggleFavorite = reciter?.let { { onToggleFavoriteReciter(it) } },
                                onDownload = { onDownloadRecording(rec.id) },
                                onPauseDownload = { onPauseDownload(rec.id) },
                                onResumeDownload = { onResumeDownload(rec.id) },
                                onRetryDownload = { onRetryDownload(rec.id) },
                                onCancelDownload = { onCancelDownload(rec.id) },
                                onDeleteDownload = { onDeleteDownloadedAudio(rec.id) },
                            )
                        }
                    }
                }
            } else {
                // Browse Verified Real Reciters & Their Online Recordings
                val filteredReciters = remember(reciters, activeTab, recordingsByReciter) {
                    when (activeTab) {
                        ReciterFilterTab.FAVORITE -> reciters.filter { it.isFavorite }
                        ReciterFilterTab.CLOUD -> reciters.filter { (recordingsByReciter[it.id]?.size ?: 0) > 0 }
                        else -> reciters
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(filteredReciters, key = { it.id }) { reciter ->
                        val recs = recordingsByReciter[reciter.id].orEmpty()
                        val dlCount = recs.count { it.isDownloaded }
                        val firstSample = recs.firstOrNull()
                        val isExpanded = expandedReciterId == reciter.id
                        val isSamplePlaying = firstSample != null && playingRecordingId == firstSample.id

                        ReciterCatalogCard(
                            reciter = reciter,
                            recordingCount = recs.size,
                            downloadedCount = dlCount,
                            isExpanded = isExpanded,
                            isSelected = reciter.id == selectedReciterId,
                            isSamplePlaying = isSamplePlaying,
                            onToggleExpand = {
                                expandedReciterId = if (isExpanded) null else reciter.id
                            },
                            onPreviewSample = {
                                if (firstSample != null) {
                                    onTogglePreviewRecording(firstSample)
                                }
                            },
                            onDownloadAllForReciter = { onDownloadReciter(reciter.id) },
                            onToggleFavorite = { onToggleFavoriteReciter(reciter) },
                        )

                        if (isExpanded && recs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(
                                modifier = Modifier.padding(start = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                recs.take(25).forEach { rec ->
                                    RecordingCard(
                                        recording = rec,
                                        isSelected = rec.id == selectedRecordingId,
                                        isPlaying = playingRecordingId == rec.id,
                                        isReciterFavorite = reciter.isFavorite,
                                        showDuaTitle = true,
                                        onSelect = { onUseRecordingInStudio(rec) },
                                        onTogglePlay = { onTogglePreviewRecording(rec) },
                                        onToggleFavorite = null,
                                        onDownload = { onDownloadRecording(rec.id) },
                                        onPauseDownload = { onPauseDownload(rec.id) },
                                        onResumeDownload = { onResumeDownload(rec.id) },
                                        onRetryDownload = { onRetryDownload(rec.id) },
                                        onCancelDownload = { onCancelDownload(rec.id) },
                                        onDeleteDownload = { onDeleteDownloadedAudio(rec.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (fromSelectionFlow) {
                Box(modifier = Modifier.padding(vertical = 10.dp)) {
                    GoldPrimaryButton(
                        text = "متابعة إلى استوديو التصميم",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = onContinueToStudio,
                        testTag = "continue_to_studio_button",
                    )
                }
            }
        }
    }
}

@Composable
private fun ReciterCatalogCard(
    reciter: ReciterItem,
    recordingCount: Int,
    downloadedCount: Int,
    isExpanded: Boolean,
    isSelected: Boolean,
    isSamplePlaying: Boolean,
    onToggleExpand: () -> Unit,
    onPreviewSample: () -> Unit,
    onDownloadAllForReciter: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val palette = LocalNoorPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggleExpand)
            .testTag("reciter_card_${reciter.id}"),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(
            width = if (isSelected || isExpanded) 1.5.dp else 1.dp,
            color = if (isSelected || isExpanded) palette.accent else palette.border,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReciterAvatarBadge(
                name = reciter.name,
                imageUrl = reciter.imageUrl,
                highlighted = isSelected || isExpanded,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reciter.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = reciter.bioOrStyle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (downloadedCount > 0) {
                        "$recordingCount تلاوة • $downloadedCount منزّل • ${reciter.providerName}"
                    } else {
                        "$recordingCount تلاوة متاحة • ${reciter.providerName}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (downloadedCount > 0) NoorColors.EmeraldSuccess else palette.accentLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (recordingCount > 0) {
                IconButton(
                    onClick = onDownloadAllForReciter,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = "تنزيل جميع تلاوات المقرئ",
                        tint = palette.accentLight,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onPreviewSample,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(palette.surfaceElevated),
                ) {
                    Icon(
                        imageVector = if (isSamplePlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isSamplePlaying) "إيقاف المعاينة" else "معاينة صوت المقرئ",
                        tint = palette.accent,
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (reciter.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "تفضيل المقرئ",
                    tint = if (reciter.isFavorite) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Icon(
                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = "عرض التلاوات",
                tint = palette.textSecondary,
            )
        }
    }
}

@Composable
private fun RecordingCard(
    recording: OnlineAudioRecording,
    isSelected: Boolean,
    isPlaying: Boolean,
    isReciterFavorite: Boolean,
    showDuaTitle: Boolean,
    onSelect: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleFavorite: (() -> Unit)?,
    onDownload: () -> Unit,
    onPauseDownload: () -> Unit,
    onResumeDownload: () -> Unit,
    onRetryDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
) {
    val palette = LocalNoorPalette.current
    val dlStatus = recording.downloadStatus

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("recording_card_${recording.id}"),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(
            width = if (isSelected) 1.6.dp else 1.dp,
            color = if (isSelected) palette.accent else palette.border,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReciterAvatarBadge(
                    name = recording.reciterName,
                    imageUrl = recording.reciterImageUrl,
                    highlighted = isSelected,
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (showDuaTitle) "${recording.duaTitle} — ${recording.reciterName}" else recording.reciterName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(recording.providerName)
                            append(" • ")
                            append(recording.audioFormat.uppercase())
                            if (recording.durationMs > 0L) {
                                append(" • ")
                                append(formatDurationMs(recording.durationMs))
                            }
                            if (recording.isDownloaded && recording.fileSizeBytes > 0L) {
                                val kb = (recording.fileSizeBytes / 1024L).coerceAtLeast(1L)
                                append(" • $kb KB")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (recording.isDownloaded) NoorColors.EmeraldSuccess else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Play / Pause Stream or Offline Preview
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                        .testTag("preview_recording_${recording.id}"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "استماع",
                        tint = palette.accent,
                    )
                }

                // Download / Pause / Resume / Delete Control
                when {
                    recording.isDownloaded -> {
                        IconButton(
                            onClick = onDeleteDownload,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "حذف الملف المنزل",
                                tint = NoorColors.EmeraldSuccess,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    dlStatus == DownloadStatus.DOWNLOADING || dlStatus == DownloadStatus.QUEUED -> {
                        IconButton(
                            onClick = onPauseDownload,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = "إيقاف التنزيل مؤقتاً",
                                tint = palette.accentLight,
                            )
                        }
                        IconButton(
                            onClick = onCancelDownload,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إلغاء التنزيل",
                                tint = NoorColors.CrimsonDanger,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    dlStatus == DownloadStatus.PAUSED -> {
                        IconButton(
                            onClick = onResumeDownload,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudDownload,
                                contentDescription = "استئناف التنزيل",
                                tint = palette.accentLight,
                            )
                        }
                    }
                    dlStatus == DownloadStatus.FAILED -> {
                        IconButton(
                            onClick = onRetryDownload,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "إعادة محاولة التنزيل",
                                tint = NoorColors.CrimsonDanger,
                            )
                        }
                    }
                    else -> {
                        IconButton(
                            onClick = onDownload,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("download_recording_${recording.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudDownload,
                                contentDescription = "تنزيل للاستخدام بدون إنترنت",
                                tint = palette.accentLight,
                            )
                        }
                    }
                }

                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = if (isReciterFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "تفضيل المقرئ",
                            tint = if (isReciterFavorite) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "محدد",
                            tint = Color(0xFF1A1204),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            if (dlStatus == DownloadStatus.DOWNLOADING || dlStatus == DownloadStatus.QUEUED || dlStatus == DownloadStatus.PAUSED) {
                Spacer(modifier = Modifier.height(8.dp))
                if (recording.fileSizeBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { recording.downloadProgress },
                        color = palette.accent,
                        trackColor = palette.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                } else {
                    LinearProgressIndicator(
                        color = palette.accent,
                        trackColor = palette.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (dlStatus) {
                        DownloadStatus.QUEUED -> "في قائمة الانتظار..."
                        DownloadStatus.PAUSED -> "تم إيقاف التنزيل مؤقتاً"
                        DownloadStatus.DOWNLOADING -> "جاري التنزيل (${(recording.downloadProgress * 100).toInt()}%)..."
                        else -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentLight,
                )
            } else if (dlStatus == DownloadStatus.FAILED) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "تعذر تنزيل المقطع — اضغط إعادة المحاولة",
                    style = MaterialTheme.typography.labelSmall,
                    color = NoorColors.CrimsonDanger,
                )
            } else if (recording.isDownloaded) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = NoorColors.EmeraldSuccess,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "محفوظ للاستخدام بدون إنترنت",
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorColors.EmeraldSuccess,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReciterAvatarBadge(
    name: String,
    imageUrl: String?,
    highlighted: Boolean,
) {
    val palette = LocalNoorPalette.current
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(
                if (highlighted) palette.accent.copy(alpha = 0.22f)
                else palette.surfaceElevated
            )
            .border(
                1.dp,
                if (highlighted) palette.accent else palette.border,
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.take(1),
            fontFamily = AmiriFontFamily,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accentLight,
        )
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
