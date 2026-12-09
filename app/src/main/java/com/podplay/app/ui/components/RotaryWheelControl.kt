package com.podplay.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.frostedGlass
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rotary scrolling and playback shortcuts for the browsing panel.
 */
@Composable
fun RotaryWheelControl(
    isPlaying: Boolean,
    hasTrack: Boolean,
    onRotateStep: (Float) -> Unit,
    onCenterClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onUpClick: () -> Unit,
    onDownClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 204.dp
) {
    val haptics = LocalHapticFeedback.current
    val rotateStep by rememberUpdatedState(onRotateStep)
    var wheelCenterPx by remember { mutableFloatStateOf(0f) }
    var activeAngle by remember { mutableFloatStateOf(0f) }
    var accumulatedTickAngle by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(diameter)
            .frostedGlass(shape = CircleShape, strong = true)
            .background(Color(0xFF171E2B))
            .onSizeChanged { size ->
                wheelCenterPx = size.width / 2f
            }
            .pointerInput(Unit) {
                var prevAngle = 0f
                detectDragGestures(
                    onDragStart = { offset ->
                        accumulatedTickAngle = 0f
                        prevAngle = angleDegrees(offset.x - wheelCenterPx, offset.y - wheelCenterPx)
                        activeAngle = prevAngle
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val newAngle = angleDegrees(change.position.x - wheelCenterPx, change.position.y - wheelCenterPx)
                        var delta = newAngle - prevAngle
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        prevAngle = newAngle
                        activeAngle = newAngle

                        accumulatedTickAngle += delta
                        if (kotlin.math.abs(accumulatedTickAngle) >= 12f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            accumulatedTickAngle = 0f
                        }
                        rotateStep(delta)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val ringRadius = radius * 0.72f

            // Outer recessed glass track
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x22FFFFFF)),
                    radius = radius
                ),
                radius = radius - 6.dp.toPx(),
                style = Stroke(width = 36.dp.toPx())
            )

            // Subtle radial tick marks around the wheel
            for (deg in 0 until 360 step 15) {
                val rad = deg * PI / 180.0
                val inner = radius * 0.84f
                val outer = radius * 0.90f
                drawLine(
                    color = Color(0x40FFFFFF),
                    start = Offset(
                        center.x + (inner * cos(rad)).toFloat(),
                        center.y + (inner * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outer * cos(rad)).toFloat(),
                        center.y + (outer * sin(rad)).toFloat()
                    ),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Glowing thumb indicator dot along the ring
            val thumbRad = activeAngle * PI / 180.0
            drawCircle(
                color = PodPlayColors.AccentIce.copy(alpha = 0.65f),
                radius = 5.dp.toPx(),
                center = Offset(
                    center.x + (ringRadius * cos(thumbRad)).toFloat(),
                    center.y + (ringRadius * sin(thumbRad)).toFloat()
                )
            )
        }

        IconButton(onClick = onUpClick, modifier = Modifier.align(Alignment.TopCenter)) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Scroll up")
        }
        IconButton(onClick = onDownClick, modifier = Modifier.align(Alignment.BottomCenter)) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Scroll down")
        }
        IconButton(onClick = onPreviousClick, enabled = hasTrack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track")
        }
        IconButton(onClick = onNextClick, enabled = hasTrack, modifier = Modifier.align(Alignment.CenterEnd)) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
        }

        // Center frosted orb
        Box(
            modifier = Modifier
                .size(60.dp)
                .frostedGlass(shape = CircleShape, strong = true)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCenterClick()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    !hasTrack -> Icons.Rounded.Search
                    isPlaying -> Icons.Rounded.Pause
                    else -> Icons.Rounded.PlayArrow
                },
                contentDescription = when {
                    !hasTrack -> "Find a song"
                    isPlaying -> "Pause"
                    else -> "Play"
                },
                tint = PodPlayColors.TextPrimary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

private fun angleDegrees(dx: Float, dy: Float): Float {
    return (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
}
