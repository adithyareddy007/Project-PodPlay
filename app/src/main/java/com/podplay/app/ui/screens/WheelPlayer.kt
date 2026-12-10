package com.podplay.app.ui.screens

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podplay.app.AppContainer
import com.podplay.app.data.model.*
import com.podplay.app.ui.components.RotaryWheelControl
import com.podplay.app.ui.components.TrackArtwork
import com.podplay.app.ui.theme.DynamicBlurredBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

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
    var windowStart by mutableIntStateOf(0)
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
    val album: String = "",
    val activate: () -> Unit
)

private val homeItems = listOf(Panel.PLAYLISTS, Panel.ARTISTS, Panel.ALBUMS, Panel.SONGS, Panel.SEARCH, Panel.SETTINGS, Panel.PLAYER)
private val muted = Color(0xFFADADAD)
private val edge = Color(0xFF343434)
private val chassis = Color(0xFF121212)

@Composable
fun WheelPlayer(app: AppContainer, session: BrowserSession) {
    val context = LocalContext.current
    val player = app.playbackController
    val state by player.state.collectAsStateWithLifecycle()
    val liked by app.localStore.likedTracks.collectAsStateWithLifecycle()
    val recent by app.localStore.recentTracks.collectAsStateWithLifecycle()
    val account by app.authManager.authState.collectAsStateWithLifecycle()
    val clearingWebCookies by app.authManager.clearingWebCookies.collectAsStateWithLifecycle()
    val prefs = remember(context) { context.getSharedPreferences("browser", 0) }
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
    fun updateSearch(input: String) {
        page.input = input
        if (input.trim() == page.query) return
        page.loaded = false
        page.cursor = 0
        page.windowStart = 0
        page.tracks = emptyList()
        page.query = input.trim()
    }
    fun submit() = focus.clearFocus()
    fun wheelHome() {
        when {
            page.panel == Panel.HOME && state.isPlaying -> open(BrowserPage(Panel.PLAYER))
            page.panel == Panel.TRACKS && page.collection != null ->
                session.stack.removeRange(1, session.stack.size)
            else -> back()
        }
    }

    BackHandler(enabled = session.stack.size > 1) { back() }

    LaunchedEffect(page, useAudius, page.revision, page.query) {
        if (page.loaded) return@LaunchedEffect
        val query = page.query
        page.loading = true
        page.error = false
        try {
            val repo = app.repository
            when (page.panel) {
                Panel.HOME -> {
                    page.tracks = if (useAudius) repo.audius.songs()
                    else repo.loadHomeFeed().shelves.flatMap { it.items }.distinctBy { it.id }
                }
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
                Panel.SEARCH -> if (query.isNotEmpty()) {
                    delay(320)
                    page.tracks = if (useAudius) repo.audius.songs(query)
                    else repo.searchTracks(query, SearchFilter.SONGS).getOrThrow()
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
            page.error = page.panel != Panel.HOME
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
        fun songs(items: List<Track>, onSelectTrack: (Int, Track) -> Unit = { _, song -> play(song, items) }) {
            items.forEachIndexed { index, song ->
                add(Entry(song.title, song.artist, song.artworkUrl, song.durationMs,
                    track = true, album = song.album) { onSelectTrack(index, song) })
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
            Panel.TRACKS -> songs(page.tracks)
            Panel.SEARCH -> {
                val terms = page.query.split(Regex("\\s+"))
                val localMatches = if (page.query.isBlank()) emptyList() else (liked + recent).filter { track ->
                    val metadata = "${track.title} ${track.artist} ${track.album}"
                    terms.all { metadata.contains(it, ignoreCase = true) }
                }
                songs((localMatches + page.tracks).distinctBy { it.id })
            }
            Panel.QUEUE -> songs(state.queue) { index, _ ->
                player.playFromQueue(index)
                back()
            }
            Panel.SETTINGS -> {
                add(Entry("Music source", source) {
                    useAudius = !useAudius
                    prefs.edit { putBoolean("use_audius", useAudius) }
                })
                add(Entry("Shuffle", if (state.isShuffleEnabled) "On" else "Off") { player.toggleShuffle() })
                add(Entry("Repeat", state.repeatMode.name.lowercase().replaceFirstChar { it.uppercase() }) { player.cycleRepeatMode() })
                val accountAction = when {
                    clearingWebCookies -> "Signing out of YouTube Music…"
                    account.isSignedIn -> "Sign out of YouTube Music"
                    else -> "Connect YouTube Music"
                }
                add(Entry(accountAction) {
                    when {
                        clearingWebCookies -> Unit
                        account.isSignedIn -> app.authManager.signOut()
                        else -> open(BrowserPage(Panel.ACCOUNT))
                    }
                })
            }
            else -> Unit
        }
        if (page.error) add(Entry("Retry", "Couldn’t load music") { page.loaded = false; page.revision++ })
    }
    val selectedIndex = page.cursor.coerceIn(0, entries.lastIndex.coerceAtLeast(0))
    val windowStart = page.windowStart.coerceIn(
        (selectedIndex - 3).coerceAtLeast(0), minOf(selectedIndex, (entries.size - 4).coerceAtLeast(0))
    )
    SideEffect { page.windowStart = windowStart }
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
            LoginWebViewScreen(
                onCookiesCaptured = { cookies ->
                    val saved = app.authManager.saveSessionCookies(cookies)
                    if (saved) back()
                    saved
                },
                onCancel = ::back
            )
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(chassis).safeDrawingPadding().padding(14.dp)) {
        val wide = maxWidth > maxHeight
        val wheelSize = if (wide) minOf(maxHeight * .72f, maxWidth * .30f, 250.dp)
            else minOf(maxWidth * .66f, maxHeight * .38f, 230.dp)
        val display: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier.clip(RoundedCornerShape(16.dp)).background(Color.Black)
                .border(1.dp, edge, RoundedCornerShape(16.dp))) {
            val backdrop = when (page.panel) {
                Panel.PLAYER -> state.currentTrack?.artworkUrl
                Panel.HOME -> when (homeItems.getOrNull(selectedIndex)) {
                    Panel.PLAYLISTS -> liked.firstOrNull()?.artworkUrl ?: page.tracks.getOrNull(0)?.artworkUrl
                    Panel.ARTISTS -> recent.firstOrNull()?.artworkUrl ?: page.tracks.getOrNull(1)?.artworkUrl
                    Panel.ALBUMS -> (liked + recent + page.tracks).firstOrNull { it.album.isNotBlank() }?.artworkUrl
                        ?: page.tracks.getOrNull(2)?.artworkUrl
                    Panel.SONGS -> page.tracks.getOrNull(3)?.artworkUrl
                    Panel.SEARCH -> page.tracks.getOrNull(4)?.artworkUrl
                    Panel.PLAYER -> state.currentTrack?.artworkUrl
                    else -> null
                }
                else -> null
            }
            if (backdrop != null) {
                if (page.panel == Panel.HOME) {
                    Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.72f).fillMaxHeight()) {
                        DynamicBlurredBackdrop(backdrop)
                        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                            listOf(Color.Black, Color.Black.copy(alpha = .36f), Color.Black.copy(alpha = .6f))
                        )))
                    }
                } else {
                    DynamicBlurredBackdrop(backdrop)
                    Box(Modifier.matchParentSize().background(Brush.radialGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = .38f), Color.Black.copy(alpha = .8f))
                    )))
                }
            }
            Column(
                Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(48.dp)) {
                    if (page.panel != Panel.HOME) IconButton(onClick = ::back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                    Text("SUDO", Modifier.align(if (page.panel == Panel.HOME) Alignment.CenterStart else Alignment.Center),
                        color = muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
                    DeviceIndicators(Modifier.align(Alignment.CenterEnd))
                }
                if (page.panel != Panel.HOME && page.panel != Panel.TRACKS && page.panel != Panel.PLAYER) {
                    Text(page.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
                }
                if (page.panel == Panel.SEARCH) {
                    OutlinedTextField(
                        value = page.input, onValueChange = ::updateSearch,
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF0F0F0F), unfocusedContainerColor = Color(0xFF0F0F0F),
                            focusedBorderColor = edge, unfocusedBorderColor = Color(0xFF262626)
                        ),
                        placeholder = { Text("Search $source") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        trailingIcon = {
                            if (page.input.isNotEmpty()) IconButton(onClick = { updateSearch("") }) {
                                Icon(Icons.Rounded.Close, "Clear search")
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submit() })
                    )
                }
                if (page.panel == Panel.PLAYER) {
                    PlaybackDisplay(state, state.currentTrack?.id in liked.map { it.id },
                        onLike = { state.currentTrack?.let(app.localStore::toggleLike) }, onSeek = player::seekToProgress,
                        onSelect = ::select, onPrevious = player::skipPrevious, onNext = player::skipNext,
                        onQueue = { open(BrowserPage(Panel.QUEUE).also { it.cursor = state.currentIndex.coerceAtLeast(0) }) })
                } else {
                    if (page.panel == Panel.TRACKS) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            TrackArtwork(page.collection?.artworkUrl ?: page.tracks.firstOrNull()?.artworkUrl,
                                Modifier.size(72.dp))
                            Column {
                                Text(page.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${page.tracks.size} SONGS", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
                            }
                        }
                    }
                    FourRowList(entries, selectedIndex, page.loading && page.panel != Panel.HOME,
                        page.panel == Panel.SEARCH && page.query.isEmpty(),
                        start = windowStart, homeMenu = page.panel == Panel.HOME, playlist = page.panel == Panel.TRACKS,
                        onMove = ::move,
                        onPick = { index -> page.cursor = index; entries[index].activate() })
                }
            }
            }
        }
        val controls: @Composable (Modifier) -> Unit = { modifier ->
            Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { move(-1) }) { Icon(Icons.Rounded.KeyboardArrowUp, "Move selection up") }
                RotaryWheelControl(wheelSize, state.isPlaying, ::move, ::select, ::wheelHome,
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
                display(Modifier.weight(.52f).fillMaxWidth())
                controls(Modifier.weight(.48f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ColumnScope.FourRowList(
    entries: List<Entry>, index: Int, loading: Boolean, awaitingQuery: Boolean,
    start: Int, homeMenu: Boolean, playlist: Boolean,
    onMove: (Int) -> Unit, onPick: (Int) -> Unit
) {
    val move by rememberUpdatedState(onMove)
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
    }, verticalArrangement = Arrangement.Center) {
        repeat(4) { slot ->
            val i = start + slot
            val entry = entries.getOrNull(i)
            if (entry != null) {
                val active = i == index
                val background by animateColorAsState(
                    if (active && !homeMenu) Color.White else Color.Transparent, label = "selection"
                )
                val ink = when {
                    active && !homeMenu -> Color.Black
                    homeMenu && !active -> Color(0xFF7A7A7A)
                    else -> Color.White
                }
                Row(
                    Modifier.weight(1f, fill = false).heightIn(min = 48.dp, max = 58.dp).fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp)).background(background)
                        .semantics { selected = active }.clickable { onPick(i) }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (homeMenu) {
                        Box(Modifier.size(6.dp).background(
                            if (active) Color.White else Color.Transparent,
                            androidx.compose.foundation.shape.CircleShape
                        ))
                    } else if (entry.track || entry.art != null) TrackArtwork(entry.art, Modifier.size(36.dp))
                    if (playlist && entry.track) {
                        Surface(shape = androidx.compose.foundation.shape.CircleShape,
                            color = if (active) Color(0xFFE6E6E6) else Color(0xFF1A1A1A)) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.padding(3.dp).size(12.dp), tint = ink)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(if (homeMenu) entry.title.uppercase() else entry.title,
                            color = ink, fontSize = if (homeMenu) 14.sp else 16.sp,
                            letterSpacing = if (homeMenu) .8.sp else (-.3).sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (entry.subtitle.isNotBlank()) Text(entry.subtitle, color = if (active) Color.DarkGray else muted,
                            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!playlist && entry.album.isNotBlank()) {
                        Text(entry.album.uppercase(), Modifier.widthIn(max = 74.dp),
                            color = if (active) Color.DarkGray else muted, fontSize = 10.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (entry.duration > 0) Text(clockTime(entry.duration), color = ink, fontSize = 13.sp)
                    else if (!entry.track && !homeMenu) Icon(Icons.Rounded.ChevronRight, null, tint = ink)
                }
                if (playlist && slot < 3 && i < entries.lastIndex) {
                    HorizontalDivider(thickness = .5.dp, color = Color(0xFF1A1A1A))
                }
            }
        }
    }
    Text("${index + 1} / ${entries.size}", Modifier.align(Alignment.End).padding(top = 4.dp),
        color = muted, style = MaterialTheme.typography.labelMedium)
}

private fun clockTime(ms: Long): String = "%d:%02d".format(ms.coerceAtLeast(0) / 60000, ms.coerceAtLeast(0) / 1000 % 60)

@Composable
private fun DeviceIndicators(modifier: Modifier) {
    val context = LocalContext.current
    var wifi by remember { mutableStateOf(false) }
    var bluetoothAudio by remember { mutableStateOf(false) }
    var battery by remember { mutableIntStateOf(-1) }
    LaunchedEffect(context) {
        val network = context.getSystemService(ConnectivityManager::class.java)
        val audio = context.getSystemService(AudioManager::class.java)
        val power = context.getSystemService(BatteryManager::class.java)
        while (true) {
            wifi = network.getNetworkCapabilities(network.activeNetwork)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            bluetoothAudio = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                        (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            }
            battery = power.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            delay(3000)
        }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.Wifi, if (wifi) "Wi-Fi connected" else "Wi-Fi inactive", Modifier.size(15.dp),
            tint = if (wifi) Color.LightGray else muted.copy(alpha = .45f))
        Icon(Icons.Rounded.Bluetooth, if (bluetoothAudio) "Bluetooth audio available" else "Bluetooth audio unavailable",
            Modifier.size(15.dp), tint = if (bluetoothAudio) Color.LightGray else muted.copy(alpha = .45f))
        Icon(Icons.Rounded.BatteryStd, if (battery in 0..100) "Battery $battery percent" else "Battery",
            Modifier.size(15.dp), tint = Color.LightGray)
    }
}

@Composable
private fun ColumnScope.PlaybackDisplay(
    state: PlayerUiState, liked: Boolean, onLike: () -> Unit, onSeek: (Float) -> Unit,
    onSelect: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit, onQueue: () -> Unit
) {
    val track = state.currentTrack
    if (track == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onSelect) { Text("Choose a song") }
        }
        return
    }
    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TrackArtwork(track.artworkUrl, Modifier.widthIn(max = 136.dp).weight(.42f, fill = false).aspectRatio(1f),
                cornerRadius = 4.dp)
            Column(Modifier.weight(.58f)) {
                Text("NOW PLAYING", color = Color(0xFF8E8E93), fontSize = 10.sp, letterSpacing = 1.2.sp)
                Text(track.title, fontSize = 20.sp, letterSpacing = (-.3).sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = Color(0xFFCCCCCC), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (track.album.isNotBlank()) Text(track.album.uppercase(), color = muted, fontSize = 10.sp,
                    letterSpacing = 1.2.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (state.errorMessage != null) TextButton(onClick = onSelect) { Text(state.errorMessage) }
    else if (state.isBuffering) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    var draft by remember(track.id) { mutableStateOf<Float?>(null) }
    val progress = draft ?: state.progress
    Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(3.dp),
            color = Color.White, trackColor = Color(0xFF2C2C2E), gapSize = 0.dp, drawStopIndicator = {})
        Slider(value = progress, onValueChange = { draft = it },
        modifier = Modifier.fillMaxWidth(),
        colors = SliderDefaults.colors(thumbColor = Color.Transparent, activeTrackColor = Color.Transparent,
            inactiveTrackColor = Color.Transparent, disabledThumbColor = Color.Transparent,
            disabledActiveTrackColor = Color.Transparent, disabledInactiveTrackColor = Color.Transparent),
        enabled = state.durationMs > 0 && state.errorMessage == null && !state.isBuffering,
        onValueChangeFinished = { draft?.let(onSeek); draft = null })
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val elapsed = draft?.let { (it * state.durationMs).toLong() } ?: state.positionMs
        Text(clockTime(elapsed), color = muted)
        Text(if (state.durationMs > 0) "−" + clockTime(state.durationMs - elapsed) else "–:––", color = muted)
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledIconButton(onClick = onPrevious, colors = transportColors()) { Icon(Icons.Rounded.SkipPrevious, "Previous track") }
        FilledIconButton(onClick = onSelect, modifier = Modifier.size(44.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Color.Black)) {
            Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (state.isPlaying) "Pause" else "Play")
        }
        FilledIconButton(onClick = onNext, colors = transportColors()) { Icon(Icons.Rounded.SkipNext, "Next track") }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Headphones, null, Modifier.size(14.dp), tint = muted)
        Text("SUDO AUDIO", Modifier.padding(start = 5.dp).weight(1f), color = muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
        state.audioMimeType?.let {
            Text(if (it in setOf("audio/flac", "audio/alac", "audio/raw")) "LOSSLESS" else it.substringAfter('/').uppercase(),
                color = muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
        }
        IconButton(onClick = onLike, modifier = Modifier.size(36.dp)) {
            Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (liked) "Unlike song" else "Like song")
        }
        IconButton(onClick = onQueue, modifier = Modifier.size(36.dp)) {
            Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Open playback queue")
        }
    }
}

@Composable
private fun transportColors() = IconButtonDefaults.filledIconButtonColors(
    containerColor = Color(0xFF1C1C1E), contentColor = Color.White
)
