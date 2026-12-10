package com.podplay.app.data.ytmusic

import com.podplay.app.data.auth.YtAuthManager
import com.podplay.app.data.awaitResult
import com.podplay.app.data.model.HomeFeed
import com.podplay.app.data.model.MusicShelf
import com.podplay.app.data.model.PlaylistSummary
import com.podplay.app.data.model.SearchFilter
import com.podplay.app.data.model.Track
import com.podplay.app.data.providerResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ResolvedStream(
    val streamUrl: String,
    val mimeType: String,
    val bitrateBps: Long,
    val durationMs: Long
)

/**
 * Direct client for YouTube Music's internal InnerTube API (no custom backend server).
 * Handles authenticated /browse, /search, /next (radio recommendations), and /player stream lookup.
 */
class InnerTubeClient(
    private val authManager: YtAuthManager,
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    var poTokenProvider: (() -> String?)? = null

    internal suspend fun homeCarousels(): List<FeedShelf> {
        val payload = buildWebRemixBody { put("browseId", "FEmusic_home") }
        return parseFeed(postInnerTube("browse", payload, guest = true))
    }

    suspend fun fetchHomeFeed(): HomeFeed = withContext(Dispatchers.IO) {
        val signedIn = authManager.authState.value.isSignedIn
        val browseId = if (signedIn) "FEmusic_home" else "FEmusic_explore"
        val payload = buildWebRemixBody {
            put("browseId", browseId)
        }
        val root = postInnerTube("browse", payload)
        val shelves = parseHomeShelves(root)

        HomeFeed(
            shelves = shelves,
            isSignedInFeed = signedIn,
            statusNote = if (shelves.isEmpty()) "No items returned from InnerTube" else null
        )
    }

    suspend fun playlistTracks(id: String): List<Track> = withContext(Dispatchers.IO) {
        val root = postInnerTube("browse", buildWebRemixBody { put("browseId", id) })
        extractTracksFromRenderers(root).distinctBy { it.id }
    }

    suspend fun fetchLikedAndLibrary(): List<PlaylistSummary> = withContext(Dispatchers.IO) {
        if (!authManager.authState.value.isSignedIn) return@withContext emptyList()
        val payload = buildWebRemixBody {
            put("browseId", "FEmusic_liked_playlists")
        }
        val root = postInnerTube("browse", payload)
        extractPlaylists(root)
    }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL): List<Track> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            val payload = buildWebRemixBody {
                put("query", query.trim())
                filter.params?.let { put("params", it) }
            }
            val root = postInnerTube("search", payload)
            extractTracksFromRenderers(root).distinctBy { it.id }
        }

    suspend fun fetchUpNextRadio(videoId: String, playlistId: String? = null): List<Track> =
        withContext(Dispatchers.IO) {
            val payload = buildWebRemixBody {
                put("videoId", videoId)
                put("playlistId", playlistId ?: "RDAMVM$videoId")
                put("isAudioOnly", true)
            }
            val root = postInnerTube("next", payload)
            extractPlaylistPanelTracks(root)
                .filterNot { it.id == videoId }
                .distinctBy { it.id }
        }

    suspend fun resolveAudioStream(videoId: String, preferAac: Boolean = false): ResolvedStream? = withContext(Dispatchers.IO) {
        // Try mobile music & iOS InnerTube client contexts first for direct audio URLs.
        val clientAttempts = listOf(
            PlayerClientSpec(
                clientName = "ANDROID_MUSIC",
                clientVersion = "7.29.52",
                userAgent = "com.google.android.apps.youtube.music/7.29.52 (Linux; U; Android 14) gzip",
                clientId = "21"
            ),
            PlayerClientSpec(
                clientName = "IOS",
                clientVersion = "19.45.4",
                userAgent = "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1 like Mac OS X)",
                clientId = "5"
            ),
            PlayerClientSpec(
                clientName = "WEB_REMIX",
                clientVersion = WEB_VERSION,
                userAgent = WEB_USER_AGENT,
                clientId = "67"
            )
        )

        var lastError: Exception? = null
        var receivedResponse = false
        for (spec in clientAttempts) {
            val attempt = providerResult { requestPlayerStream(videoId, spec, preferAac) }
            if (attempt.isSuccess) {
                receivedResponse = true
                attempt.getOrNull()?.let { return@withContext it }
            } else {
                lastError = attempt.exceptionOrNull() as? Exception
            }
        }
        if (!receivedResponse) throw IOException("YouTube Music could not resolve the stream", lastError)
        null
    }

    private suspend fun requestPlayerStream(videoId: String, spec: PlayerClientSpec, preferAac: Boolean): ResolvedStream? {
        val poToken = poTokenProvider?.invoke()
        val payload = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", spec.clientName)
                    put("clientVersion", spec.clientVersion)
                    put("hl", "en")
                    put("gl", "US")
                }
            }
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            if (!poToken.isNullOrBlank()) {
                putJsonObject("serviceIntegrityDimensions") {
                    put("poToken", poToken)
                }
            }
        }

        val root = postInnerTube(
            endpoint = "player",
            body = payload,
            clientNameId = spec.clientId,
            clientVersion = spec.clientVersion,
            userAgent = spec.userAgent
        )

        val streamingData = root["streamingData"]?.jsonObject ?: return null
        val adaptive = streamingData["adaptiveFormats"]?.jsonArray.orEmpty()
        val formats = streamingData["formats"]?.jsonArray.orEmpty()

        val bestAudio = (adaptive + formats)
            .mapNotNull { it as? JsonObject }
            .filter { obj ->
                val mime = obj["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val url = obj["url"]?.jsonPrimitive?.contentOrNull
                mime.startsWith("audio/") && !url.isNullOrBlank()
            }
            .maxByOrNull { obj ->
                val bonus = if (preferAac && obj["mimeType"]?.jsonPrimitive?.contentOrNull?.startsWith("audio/mp4") == true) 1000000000L else 0L
                bonus + (obj["bitrate"]?.jsonPrimitive?.longOrNull ?: 0L)
            } ?: return null

        val url = bestAudio["url"]?.jsonPrimitive?.contentOrNull ?: return null
        val mimeType = bestAudio["mimeType"]?.jsonPrimitive?.contentOrNull ?: "audio/mp4"
        val bitrate = bestAudio["bitrate"]?.jsonPrimitive?.longOrNull ?: 128_000L
        val durationMs = bestAudio["approxDurationMs"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            ?: root["videoDetails"]?.jsonObject?.get("lengthSeconds")?.jsonPrimitive?.contentOrNull?.toLongOrNull()?.times(1000L)
            ?: 0L

        return ResolvedStream(
            streamUrl = url,
            mimeType = mimeType,
            bitrateBps = bitrate,
            durationMs = durationMs
        )
    }

    private suspend fun postInnerTube(
        endpoint: String,
        body: JsonObject,
        clientNameId: String = "67",
        clientVersion: String = WEB_VERSION,
        userAgent: String = WEB_USER_AGENT,
        guest: Boolean = false
    ): JsonObject {
        val url = "https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false"
        val requestBuilder = Request.Builder()
            .url(url)
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Content-Type", "application/json")
            .header("User-Agent", userAgent)
            .header("Origin", YtAuthManager.YT_MUSIC_ORIGIN)
            .header("Referer", "${YtAuthManager.YT_MUSIC_ORIGIN}/")
            .header("X-YouTube-Client-Name", clientNameId)
            .header("X-YouTube-Client-Version", clientVersion)

        val auth = authManager.authState.value
        if (!guest && auth.isSignedIn && auth.cookieHeader.isNotBlank()) {
            requestBuilder.header("Cookie", auth.cookieHeader)
            authManager.buildAuthorizationHeader()?.let { sapAuth ->
                requestBuilder.header("Authorization", sapAuth)
            }
        }

        return okHttpClient.newCall(requestBuilder.build()).awaitResult { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful || raw.isBlank()) {
                throw IOException("InnerTube $endpoint failed (${response.code})")
            }
            json.parseToJsonElement(raw).jsonObject
        }
    }

    private fun buildWebRemixBody(builder: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit): JsonObject {
        return buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", WEB_NAME)
                    put("clientVersion", WEB_VERSION)
                    put("hl", "en")
                    put("gl", "US")
                }
            }
            builder()
        }
    }

    private fun parseHomeShelves(root: JsonObject): List<MusicShelf> {
        val shelves = mutableListOf<MusicShelf>()
        collectObjectsByKey(root, "musicCarouselShelfRenderer") { shelfObj ->
            val title = extractRunsText(
                shelfObj["header"]?.jsonObject
                    ?.get("musicCarouselShelfBasicHeaderRenderer")?.jsonObject
                    ?.get("title")
            ).ifBlank { "Recommended" }
            val tracks = extractTracksFromRenderers(shelfObj).distinctBy { it.id }
            if (tracks.isNotEmpty()) {
                shelves += MusicShelf(
                    title = title,
                    items = tracks,
                    isCircularRow = shelves.isEmpty() || title.contains("Quick", ignoreCase = true)
                )
            }
        }
        if (shelves.isEmpty()) {
            val fallback = extractTracksFromRenderers(root).distinctBy { it.id }
            if (fallback.isNotEmpty()) {
                shelves += MusicShelf(title = "Recommended Tracks", items = fallback, isCircularRow = true)
            }
        }
        return shelves
    }

    private fun extractPlaylists(root: JsonObject): List<PlaylistSummary> {
        val list = mutableListOf<PlaylistSummary>()
        collectObjectsByKey(root, "musicTwoRowItemRenderer") { item ->
            val browseId = item["navigationEndpoint"]?.jsonObject
                ?.get("browseEndpoint")?.jsonObject
                ?.get("browseId")?.jsonPrimitive?.contentOrNull
                ?: return@collectObjectsByKey
            val title = extractRunsText(item["title"])
            if (title.isBlank()) return@collectObjectsByKey
            val subtitle = extractRunsText(item["subtitle"])
            val art = extractBestThumbnail(item["thumbnailRenderer"])
            list += PlaylistSummary(id = browseId, title = title, subtitle = subtitle, artworkUrl = art)
        }
        return list.distinctBy { it.id }
    }

    private fun extractPlaylistPanelTracks(root: JsonObject): List<Track> {
        val tracks = mutableListOf<Track>()
        collectObjectsByKey(root, "playlistPanelVideoRenderer") { item ->
            val videoId = item["videoId"]?.jsonPrimitive?.contentOrNull ?: return@collectObjectsByKey
            val title = extractRunsText(item["title"])
            if (title.isBlank()) return@collectObjectsByKey
            val byline = extractRunsText(item["longBylineText"] ?: item["shortBylineText"])
            val artist = byline.substringBefore(" • ").ifBlank { "YouTube Music" }
            val art = extractBestThumbnail(item["thumbnail"])
            val durationText = extractRunsText(item["lengthText"])
            tracks += Track(
                id = videoId,
                title = title,
                artist = artist,
                artworkUrl = art,
                durationMs = parseDurationMs(durationText)
            )
        }
        return tracks
    }

    private fun extractTracksFromRenderers(element: JsonElement): List<Track> {
        val tracks = mutableListOf<Track>()

        collectObjectsByKey(element, "musicResponsiveListItemRenderer") { item ->
            val videoId = item["playlistItemData"]?.jsonObject?.get("videoId")?.jsonPrimitive?.contentOrNull
                ?: item["overlay"]?.jsonObject
                    ?.get("musicItemThumbnailOverlayRenderer")?.jsonObject
                    ?.get("content")?.jsonObject
                    ?.get("musicPlayButtonRenderer")?.jsonObject
                    ?.get("playNavigationEndpoint")?.jsonObject
                    ?.get("watchEndpoint")?.jsonObject
                    ?.get("videoId")?.jsonPrimitive?.contentOrNull
                ?: return@collectObjectsByKey

            val flexColumns = item["flexColumns"]?.jsonArray.orEmpty()
            val title = flexColumns.getOrNull(0)?.jsonObject
                ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
                ?.get("text")
                ?.let(::extractRunsText).orEmpty()
            if (title.isBlank()) return@collectObjectsByKey

            val subRuns = flexColumns.getOrNull(1)?.jsonObject
                ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
                ?.get("text")
                ?.let(::extractRunsText).orEmpty()
            val parts = subRuns.split(" • ").map { it.trim() }.filter { it.isNotBlank() }
            val artist = parts.firstOrNull { !it.equals("Song", true) && !it.equals("Video", true) }
                ?: "YouTube Music"
            val durationMs = parts.lastOrNull()?.let(::parseDurationMs) ?: 0L
            val art = extractBestThumbnail(item["thumbnail"])

            tracks += Track(
                id = videoId,
                title = title,
                artist = artist,
                artworkUrl = art,
                durationMs = durationMs
            )
        }

        collectObjectsByKey(element, "musicTwoRowItemRenderer") { item ->
            val watchEndpoint = item["navigationEndpoint"]?.jsonObject
                ?.get("watchEndpoint")?.jsonObject
                ?: return@collectObjectsByKey
            val videoId = watchEndpoint["videoId"]?.jsonPrimitive?.contentOrNull ?: return@collectObjectsByKey
            val playlistId = watchEndpoint["playlistId"]?.jsonPrimitive?.contentOrNull
            val title = extractRunsText(item["title"])
            if (title.isBlank()) return@collectObjectsByKey
            val subtitle = extractRunsText(item["subtitle"])
            val artist = subtitle.substringBefore(" • ").ifBlank { "YouTube Music" }
            val art = extractBestThumbnail(item["thumbnailRenderer"])

            tracks += Track(
                id = videoId,
                title = title,
                artist = artist,
                artworkUrl = art,
                playlistId = playlistId
            )
        }

        return tracks
    }

    private fun collectObjectsByKey(
        element: JsonElement,
        targetKey: String,
        onFound: (JsonObject) -> Unit
    ) {
        when (element) {
            is JsonObject -> {
                val matched = element[targetKey] as? JsonObject
                if (matched != null) {
                    onFound(matched)
                }
                for ((_, child) in element) {
                    collectObjectsByKey(child, targetKey, onFound)
                }
            }
            is JsonArray -> {
                for (child in element) {
                    collectObjectsByKey(child, targetKey, onFound)
                }
            }
            is JsonPrimitive -> Unit
        }
    }

    private fun extractRunsText(element: JsonElement?): String {
        val obj = element as? JsonObject ?: return ""
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return runs.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
            .joinToString("")
    }

    private fun extractBestThumbnail(element: JsonElement?): String? {
        val root = element as? JsonObject ?: return null
        val thumbnails = root["musicThumbnailRenderer"]?.jsonObject
            ?.get("thumbnail")?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?: root["thumbnails"]?.jsonArray
            ?: return null

        val rawUrl = thumbnails.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            ?: return null
        return if (rawUrl.startsWith("//")) "https:$rawUrl" else rawUrl
    }

    private fun parseDurationMs(text: String): Long {
        val segments = text.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (segments.size) {
            2 -> (segments[0] * 60 + segments[1]) * 1000L
            3 -> (segments[0] * 3600 + segments[1] * 60 + segments[2]) * 1000L
            else -> 0L
        }
    }

    private data class PlayerClientSpec(
        val clientName: String,
        val clientVersion: String,
        val userAgent: String,
        val clientId: String
    )

    companion object {
        private const val WEB_VERSION = "1.20260101.01.00"
        private const val WEB_NAME = "WEB_REMIX"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val WEB_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
