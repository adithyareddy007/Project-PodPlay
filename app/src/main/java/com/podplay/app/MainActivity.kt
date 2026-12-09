package com.podplay.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podplay.app.data.model.HomeFeed
import com.podplay.app.data.model.PlaylistSummary
import com.podplay.app.data.model.SearchFilter
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.PlayerNavigation
import com.podplay.app.ui.components.MiniPlayer
import com.podplay.app.ui.components.MainTab
import com.podplay.app.ui.components.RotaryWheelControl
import com.podplay.app.ui.screens.GuestPlaybackScreen
import com.podplay.app.ui.screens.HomeScreen
import com.podplay.app.ui.screens.LibraryScreen
import com.podplay.app.ui.screens.LoginWebViewScreen
import com.podplay.app.ui.screens.NowPlayingScreen
import com.podplay.app.ui.screens.SearchScreen
import com.podplay.app.ui.theme.DynamicBlurredBackdrop
import com.podplay.app.ui.theme.PodPlayTheme
import com.podplay.app.ui.theme.PodPlayColors
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        requestNotificationPermissionIfNeeded()

        val app = application as PodPlayApp
        setContent {
            PodPlayTheme {
                PodPlayRoot(app = app)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

private enum class ActiveOverlay {
    NONE,
    NOW_PLAYING,
    GUEST_PLAYBACK,
    LOGIN
}

@Composable
private fun PodPlayRoot(app: PodPlayApp) {
    val scope = rememberCoroutineScope()
    val playerState by app.playbackController.state.collectAsStateWithLifecycle()
    val authState by app.authManager.authState.collectAsStateWithLifecycle()
    val likedTracks by app.localStore.likedTracks.collectAsStateWithLifecycle()
    val recentTracks by app.localStore.recentTracks.collectAsStateWithLifecycle()
    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }

    val focusManager = LocalFocusManager.current
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var activeOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    var guestQueue by remember { mutableStateOf<List<Track>>(emptyList()) }
    var guestIndex by remember { mutableStateOf(0) }
    val guestTrack = guestQueue.getOrNull(guestIndex)

    var homeFeed by remember { mutableStateOf(HomeFeed()) }
    var isHomeLoading by remember { mutableStateOf(true) }
    var playlists by remember { mutableStateOf<List<PlaylistSummary>>(emptyList()) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchFilter by remember { mutableStateOf(SearchFilter.SONGS) }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    val homeListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()

    fun refreshHomeAndLibrary() {
        scope.launch {
            isHomeLoading = true
            homeFeed = app.repository.loadHomeFeed()
            isHomeLoading = false
            app.repository.loadLibraryPlaylists().onSuccess { playlists = it }
        }
    }

    fun executeSearch() {
        if (searchQuery.isBlank()) return
        scope.launch {
            isSearching = true
            searchError = null
            app.repository.searchTracks(searchQuery, searchFilter)
                .onSuccess { searchResults = it }
                .onFailure { searchError = it.message ?: "Search failed" }
            isSearching = false
        }
    }

    LaunchedEffect(authState.isSignedIn) {
        refreshHomeAndLibrary()
    }

    fun playGuestIndex(index: Int) {
        val track = guestQueue.getOrNull(index) ?: return
        guestIndex = index
        app.localStore.recordPlay(track)
    }

    fun openGuestPlayer(track: Track, queue: List<Track>) {
        app.playbackController.stopPlayback()
        guestQueue = if (queue.any { it.id == track.id }) queue else listOf(track)
        playGuestIndex(guestQueue.indexOfFirst { it.id == track.id })
        activeOverlay = ActiveOverlay.GUEST_PLAYBACK
    }

    fun playTrack(track: Track, queue: List<Track>) {
        focusManager.clearFocus()
        if (authState.isSignedIn) {
            app.playbackController.playTrack(track, queue)
        } else {
            openGuestPlayer(track, queue)
        }
    }

    fun closeOverlay() {
        activeOverlay = ActiveOverlay.NONE
        guestQueue = emptyList()
    }

    BackHandler(enabled = activeOverlay != ActiveOverlay.NONE) {
        closeOverlay()
    }

    Box(Modifier.fillMaxSize().background(PodPlayColors.Obsidian)) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val showWheel = maxHeight >= 620.dp
            val activeList = when (selectedTab) {
                MainTab.HOME -> homeListState
                MainTab.SEARCH -> searchListState
                MainTab.LIBRARY -> libraryListState
            }

            when (activeOverlay) {
                ActiveOverlay.GUEST_PLAYBACK -> {
                    DynamicBlurredBackdrop(artworkUrl = guestTrack?.artworkUrl)
                    guestTrack?.let { track ->
                        GuestPlaybackScreen(
                            track = track,
                            isLiked = track.id in likedIds,
                            hasPrevious = guestIndex > 0,
                            hasNext = guestIndex < guestQueue.lastIndex,
                            onBack = ::closeOverlay,
                            onPrevious = { playGuestIndex(guestIndex - 1) },
                            onNext = { playGuestIndex(guestIndex + 1) },
                            onToggleLike = { app.localStore.toggleLike(track) }
                        )
                    }
                }

                ActiveOverlay.LOGIN -> {
                    DynamicBlurredBackdrop(artworkUrl = playerState.currentTrack?.artworkUrl)
                    LoginWebViewScreen(
                        onCookiesCaptured = { rawCookies ->
                            app.authManager.saveSessionCookies(rawCookies)
                            closeOverlay()
                        },
                        onCancel = ::closeOverlay
                    )
                }

                ActiveOverlay.NONE, ActiveOverlay.NOW_PLAYING -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))
                    ) {
                        DynamicBlurredBackdrop(
                            artworkUrl = playerState.currentTrack?.artworkUrl
                                ?: homeFeed.shelves.firstOrNull()?.items?.firstOrNull()?.artworkUrl
                        )
                        if (activeOverlay == ActiveOverlay.NOW_PLAYING) {
                            NowPlayingScreen(
                                playerState = playerState,
                                likedIds = likedIds,
                                onBack = ::closeOverlay,
                                onTogglePlayPause = { app.playbackController.togglePlayPause() },
                                onSkipNext = { app.playbackController.skipNext() },
                                onSkipPrevious = { app.playbackController.skipPrevious() },
                                onSeekFraction = { app.playbackController.seekToProgress(it) },
                                onToggleShuffle = { app.playbackController.toggleShuffle() },
                                onCycleRepeat = { app.playbackController.cycleRepeatMode() },
                                onToggleLike = { app.localStore.toggleLike(it) },
                                onPlayQueueIndex = { app.playbackController.playFromQueue(it) },
                                onPlayVideo = {
                                    playerState.currentTrack?.let { openGuestPlayer(it, playerState.queue) }
                                }
                            )
                        } else {
                            when (selectedTab) {
                                MainTab.HOME -> HomeScreen(
                                    feed = homeFeed,
                                    isLoading = isHomeLoading,
                                    authState = authState,
                                    likedIds = likedIds,
                                    listState = homeListState,
                                    onRefresh = { refreshHomeAndLibrary() },
                                    onOpenLogin = { activeOverlay = ActiveOverlay.LOGIN },
                                    onPlayTrack = ::playTrack,
                                    onToggleLike = { app.localStore.toggleLike(it) }
                                )

                                MainTab.SEARCH -> SearchScreen(
                                    query = searchQuery,
                                    selectedFilter = searchFilter,
                                    results = searchResults,
                                    isSearching = isSearching,
                                    errorMessage = searchError,
                                    likedIds = likedIds,
                                    listState = searchListState,
                                    onQueryChange = { searchQuery = it },
                                    onFilterChange = {
                                        searchFilter = it
                                        if (searchQuery.isNotBlank()) executeSearch()
                                    },
                                    onSubmitSearch = {
                                        focusManager.clearFocus()
                                        executeSearch()
                                    },
                                    onPlayTrack = ::playTrack,
                                    onToggleLike = { app.localStore.toggleLike(it) }
                                )

                                MainTab.LIBRARY -> LibraryScreen(
                                    authState = authState,
                                    playlists = playlists,
                                    likedTracks = likedTracks,
                                    recentTracks = recentTracks,
                                    listState = libraryListState,
                                    onOpenLogin = { activeOverlay = ActiveOverlay.LOGIN },
                                    onSignOut = { app.authManager.signOut() },
                                    onPlayTrack = ::playTrack,
                                    onToggleLike = { app.localStore.toggleLike(it) }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(
                            Brush.verticalGradient(listOf(PodPlayColors.DeckHighlight, PodPlayColors.Deck))
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (activeOverlay == ActiveOverlay.NONE && playerState.currentTrack != null) {
                            MiniPlayer(
                                playerState = playerState,
                                onOpenNowPlaying = { activeOverlay = ActiveOverlay.NOW_PLAYING },
                                onTogglePlayPause = { app.playbackController.togglePlayPause() },
                                onSkipNext = { app.playbackController.skipNext() },
                                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)
                            )
                        }

                        if (showWheel && activeOverlay == ActiveOverlay.NONE) {
                            RotaryWheelControl(
                                isPlaying = playerState.isPlaying,
                                onRotateStep = { delta ->
                                    scope.launch { activeList.scrollBy(delta * 4f) }
                                },
                                onCenterClick = {
                                    if (playerState.currentTrack != null) {
                                        app.playbackController.togglePlayPause()
                                    } else {
                                        selectedTab = MainTab.SEARCH
                                    }
                                },
                                hasTrack = playerState.currentTrack != null,
                                onPreviousClick = { app.playbackController.skipPrevious() },
                                onNextClick = { app.playbackController.skipNext() },
                                onUpClick = { scope.launch { activeList.animateScrollBy(-280f) } },
                                onDownClick = { scope.launch { activeList.animateScrollBy(280f) } },
                                modifier = Modifier.padding(top = 10.dp),
                                diameter = 160.dp
                            )
                        }

                        PlayerNavigation(
                            selectedTab = selectedTab,
                            onSelectTab = {
                                closeOverlay()
                                selectedTab = it
                            }
                        )
                    }
                }
            }
        }
    }
}
