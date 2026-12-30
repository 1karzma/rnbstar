package com.onek.rnbstar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

object RnBStarColors {
    val Bg = Color(0xFF0C0E12)
    val Surface = Color(0xFF141820)
    val Surface2 = Color(0xFF1B202B)
    val TabActiveFill = Color(0xFF1E2B3A)
    val Border = Color(0xFF262D3B)
    val BorderStrong = Color(0xFF364155)

    val TextPrimary = Color(0xFFEDF1F7)
    val TextSecondary = Color(0xFF8B95A7)
    val TextMuted = Color(0xFF647084)

    val Accent = Color(0xFF6EA4D8)
    val AccentHover = Color(0xFF83B4E3)
    val AccentInk = Color(0xFF0A1017)

    val Green = Color(0xFF3ECF8E)
    val Amber = Color(0xFFF0B429)
    val Red = Color(0xFFEF5350)
    val OverlayScrim = Color(0xB805070A)
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

private val RnBStarColorScheme = darkColorScheme(
    primary = RnBStarColors.Accent,
    onPrimary = RnBStarColors.AccentInk,
    primaryContainer = RnBStarColors.TabActiveFill,
    onPrimaryContainer = RnBStarColors.TextPrimary,
    secondary = RnBStarColors.TextSecondary,
    onSecondary = RnBStarColors.Bg,
    background = RnBStarColors.Bg,
    onBackground = RnBStarColors.TextPrimary,
    surface = RnBStarColors.Surface,
    onSurface = RnBStarColors.TextPrimary,
    surfaceVariant = RnBStarColors.Surface2,
    onSurfaceVariant = RnBStarColors.TextSecondary,
    outline = RnBStarColors.Border,
    outlineVariant = RnBStarColors.BorderStrong,
    error = RnBStarColors.Red
)

@Composable
fun RnBStarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RnBStarColorScheme,
        typography = Typography(),
        content = content
    )
}
