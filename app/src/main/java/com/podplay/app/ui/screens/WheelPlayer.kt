package com.podplay.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.*
import com.podplay.app.AppContainer
import com.podplay.app.ui.components.*
import kotlinx.coroutines.flow.*

@Composable
internal fun WheelController.HandleWheel(handle: (WheelEvent) -> Unit) {
    val owner = LocalLifecycleOwner.current
    val latest by rememberUpdatedState(handle)
    LaunchedEffect(this, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            events.collect { latest(it) }
        }
    }
}

internal val homeLabels = listOf("NOW PLAYING", "SEARCH", "FEED", "LIBRARY", "SETTINGS")

@Composable
fun WheelPlayer(app: AppContainer, session: BrowserSession) {
    val nav = rememberNavController()
    val player = app.playbackController
    val wheel = session.wheel
    val context = LocalContext.current
    LaunchedEffect(wheel, nav) {
        wheel.events.collect {
            when (it) {
                WheelEvent.Home -> nav.popBackStack("home", false)
                WheelEvent.Next -> player.skipNext()
                WheelEvent.Prev -> player.skipPrevious()
                WheelEvent.PlayPause -> player.togglePlayPause()
                else -> Unit
            }
        }
    }
    fun menu(labels: List<String>) = labels.map { label ->
        MenuRow(label) {
            when (label) {
                "NOW PLAYING" -> nav.navigate("player")
                "SEARCH" -> nav.navigate("search")
                "FEED" -> nav.navigate("feed")
                "LIBRARY" -> nav.navigate("library")
                "QUEUE" -> nav.navigate("queue")
                "RECENTLY PLAYED" -> nav.navigate("recent")
                else -> Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show()
            }
        }
    }
    DeviceShell(wheel) {
        NavHost(nav, startDestination = "home") {
            composable("home") {
                val recent by app.localStore.recentTracks.collectAsStateWithLifecycle()
                val art by remember(player) {
                    player.state.map { it.currentTrack?.artworkUrl }.distinctUntilChanged()
                }.collectAsStateWithLifecycle(initialValue = null)
                MenuList(menu(homeLabels), wheel, art ?: recent.firstOrNull()?.artworkUrl)
            }
            composable("library") {
                Column {
                    DisplayBar("LIBRARY") { nav.navigateUp() }
                    MenuList(menu(listOf("PLAYLISTS", "ARTISTS", "ALBUMS", "SONGS", "QUEUE", "RECENTLY PLAYED")), wheel)
                }
            }
            composable("feed") { FeedPage(app, wheel, { nav.navigateUp() }) { nav.navigate("player") } }
            composable("recent") {
                val tracks by app.localStore.recentTracks.collectAsStateWithLifecycle()
                Column {
                    DisplayBar("RECENT") { nav.navigateUp() }
                    if (tracks.isEmpty()) Message("NOTHING PLAYED YET")
                    else SongList(tracks, wheel, play = {
                        player.playTrack(tracks[it], tracks.drop(it) + tracks.take(it))
                        nav.navigate("player")
                    }) { wheel.songActions(player, tracks[it]) }
                }
            }
            composable("queue") { QueuePage(player, wheel) { nav.navigateUp() } }
            composable("output") { OutputPage(wheel) { nav.navigateUp() } }
            composable("player") { PlayerPage(player, wheel, { nav.navigate(it) }) { nav.navigateUp() } }
            composable("search") { SearchPage(app, session, { nav.navigateUp() }) { nav.navigate("player") } }
        }
    }
}
