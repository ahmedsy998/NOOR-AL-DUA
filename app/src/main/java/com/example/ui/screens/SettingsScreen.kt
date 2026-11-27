package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.DuaFontOption
import com.example.domain.model.FrameRateOption
import com.example.domain.model.ReciterItem
import com.example.domain.model.VideoQualityOption
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.viewmodel.StorageStats
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    reciters: List<ReciterItem>,
    storageStats: StorageStats,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRefreshStorage: () -> Unit,
    onClearCache: () -> Unit,
    onClearAudioCache: () -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onRestoreBackup: (android.net.Uri) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    var signatureInput by remember(settings.defaultSignature) { mutableStateOf(settings.defaultSignature) }

    LaunchedEffect(Unit) {
        onRefreshStorage()
    }

    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(onExportBackup) }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onRestoreBackup) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding(),
    ) {
        NoorTopBar(
            title = "الإعدادات",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Language & Theme
            item {
                NoorCard {
                    Text(
                        text = "اللغة والمظهر",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentLight,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("لغة الواجهة", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.languageCode == "ar",
                            onClick = { onUpdateSettings { it.copy(languageCode = "ar") } },
                            label = { Text("العربية (RTL)") },
                        )
                        FilterChip(
                            selected = settings.languageCode == "en",
                            onClick = { onUpdateSettings { it.copy(languageCode = "en") } },
                            label = { Text("English (LTR)") },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("سمة التطبيق", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppThemeMode.entries) { mode ->
                            FilterChip(
                                selected = settings.themeModeId == mode.id,
                                onClick = { onUpdateSettings { it.copy(themeModeId = mode.id) } },
                                label = { Text(mode.arabicLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = Color(0xFF1A1204),
                                ),
                            )
                        }
                    }
                }
            }

            // Defaults: Reciter, Font, Signature
            item {
                NoorCard {
                    Text(
                        text = "الإعدادات الافتراضية للمشاريع",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentLight,
                    )
                    Spacer(Modifier.height(10.dp))

                    Text("المقرئ الافتراضي", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = settings.defaultReciterId == null,
                                onClick = { onUpdateSettings { it.copy(defaultReciterId = null) } },
                                label = { Text("اختيار يدوي") },
                            )
                        }
                        items(reciters, key = { it.id }) { r ->
                            FilterChip(
                                selected = settings.defaultReciterId == r.id,
                                onClick = { onUpdateSettings { it.copy(defaultReciterId = r.id) } },
                                label = { Text(r.name) },
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("الخط الافتراضي", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DuaFontOption.entries.forEach { font ->
                            FilterChip(
                                selected = settings.defaultFontId == font.id,
                                onClick = { onUpdateSettings { it.copy(defaultFontId = font.id) } },
                                label = { Text(font.arabicName.substringBefore(" ")) },
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = signatureInput,
                        onValueChange = {
                            signatureInput = it
                            onUpdateSettings { s -> s.copy(defaultSignature = it) }
                        },
                        label = { Text("التوقيع الافتراضي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Video & Export Defaults
            item {
                NoorCard {
                    Text(
                        text = "إعدادات الفيديو والتصدير الافتراضية",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentLight,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("نسبة الأبعاد", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatioOption.entries.forEach { ratio ->
                            FilterChip(
                                selected = settings.defaultAspectRatioId == ratio.id,
                                onClick = { onUpdateSettings { it.copy(defaultAspectRatioId = ratio.id) } },
                                label = { Text(ratio.label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("دقة التصدير", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoQualityOption.entries.forEach { q ->
                            FilterChip(
                                selected = settings.defaultQualityId == q.id,
                                onClick = { onUpdateSettings { it.copy(defaultQualityId = q.id) } },
                                label = { Text(q.label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("معدل الإطارات", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FrameRateOption.entries.forEach { fps ->
                            FilterChip(
                                selected = settings.defaultFps == fps.fps,
                                onClick = { onUpdateSettings { it.copy(defaultFps = fps.fps) } },
                                label = { Text("${fps.fps} fps") },
                            )
                        }
                    }
                }
            }

            // Audio Defaults
            item {
                NoorCard {
                    Text(
                        text = "إعدادات الصوت الافتراضية",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentLight,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("مستوى الصوت (${(settings.defaultMainVolume * 100).roundToInt()}%)", color = palette.textSecondary)
                    Slider(
                        value = settings.defaultMainVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(defaultMainVolume = v) } },
                        valueRange = 0.2f..1.2f,
                    )
                    Text("تلاشي الدخول (${settings.defaultFadeInMs} ms)", color = palette.textSecondary)
                    Slider(
                        value = settings.defaultFadeInMs.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(defaultFadeInMs = v.toLong()) } },
                        valueRange = 0f..2500f,
                    )
                }
            }

            // Storage & Cache Management + Backup & Restore
            item {
                NoorCard {
                    Text(
                        text = "التخزين والنسخ الاحتياطي",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentLight,
                    )
                    Spacer(Modifier.height(8.dp))
                    val cacheMb = storageStats.cacheBytes / (1024f * 1024f)
                    val audioMb = storageStats.audioCacheBytes / (1024f * 1024f)
                    val exportMb = storageStats.exportedVideosBytes / (1024f * 1024f)
                    Text(
                        text = "التلاوات المحفوظة بدون إنترنت (${storageStats.downloadedAudioCount}): ${"%.2f".format(audioMb)} MB",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.accentLight,
                    )
                    Text(
                        text = "حجم التخزين المؤقت: ${"%.2f".format(cacheMb)} MB",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "الفيديوهات المصدرة (${storageStats.exportedVideosCount}): ${"%.2f".format(exportMb)} MB",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier.fillMaxWidth().testTag("clear_cache_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border),
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, tint = palette.accent)
                        Spacer(Modifier.width(8.dp))
                        Text("مسح الذاكرة المؤقتة", color = palette.textPrimary)
                    }
                    if (storageStats.downloadedAudioCount > 0 || storageStats.audioCacheBytes > 0L) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onClearAudioCache,
                            modifier = Modifier.fillMaxWidth().testTag("clear_audio_cache_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                        ) {
                            Icon(Icons.Filled.CleaningServices, contentDescription = null, tint = palette.accentLight)
                            Spacer(Modifier.width(8.dp))
                            Text("حذف التلاوات المنزلة", color = palette.textPrimary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { backupCreateLauncher.launch("noor_al_dua_backup.json") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.accent),
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, tint = palette.accent)
                            Spacer(Modifier.width(6.dp))
                            Text("نسخ احتياطي", color = palette.accentLight, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { backupRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, tint = palette.textPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("استعادة", color = palette.textPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
