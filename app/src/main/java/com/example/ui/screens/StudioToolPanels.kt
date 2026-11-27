package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SeedData
import com.example.domain.model.AmbientEffectType
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.BackgroundType
import com.example.domain.model.DuaDisplayMode
import com.example.domain.model.DuaFontOption
import com.example.domain.model.ProjectConfig
import com.example.domain.model.TemplateModel
import com.example.domain.model.TextAlignmentOption
import com.example.domain.model.TextAnimationType
import com.example.domain.model.TextElementStyle
import com.example.media.FrameRenderer
import com.example.ui.components.ColorSwatchRow
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors
import com.example.ui.viewmodel.StudioToolTab
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.TextTargetElement
import kotlin.math.roundToInt

@Composable
fun StudioToolInspector(
    tool: StudioToolTab,
    project: ProjectConfig,
    textTarget: TextTargetElement,
    templates: List<TemplateModel>,
    viewModel: StudioViewModel,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onOpenReciterPicker: () -> Unit,
    onDownloadProjectAudio: () -> Unit,
    onOpenSyncScreen: () -> Unit,
    onSaveAsTemplate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    val style = viewModel.currentTargetStyle(project)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (tool) {
            StudioToolTab.DESIGN -> {
                SectionLabel("نسبة أبعاد الفيديو")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AspectRatioOption.entries.forEach { ratio ->
                        val selected = project.aspectRatio == ratio
                        PillOption(
                            label = ratio.label,
                            selected = selected,
                            onClick = { viewModel.updateProjectAspectRatio(ratio) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                SectionLabel("تطبيق قالب سريع")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(templates, key = { it.id }) { tpl ->
                        Surface(
                            modifier = Modifier
                                .width(130.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.applyTemplate(tpl) },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.border),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = tpl.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accentLight,
                                    maxLines = 1,
                                )
                                Text(
                                    text = tpl.category.arabicName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onSaveAsTemplate,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, tint = palette.accent)
                    Spacer(Modifier.width(8.dp))
                    Text("حفظ التصميم الحالي كقالب مخصص", color = palette.accentLight)
                }
            }

            StudioToolTab.BACKGROUND -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPickImage,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.accent),
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("استيراد صورة", color = palette.accentLight, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onPickVideo,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.accent),
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("استيراد فيديو", color = palette.accentLight, fontSize = 12.sp)
                    }
                }

                SectionLabel("خلفيات مدمجة")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(SeedData.builtInBackgrounds, key = { it.id }) { bg ->
                        val selected = project.background.type == BackgroundType.BUILTIN && project.background.builtInId == bg.id
                        val resId = FrameRenderer.drawableResForKey(bg.drawableKey)
                        Box(
                            modifier = Modifier
                                .size(width = 84.dp, height = 104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.border,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    viewModel.updateProject { p ->
                                        p.copy(
                                            background = p.background.copy(
                                                type = BackgroundType.BUILTIN,
                                                builtInId = bg.id,
                                                gradientStartArgb = bg.gradientStartHex,
                                                gradientEndArgb = bg.gradientEndHex,
                                            )
                                        )
                                    }
                                },
                        ) {
                            if (resId != null) {
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = bg.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(bg.gradientStartHex), Color(bg.gradientEndHex))
                                            )
                                        )
                                )
                            }
                            Text(
                                text = bg.title,
                                fontSize = 10.sp,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .padding(4.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }

                LabeledSlider("التكبير (Zoom)", project.background.zoom, 1f..2.5f) { v ->
                    viewModel.updateProject { it.copy(background = it.background.copy(zoom = v)) }
                }
                LabeledSlider("الإزاحة الأفقية", project.background.panX, -1f..1f) { v ->
                    viewModel.updateProject { it.copy(background = it.background.copy(panX = v)) }
                }
                LabeledSlider("الإزاحة العمودية", project.background.panY, -1f..1f) { v ->
                    viewModel.updateProject { it.copy(background = it.background.copy(panY = v)) }
                }
                LabeledSlider("تعتيم الطبقة الداكنة", project.background.overlayOpacity, 0f..0.9f) { v ->
                    viewModel.updateProject { it.copy(background = it.background.copy(overlayOpacity = v)) }
                }
                LabeledSlider("الضبابية (Blur)", project.background.blurRadius, 0f..20f) { v ->
                    viewModel.updateProject { it.copy(background = it.background.copy(blurRadius = v)) }
                }
                LabeledSlider("السطوع", project.background.brightness, -0.4f..0.4f) { v ->
                    viewModel.updateProject { it.copy(background = it.background.copy(brightness = v)) }
                }
                LabeledSlider("التباين", project.background.contrast, 0.5f..1.8f) { v ->
                    viewModel.updateProject { it.copy(background = it.background.copy(contrast = v)) }
                }
                LabeledSlider("التشبع اللوني", project.background.saturation, 0f..1.8f) { v ->
                    viewModel.updateProject { it.copy(background = it.background.copy(saturation = v)) }
                }

                SectionLabel("تأثير أجواء متحركة")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AmbientEffectType.entries) { eff ->
                        FilterChip(
                            selected = project.background.ambientEffect == eff,
                            onClick = { viewModel.updateProject { it.copy(background = it.background.copy(ambientEffect = eff)) } },
                            label = { Text(eff.arabicName, fontSize = 12.sp) },
                        )
                    }
                }
            }

            StudioToolTab.TEXT -> {
                SectionLabel("نمط عرض الدعاء")
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(DuaDisplayMode.entries) { mode ->
                        PillOption(
                            label = mode.arabicName,
                            selected = project.displayMode == mode,
                            onClick = { viewModel.updateProject { it.copy(displayMode = mode) } },
                        )
                    }
                }

                OutlinedTextField(
                    value = project.duaTitle,
                    onValueChange = { title -> viewModel.updateProject { it.copy(duaTitle = title) } },
                    label = { Text("عنوان الدعاء") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = project.duaFullText,
                    onValueChange = { txt -> viewModel.updateProject { it.copy(duaFullText = txt) } },
                    label = { Text("نص الدعاء الكامل (يدعم الأسطر اليدوية)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = project.duaSource,
                    onValueChange = { src -> viewModel.updateProject { it.copy(duaSource = src) } },
                    label = { Text("المصدر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            StudioToolTab.FONTS -> {
                TargetElementSelector(textTarget, viewModel::selectTextTarget)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("إظهار هذا العنصر", color = palette.textPrimary)
                    Switch(
                        checked = style.visible,
                        onCheckedChange = { vis -> viewModel.updateSelectedTextStyle { it.copy(visible = vis) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = palette.accent),
                    )
                }
                SectionLabel("نوع الخط")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DuaFontOption.entries.forEach { font ->
                        PillOption(
                            label = font.arabicName.substringBefore(" "),
                            selected = style.font == font,
                            onClick = { viewModel.updateSelectedTextStyle { it.copy(font = font) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("خط عريض (Bold)", color = palette.textPrimary)
                    Switch(
                        checked = style.isBold,
                        onCheckedChange = { b -> viewModel.updateSelectedTextStyle { it.copy(isBold = b) } },
                    )
                }

                SectionLabel("محاذاة النص")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextAlignmentOption.entries.forEach { align ->
                        PillOption(
                            label = align.arabicName,
                            selected = style.alignment == align,
                            onClick = { viewModel.updateSelectedTextStyle { it.copy(alignment = align) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                LabeledSlider("حجم الخط (${style.fontSizeSp.roundToInt()})", style.fontSizeSp, 10f..48f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(fontSizeSp = v) }
                }
                LabeledSlider("تباعد الأسطر", style.lineSpacingMultiplier, 1.0f..2.1f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(lineSpacingMultiplier = v) }
                }
                LabeledSlider("تباعد الأحرف", style.letterSpacingSp, -1f..6f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(letterSpacingSp = v) }
                }
                LabeledSlider("الموضع العمودي", style.positionY, 0.08f..0.94f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(positionY = v) }
                }
                LabeledSlider("الموضع الأفقي", style.positionX, 0.1f..0.9f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(positionX = v) }
                }
            }

            StudioToolTab.COLORS -> {
                TargetElementSelector(textTarget, viewModel::selectTextTarget)
                SectionLabel("لون النص")
                ColorSwatchRow(
                    selectedColorArgb = style.colorArgb,
                    onSelectColor = { c -> viewModel.updateSelectedTextStyle { it.copy(colorArgb = c) } },
                )
                SectionLabel("خلفية خلف النص")
                ColorSwatchRow(
                    selectedColorArgb = style.backgroundBoxColorArgb,
                    onSelectColor = { c -> viewModel.updateSelectedTextStyle { it.copy(backgroundBoxColorArgb = c) } },
                )
                LabeledSlider("شفافية خلفية النص", style.backgroundBoxOpacity, 0f..0.85f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(backgroundBoxOpacity = v) }
                }
                LabeledSlider("شفافية العنصر", style.opacity, 0.1f..1f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(opacity = v) }
                }
            }

            StudioToolTab.SHADOW_OUTLINE -> {
                TargetElementSelector(textTarget, viewModel::selectTextTarget)
                LabeledSlider("حجم الظل", style.shadowRadius, 0f..24f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(shadowRadius = v) }
                }
                SectionLabel("لون الظل")
                ColorSwatchRow(
                    selectedColorArgb = style.shadowColorArgb,
                    onSelectColor = { c -> viewModel.updateSelectedTextStyle { it.copy(shadowColorArgb = c) } },
                )
                LabeledSlider("سُمك الإطار الخارجي", style.outlineWidth, 0f..6f) { v ->
                    viewModel.updateSelectedTextStyle { it.copy(outlineWidth = v) }
                }
                SectionLabel("لون الإطار الخارجي")
                ColorSwatchRow(
                    selectedColorArgb = style.outlineColorArgb,
                    onSelectColor = { c -> viewModel.updateSelectedTextStyle { it.copy(outlineColorArgb = c) } },
                )
            }

            StudioToolTab.ANIMATION -> {
                SectionLabel("حركة ظهور نص الدعاء")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TextAnimationType.entries) { anim ->
                        FilterChip(
                            selected = project.textAnimation == anim,
                            onClick = { viewModel.updateProject { it.copy(textAnimation = anim) } },
                            label = { Text(anim.arabicName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = Color(0xFF1A1204),
                            ),
                        )
                    }
                }
            }

            StudioToolTab.SIGNATURE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("إظهار التوقيع", color = palette.textPrimary)
                    Switch(
                        checked = project.signatureStyle.visible,
                        onCheckedChange = { vis ->
                            viewModel.updateProject { it.copy(signatureStyle = it.signatureStyle.copy(visible = vis)) }
                        },
                    )
                }
                OutlinedTextField(
                    value = project.signatureText,
                    onValueChange = { sig -> viewModel.updateProject { it.copy(signatureText = sig) } },
                    label = { Text("نص التوقيع") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                SectionLabel("لون التوقيع")
                ColorSwatchRow(
                    selectedColorArgb = project.signatureStyle.colorArgb,
                    onSelectColor = { c ->
                        viewModel.updateProject { it.copy(signatureStyle = it.signatureStyle.copy(colorArgb = c)) }
                    },
                )
                LabeledSlider("حجم التوقيع", project.signatureStyle.fontSizeSp, 9f..24f) { v ->
                    viewModel.updateProject { it.copy(signatureStyle = it.signatureStyle.copy(fontSizeSp = v)) }
                }
                LabeledSlider("الشفافية", project.signatureStyle.opacity, 0.1f..1f) { v ->
                    viewModel.updateProject { it.copy(signatureStyle = it.signatureStyle.copy(opacity = v)) }
                }
                LabeledSlider("الموضع العمودي", project.signatureStyle.positionY, 0.06f..0.95f) { v ->
                    viewModel.updateProject { it.copy(signatureStyle = it.signatureStyle.copy(positionY = v)) }
                }
            }

            StudioToolTab.AUDIO -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (project.audio.reciterName.isNotBlank()) {
                                "التلاوة الحالية: ${project.audio.reciterName}"
                            } else {
                                "لا توجد تلاوة محددة حالياً"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentLight,
                        )
                        Text(
                            text = project.audio.audioDisplayName.ifBlank { "اختر قارئاً من المكتبة السحابية" },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (project.audio.isOfflineCached) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = NoorColors.EmeraldSuccess,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "محفوظة على الجهاز بدون إنترنت",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NoorColors.EmeraldSuccess,
                                )
                            } else if (project.audio.recordingId != null) {
                                Text(
                                    text = "بث سحابي مباشر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenReciterPicker,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.accent),
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اختيار من المكتبة", color = palette.accentLight, fontSize = 12.sp)
                    }
                    if (project.audio.recordingId != null && !project.audio.isOfflineCached) {
                        OutlinedButton(
                            onClick = onDownloadProjectAudio,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تنزيل للملفات", color = palette.textPrimary, fontSize = 12.sp)
                        }
                    }
                }

                LabeledSlider("مستوى صوت الدعاء (${(project.audio.mainVolume * 100).roundToInt()}%)", project.audio.mainVolume, 0f..1.2f) { v ->
                    viewModel.updateProject { it.copy(audio = it.audio.copy(mainVolume = v)) }
                }

                val maxDur = project.audio.totalDurationMs.coerceAtLeast(5_000L).toFloat()
                LabeledSlider("بداية القص (${formatDurationMs(project.audio.trimStartMs)})", project.audio.trimStartMs.toFloat(), 0f..(maxDur - 2_000f).coerceAtLeast(1_000f)) { v ->
                    val newStart = v.toLong()
                    viewModel.updateProject {
                        it.copy(
                            audio = it.audio.copy(
                                trimStartMs = newStart,
                                trimEndMs = it.audio.trimEndMs.coerceAtLeast(newStart + 2_000L),
                            )
                        )
                    }
                }
                LabeledSlider("نهاية القص (${formatDurationMs(project.audio.trimEndMs)})", project.audio.trimEndMs.toFloat(), (project.audio.trimStartMs + 2_000f)..maxDur) { v ->
                    viewModel.updateProject { it.copy(audio = it.audio.copy(trimEndMs = v.toLong())) }
                }
                LabeledSlider("تلاشي الدخول (${project.audio.fadeInMs} ms)", project.audio.fadeInMs.toFloat(), 0f..3_000f) { v ->
                    viewModel.updateProject { it.copy(audio = it.audio.copy(fadeInMs = v.toLong())) }
                }
                LabeledSlider("تلاشي الخروج (${project.audio.fadeOutMs} ms)", project.audio.fadeOutMs.toFloat(), 0f..3_000f) { v ->
                    viewModel.updateProject { it.copy(audio = it.audio.copy(fadeOutMs = v.toLong())) }
                }
            }

            StudioToolTab.SYNC -> {
                Text(
                    text = "عدد المقاطع الحالية: ${project.segments.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentLight,
                )
                Text(
                    text = "اضبط توقيت كل جملة من الدعاء بدقة مع الصوت أو انتقل إلى محرر المزامنة الكامل.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                GoldPrimaryButton(
                    text = "فتح استوديو مزامنة الدعاء",
                    icon = Icons.Filled.Sync,
                    onClick = onOpenSyncScreen,
                    testTag = "open_sync_editor_button",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.autoSplitSegments() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("تقسيم تلقائي", color = palette.textPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.distributeSegmentsEvenly() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("توزيع التوقيت", color = palette.textPrimary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetElementSelector(
    selected: TextTargetElement,
    onSelect: (TextTargetElement) -> Unit,
) {
    val palette = LocalNoorPalette.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(TextTargetElement.entries) { target ->
            val active = target == selected
            FilterChip(
                selected = active,
                onClick = { onSelect(target) },
                label = { Text(target.arabicLabel, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = palette.accent,
                    selectedLabelColor = Color(0xFF1A1204),
                ),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalNoorPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = palette.textSecondary,
    )
}

@Composable
private fun PillOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accent else palette.surfaceElevated)
            .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF1A1204) else palette.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalNoorPalette.current
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentLight,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.surfaceElevated,
            ),
        )
    }
}
