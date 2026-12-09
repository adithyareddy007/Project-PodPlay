package com.podplay.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podplay.app.PodPlayApp
import com.podplay.app.data.model.*
import com.podplay.app.ui.components.RotaryWheelControl
import com.podplay.app.ui.components.TrackArtwork
import com.podplay.app.ui.theme.DynamicBlurredBackdrop
import kotlinx.coroutines.CancellationException

internal enum class Panel(val label: String) {
    HOME("PodPlay"), PLAYLISTS("Playlists"), ARTISTS("Artists"), ALBUMS("Albums"), SONGS("Songs"),
    SETTINGS("Settings"), PLAYER("Now Playing"), SEARCH("Search"), TRACKS("Tracks"), QUEUE("Up next"), ACCOUNT("Account")
}

internal class BrowserPage(
    val panel: Panel,
    val title: String = panel.label,
    val collection: PlaylistSummary? = null,
    val album: Boolean = false,
    tracks: List<Track> = emptyList()
) {
    var cursor by mutableIntStateOf(0)
    var tracks by mutableStateOf(tracks)
    var collections by mutableStateOf(emptyList<PlaylistSummary>())
    var input by mutableStateOf("")
    var query by mutableStateOf("")
    var revision by mutableIntStateOf(0)
    var loaded by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var error by mutableStateOf(false)
}

class BrowserSession : ViewModel() {
    internal val stack = mutableStateListOf(BrowserPage(Panel.HOME))
}

private data class Entry(
    val title: String,
    val subtitle: String = "",
    val art: String? = null,
    val duration: Long = 0,
    val track: Boolean = false,
    val activate: () -> Unit
)

private val homeItems = listOf(Panel.PLAYLISTS, Panel.ARTISTS, Panel.ALBUMS, Panel.SONGS, Panel.SETTINGS, Panel.PLAYER)
private val muted = Color(0xFFADADAD)
private val edge = Color(0xFF343434)

@Composable
fun WheelPlayer(app: PodPlayApp, session: BrowserSession) {
    val player = app.playbackController
    val state by player.state.collectAsStateWithLifecycle()
    val liked by app.localStore.likedTracks.collectAsStateWithLifecycle()
    val recent by app.localStore.recentTracks.collectAsStateWithLifecycle()
    val account by app.authManager.authState.collectAsStateWithLifecycle()
    val prefs = remember { app.getSharedPreferences("browser", 0) }
    var useAudius by remember { mutableStateOf(prefs.getBoolean("use_audius", false)) }
    val source = if (useAudius) "Audius" else "YouTube Music"
    val page = session.stack.last()
    val focus = LocalFocusManager.current

    fun open(next: BrowserPage) {
        focus.clearFocus()
        session.stack.add(next)
    }
    fun back() {
        focus.clearFocus()
        if (session.stack.size > 1) session.stack.removeAt(session.stack.lastIndex)
        else page.cursor = 0
    }
    fun play(track: Track, queue: List<Track>) {
        player.playTrack(track, queue)
        if (page.panel == Panel.QUEUE && session.stack.getOrNull(session.stack.lastIndex - 1)?.panel == Panel.PLAYER) back()
        else open(BrowserPage(Panel.PLAYER))
    }
    fun submit() {
        if (page.input.isBlank()) return
        focus.clearFocus()
        page.loaded = false
        page.cursor = 0
        page.query = page.input.trim()
        page.revision++
    }

    BackHandler(enabled = session.stack.size > 1) { back() }

    LaunchedEffect(page, useAudius, page.revision) {
        if (page.loaded) return@LaunchedEffect
        page.loading = true
        page.error = false
        try {
            val repo = app.repository
            when (page.panel) {
                Panel.SONGS, Panel.ARTISTS -> {
                    page.tracks = if (useAudius) repo.audius.songs()
                    else repo.loadHomeFeed().shelves.flatMap { it.items }.distinctBy { it.id }
                }
                Panel.PLAYLISTS, Panel.ALBUMS -> {
                    if (useAudius) page.collections = repo.audius.collections(page.panel == Panel.ALBUMS)
                    else if (page.panel == Panel.PLAYLISTS) {
                        page.collections = repo.loadLibraryPlaylists().getOrThrow()
                        page.tracks = repo.loadHomeFeed().shelves.flatMap { it.items }.distinctBy { it.id }
                    } else {
                        page.tracks = repo.loadHomeFeed().shelves.flatMap { it.items }.distinctBy { it.id }
                    }
                }
                Panel.SEARCH -> if (page.query.isNotEmpty()) {
                    page.tracks = if (useAudius) repo.audius.songs(page.query)
                    else repo.searchTracks(page.query, SearchFilter.SONGS).getOrThrow()
                }
                Panel.TRACKS -> page.collection?.let { collection ->
                    page.tracks = if (collection.id.startsWith("audius:")) repo.audius.tracks(collection, page.album)
                    else repo.innerTube.playlistTracks(collection.id)
                }
                else -> Unit
            }
            page.loaded = true
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            page.error = true
        } finally {
            page.loading = false
        }
    }

    val entries = buildList {
        fun group(name: String, items: List<Track>) {
            add(Entry(name, "${items.size} songs", items.firstOrNull()?.artworkUrl) {
                open(BrowserPage(Panel.TRACKS, name, tracks = items))
            })
        }
        fun songs(items: List<Track>) {
            items.forEach { song ->
                add(Entry(song.title, song.artist, song.artworkUrl, song.durationMs, track = true) { play(song, items) })
            }
        }
        when (page.panel) {
            Panel.HOME -> homeItems.forEach { add(Entry(it.label) { open(BrowserPage(it)) }) }
            Panel.SONGS -> {
                add(Entry("Search songs", source) { open(BrowserPage(Panel.SEARCH)) })
                songs(page.tracks)
            }
            Panel.ARTISTS -> (page.tracks + liked + recent).distinctBy { it.id }
                .groupBy { it.artist }.toSortedMap(String.CASE_INSENSITIVE_ORDER).forEach { (artist, tracks) -> group(artist, tracks) }
            Panel.PLAYLISTS, Panel.ALBUMS -> {
                if (page.panel == Panel.PLAYLISTS) {
                    group("Liked songs", liked)
                    group("Recently played", recent)
                    if (page.tracks.isNotEmpty()) group("Recommendations", page.tracks)
                } else {
                    (page.tracks + liked + recent).distinctBy { it.id }.filter { it.album.isNotBlank() }
                        .groupBy { it.album to it.artist }.forEach { (album, tracks) -> group(album.first, tracks) }
                }
                page.collections.forEach { collection ->
                    add(Entry(collection.title, collection.subtitle, collection.artworkUrl) {
                        open(BrowserPage(Panel.TRACKS, collection.title, collection, page.panel == Panel.ALBUMS))
                    })
                }
            }
            Panel.TRACKS, Panel.SEARCH -> songs(page.tracks)
            Panel.QUEUE -> songs(state.queue)
            Panel.SETTINGS -> {
                add(Entry("Music source", source) {
                    useAudius = !useAudius
                    prefs.edit().putBoolean("use_audius", useAudius).apply()
                })
                add(Entry("Shuffle", if (state.isShuffleEnabled) "On" else "Off") { player.toggleShuffle() })
                add(Entry("Repeat", state.repeatMode.name.lowercase().replaceFirstChar { it.uppercase() }) { player.cycleRepeatMode() })
                add(Entry(if (account.isSignedIn) "Sign out of YouTube Music" else "Connect YouTube Music") {
                    if (account.isSignedIn) app.authManager.signOut() else open(BrowserPage(Panel.ACCOUNT))
                })
            }
            else -> Unit
        }
        if (page.error) add(Entry("Retry", "Couldn’t load music") { page.loaded = false; page.revision++ })
    }
    val selectedIndex = page.cursor.coerceIn(0, entries.lastIndex.coerceAtLeast(0))
    fun move(delta: Int) {
        if (page.panel == Panel.PLAYER && state.durationMs > 0) {
            player.seekToProgress((state.positionMs + delta * 5000L).toFloat() / state.durationMs)
        } else {
            page.cursor = (page.cursor.coerceIn(0, entries.lastIndex.coerceAtLeast(0)) + delta)
                .coerceIn(0, entries.lastIndex.coerceAtLeast(0))
        }
    }
    fun select() {
        when {
            page.panel == Panel.PLAYER && state.currentTrack != null -> player.togglePlayPause()
            page.panel == Panel.PLAYER -> open(BrowserPage(Panel.SONGS))
            else -> entries.getOrNull(selectedIndex)?.activate?.invoke()
        }
    }
    if (page.panel == Panel.ACCOUNT) {
        Box(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
            LoginWebViewScreen(onCookiesCaptured = { app.authManager.saveSessionCookies(it); back() }, onCancel = ::back)
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().padding(12.dp)) {
        val wide = maxWidth > maxHeight
        val wheelSize = if (wide) minOf(maxHeight * .72f, maxWidth * .30f, 250.dp)
            else minOf(maxWidth * .65f, maxHeight * .34f, 270.dp)
        val display: @Composable (Modifier) -> Unit = { modifier ->
            Column(
                modifier.clip(RoundedCornerShape(17.dp)).background(Color.Black)
                    .border(1.dp, edge, RoundedCornerShape(17.dp)).padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (page.panel != Panel.HOME) IconButton(onClick = ::back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                    Text(page.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (page.panel == Panel.PLAYER && state.currentTrack != null) {
                        IconButton(onClick = { open(BrowserPage(Panel.QUEUE).also { it.cursor = state.currentIndex.coerceAtLeast(0) }) }) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Open playback queue")
                        }
                    } else if (page.panel != Panel.SEARCH) {
                        IconButton(onClick = { open(BrowserPage(Panel.SEARCH)) }) { Icon(Icons.Rounded.Search, "Search songs") }
                    }
                }
                if (page.panel == Panel.SEARCH) {
                    OutlinedTextField(
                        value = page.input, onValueChange = { page.input = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("Search $source") },
                        trailingIcon = { IconButton(onClick = ::submit) { Icon(Icons.Rounded.Search, "Submit search") } },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submit() })
                    )
                }
                if (page.panel == Panel.PLAYER) {
                    PlaybackDisplay(state, state.currentTrack?.id in liked.map { it.id },
                        onLike = { state.currentTrack?.let(app.localStore::toggleLike) }, onSeek = player::seekToProgress,
                        onSelect = ::select)
                } else {
                    FourRowList(entries, selectedIndex, page.loading, page.panel == Panel.SEARCH && page.query.isEmpty(),
                        onMove = ::move, onPick = { index -> page.cursor = index; entries[index].activate() })
                }
            }
        }
        val controls: @Composable (Modifier) -> Unit = { modifier ->
            Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { move(-1) }) { Icon(Icons.Rounded.KeyboardArrowUp, "Move selection up") }
                RotaryWheelControl(wheelSize, state.isPlaying, ::move, ::select, ::back,
                    player::skipPrevious, player::skipNext, player::togglePlayPause)
                IconButton(onClick = { move(1) }) { Icon(Icons.Rounded.KeyboardArrowDown, "Move selection down") }
            }
        }
        if (wide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                display(Modifier.weight(1f).fillMaxHeight())
                controls(Modifier.width(wheelSize + 96.dp))
            }
        } else {
            Column {
                display(Modifier.weight(1f).fillMaxWidth())
                controls(Modifier.fillMaxWidth().padding(vertical = 14.dp))
            }
        }
    }
}

@Composable
private fun ColumnScope.FourRowList(
    entries: List<Entry>, index: Int, loading: Boolean, awaitingQuery: Boolean,
    onMove: (Int) -> Unit, onPick: (Int) -> Unit
) {
    val move by rememberUpdatedState(onMove)
    val start = index / 4 * 4
    if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    if (entries.isEmpty()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(when { loading -> "Loading music…" ; awaitingQuery -> "Enter a song or artist"; else -> "No songs here yet" }, color = muted)
        }
        return
    }
    Column(Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
        var distance = 0f
        val threshold = 36.dp.toPx()
        detectVerticalDragGestures(onDragStart = { distance = 0f }) { change, drag ->
            change.consume()
            distance -= drag
            val steps = (distance / threshold).toInt()
            if (steps != 0) { move(steps); distance -= steps * threshold }
        }
    }) {
        repeat(4) { slot ->
            val i = start + slot
            val entry = entries.getOrNull(i)
            if (entry == null) Spacer(Modifier.weight(1f)) else {
                val active = i == index
                val background by animateColorAsState(if (active) Color.White else Color.Black, label = "selection")
                val ink = if (active) Color.Black else Color.White
                Row(
                    Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(background)
                        .semantics { selected = active }.clickable { onPick(i) }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (entry.track || entry.art != null) TrackArtwork(entry.art, Modifier.size(40.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, color = ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (entry.subtitle.isNotBlank()) Text(entry.subtitle, color = if (active) Color.DarkGray else muted,
                            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (entry.duration > 0) Text(clockTime(entry.duration), color = ink, fontSize = 13.sp)
                    else if (!entry.track) Icon(Icons.Rounded.ChevronRight, null, tint = ink)
                }
            }
        }
    }
    Text("${index + 1} / ${entries.size}", Modifier.align(Alignment.End).padding(top = 4.dp),
        color = muted, style = MaterialTheme.typography.labelMedium)
}

private fun clockTime(ms: Long): String = "%d:%02d".format(ms.coerceAtLeast(0) / 60000, ms.coerceAtLeast(0) / 1000 % 60)

@Composable
private fun ColumnScope.PlaybackDisplay(
    state: PlayerUiState, liked: Boolean, onLike: () -> Unit, onSeek: (Float) -> Unit, onSelect: () -> Unit
) {
    val track = state.currentTrack
    if (track == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onSelect) { Text("Choose a song") }
        }
        return
    }
    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
        DynamicBlurredBackdrop(track.artworkUrl)
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TrackArtwork(track.artworkUrl, Modifier.weight(.42f).aspectRatio(1f))
            Column(Modifier.weight(.58f)) {
                Text(track.title, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = Color.LightGray, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(track.album.ifBlank { "Album unavailable" }, color = muted, fontSize = 12.sp, maxLines = 2)
                IconButton(onClick = onLike) {
                    Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (liked) "Unlike song" else "Like song")
                }
            }
        }
    }
    if (state.errorMessage != null) TextButton(onClick = onSelect) { Text(state.errorMessage) }
    else if (state.isBuffering) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    var draft by remember(track.id) { mutableStateOf<Float?>(null) }
    Slider(value = draft ?: state.progress, onValueChange = { draft = it },
        enabled = state.durationMs > 0 && state.errorMessage == null && !state.isBuffering,
        onValueChangeFinished = { draft?.let(onSeek); draft = null })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val elapsed = draft?.let { (it * state.durationMs).toLong() } ?: state.positionMs
        Text(clockTime(elapsed), color = muted)
        Text(if (state.durationMs > 0) "−" + clockTime(state.durationMs - elapsed) else "–:––", color = muted)
    }
}
