package com.podplay.app.data.local

import android.content.Context
import com.podplay.app.data.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Lightweight on-device persistence for liked tracks and recent play history.
 */
class LocalLibraryStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _likedTracks = MutableStateFlow(readList(KEY_LIKED))
    val likedTracks: StateFlow<List<Track>> = _likedTracks.asStateFlow()

    private val _recentTracks = MutableStateFlow(readList(KEY_RECENT))
    val recentTracks: StateFlow<List<Track>> = _recentTracks.asStateFlow()

    fun isLiked(trackId: String): Boolean = _likedTracks.value.any { it.id == trackId }

    fun toggleLike(track: Track): Boolean {
        val current = _likedTracks.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == track.id }
        val nowLiked = if (existingIdx >= 0) {
            current.removeAt(existingIdx)
            false
        } else {
            current.add(0, track)
            true
        }
        _likedTracks.value = current
        writeList(KEY_LIKED, current)
        return nowLiked
    }

    fun recordPlay(track: Track) {
        val updated = buildList {
            add(track)
            addAll(_recentTracks.value.filterNot { it.id == track.id }.take(MAX_RECENT - 1))
        }
        _recentTracks.value = updated
        writeList(KEY_RECENT, updated)
    }

    private fun readList(key: String): List<Track> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<Track>>(raw) }.getOrDefault(emptyList())
    }

    private fun writeList(key: String, tracks: List<Track>) {
        prefs.edit().putString(key, json.encodeToString(tracks)).apply()
    }

    companion object {
        private const val PREFS_NAME = "podplay_local_library"
        private const val KEY_LIKED = "liked_tracks_json"
        private const val KEY_RECENT = "recent_tracks_json"
        private const val MAX_RECENT = 50
    }
}
