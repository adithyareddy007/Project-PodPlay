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

internal data class MenuRow(val label: String, val action: () -> Unit)

@Composable
internal fun scale() = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 411f

@Composable
internal fun MenuList(rows: List<MenuRow>, wheel: WheelController, artwork: String? = null) {
    val k = scale()
    var cursor by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    val pitch = with(androidx.compose.ui.platform.LocalDensity.current) { (38 * k).dp.roundToPx() }
    LaunchedEffect(cursor) {
        val top = cursor * pitch
        if (top < scroll.value) scroll.scrollTo(top)
        else if (top + pitch > scroll.value + scroll.viewportSize)
            scroll.scrollTo(top + pitch - scroll.viewportSize)
    }
    wheel.HandleWheel {
        when (it) {
            is WheelEvent.Rotate -> cursor = (cursor + it.steps).coerceIn(rows.indices)
            WheelEvent.Center -> rows[cursor].action()
            else -> Unit
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (artwork != null) AsyncImage(artwork, null, Modifier.fillMaxSize().alpha(.3f).blur(24.dp), contentScale = ContentScale.Crop)
        Column(Modifier.padding(top = (16*k).dp).verticalScroll(scroll)) {
            rows.forEachIndexed { i, row ->
                val active = i == cursor
                Row(Modifier.fillMaxWidth().height((38*k).dp).clickable { cursor = i; row.action() }
                    .padding(start = (22*k).dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.size((8*k).dp).background(if (active) Color.White else Color.Transparent, CircleShape))
                    Text(row.label, Modifier.padding(start = (15*k).dp), if (active) Color.White else PodPlayColors.TextSecondary,
                        fontSize = (17*k).sp, letterSpacing = (2*k).sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Preview(widthDp = 411, heightDp = 892)
@Composable
private fun HomePreview() {
    val wheel = remember { WheelController() }
    PodPlayTheme { DeviceShell(wheel) { MenuList(homeLabels.map { MenuRow(it) {} }, wheel) } }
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
