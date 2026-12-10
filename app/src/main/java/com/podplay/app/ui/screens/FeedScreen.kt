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
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast
import com.podplay.app.AppContainer
import com.podplay.app.data.model.Track
import com.podplay.app.data.ytmusic.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import java.io.File

@Composable
internal fun FeedPage(app: AppContainer, wheel: WheelController, back: () -> Unit, playing: () -> Unit) {
    val context = LocalContext.current
    var shelves by remember { mutableStateOf(emptyList<FeedShelf>()) }
    var status by remember { mutableStateOf("LOADING...") }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(retry) {
        status = "LOADING..."
        val file = File(context.filesDir, "home-feed.json")
        shelves = withContext(Dispatchers.IO) {
            runCatching { Json.decodeFromString<List<FeedShelf>>(file.readText()) }.getOrDefault(emptyList())
        }
        if (shelves.isNotEmpty() && System.currentTimeMillis() - file.lastModified() in 0 until 900000L) return@LaunchedEffect
        val network = context.getSystemService(ConnectivityManager::class.java)!!
        if (network.getNetworkCapabilities(network.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true) {
            status = "NO INTERNET"
            return@LaunchedEffect
        }
        try {
            val fresh = app.repository.getHomeFeed()
            check(fresh.isNotEmpty())
            shelves = fresh
            withContext(Dispatchers.IO) {
                val temp = File.createTempFile("feed", ".tmp", context.filesDir)
                try {
                    temp.writeText(Json.encodeToString(fresh))
                    check(temp.renameTo(file))
                } finally { temp.delete() }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) { status = "COULDN'T LOAD FEED" }
    }
    Column {
        DisplayBar("FEED", back)
        if (shelves.isEmpty()) {
            Message(status)
            wheel.HandleWheel { if (it == WheelEvent.Center && status != "LOADING...") retry++ }
        } else {
            val headers = mutableMapOf<Int, String>()
            val artists = mutableSetOf<Int>()
            val tracks = mutableListOf<Track>()
            val groups = mutableListOf<FeedShelf>()
            shelves.forEach { shelf ->
                headers[tracks.size] = shelf.title
                shelf.items.forEach { item ->
                    if (item.type == Kind.ARTIST) artists.add(tracks.size)
                    val song = item.type == Kind.SONG
                    val prefix = item.type.name.lowercase().replaceFirstChar { it.uppercase() }
                    val sub = if (song) item.subtitle else listOf(prefix, item.subtitle.substringAfter(" • ")).filter { it.isNotBlank() }.joinToString(" - ")
                    tracks.add(Track(item.id, item.title, sub, artworkUrl = item.thumbnailUrl,
                        durationMs = if (song) item.durationMs else -1))
                    groups.add(shelf)
                }
            }
            SongList(tracks, wheel, play = { i ->
                if (tracks[i].durationMs < 0) Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show()
                else {
                    val songs = tracks.filterIndexed { j, track -> groups[j] === groups[i] && track.durationMs >= 0 }
                    app.playbackController.playTrack(tracks[i], songs)
                    playing()
                }
            }, headers = headers, artists = artists) {
                if (tracks[it].durationMs >= 0) wheel.songActions(app.playbackController, tracks[it])
            }
        }
    }
}
