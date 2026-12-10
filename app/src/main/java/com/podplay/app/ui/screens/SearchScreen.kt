package com.podplay.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podplay.app.AppContainer
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.*
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.PodPlayTheme

@Composable
internal fun SearchPage(app: AppContainer, session: BrowserSession, back: () -> Unit, playing: () -> Unit) {
    val state by session.search.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val field = remember { FocusRequester() }
    fun submit() {
        keyboard?.hide()
        focus.clearFocus()
        session.submit(app, context.getSharedPreferences("browser", 0).getBoolean("use_audius", false))
    }
    fun play(index: Int) {
        val tracks = session.search.value.tracks
        val track = tracks.getOrNull(index) ?: return
        focus.clearFocus()
        session.select(index)
        app.playbackController.playTrack(track)
        playing()
    }
    session.wheel.HandleWheel {
        when (it) {
            is WheelEvent.Rotate -> session.move(it.steps)
            WheelEvent.CenterLong -> session.search.value.run {
                tracks.getOrNull(index)?.let { session.wheel.songActions(app.playbackController, it) }
            }
            WheelEvent.Center -> {
                val current = session.search.value
                when {
                    current.tracks.isNotEmpty() -> play(current.index)
                    current.failed -> submit()
                    !current.loading -> { field.requestFocus(); keyboard?.show() }
                }
            }
            else -> Unit
        }
    }
    SearchScreen(state, field, session::edit, ::submit, ::play, back)
}

@Composable
private fun SearchScreen(
    state: Results, field: FocusRequester, edit: (String) -> Unit,
    submit: () -> Unit, play: (Int) -> Unit, back: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        DisplayBar("SEARCH", back)
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            BasicTextField(state.input, edit,
                Modifier.fillMaxWidth().focusRequester(field).semantics { contentDescription = "Search songs, artists" },
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = SolidColor(Color.White), singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                decorationBox = { input ->
                    Row(Modifier.fillMaxWidth().height(48.dp).background(Color(0xFF1C1C1E), RoundedCornerShape(13.dp))
                        .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Search, null, Modifier.size(21.dp), PodPlayColors.TextSecondary)
                        Box(Modifier.weight(1f).padding(start = 9.dp)) {
                            if (state.input.isEmpty()) Text("Search songs, artists", color = PodPlayColors.TextSecondary)
                            input()
                        }
                        if (state.input.isNotEmpty()) IconButton({ edit("") }, Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Cancel, "Clear search", Modifier.size(18.dp), Color.Gray)
                        }
                    }
                })
            Spacer(Modifier.height(10.dp))
            if (state.failed) TextButton(submit, Modifier.align(Alignment.CenterHorizontally)) {
                Text("Catalog unavailable · Retry")
            }
            when {
                state.loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                }
                state.tracks.isNotEmpty() -> ResultList(state, play = play)
                state.submitted && !state.failed -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text("NO RESULTS", color = PodPlayColors.TextSecondary, fontSize = 12.sp, letterSpacing = 2.sp)
                }
            }
        }
    }
}

@Composable
internal fun ResultList(state: Results, current: Int = -1, album: Boolean = true,
    headers: Map<Int, String> = emptyMap(), artists: Set<Int> = emptySet(), play: (Int) -> Unit) {
    val k = scale()
    val list = rememberLazyListState()
    LaunchedEffect(state.index, state.tracks) {
        val layout = list.layoutInfo
        val item = layout.visibleItemsInfo.find { it.index == state.index }
        when {
            item == null -> list.scrollToItem(state.index)
            item.offset < 0 -> list.scrollBy(item.offset.toFloat())
            item.offset + item.size > layout.viewportEndOffset ->
                list.scrollBy((item.offset + item.size - layout.viewportEndOffset).toFloat())
        }
    }
    LazyColumn(Modifier.fillMaxSize(), state = list, verticalArrangement = Arrangement.spacedBy((3 * k).dp)) {
        itemsIndexed(state.tracks, key = { i, track -> "$i-${track.id}" }) { index, track ->
            Column {
                headers[index]?.let { Text(it.uppercase(), Modifier.padding(top = (10 * k).dp), fontSize = (11 * k).sp, letterSpacing = (1 * k).sp) }
                val active = index == state.index
                val ink = if (active) Color.Black else Color.White
                val muted = if (active) Color(0xFF404044) else PodPlayColors.TextSecondary
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape((10 * k).dp))
                    .background(if (active) Color.White else Color.Transparent)
                    .semantics { selected = active }.clickable { play(index) }.padding((7 * k).dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((9 * k).dp)) {
                    if (index == current) Icon(Icons.Rounded.PlayArrow, "Playing", Modifier.size((10 * k).dp), ink)
                    TrackArtwork(track.artworkUrl, Modifier.size((48 * k).dp), if (index in artists) (100 * k).dp else (6 * k).dp)
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = ink, fontWeight = FontWeight.SemiBold, fontSize = (15 * k).sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, color = muted, fontSize = (13 * k).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (album && track.album.isNotBlank()) Text(track.album.uppercase(), Modifier.weight(.48f), color = muted,
                        fontSize = (11 * k).sp, letterSpacing = .7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (track.durationMs >= 0) Text(if (track.durationMs > 0) clockTime(track.durationMs) else "--:--", color = muted, fontSize = (12 * k).sp)
                }
            }
        }
    }
}

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun SearchPreview() {
    val songs = listOf(Track("1", "Intro", "The xx", "xx", durationMs = 127000),
        Track("2", "Angels", "The xx", "Coexist", durationMs = 171000))
    PodPlayTheme {
        DeviceShell(remember { WheelController() }) {
            SearchScreen(Results("The xx", songs), remember { FocusRequester() }, {}, {}, {}, {})
        }
    }
}
