package com.podplay.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PodPlayColors {
    val Display = Color(0xFF050505)
    val Obsidian = Color.Black
    val Deck = Color(0xFF191919)
    val DeckHighlight = Color(0xFF292929)
    val DeepSlate = Color(0xFF101010)
    val AccentIce = Color.White
    val AccentCyan = Color.White
    val AccentViolet = Color.LightGray
    val GlassFill = Color(0x28FFFFFF)
    val GlassFillStrong = Color(0x3DFFFFFF)
    val GlassBorder = Color(0x45FFFFFF)
    val GlassBorderSubtle = Color(0x22FFFFFF)
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFF8E8E93)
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
        fontSize = 27.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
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
        lineHeight = 18.sp,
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
        typography = PodPlayTypography
    ) {
        CompositionLocalProvider(LocalContentColor provides PodPlayColors.TextPrimary, content = content)
    }
}
