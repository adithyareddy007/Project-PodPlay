package com.podplay.app.data.ytmusic

import com.podplay.app.data.AudiusCatalog
import com.podplay.app.data.local.LocalLibraryStore
import com.podplay.app.data.model.HomeFeed
import com.podplay.app.data.model.MusicShelf
import com.podplay.app.data.model.PlaylistSummary
import com.podplay.app.data.model.SearchFilter
import com.podplay.app.data.model.Track
import kotlinx.coroutines.CancellationException

/**
 * Coordinates InnerTube network calls with local history/favorites.
 */
class YtMusicRepository(
    val innerTube: InnerTubeClient,
    val localStore: LocalLibraryStore
) {
    val audius = AudiusCatalog(innerTube.okHttpClient)
    private val extractor by lazy { YouTubeAudioExtractor(innerTube.okHttpClient) }

    suspend fun loadHomeFeed(): HomeFeed {
        return runCatching { innerTube.fetchHomeFeed() }
            .getOrElse { err ->
                val localRecent = localStore.recentTracks.value
                val shelves = buildList {
                    if (localRecent.isNotEmpty()) {
                        add(MusicShelf(title = "Recently Played", items = localRecent, isCircularRow = true))
                    }
                    if (localStore.likedTracks.value.isNotEmpty()) {
                        add(MusicShelf(title = "Liked Songs", items = localStore.likedTracks.value))
                    }
                }
                HomeFeed(
                    shelves = shelves,
                    isSignedInFeed = false,
                    statusNote = "Offline or InnerTube unavailable: ${err.message ?: "check connection"}"
                )
            }
    }

    suspend fun searchTracks(query: String, filter: SearchFilter): Result<List<Track>> {
        return runCatching { innerTube.search(query, filter) }
    }

    suspend fun loadLibraryPlaylists(): Result<List<PlaylistSummary>> {
        return runCatching { innerTube.fetchLikedAndLibrary() }
    }

    suspend fun fetchRadioRecommendations(seedTrack: Track): List<Track> {
        return runCatching { innerTube.fetchUpNextRadio(seedTrack.id, seedTrack.playlistId) }
            .getOrDefault(emptyList())
    }

    suspend fun resolveStreamUrl(videoId: String): ResolvedStream? {
        if (videoId.startsWith("audius:")) {
            val id = videoId.removePrefix("audius:")
            if (id.isEmpty() || !id.all { it.isLetterOrDigit() }) return null
            return ResolvedStream("https://api.audius.co/v1/tracks/$id/stream?app_name=PodPlay", "audio/mpeg", 0, 0)
        }
        return try {
            extractor.resolve(videoId)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            null
        } ?: runCatching { innerTube.resolveAudioStream(videoId) }.getOrNull()
    }
}
