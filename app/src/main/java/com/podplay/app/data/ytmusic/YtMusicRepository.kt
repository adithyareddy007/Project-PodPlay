package com.podplay.app.data.ytmusic

import com.podplay.app.data.AudiusCatalog
import com.podplay.app.data.isAudiusId
import com.podplay.app.data.local.LocalLibraryStore
import com.podplay.app.data.model.HomeFeed
import com.podplay.app.data.model.MusicShelf
import com.podplay.app.data.model.PlaylistSummary
import com.podplay.app.data.model.SearchFilter
import com.podplay.app.data.model.Track
import com.podplay.app.data.providerResult

/**
 * Coordinates InnerTube network calls with local history/favorites.
 */
class YtMusicRepository(
    val innerTube: InnerTubeClient,
    val localStore: LocalLibraryStore
) : MusicRepository {
    override suspend fun getHomeFeed() = innerTube.homeCarousels()
    val audius = AudiusCatalog(innerTube.okHttpClient)
    private val extractor by lazy { YouTubeAudioExtractor(innerTube.okHttpClient) }

    suspend fun loadHomeFeed(): HomeFeed {
        return providerResult { innerTube.fetchHomeFeed() }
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
        return providerResult { innerTube.search(query, filter) }
    }

    suspend fun loadLibraryPlaylists(): Result<List<PlaylistSummary>> {
        return providerResult { innerTube.fetchLikedAndLibrary() }
    }

    suspend fun fetchRadioRecommendations(seedTrack: Track): Result<List<Track>> =
        providerResult { innerTube.fetchUpNextRadio(seedTrack.id, seedTrack.playlistId) }

    @Volatile internal var castProxy: com.podplay.app.player.CastStreamProxy? = null

    suspend fun resolveStreamUrl(videoId: String, preferAac: Boolean = false): ResolvedStream? {
        if (videoId.startsWith("audius:")) {
            val id = videoId.removePrefix("audius:")
            if (!isAudiusId(id)) return null
            return ResolvedStream("https://api.audius.co/v1/tracks/$id/stream?app_name=PodPlay", "audio/mpeg", 0, 0)
        }
        return providerResult { extractor.resolve(videoId, preferAac) }.getOrNull()
            ?: innerTube.resolveAudioStream(videoId, preferAac)
    }
}
