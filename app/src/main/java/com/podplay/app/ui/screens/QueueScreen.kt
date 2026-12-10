package com.podplay.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.podplay.app.ui.components.*
import androidx.activity.compose.BackHandler
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podplay.app.data.model.Track
import com.podplay.app.player.PlaybackController
import com.podplay.app.player.QueueState

internal fun WheelController.songActions(player: PlaybackController, track: Track) {
    actions = listOf(MenuRow("ADD TO QUEUE") { player.enqueue(track, false) },
        MenuRow("PLAY NEXT") { player.enqueue(track, true) }, MenuRow("CANCEL") {})
}

@Composable
internal fun LcdActionMenu(wheel: WheelController) {
    val showing = wheel.actions.isNotEmpty()
    BackHandler(showing) { wheel.dismiss() }
    var rows by remember { mutableStateOf(emptyList<MenuRow>()) }
    if (showing) SideEffect { rows = wheel.actions }
    androidx.compose.animation.AnimatedVisibility(showing,
        enter = androidx.compose.animation.slideInVertically { it },
        exit = androidx.compose.animation.slideOutVertically { it }) {
    val k = scale()
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.62f)).clickable { wheel.dismiss() }, Alignment.Center) {
        Column(Modifier.fillMaxWidth(.76f).background(Color(0xFF1C1C1E), RoundedCornerShape((12*k).dp)).padding(6.dp)) {
            rows.forEachIndexed { i, row ->
                val active = wheel.highlight == i
                Box(Modifier.fillMaxWidth().height((40*k).dp).clip(RoundedCornerShape((10*k).dp))
                    .background(if (active) Color.White else Color.Transparent)
                    .clickable { wheel.dismiss(); row.action() }, Alignment.Center) {
                    Text(row.label, color = if (active) Color.Black else Color.White, fontSize = (12*k).sp, letterSpacing = 1.sp)
                }
            }
        }
    }
}

}

@Composable
internal fun Message(text: String) {
    Box(Modifier.fillMaxSize(), Alignment.Center) { Text(text, fontSize = (12*scale()).sp, letterSpacing = 1.5.sp) }
}

@Composable
internal fun QueuePage(player: PlaybackController, wheel: WheelController, back: () -> Unit) {
    val queue by player.queue.collectAsStateWithLifecycle(QueueState(emptyList(), -1))
    Column {
        DisplayBar("QUEUE", back)
        if (queue.items.isEmpty()) Message("QUEUE IS EMPTY")
        else {
            Text("${queue.items.size} SONGS", Modifier.padding(horizontal = 16.dp), fontSize = 11.sp, letterSpacing = 1.sp)
            SongList(queue.items, wheel, queue.currentIndex, { player.playFromQueue(it) }) { i ->
                wheel.actions = listOf(MenuRow("PLAY NEXT") { player.playNext(i) },
                    MenuRow("REMOVE") { player.remove(i) }, MenuRow("CLEAR QUEUE") { player.stopPlayback() },
                    MenuRow("CANCEL") {})
            }
        }
    }
}

@Composable
internal fun SongList(tracks: List<Track>, wheel: WheelController, current: Int = -1,
    play: (Int) -> Unit, headers: Map<Int, String> = emptyMap(), artists: Set<Int> = emptySet(), more: (Int) -> Unit) {
    var index by remember { mutableIntStateOf(current.coerceIn(tracks.indices)) }
    val selected = index.coerceIn(tracks.indices)
    wheel.HandleWheel {
        when (it) {
            is WheelEvent.Rotate -> index = (index.coerceIn(tracks.indices) + it.steps).coerceIn(tracks.indices)
            WheelEvent.Center -> play(index.coerceIn(tracks.indices))
            WheelEvent.CenterLong -> more(index.coerceIn(tracks.indices))
            else -> Unit
        }
    }
    Box(Modifier.padding(horizontal = 12.dp)) {
        ResultList(Results(tracks = tracks, index = selected), current, false, headers, artists) {
            index = it
            play(it)
        }
    }
}
