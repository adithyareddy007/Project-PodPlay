package com.podplay.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.podplay.app.data.model.PlayerUiState
import com.podplay.app.data.model.RepeatMode
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.CircularScrubDisc
import com.podplay.app.ui.theme.GlassCircleButton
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
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack
    var showQueue by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top glass header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircleButton(onClick = onBack, size = 44.dp) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize",
                    tint = PodPlayColors.TextPrimary
                )
            }

            Box(
                modifier = Modifier
                    .frostedGlass(shape = CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (showQueue) "Up Next • YT Radio" else "Now Playing",
                    style = MaterialTheme.typography.labelMedium,
                    color = PodPlayColors.TextPrimary
                )
            }

            GlassCircleButton(
                onClick = { showQueue = !showQueue },
                size = 44.dp,
                strong = showQueue
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Up Next Queue",
                    tint = if (showQueue) PodPlayColors.AccentIce else PodPlayColors.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (showQueue) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(playerState.queue, key = { idx, item -> "${idx}_${item.id}" }) { index, item ->
                    val isCurrent = index == playerState.currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedGlass(shape = RoundedCornerShape(26.dp), strong = isCurrent)
                            .clickable { onPlayQueueIndex(index) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) PodPlayColors.AccentIce else PodPlayColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(0.35f))

            CircularScrubDisc(
                artworkUrl = track?.artworkUrl,
                progress = playerState.progress,
                isPlaying = playerState.isPlaying,
                isBuffering = playerState.isBuffering,
                onSeekFraction = onSeekFraction,
                size = 292.dp
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(0.75f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(playerState.positionMs),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = formatTime(playerState.durationMs),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = track?.title ?: "Pick a track to play",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = track?.artist ?: "PodPlay • YouTube Music",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            if (!playerState.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = playerState.errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = PodPlayColors.AccentViolet,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.weight(0.45f))

            // Primary circular glass transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    onClick = onToggleShuffle,
                    size = 46.dp,
                    strong = playerState.isShuffleEnabled
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playerState.isShuffleEnabled) PodPlayColors.AccentIce else PodPlayColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                GlassCircleButton(onClick = onSkipPrevious, size = 58.dp) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = PodPlayColors.TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                GlassCircleButton(onClick = onTogglePlayPause, size = 82.dp, strong = true) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = PodPlayColors.TextPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }

                GlassCircleButton(onClick = onSkipNext, size = 58.dp) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = PodPlayColors.TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                val isLiked = track != null && track.id in likedIds
                GlassCircleButton(
                    onClick = { track?.let(onToggleLike) },
                    size = 46.dp,
                    strong = isLiked
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) PodPlayColors.AccentCyan else PodPlayColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Repeat pill
            GlassCircleButton(
                onClick = onCycleRepeat,
                size = 42.dp,
                strong = playerState.repeatMode != RepeatMode.OFF
            ) {
                Icon(
                    imageVector = if (playerState.repeatMode == RepeatMode.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = "Repeat",
                    tint = if (playerState.repeatMode != RepeatMode.OFF) {
                        PodPlayColors.AccentIce
                    } else {
                        PodPlayColors.TextSecondary
                    },
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
