package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.DuaCategory
import com.example.domain.model.DuaItem
import com.example.domain.model.ProjectConfig
import com.example.media.FrameRenderer
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.NoorCard
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors

@Composable
fun HomeScreen(
    allDuas: List<DuaItem>,
    recentProjects: List<ProjectConfig>,
    onCreateNewVideo: () -> Unit,
    onOpenDuaLibrary: (String?) -> Unit,
    onOpenReciters: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProject: (ProjectConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    val featuredCategories = remember {
        listOf(
            DuaCategory.MORNING,
            DuaCategory.HEALING,
            DuaCategory.RIZQ,
            DuaCategory.EVENING,
            DuaCategory.RAMADAN,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        IslamicGeometricBackground(modifier = Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Welcome Header matching reference
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_noor_emblem),
                            contentDescription = "شعار نور الدعاء",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(1.dp, palette.accent.copy(alpha = 0.5f), CircleShape),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "نُور الدُّعَاء",
                                fontFamily = AmiriFontFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentLight,
                            )
                            Text(
                                text = "أهلاً بك في استوديو الأدعية المرئية",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(palette.surface)
                            .border(1.dp, palette.border, CircleShape)
                            .testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "الإعدادات",
                            tint = palette.textSecondary,
                        )
                    }
                }
            }

            // Featured Banner Card matching reference
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .clickable { onCreateNewVideo() }
                        .testTag("home_featured_banner"),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bg_sunset_mosque),
                        contentDescription = "اصنع فيديو دعاء احترافياً",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        NoorColors.ObsidianBlack.copy(alpha = 0.85f),
                                        NoorColors.ObsidianBlack.copy(alpha = 0.45f),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp),
                    ) {
                        Text(
                            text = "اصنع فيديو دعاء احترافياً",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = NoorColors.IvoryWhite,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "بخطوات بسيطة ومزامنة دقيقة مع الصوت",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NoorColors.GoldLight,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NoorColors.GoldPrimary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, NoorColors.GoldPrimary.copy(alpha = 0.5f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = NoorColors.GoldLight,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "افتح الاستوديو",
                                    fontSize = 12.sp,
                                    color = NoorColors.GoldLight,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            // Primary Gold CTA Button
            item {
                GoldPrimaryButton(
                    text = "إنشاء فيديو جديد",
                    icon = Icons.Filled.Add,
                    onClick = onCreateNewVideo,
                    testTag = "home_create_video_button",
                )
            }

            // 2x2 Shortcut Grid matching reference
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HomeShortcutCard(
                            title = "مكتبة الأدعية",
                            subtitle = "${allDuas.size} دعاء مأثور",
                            icon = Icons.Filled.MenuBook,
                            onClick = { onOpenDuaLibrary(null) },
                            modifier = Modifier.weight(1f),
                            testTag = "shortcut_library",
                        )
                        HomeShortcutCard(
                            title = "المقرئون",
                            subtitle = "الأصوات والتلاوات",
                            icon = Icons.Filled.Mic,
                            onClick = onOpenReciters,
                            modifier = Modifier.weight(1f),
                            testTag = "shortcut_reciters",
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HomeShortcutCard(
                            title = "القوالب",
                            subtitle = "تصاميم إسلامية جاهزة",
                            icon = Icons.Filled.Layers,
                            onClick = onOpenTemplates,
                            modifier = Modifier.weight(1f),
                            testTag = "shortcut_templates",
                        )
                        HomeShortcutCard(
                            title = "مشاريعي",
                            subtitle = "${recentProjects.size} مشروع محفوظ",
                            icon = Icons.Filled.Folder,
                            onClick = onOpenProjects,
                            modifier = Modifier.weight(1f),
                            testTag = "shortcut_projects",
                        )
                    }
                }
            }

            // Featured Dua Collections row ("أدعية مميزة")
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "أدعية مميزة",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "عرض الكل",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenDuaLibrary(null) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(featuredCategories) { category ->
                            val count = allDuas.count { it.categoryId == category.id }
                            val drawableId = FrameRenderer.drawableResForKey(category.previewDrawableKey)
                                ?: R.drawable.img_bg_sunrise_nature
                            Box(
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(112.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                                    .clickable { onOpenDuaLibrary(category.id) }
                                    .testTag("featured_cat_${category.id}"),
                            ) {
                                Image(
                                    painter = painterResource(id = drawableId),
                                    contentDescription = category.arabicTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    NoorColors.ObsidianBlack.copy(alpha = 0.88f),
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = category.arabicTitle,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = NoorColors.IvoryWhite,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "$count أدعية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NoorColors.GoldLight,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recently Used Projects
            if (recentProjects.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "المشاريع الأخيرة",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "إدارة المشاريع",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenProjects() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        recentProjects.take(4).forEach { proj ->
                            NoorCard(
                                onClick = { onOpenProject(proj) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .testTag("recent_project_${proj.id}"),
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = proj.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "${proj.duaTitle} • ${proj.aspectRatio.label} • ${formatDurationMs(proj.audio.trimEndMs - proj.audio.trimStartMs)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.accent.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = "فتح",
                                            color = palette.accentLight,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HomeShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
) {
    val palette = LocalNoorPalette.current
    NoorCard(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = palette.accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
