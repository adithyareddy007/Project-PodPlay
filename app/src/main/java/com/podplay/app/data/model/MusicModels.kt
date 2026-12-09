package com.podplay.app.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val playlistId: String? = null,
    val isExplicit: Boolean = false
)

@Immutable
@Serializable
data class MusicShelf(
    val title: String,
    val subtitle: String? = null,
    val items: List<Track> = emptyList(),
    val isCircularRow: Boolean = false
)

@Immutable
@Serializable
data class PlaylistSummary(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val artworkUrl: String? = null
)

@Immutable
@Serializable
data class HomeFeed(
    val shelves: List<MusicShelf> = emptyList(),
    val isSignedInFeed: Boolean = false,
    val statusNote: String? = null
)

@Immutable
@Serializable
data class AuthState(
    val isSignedIn: Boolean = false,
    val accountHint: String? = null,
    val cookieHeader: String = "",
    val sapisid: String = ""
)

enum class SearchFilter(val label: String, val params: String?) {
    ALL("All", null),
    SONGS("Songs", "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D"),
    VIDEOS("Videos", "EgWKAQIQAWoKEAMQBBAJEAoQBQ%3D%3D"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAMQBBAJEAoQBQ%3D%3D"),
    PLAYLISTS("Playlists", "EgWKAQIoAWoKEAMQBBAJEAoQBQ%3D%3D")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

@Stable
data class PlayerUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isShuffleEnabled: Boolean = false,
    val errorMessage: String? = null,
    val audioMimeType: String? = null
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}
