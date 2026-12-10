package com.podplay.app.ui.screens

import android.widget.Toast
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
    DeviceShell(wheel) {
        NavHost(nav, startDestination = "home") {
            composable("home") {
                val selected by session.selection.collectAsStateWithLifecycle()
                val recent by app.localStore.recentTracks.collectAsStateWithLifecycle()
                val art by remember(player) {
                    player.state.map { it.currentTrack?.artworkUrl }.distinctUntilChanged()
                }.collectAsStateWithLifecycle(initialValue = null)
                fun open(index: Int) {
                    session.selection.value = index
                    when (menu[index]) {
                        "SEARCH" -> nav.navigate("search")
                        "NOW PLAYING" -> nav.navigate("player")
                        else -> Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show()
                    }
                }
                wheel.HandleWheel {
                    when (it) {
                        is WheelEvent.Rotate -> session.selection.update { n -> (n + it.steps).coerceIn(menu.indices) }
                        WheelEvent.Center -> open(session.selection.value)
                        else -> Unit
                    }
                }
                HomeScreen(selected, art ?: recent.firstOrNull()?.artworkUrl, ::open)
            }
            composable("player") { PlayerPage(player, wheel) { nav.navigateUp() } }
            composable("search") { SearchPage(app, session, { nav.navigateUp() }) { nav.navigate("player") } }
        }
    }
}
