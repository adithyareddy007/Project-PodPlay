package com.podplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun RotaryWheelControl(
    diameter: Dp,
    isPlaying: Boolean,
    onStep: (Int) -> Unit,
    onSelect: () -> Unit,
    onMenu: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggle: () -> Unit
) {
    val step by rememberUpdatedState(onStep)
    val menu by rememberUpdatedState(onMenu)
    val previous by rememberUpdatedState(onPrevious)
    val nextTrack by rememberUpdatedState(onNext)
    val toggle by rememberUpdatedState(onToggle)
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier.size(diameter).clip(CircleShape)
            .background(Color(0xFF181818))
            .border(1.dp, Color(0xFF262626), CircleShape)
            .pointerInput(Unit) {
                fun angle(x: Float, y: Float) = Math.toDegrees(
                    atan2((y - size.height / 2.0), (x - size.width / 2.0))
                )
                var last = 0.0
                var remainder = 0.0
                detectDragGestures(
                    onDragStart = { last = angle(it.x, it.y); remainder = 0.0 },
                    onDrag = { change, _ ->
                        change.consume()
                        val next = angle(change.position.x, change.position.y)
                        remainder += (next - last + 540.0) % 360.0 - 180.0
                        last = next
                        val ticks = (remainder / 22.0).toInt()
                        if (ticks != 0) {
                            remainder -= ticks * 22
                            step(ticks)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { position ->
                    val x = position.x - size.width / 2.0
                    val y = position.y - size.height / 2.0
                    if (hypot(x, y) !in (size.width * .185)..(size.width * .5)) return@detectTapGestures
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    when (Math.toDegrees(atan2(y, x))) {
                        in -135.0..-45.0 -> menu()
                        in -45.0..45.0 -> nextTrack()
                        in 45.0..135.0 -> toggle()
                        else -> previous()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        TextButton(onClick = onMenu, modifier = Modifier.align(Alignment.TopCenter)) {
            Text("HOME", color = Color(0xFFD0D0D0), fontSize = 11.sp, letterSpacing = 1.sp)
        }
        IconButton(onClick = onPrevious, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.Rounded.SkipPrevious, "Previous track")
        }
        IconButton(onClick = onNext, modifier = Modifier.align(Alignment.CenterEnd)) {
            Icon(Icons.Rounded.SkipNext, "Next track")
        }
        IconButton(onClick = onToggle, modifier = Modifier.align(Alignment.BottomCenter)) {
            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (isPlaying) "Pause" else "Play")
        }
        Box(
            Modifier.size(diameter * 0.37f).clip(CircleShape).background(Color(0xFF090909))
                .border(1.dp, Color(0xFF343434), CircleShape)
                .semantics { contentDescription = "Select highlighted item" }
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelect()
                }
        )
    }
}
