package com.podplay.app.ui.theme

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/**
 * Full-screen dynamically blurred album-art backdrop with soft ambient radial tints
 * and a dark frosted scrim for legible glass UI across all screens.
 */
@Composable
fun DynamicBlurredBackdrop(
    artworkUrl: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PodPlayColors.Obsidian)
    ) {
        // Ambient radial color glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1E3A5F).copy(alpha = 0.55f),
                            Color(0xFF1A1638).copy(alpha = 0.45f),
                            PodPlayColors.Obsidian
                        ),
                        center = Offset(380f, 360f),
                        radius = 1200f
                    )
                )
        )

        Crossfade(targetState = artworkUrl, label = "backdropArt") { url ->
            if (!url.isNullOrBlank()) {
                val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(56.dp)
                } else {
                    Modifier
                }
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.52f)
                        .then(blurModifier)
                )
            }
        }

        // Frosted vignette scrim so glass surfaces and text always pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x8A070B12),
                            Color(0x660A101B),
                            Color(0xCC06090F)
                        )
                    )
                )
        )
    }
}

fun Modifier.frostedGlass(
    shape: Shape = RoundedCornerShape(26.dp),
    strong: Boolean = false
): Modifier {
    val topColor = if (strong) Color(0x40FFFFFF) else Color(0x28FFFFFF)
    val bottomColor = if (strong) Color(0x1EFFFFFF) else Color(0x10FFFFFF)
    return this
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(topColor, bottomColor)
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    PodPlayColors.GlassBorder,
                    PodPlayColors.GlassBorderSubtle
                )
            ),
            shape = shape
        )
}

@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    strong: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .frostedGlass(shape = CircleShape, strong = strong)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}
