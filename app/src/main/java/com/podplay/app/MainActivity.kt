package com.podplay.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podplay.app.data.model.HomeFeed
import com.podplay.app.data.model.PlaylistSummary
import com.podplay.app.data.model.SearchFilter
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.CircularNavDock
import com.podplay.app.ui.components.FloatingRoundMiniPlayer
import com.podplay.app.ui.components.MainTab
import com.podplay.app.ui.components.RotaryWheelControl
import com.podplay.app.ui.screens.HomeScreen
import com.podplay.app.ui.screens.LibraryScreen
import com.podplay.app.ui.screens.LoginWebViewScreen
import com.podplay.app.ui.screens.NowPlayingScreen
import com.podplay.app.ui.screens.SearchScreen
import com.podplay.app.ui.theme.DynamicBlurredBackdrop
import com.podplay.app.ui.theme.PodPlayTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var activeOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    var isWheelOpen by remember { mutableStateOf(false) }

    var homeFeed by remember { mutableStateOf(HomeFeed()) }
    var isHomeLoading by remember { mutableStateOf(true) }
    var playlists by remember { mutableStateOf<List<PlaylistSummary>>(emptyList()) }

    var searchQuery by remember { mutableStateOf("") }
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

    Box(modifier = Modifier.fillMaxSize()) {
        DynamicBlurredBackdrop(artworkUrl = playerState.currentTrack?.artworkUrl)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    feed = homeFeed,
                    isLoading = isHomeLoading,
                    authState = authState,
                    likedIds = likedIds,
                    listState = homeListState,
                    onRefresh = { refreshHomeAndLibrary() },
                    onOpenLogin = { activeOverlay = ActiveOverlay.LOGIN },
                    onPlayTrack = { track, queue -> app.playbackController.playTrack(track, queue) },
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
                    onSubmitSearch = { executeSearch() },
                    onPlayTrack = { track, queue -> app.playbackController.playTrack(track, queue) },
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
                    onPlayTrack = { track, queue -> app.playbackController.playTrack(track, queue) },
                    onToggleLike = { app.localStore.toggleLike(it) }
                )
            }

            // Optional floating thumb Rotary Wheel overlay for iPod-style scrolling + transport
            AnimatedVisibility(
                visible = isWheelOpen && activeOverlay == ActiveOverlay.NONE,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (playerState.currentTrack != null) 146.dp else 80.dp)
            ) {
                val activeList = when (selectedTab) {
                    MainTab.HOME -> homeListState
                    MainTab.SEARCH -> searchListState
                    MainTab.LIBRARY -> libraryListState
                }
                RotaryWheelControl(
                    isPlaying = playerState.isPlaying,
                    onRotateStep = { deltaDeg ->
                        scope.launch { activeList.scrollBy(deltaDeg * 6f) }
                    },
                    onCenterClick = { app.playbackController.togglePlayPause() },
                    onPreviousClick = { app.playbackController.skipPrevious() },
                    onNextClick = { app.playbackController.skipNext() },
                    onUpClick = { scope.launch { activeList.animateScrollBy(-360f) } },
                    onDownClick = { scope.launch { activeList.animateScrollBy(360f) } }
                )
            }

            // Floating mini-player + circular bottom navigation dock
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (playerState.currentTrack != null) {
                    FloatingRoundMiniPlayer(
                        playerState = playerState,
                        onOpenNowPlaying = { activeOverlay = ActiveOverlay.NOW_PLAYING },
                        onTogglePlayPause = { app.playbackController.togglePlayPause() },
                        onSkipNext = { app.playbackController.skipNext() }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                CircularNavDock(
                    selectedTab = selectedTab,
                    isWheelOpen = isWheelOpen,
                    onSelectTab = { selectedTab = it },
                    onToggleWheel = { isWheelOpen = !isWheelOpen }
                )
            }

            // Full-screen Now Playing circular overlay
            AnimatedVisibility(
                visible = activeOverlay == ActiveOverlay.NOW_PLAYING,
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut() + slideOutVertically { it / 3 }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DynamicBlurredBackdrop(artworkUrl = playerState.currentTrack?.artworkUrl)
                    NowPlayingScreen(
                        playerState = playerState,
                        likedIds = likedIds,
                        onBack = { activeOverlay = ActiveOverlay.NONE },
                        onTogglePlayPause = { app.playbackController.togglePlayPause() },
                        onSkipNext = { app.playbackController.skipNext() },
                        onSkipPrevious = { app.playbackController.skipPrevious() },
                        onSeekFraction = { app.playbackController.seekToProgress(it) },
                        onToggleShuffle = { app.playbackController.toggleShuffle() },
                        onCycleRepeat = { app.playbackController.cycleRepeatMode() },
                        onToggleLike = { app.localStore.toggleLike(it) },
                        onPlayQueueIndex = { app.playbackController.playFromQueue(it) }
                    )
                }
            }

            // Embedded Google / YouTube Music login WebView
            AnimatedVisibility(
                visible = activeOverlay == ActiveOverlay.LOGIN,
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut() + slideOutVertically { it / 3 }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DynamicBlurredBackdrop(artworkUrl = playerState.currentTrack?.artworkUrl)
                    LoginWebViewScreen(
                        onCookiesCaptured = { rawCookies ->
                            app.authManager.saveSessionCookies(rawCookies)
                            activeOverlay = ActiveOverlay.NONE
                        },
                        onCancel = { activeOverlay = ActiveOverlay.NONE }
                    )
                }
            }
        }
    }
}
