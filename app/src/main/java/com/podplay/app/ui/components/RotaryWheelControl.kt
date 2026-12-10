package com.podplay.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.math.*

sealed class WheelEvent {
    data class Rotate(val steps: Int) : WheelEvent()
    data object CenterLong : WheelEvent()
    data object Center : WheelEvent()
    data object Home : WheelEvent()
    data object Prev : WheelEvent()
    data object Next : WheelEvent()
    data object PlayPause : WheelEvent()
}

@Stable
class WheelController(val clickSound: (() -> Unit)? = null) {
    private val stream = MutableSharedFlow<WheelEvent>(extraBufferCapacity = 64)
    val events = stream.asSharedFlow()
    internal var actions by mutableStateOf(emptyList<com.podplay.app.ui.screens.MenuRow>())
    internal var highlight by mutableIntStateOf(0)
    internal fun dismiss() {
        actions = emptyList()
        highlight = 0
    }
    internal var modal: ((WheelEvent) -> Unit)? by mutableStateOf(null)
    fun send(event: WheelEvent) {
        modal?.let { it(event); return }
        if (actions.isEmpty()) stream.tryEmit(event)
        else when (event) {
            WheelEvent.Home -> dismiss()
            is WheelEvent.Rotate -> highlight = (highlight + event.steps).coerceIn(actions.indices)
            WheelEvent.Center -> {
                val action = actions[highlight]
                dismiss()
                action.action()
            }
            else -> Unit
        }
    }
}

internal class RingMotion(private var last: Double) {
    private var remainder = 0.0
    fun move(angle: Double): Int {
        remainder += (angle - last + 540.0) % 360.0 - 180.0
        last = angle
        val steps = (remainder / 25.0).toInt()
        remainder -= steps * 25
        return steps
    }
}

@Composable
fun RotaryWheelControl(diameter: Dp, wheel: WheelController) {
    val view = LocalView.current
    val ink = Color(0xFFD1D1D6)
    val radius = diameter * .355f
    Box(
        Modifier.size(diameter).clip(CircleShape).background(Color(0xFF111111))
            .border(1.dp, Color(0xFF292929), CircleShape)
            .pointerInput(wheel) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = size.width / 2f
                    val origin = androidx.compose.ui.geometry.Offset(center, center)
                    val start = down.position - origin
                    if (start.getDistance() !in center * .42f..center) return@awaitEachGesture
                    fun angle(p: androidx.compose.ui.geometry.Offset) =
                        Math.toDegrees(atan2(p.y.toDouble(), p.x.toDouble()))
                    val motion = RingMotion(angle(start))
                    var dragged = false
                    while (true) {
                        val change = awaitPointerEvent().changes.singleOrNull() ?: break
                        val point = change.position - origin
                        if (change.isConsumed || point.getDistance() !in center * .42f..center) break
                        if ((point - start).getDistance() > viewConfiguration.touchSlop) dragged = true
                        if (!change.pressed) {
                            if (!dragged) wheel.send(when (angle(start)) {
                                in -135.0..-45.0 -> WheelEvent.Home
                                in -45.0..45.0 -> WheelEvent.Next
                                in 45.0..135.0 -> WheelEvent.PlayPause
                                else -> WheelEvent.Prev
                            })
                            break
                        }
                        change.consume()
                        val steps = motion.move(angle(point))
                        if (steps != 0) {
                            dragged = true
                            repeat(abs(steps)) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                wheel.clickSound?.invoke()
                            }
                            wheel.send(WheelEvent.Rotate(steps))
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        fun Modifier.action(event: WheelEvent) = semantics {
            role = Role.Button
            onClick { wheel.send(event); true }
        }
        Text("HOME", Modifier.offset(y = -radius).action(WheelEvent.Home), ink,
            fontSize = 12.sp, letterSpacing = 1.6.sp)
        Icon(Icons.Rounded.SkipPrevious, "Previous", Modifier.offset(x = -radius).action(WheelEvent.Prev), ink)
        Icon(Icons.Rounded.SkipNext, "Next", Modifier.offset(x = radius).action(WheelEvent.Next), ink)
        Row(Modifier.offset(y = radius).action(WheelEvent.PlayPause).semantics {
            contentDescription = "Play or pause"
        }, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(22.dp), ink)
            Icon(Icons.Rounded.Pause, null, Modifier.size(18.dp), ink)
        }
        val settings = androidx.compose.ui.platform.LocalViewConfiguration.current
        val centerSettings = remember(settings) {
            object : androidx.compose.ui.platform.ViewConfiguration by settings {
                override val longPressTimeoutMillis = 450L
            }
        }
        CompositionLocalProvider(androidx.compose.ui.platform.LocalViewConfiguration provides centerSettings) {
            Box(Modifier.size(diameter * .42f).clip(CircleShape).background(Color(0xFF050505))
                .border(1.dp, Color(0xFF222222), CircleShape)
                .semantics { contentDescription = "Select" }
                .combinedClickable(role = Role.Button, hapticFeedbackEnabled = false, onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    wheel.send(WheelEvent.CenterLong)
                }) { wheel.send(WheelEvent.Center) })
        }
    }
}
