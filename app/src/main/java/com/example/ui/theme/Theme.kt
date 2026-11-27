package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class NoorThemePalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val accent: Color,
    val accentLight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
)

enum class AppThemeMode(val id: String, val arabicLabel: String, val englishLabel: String) {
    LUXURY_NAVY("luxury_navy", "أزرق ليلي فاخر", "Luxury Night Navy"),
    OBSIDIAN_BLACK("obsidian_black", "أسود حالك ملكي", "Royal Obsidian"),
    WARM_GOLD_DARK("warm_gold_dark", "ذهبي داكن دافئ", "Warm Dark Gold"),
}

val LocalNoorPalette = staticCompositionLocalOf {
    NoorThemePalette(
        background = NoorColors.ObsidianBlack,
        surface = NoorColors.MidnightNavy,
        surfaceElevated = NoorColors.DeepSlateNavy,
        border = NoorColors.CardBorder,
        accent = NoorColors.GoldPrimary,
        accentLight = NoorColors.GoldLight,
        textPrimary = NoorColors.IvoryWhite,
        textSecondary = NoorColors.SoftSilver,
    )
}

private val NoorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NoorAlDuaTheme(
    themeMode: AppThemeMode = AppThemeMode.LUXURY_NAVY,
    isRtl: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = when (themeMode) {
        AppThemeMode.LUXURY_NAVY -> NoorThemePalette(
            background = Color(0xFF070A12),
            surface = Color(0xFF0D1322),
            surfaceElevated = Color(0xFF141C30),
            border = Color(0xFF26314A),
            accent = NoorColors.GoldPrimary,
            accentLight = NoorColors.GoldLight,
            textPrimary = NoorColors.IvoryWhite,
            textSecondary = NoorColors.SoftSilver,
        )
        AppThemeMode.OBSIDIAN_BLACK -> NoorThemePalette(
            background = Color(0xFF030407),
            surface = Color(0xFF0A0D14),
            surfaceElevated = Color(0xFF121722),
            border = Color(0xFF222836),
            accent = NoorColors.GoldPrimary,
            accentLight = NoorColors.GoldLight,
            textPrimary = NoorColors.IvoryWhite,
            textSecondary = NoorColors.SoftSilver,
        )
        AppThemeMode.WARM_GOLD_DARK -> NoorThemePalette(
            background = Color(0xFF0A0908),
            surface = Color(0xFF151310),
            surfaceElevated = Color(0xFF201C16),
            border = Color(0xFF3A3122),
            accent = Color(0xFFE7BD64),
            accentLight = Color(0xFFF9E09C),
            textPrimary = Color(0xFFFAF6EE),
            textSecondary = Color(0xFFCBBFA9),
        )
    }

    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = Color(0xFF1A1204),
        primaryContainer = palette.surfaceElevated,
        onPrimaryContainer = palette.accentLight,
        secondary = palette.accentLight,
        onSecondary = Color(0xFF1A1204),
        secondaryContainer = palette.surface,
        onSecondaryContainer = palette.textPrimary,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        error = NoorColors.CrimsonDanger,
        onError = Color.White,
    )

    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalNoorPalette provides palette,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoorTypography,
            shapes = NoorShapes,
            content = content,
        )
    }
}
