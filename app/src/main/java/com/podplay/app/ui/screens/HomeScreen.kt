package com.podplay.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import coil3.compose.AsyncImage
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.*
import com.podplay.app.ui.theme.frostedGlass
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.PodPlayTheme

internal val menu = listOf("SEARCH", "PLAYLISTS", "ARTISTS", "ALBUMS", "SONGS", "SETTINGS", "NOW PLAYING")

@Composable
internal fun HomeScreen(selected: Int, artwork: String?, open: (Int) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        if (artwork != null) AsyncImage(artwork, null,
            Modifier.fillMaxSize().alpha(.3f).blur(24.dp), contentScale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().padding(bottom = 14.dp)) {
            DisplayBar(APP_NAME)
            menu.forEachIndexed { index, label ->
                val active = selected == index
                Row(Modifier.fillMaxWidth().weight(1f).clickable { open(index) }.padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.size(7.dp).background(if (active) Color.White else Color.Transparent, CircleShape))
                    Text(label, Modifier.padding(start = 15.dp),
                        if (active) Color.White else PodPlayColors.TextSecondary,
                        fontSize = 15.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun HomePreview() {
    PodPlayTheme { DeviceShell(remember { WheelController() }) { HomeScreen(0, null) {} } }
}

@Composable
fun TrackRow(
    track: Track,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .frostedGlass(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArtwork(track.artworkUrl, Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onToggleLike) {
            Icon(
                if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isLiked) "Remove from liked songs" else "Like song",
                tint = if (isLiked) PodPlayColors.AccentIce else PodPlayColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
