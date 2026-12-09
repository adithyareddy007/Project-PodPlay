package com.podplay.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.podplay.app.data.model.AuthState
import com.podplay.app.data.model.PlaylistSummary
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.TrackArtwork
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.frostedGlass

@Composable
fun LibraryScreen(
    authState: AuthState,
    playlists: List<PlaylistSummary>,
    likedTracks: List<Track>,
    recentTracks: List<Track>,
    listState: LazyListState,
    onOpenLogin: () -> Unit,
    onSignOut: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val likedIds = likedTracks.map { it.id }.toSet()

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(text = "Library", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = RoundedCornerShape(16.dp), strong = true)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .frostedGlass(shape = CircleShape, strong = true),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = if (authState.isSignedIn) PodPlayColors.AccentCyan else PodPlayColors.AccentIce,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (authState.isSignedIn) authState.accountHint ?: "Connected" else "Guest Mode",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (authState.isSignedIn) "YouTube Music library connected" else "Sign in to sync your playlists",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                TextButton(onClick = if (authState.isSignedIn) onSignOut else onOpenLogin) {
                    Text(if (authState.isSignedIn) "Sign out" else "Sign in")
                }
            }
        }

        if (playlists.isNotEmpty()) {
            item {
                Text(text = "Your playlists", style = MaterialTheme.typography.titleLarge)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        Column(
                            modifier = Modifier
                                .width(122.dp)
                                .frostedGlass(shape = RoundedCornerShape(14.dp))
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            TrackArtwork(pl.artworkUrl, Modifier.size(88.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = pl.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        if (likedTracks.isNotEmpty()) {
            item {
                Text(text = "Liked Songs", style = MaterialTheme.typography.titleLarge)
            }
            items(likedTracks, key = { "liked_${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    isLiked = track.id in likedIds,
                    onClick = { onPlayTrack(track, likedTracks) },
                    onToggleLike = { onToggleLike(track) }
                )
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                Text(text = "Recently Played", style = MaterialTheme.typography.titleLarge)
            }
            items(recentTracks, key = { "recent_${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    isLiked = track.id in likedIds,
                    onClick = { onPlayTrack(track, recentTracks) },
                    onToggleLike = { onToggleLike(track) }
                )
            }
        }

        if (likedTracks.isEmpty() && recentTracks.isEmpty() && playlists.isEmpty()) {
            item {
                Text(
                    text = "Tracks you play or favorite will appear here automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
