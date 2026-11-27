package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object NoorColors {
    val ObsidianBlack = Color(0xFF070A12)
    val MidnightNavy = Color(0xFF0D1322)
    val DeepSlateNavy = Color(0xFF141C30)
    val ElevatedNavy = Color(0xFF1A243C)
    val CardBorder = Color(0xFF26314A)
    val SubtleDivider = Color(0xFF1E273D)

    val GoldLight = Color(0xFFF6D98B)
    val GoldPrimary = Color(0xFFE2B75B)
    val GoldDeep = Color(0xFFC28E2E)
    val GoldMuted = Color(0xFF8C6B2D)

    val IvoryWhite = Color(0xFFF7F8FA)
    val SoftSilver = Color(0xFFB8C1D1)
    val MutedSlate = Color(0xFF6E7B91)

    val EmeraldSuccess = Color(0xFF2FA36B)
    val CrimsonDanger = Color(0xFFE05353)
    val AmberWarning = Color(0xFFE8A435)

    val GoldGradientBrush = Brush.horizontalGradient(
        colors = listOf(GoldLight, GoldPrimary, GoldDeep)
    )

    val GoldVerticalBrush = Brush.verticalGradient(
        colors = listOf(GoldLight, GoldPrimary, GoldDeep)
    )

    val NavyCardBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF151E34), Color(0xFF0D1322))
    )
}
