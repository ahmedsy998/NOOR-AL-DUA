package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String = "gold_button",
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(
                brush = if (enabled) NoorColors.GoldGradientBrush else Brush.horizontalGradient(
                    listOf(Color(0xFF3A3A44), Color(0xFF2B2B33))
                )
            )
            .border(
                width = 1.dp,
                color = if (enabled) NoorColors.GoldLight.copy(alpha = 0.5f) else Color.Transparent,
                shape = shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color(0xFF1A1204) else NoorColors.MutedSlate,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) Color(0xFF1A1204) else NoorColors.MutedSlate,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun NoorCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalNoorPalette.current
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = palette.surface,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) palette.accent else palette.border,
        ),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun NoorTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalNoorPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_bar_back"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = palette.textPrimary,
                )
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
            ),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = actions,
        )
    }
}

enum class MainNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
    LIBRARY("المكتبة", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    RECITERS("المقرئون", Icons.Filled.Mic, Icons.Outlined.Mic),
    PROJECTS("المشاريع", Icons.Filled.Folder, Icons.Outlined.Folder),
    TEMPLATES("القوالب", Icons.Filled.Layers, Icons.Outlined.Layers),
}

@Composable
fun NoorBottomNavBar(
    currentTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
) {
    val palette = LocalNoorPalette.current
    Surface(
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainNavTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = if (selected) palette.accent else palette.textSecondary.copy(alpha = 0.65f),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) palette.accent else palette.textSecondary.copy(alpha = 0.65f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun IslamicGeometricBackground(
    modifier: Modifier = Modifier,
    accentColor: Color = NoorColors.GoldPrimary,
) {
    Canvas(modifier = modifier) {
        val step = 120.dp.toPx()
        val r = 28.dp.toPx()
        var y = step / 2f
        while (y < size.height + step) {
            var x = step / 2f
            while (x < size.width + step) {
                drawEightPointStar(
                    center = Offset(x, y),
                    radius = r,
                    color = accentColor.copy(alpha = 0.045f),
                )
                x += step
            }
            y += step
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEightPointStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val path = androidx.compose.ui.graphics.Path()
    val innerR = radius * 0.45f
    for (i in 0 until 16) {
        val angle = (i * PI / 8.0)
        val r = if (i % 2 == 0) radius else innerR
        val px = center.x + (r * cos(angle)).toFloat()
        val py = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = 1.2f))
}

@Composable
fun AudioWaveformView(
    peaks: List<Float>,
    progressFraction: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barHeight: Dp = 56.dp,
) {
    val bars = if (peaks.isEmpty()) {
        List(48) { idx ->
            val wave = kotlin.math.abs(sin(idx * 0.45)) * 0.55 + 0.25
            wave.toFloat()
        }
    } else {
        peaks
    }

    val palette = LocalNoorPalette.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceElevated)
            .pointerInput(bars.size) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        val count = bars.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val barW = (slotWidth * 0.58f).coerceAtLeast(2f)
        val maxH = size.height
        val centerY = maxH / 2f

        bars.forEachIndexed { idx, amp ->
            val frac = idx.toFloat() / count
            val isActive = frac <= progressFraction
            val h = (amp.coerceIn(0.1f, 1f) * maxH).coerceAtLeast(4f)
            val left = idx * slotWidth + (slotWidth - barW) / 2f
            drawRoundRect(
                color = if (isActive) palette.accent else palette.textSecondary.copy(alpha = 0.35f),
                topLeft = Offset(left, centerY - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }

        // Playhead line
        val headX = (progressFraction.coerceIn(0f, 1f) * size.width)
        drawLine(
            color = NoorColors.GoldLight,
            start = Offset(headX, 0f),
            end = Offset(headX, size.height),
            strokeWidth = 3f,
        )
    }
}

@Composable
fun ColorSwatchRow(
    selectedColorArgb: Long,
    onSelectColor: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val swatches = listOf(
        0xFFF7F8FAL, // Ivory White
        0xFFE2B75BL, // Metallic Gold
        0xFFF6D98BL, // Light Gold
        0xFFB8C1D1L, // Soft Silver
        0xFF9EC5FFL, // Sky Blue
        0xFF7BE0B2L, // Soft Emerald
        0xFFFFB4A2L, // Warm Peach
        0xFF070A12L, // Obsidian Black
    )
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(swatches) { colorLong ->
            val selected = colorLong == selectedColorArgb
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(colorLong))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) NoorColors.GoldLight else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape,
                    )
                    .clickable { onSelectColor(colorLong) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = if (colorLong == 0xFF070A12L) Color.White else Color.Black,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
