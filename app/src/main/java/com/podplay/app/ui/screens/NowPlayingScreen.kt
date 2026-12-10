package com.podplay.app.ui.screens

import android.media.AudioManager
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podplay.app.data.model.PlayerUiState
import com.podplay.app.data.model.Track
import com.podplay.app.player.PlaybackController
import com.podplay.app.ui.components.*
import com.podplay.app.ui.theme.PodPlayTheme
import kotlinx.coroutines.delay

@Composable
internal fun PlayerPage(player: PlaybackController, wheel: WheelController, navigate: (String) -> Unit, back: () -> Unit) {
    BluetoothPermission()
    var output by remember { mutableStateOf(false) }
    val state by player.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val audio = context.getSystemService(AudioManager::class.java)
    val key = state.currentTrack?.id to state.currentIndex
    var seeking by remember(key) { mutableStateOf(false) }
    var pending by remember(key) { mutableStateOf<Long?>(null) }
    var last by remember(key) { mutableLongStateOf(0) }
    var activity by remember(key) { mutableIntStateOf(0) }
    var volume by remember { mutableStateOf<Float?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    fun commit() {
        val target = pending ?: return
        val current = player.state.value
        if (current.currentTrack?.id == key.first && current.currentIndex == key.second && current.durationMs > 0)
            player.seekToProgress(target.toFloat() / current.durationMs)
        pending = null
    }
    fun exit() {
        commit()
        seeking = false
        last = 0
    }
    fun scrub(ms: Long) {
        if (state.durationMs <= 0) return
        seeking = true
        volume = null
        pending = ms.coerceIn(0, state.durationMs)
        activity++
    }
    LaunchedEffect(key, activity, seeking) {
        if (seeking) {
            delay(200)
            commit()
            delay(3800)
            exit()
        }
    }
    DisposableEffect(key) { onDispose { commit() } }
    androidx.activity.compose.BackHandler(seeking) { exit() }
    LaunchedEffect(tick) { delay(1500); volume = null }
    wheel.HandleWheel { event ->
        val current = player.state.value
        when (event) {
            WheelEvent.CenterLong -> { exit(); navigate("queue") }
            WheelEvent.Home, WheelEvent.Next, WheelEvent.Prev -> exit()
            WheelEvent.Center -> {
                volume = null
                if (seeking) exit() else if (current.durationMs > 0) seeking = true
            }
            is WheelEvent.Rotate -> if (seeking && current.durationMs > 0) {
                val now = android.os.SystemClock.uptimeMillis()
                val first = if (now - last < 120) 15000L else 5000L
                last = now
                val delta = first + (kotlin.math.abs(event.steps) - 1) * 15000L
                scrub((pending ?: current.positionMs) + if (event.steps > 0) delta else -delta)
            } else if (audio != null) {
                val remote = castVolume(context, event.steps)
                if (remote != null) {
                    volume = remote
                    tick++
                    return@HandleWheel
                }
                val stream = AudioManager.STREAM_MUSIC
                val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
                val target = (audio.getStreamVolume(stream) + event.steps).coerceIn(0, max)
                audio.setStreamVolume(stream, target, 0)
                volume = audio.getStreamVolume(stream).toFloat() / max
                tick++
            }
            else -> Unit
        }
    }
    val backdrop = if (output) Modifier.blur((24 * scale()).dp) else Modifier
    Box(Modifier.fillMaxSize().then(backdrop)) {
        NowPlayingScreen(state.copy(positionMs = pending ?: state.positionMs), seeking, volume,
            { if (seeking) exit() else back() }, { exit(); if (it == "output") output = true else navigate(it) }, ::scrub, ::commit)
    }
    androidx.compose.animation.AnimatedVisibility(output,
        enter = androidx.compose.animation.slideInVertically { it },
        exit = androidx.compose.animation.slideOutVertically { it }) {
        LcdSheet(wheel) { output = false }
    }
}

internal fun clockTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun NowPlayingScreen(
    state: PlayerUiState, seeking: Boolean, volume: Float?, back: () -> Unit, navigate: (String) -> Unit,
    scrub: (Long) -> Unit = {}, commit: () -> Unit = {}
) {
    val k = scale()
    val track = state.currentTrack
    if (track == null) {
        ArtworkBackdrop(null)
        Column {
            DisplayBar("NOW PLAYING", back)
            Box(Modifier.fillMaxSize(), Alignment.Center) { Text("NOTHING PLAYING", fontSize = (12 * k).sp, letterSpacing = (2 * k).sp) }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artSize = minOf((170*k).dp, maxHeight * .46f)
        ArtworkBackdrop(track.artworkUrl)
        Column(Modifier.fillMaxSize()) {
            DisplayBar(if (state.isPlaying || state.isBuffering) "NOW PLAYING" else "PAUSED", back)
            Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = (12*k).dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                val shape = RoundedCornerShape((14*k).dp)
                TrackArtwork(track.artworkUrl, Modifier.size(artSize).border((1*k).dp, Color.White.copy(.1f), shape), (14*k).dp)
                Spacer(Modifier.height((14*k).dp))
                Text(track.title, Modifier.basicMarquee(iterations = Int.MAX_VALUE), color = Color.White,
                    fontSize = (20*k).sp, lineHeight = (24*k).sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height((3*k).dp))
                Text(track.artist, color = Color(0xFFC7C7CC), fontSize = (14*k).sp, lineHeight = (17*k).sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                val latest by rememberUpdatedState(scrub)
                val finish by rememberUpdatedState(commit)
                Box(Modifier.fillMaxWidth().pointerInput(state.durationMs) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        fun update(x: Float) = latest((state.durationMs * (x / size.width).coerceIn(0f, 1f)).toLong())
                        update(down.position.x)
                        drag(down.id) { it.consume(); update(it.position.x) }
                        finish()
                    }
                }) {
                    Column {
                        Spacer(Modifier.height((12*k).dp))
                        Meter(state.progress, ((if (seeking) 8 else 4)*k).dp)
                        Row(Modifier.fillMaxWidth().padding(top = (6*k).dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            val ink = if (seeking) Color.White else Color(0xFF9A9A9A)
                            Text(clockTime(state.positionMs), color = ink, fontSize = (12*k).sp)
                            Text("-" + clockTime(state.durationMs - state.positionMs), color = ink, fontSize = (12*k).sp)
                        }
                    }
                    if (seeking) Canvas(Modifier.matchParentSize()) {
                        drawCircle(Color.White, (7*k).dp.toPx(), androidx.compose.ui.geometry.Offset(
                            size.width * state.progress, (16*k).dp.toPx()))
                    }
                }
            }
            if (state.errorMessage != null) Text("Playback failed. Press play to retry.", Modifier.align(Alignment.CenterHorizontally))
            OutputBar(navigate)
        }
        if (volume != null) Row(Modifier.align(Alignment.TopCenter).padding(top = (5 * k).dp)
            .clip(CircleShape).background(Color(0xFF262626)).padding((10 * k).dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Media volume", Modifier.size((18 * k).dp))
            Box(Modifier.padding(start = (8 * k).dp).width((100 * k).dp)) { Meter(volume, (5 * k).dp) }
        }
    }
}

@Composable
internal fun Meter(fraction: Float, height: Dp) {
    Box(Modifier.fillMaxWidth().height(height).clip(CircleShape).background(Color(0x33FFFFFF))) {
        Spacer(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Color.White, CircleShape))
    }
}

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun PlayerPreview() {
    PodPlayTheme {
        DeviceShell(remember { WheelController() }) {
            NowPlayingScreen(PlayerUiState(currentTrack = Track("1", "Midnight City", "M83", "Hurry Up, We're Dreaming"),
                positionMs = 72000, durationMs = 243000, isPlaying = true), false, null, {}, {})
        }
    }
}
