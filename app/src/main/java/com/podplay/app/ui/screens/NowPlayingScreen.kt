package com.podplay.app.ui.screens

import android.media.AudioManager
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import androidx.core.graphics.get
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.allowHardware
import coil3.request.ImageRequest
import coil3.toBitmap
import com.podplay.app.data.model.PlayerUiState
import com.podplay.app.data.model.Track
import com.podplay.app.player.PlaybackController
import com.podplay.app.ui.components.*
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.PodPlayTheme
import kotlinx.coroutines.delay

@Composable
internal fun PlayerPage(player: PlaybackController, wheel: WheelController, navigate: (String) -> Unit, back: () -> Unit) {
    BluetoothPermission()
    val state by player.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val audio = context.getSystemService(AudioManager::class.java)
    var seeking by remember(state.currentTrack?.id) { mutableStateOf(false) }
    var volume by remember { mutableStateOf<Float?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) {
        delay(1500)
        volume = null
    }
    wheel.HandleWheel { event ->
        val current = player.state.value
        when (event) {
            WheelEvent.CenterLong -> navigate("queue")
            WheelEvent.Center -> {
                volume = null
                if (current.durationMs > 0) seeking = !seeking
            }
            is WheelEvent.Rotate -> if (seeking && current.durationMs > 0) {
                val target = (current.positionMs + event.steps * 5000L).coerceIn(0, current.durationMs)
                player.seekToProgress(target.toFloat() / current.durationMs)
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
    NowPlayingScreen(state, seeking, volume, back, navigate)
}

internal fun clockTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

// Quantize a small sample so neighboring shades count toward the same dominant color.
private fun dominant(bitmap: android.graphics.Bitmap): Color {
    val counts = IntArray(4096)
    for (y in 0 until bitmap.height step maxOf(1, bitmap.height / 32)) {
        for (x in 0 until bitmap.width step maxOf(1, bitmap.width / 32)) {
            val rgb = bitmap[x, y]
            val bin = ((rgb shr 12) and 0xf00) or ((rgb shr 8) and 0xf0) or ((rgb shr 4) and 15)
            counts[bin]++
        }
    }
    val bin = counts.indices.maxBy { counts[it] }
    return Color((bin shr 8) * 17, ((bin shr 4) and 15) * 17, (bin and 15) * 17)
}

@Composable
private fun NowPlayingScreen(
    state: PlayerUiState, seeking: Boolean, volume: Float?, back: () -> Unit, navigate: (String) -> Unit
) {
    val k = scale()
    val track = state.currentTrack
    if (track == null) {
        Column {
            DisplayBar("NOW PLAYING", back)
            Box(Modifier.fillMaxSize(), Alignment.Center) { Text("NOTHING PLAYING", fontSize = (12 * k).sp, letterSpacing = (2 * k).sp) }
        }
        return
    }
    val url = track.artworkUrl
    var tint by remember(url) { mutableStateOf(Color(0xFF333740)) }
    val context = LocalContext.current
    val cover = remember(url, context) {
        url?.let { ImageRequest.Builder(context).data(it).allowHardware(false).build() }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artSize = minOf(maxWidth * .40f, maxHeight * .39f)
        val glow = Brush.radialGradient(listOf(tint.copy(alpha = .62f), Color.Transparent),
            center = androidx.compose.ui.geometry.Offset(constraints.maxWidth * .24f, constraints.maxHeight * .33f),
            radius = constraints.maxWidth * .93f)
        Column(Modifier.fillMaxSize().background(glow)) {
            DisplayBar("NOW PLAYING", back)
            Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = (20 * k).dp),
                verticalArrangement = Arrangement.spacedBy((24 * k).dp, Alignment.CenterVertically)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(artSize).clip(RoundedCornerShape((10 * k).dp)).background(Color(0xFF1D1D20)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, null, Modifier.fillMaxSize(.4f), Color.Gray)
                        if (cover != null) AsyncImage(cover, null, Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            onSuccess = { tint = dominant(it.result.image.toBitmap()) })
                    }
                    Column(Modifier.padding(start = (16 * k).dp), verticalArrangement = Arrangement.spacedBy((5 * k).dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val paused = !state.isPlaying && !state.isBuffering
                            if (paused) Icon(Icons.Rounded.Pause, null, Modifier.size((8 * k).dp))
                            Text(if (paused) " PAUSED" else "NOW PLAYING", color = Color.LightGray, fontSize = (11 * k).sp, letterSpacing = (1.4f * k).sp)
                        }
                        Text(track.title, fontWeight = FontWeight.Bold,
                            fontSize = (23 * k).sp, lineHeight = (26 * k).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, color = PodPlayColors.TextSecondary,
                            fontSize = (15 * k).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (track.album.isNotBlank()) Text(track.album.uppercase(), fontSize = (11 * k).sp,
                            letterSpacing = (1 * k).sp, color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column {
                    Meter(state.progress, if (seeking) (7 * k).dp else (4 * k).dp)
                    Row(Modifier.fillMaxWidth().padding(top = (5 * k).dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(clockTime(state.positionMs), fontSize = (12 * k).sp, color = Color.LightGray)
                        if (seeking) Text("SEEK  ±5s", fontSize = (11 * k).sp, letterSpacing = (1 * k).sp)
                        Text(if (state.durationMs > 0) "-" + clockTime(state.durationMs - state.positionMs) else "--:--",
                            fontSize = (12 * k).sp, color = Color.LightGray)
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
private fun Meter(fraction: Float, height: Dp) {
    Box(Modifier.fillMaxWidth().height(height).clip(CircleShape).background(Color(0x44FFFFFF))) {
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
