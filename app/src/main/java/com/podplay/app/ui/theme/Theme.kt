package com.podplay.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PodPlayColors {
    val Obsidian = Color(0xFF070B12)
    val DeepSlate = Color(0xFF0E1522)
    val AccentIce = Color(0xFF8FD3FF)
    val AccentCyan = Color(0xFF64E8DE)
    val AccentViolet = Color(0xFFA992FF)
    val GlassFill = Color(0x28FFFFFF)
    val GlassFillStrong = Color(0x3DFFFFFF)
    val GlassBorder = Color(0x45FFFFFF)
    val GlassBorderSubtle = Color(0x22FFFFFF)
    val TextPrimary = Color(0xFFF6F9FF)
    val TextSecondary = Color(0xB8DDE8F8)
}

private val PodPlayDarkScheme = darkColorScheme(
    primary = PodPlayColors.AccentIce,
    onPrimary = PodPlayColors.Obsidian,
    secondary = PodPlayColors.AccentViolet,
    background = PodPlayColors.Obsidian,
    surface = PodPlayColors.DeepSlate,
    onBackground = PodPlayColors.TextPrimary,
    onSurface = PodPlayColors.TextPrimary,
    onSurfaceVariant = PodPlayColors.TextSecondary
)

private val PodPlayTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        color = PodPlayColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = PodPlayColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = PodPlayColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        color = PodPlayColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp,
        color = PodPlayColors.TextSecondary
    )
)

@Composable
fun PodPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PodPlayDarkScheme,
        typography = PodPlayTypography,
        content = content
    )
}
