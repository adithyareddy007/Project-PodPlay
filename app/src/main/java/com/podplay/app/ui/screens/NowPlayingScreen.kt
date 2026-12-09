package com.podplay.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.podplay.app.data.model.PlayerUiState
import com.podplay.app.data.model.RepeatMode
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.TrackArtwork
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.frostedGlass

@Composable
fun NowPlayingScreen(
    playerState: PlayerUiState,
    likedIds: Set<String>,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onPlayVideo: () -> Unit
) {
    val track = playerState.currentTrack ?: return
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var seekDraft by remember(track.id) { mutableStateOf<Float?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (showQueue) showQueue = false else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                if (showQueue) "Up next" else "Now playing",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(onClick = { showQueue = !showQueue }) {
                Icon(
                    Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = if (showQueue) "Show player" else "Show queue",
                    tint = if (showQueue) PodPlayColors.AccentIce else PodPlayColors.TextPrimary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showQueue) {
                itemsIndexed(playerState.queue) { index, queuedTrack ->
                    val isCurrent = index == playerState.currentIndex
                    Row(
                        Modifier.fillMaxWidth()
                            .frostedGlass(RoundedCornerShape(12.dp), strong = isCurrent)
                            .clickable { onPlayQueueIndex(index) }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(queuedTrack.artworkUrl, Modifier.size(40.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                queuedTrack.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) PodPlayColors.AccentIce else PodPlayColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(queuedTrack.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                item {
                    Row(
                        Modifier.fillMaxWidth().frostedGlass(RoundedCornerShape(16.dp)).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(track.artworkUrl, Modifier.widthIn(max = 120.dp).weight(0.41f, fill = false).aspectRatio(1f))
                        Column(Modifier.weight(0.59f)) {
                            Text(track.title, style = MaterialTheme.typography.headlineMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                item {
                    Column(Modifier.fillMaxWidth()) {
                        Slider(
                            value = seekDraft ?: playerState.progress,
                            onValueChange = { seekDraft = it },
                            onValueChangeFinished = {
                                seekDraft?.let(onSeekFraction)
                                seekDraft = null
                            },
                            enabled = playerState.durationMs > 0L && !playerState.isBuffering &&
                                playerState.errorMessage == null
                        )
                        val position = seekDraft?.let { (it * playerState.durationMs).toLong() }
                            ?: playerState.positionMs
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatTime(position), style = MaterialTheme.typography.labelMedium)
                            Text(formatTime(playerState.durationMs), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                playerState.errorMessage?.let { error ->
                    item {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(error, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = onPlayVideo) { Text("Play video") }
                        }
                    }
                }
            }
        }

        if (!showQueue) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = if (playerState.isShuffleEnabled) "Turn shuffle off" else "Turn shuffle on",
                        tint = if (playerState.isShuffleEnabled) PodPlayColors.AccentIce else PodPlayColors.TextSecondary
                    )
                }
                IconButton(onClick = onSkipPrevious) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track")
                }
                FilledIconButton(
                    onClick = onTogglePlayPause,
                    enabled = !playerState.isBuffering,
                    modifier = Modifier.size(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = PodPlayColors.AccentIce, strokeWidth = 2.dp)
                    } else {
                        Icon(
                            if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play"
                        )
                    }
                }
                IconButton(onClick = onSkipNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
                }
                val isLiked = track.id in likedIds
                IconButton(onClick = { onToggleLike(track) }) {
                    Icon(
                        if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Remove from liked songs" else "Like song",
                        tint = if (isLiked) PodPlayColors.AccentIce else PodPlayColors.TextSecondary
                    )
                }
            }
            IconButton(onClick = onCycleRepeat, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Icon(
                    if (playerState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = when (playerState.repeatMode) {
                        RepeatMode.OFF -> "Repeat off"
                        RepeatMode.ALL -> "Repeat all"
                        RepeatMode.ONE -> "Repeat one"
                    },
                    tint = if (playerState.repeatMode == RepeatMode.OFF) PodPlayColors.TextSecondary else PodPlayColors.AccentIce
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
