package com.podplay.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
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
    var quick by remember { mutableStateOf(false) }
    val player = app.playbackController
    val wheel = session.wheel
    val context = LocalContext.current
    LaunchedEffect(wheel, nav) {
        wheel.events.collect {
            when (it) {
                WheelEvent.Home -> {
                    quick = true
                    nav.popBackStack("home", false)
                    kotlinx.coroutines.delay(170)
                    quick = false
                }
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
                "SETTINGS" -> nav.navigate("settings")
                "QUEUE" -> nav.navigate("queue")
                "RECENTLY PLAYED" -> nav.navigate("recent")
                else -> Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show()
            }
        }
    }
    @Composable
    fun MenuBackground() {
        val recent by app.localStore.recentTracks.collectAsStateWithLifecycle()
        val art by remember(player) {
            player.state.map { it.currentTrack?.artworkUrl }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(initialValue = null)
        ArtworkBackdrop(art ?: recent.firstOrNull()?.artworkUrl, menu = true)
    }
    DeviceShell(wheel) {
        val entry by nav.currentBackStackEntryAsState()
        val duration = if (quick) 150 else 300
        NavHost(nav, startDestination = "home",
            modifier = Modifier.edgeBack(entry?.destination?.route != "home" && wheel.actions.isEmpty() && wheel.modal == null, scale()) { nav.navigateUp() },
            enterTransition = { slideInHorizontally(tween(300)) { it } },
            exitTransition = { slideOutHorizontally(tween(300)) { -it / 5 } + fadeOut(tween(300), .55f) },
            popEnterTransition = { slideInHorizontally(tween(duration)) { -it / 5 } + fadeIn(tween(duration), .55f) },
            popExitTransition = { slideOutHorizontally(tween(duration)) { it } + scaleOut(tween(duration), .95f) }
        ) {
            lcd("home") {
                Box {
                    MenuBackground()
                    MenuList(menu(homeLabels), wheel)
                }
            }
            lcd("library") {
                Box {
                    MenuBackground()
                    Column {
                    DisplayBar("LIBRARY") { nav.navigateUp() }
                    MenuList(menu(listOf("PLAYLISTS", "ARTISTS", "ALBUMS", "SONGS", "QUEUE", "RECENTLY PLAYED")), wheel)
                }
            }
            }
            lcd("settings") {
                SettingsPage(wheel, session.catalog, session::chooseCatalog) { nav.navigateUp() }
            }
            lcd("feed") { FeedPage(app, wheel, { nav.navigateUp() }) { nav.navigate("player") } }
            lcd("recent") {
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
            lcd("queue") { QueuePage(player, wheel) { nav.navigateUp() } }
            lcd("player") { PlayerPage(player, wheel, { nav.navigate(it) }) { nav.navigateUp() } }
            lcd("search") { SearchPage(app, session, { nav.navigateUp() }) { nav.navigate("player") } }
        }
    }
}


private fun androidx.navigation.NavGraphBuilder.lcd(route: String, page: @Composable () -> Unit) {
    composable(route) {
        val k = scale()
        val fraction by transition.animateFloat(transitionSpec = { tween(300, easing = FastOutSlowInEasing) },
            label = "LCD depth") { if (it == EnterExitState.Visible) 0f else 1f }
        Box(Modifier.fillMaxSize().graphicsLayer {
            shape = RoundedCornerShape((28 * k * fraction).dp)
            clip = true
        }.background(com.podplay.app.ui.theme.PodPlayColors.Display)) { page() }
    }
}

private fun Modifier.edgeBack(enabled: Boolean, k: Float, back: () -> Unit) = pointerInput(enabled, k) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (down.position.x > (24*k).dp.toPx()) return@awaitEachGesture
        var distance = 0f
        val completed = horizontalDrag(down.id) {
            distance = it.position.x - down.position.x
            if (distance > viewConfiguration.touchSlop) it.consume()
        }
        if (completed && distance > (56*k).dp.toPx()) back()
    }
}
