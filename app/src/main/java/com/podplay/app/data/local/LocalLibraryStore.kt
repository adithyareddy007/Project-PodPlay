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

    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val db = androidx.room.Room.databaseBuilder(context.applicationContext,
        HistoryDatabase::class.java, "history.db").build()

    init {
        worker.execute {
            val dao = db.history()
            val old = _recentTracks.value
            if (old.isNotEmpty()) {
                val now = System.currentTimeMillis()
                db.runInTransaction {
                    old.forEachIndexed { i, track ->
                        if (dao.count(track.id) == 0L) dao.record(track.row(now - i))
                    }
                }
                prefs.edit().remove(KEY_RECENT).apply()
            }
            reload()
        }
    }

    private fun Track.row(time: Long) = HistoryDatabase.RecentTrack().also {
        it.trackId = id
        it.title = title
        it.artist = artist
        it.album = album
        it.artUrl = artworkUrl
        it.durationMs = durationMs
        it.lastPlayedAt = time
    }

    private fun reload() {
        _recentTracks.value = db.history().recent().map {
            Track(it.trackId, it.title, it.artist, it.album, it.artUrl, it.durationMs)
        }
    }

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
        val row = track.row(System.currentTimeMillis())
        worker.execute {
            db.history().record(row)
            reload()
        }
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

    }
}
