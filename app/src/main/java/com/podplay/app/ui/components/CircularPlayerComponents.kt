package com.podplay.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.podplay.app.data.model.PlayerUiState
import com.podplay.app.ui.theme.GlassCircleButton
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.frostedGlass
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signature round music player disc: circular artwork framed by a tactile radial
 * scrub ring that lets you drag or tap anywhere around the circle to seek.
 */
@Composable
fun CircularScrubDisc(
    artworkUrl: String?,
    progress: Float,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 286.dp
) {
    val haptics = LocalHapticFeedback.current
    var boxCenter by remember { mutableFloatStateOf(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "discRotation")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discSpin"
    )

    fun offsetToProgress(offset: Offset): Float {
        val dx = offset.x - boxCenter
        val dy = offset.y - boxCenter
        // Top of circle (-90 deg) maps to 0f, clockwise to 1f
        val deg = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 90f + 360f) % 360f
        return (deg / 360f).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .size(size)
            .onSizeChanged { boxCenter = it.width / 2f }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeekFraction(offsetToProgress(offset))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onSeekFraction(offsetToProgress(change.position))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer radial scrub ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Frosted ring track
            drawArc(
                color = Color(0x2DFFFFFF),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active glowing progress sweep
            val sweep = (progress.coerceIn(0f, 1f)) * 360f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        PodPlayColors.AccentIce,
                        PodPlayColors.AccentCyan,
                        PodPlayColors.AccentViolet,
                        PodPlayColors.AccentIce
                    )
                ),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Scrub knob at current angle
            val knobRad = (sweep - 90f) * PI / 180.0
            val ringRadius = arcSize.width / 2f
            val cx = this.size.width / 2f + (ringRadius * cos(knobRad)).toFloat()
            val cy = this.size.height / 2f + (ringRadius * sin(knobRad)).toFloat()
            drawCircle(
                color = Color.White,
                radius = 7.dp.toPx(),
                center = Offset(cx, cy)
            )
        }

        // Frosted inner glass bezel + rotating circular album art
        Box(
            modifier = Modifier
                .size(size - 44.dp)
                .frostedGlass(shape = CircleShape, strong = true)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = "Album artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .rotate(if (isPlaying) spinAngle else 0f)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0x331B2840)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = PodPlayColors.AccentIce,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            // Subtle vinyl/iPod center glass ring
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .frostedGlass(shape = CircleShape, strong = true)
            )

            if (isBuffering) {
                CircularProgressIndicator(
                    color = PodPlayColors.AccentIce,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(56.dp)
                )
            }
        }
    }
}

/**
 * Floating frosted-glass round mini-player dock shown above bottom navigation.
 */
@Composable
fun FloatingRoundMiniPlayer(
    playerState: PlayerUiState,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack ?: return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .frostedGlass(shape = RoundedCornerShape(36.dp), strong = true)
            .clickable(onClick = onOpenNowPlaying)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular art thumbnail with subtle progress ring
        Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { playerState.progress },
                color = PodPlayColors.AccentIce,
                trackColor = Color(0x28FFFFFF),
                strokeWidth = 2.5.dp,
                modifier = Modifier.fillMaxSize()
            )
            if (!track.artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = PodPlayColors.AccentIce,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        GlassCircleButton(onClick = onTogglePlayPause, size = 40.dp, strong = true) {
            Icon(
                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Play or Pause",
                tint = PodPlayColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        GlassCircleButton(onClick = onSkipNext, size = 40.dp) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = PodPlayColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    SEARCH("Search", Icons.Rounded.Search),
    LIBRARY("Library", Icons.Rounded.LibraryMusic)
}

@Composable
fun CircularNavDock(
    selectedTab: MainTab,
    isWheelOpen: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onToggleWheel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .frostedGlass(shape = RoundedCornerShape(34.dp), strong = true)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .then(
                            if (selected) Modifier.frostedGlass(shape = RoundedCornerShape(24.dp), strong = true)
                            else Modifier
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) PodPlayColors.AccentIce else PodPlayColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = PodPlayColors.TextPrimary
                        )
                    }
                }
            }
        }

        // Circular rotary-wheel toggle button
        GlassCircleButton(
            onClick = onToggleWheel,
            size = 54.dp,
            strong = isWheelOpen
        ) {
            Icon(
                imageVector = Icons.Rounded.Dialpad,
                contentDescription = "Toggle Rotary Wheel",
                tint = if (isWheelOpen) PodPlayColors.AccentIce else PodPlayColors.TextPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
