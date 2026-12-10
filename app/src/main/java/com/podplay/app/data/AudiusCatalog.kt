package com.podplay.app.data

import com.podplay.app.data.model.PlaylistSummary
import com.podplay.app.data.model.Track
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

class AudiusCatalog(private val client: OkHttpClient) {
    private suspend fun items(path: String, query: String? = null): List<JSONObject> {
        val url = "https://api.audius.co/v1/".toHttpUrl().newBuilder()
            .addPathSegments(path).addQueryParameter("app_name", "PodPlay")
            .addQueryParameter("limit", "50")
        query?.let { url.addQueryParameter("query", it) }
        return client.newCall(Request.Builder().url(url.build()).build()).awaitResult { response ->
            if (!response.isSuccessful) throw IOException("Audius returned HTTP ${response.code}")
            parseAudiusItems(response.body?.string().orEmpty())
        }
    }

    suspend fun songs(query: String? = null): List<Track> =
        items(if (query == null) "tracks/trending" else "tracks/search", query)
            .mapNotNull { parseAudiusTrack(it) }

    suspend fun collections(albums: Boolean): List<PlaylistSummary> =
        items(if (albums) "playlists/new-releases" else "playlists/trending")
            .filter { it.optBoolean("is_album") == albums }
            .mapNotNull {
                val id = it.text("id")?.takeIf(::isAudiusId) ?: return@mapNotNull null
                val title = it.text("playlist_name") ?: it.text("title") ?: return@mapNotNull null
                PlaylistSummary(
                    id = "audius:$id",
                    title = title,
                    subtitle = it.optJSONObject("user")?.text("name").orEmpty(),
                    artworkUrl = artwork(it)
                )
            }

    suspend fun tracks(collection: PlaylistSummary, isAlbum: Boolean): List<Track> {
        val id = collection.id.removePrefix("audius:")
        require(isAudiusId(id)) { "Invalid Audius playlist ID" }
        return items("playlists/$id/tracks").mapNotNull {
            parseAudiusTrack(it, if (isAlbum) collection.title else "")
        }
    }
}

internal fun parseAudiusItems(body: String): List<JSONObject> {
    val data = JSONObject(body).optJSONArray("data") ?: throw IOException("Invalid Audius catalog response")
    return (0 until data.length()).mapNotNull(data::optJSONObject)
}

internal fun parseAudiusTrack(obj: JSONObject, album: String = ""): Track? {
    if (obj.opt("is_streamable") != true || obj.optBoolean("is_stream_gated")) return null
    val id = obj.text("id")?.takeIf(::isAudiusId) ?: return null
    val title = obj.text("title") ?: return null
    val durationSeconds = obj.optLong("duration", 0L).coerceIn(0L, Long.MAX_VALUE / 1000)
    return Track(
        id = "audius:$id",
        title = title,
        artist = obj.optJSONObject("user")?.text("name").orEmpty(),
        album = album.ifBlank { obj.optJSONObject("album_backlink")?.text("playlist_name").orEmpty() },
        durationMs = durationSeconds * 1000,
        artworkUrl = artwork(obj)
    )
}

internal fun isAudiusId(id: String): Boolean = id.matches(Regex("[A-Za-z0-9]+"))

private fun JSONObject.text(key: String): String? = (opt(key) as? String)?.takeIf(String::isNotBlank)

private fun artwork(obj: JSONObject): String? =
    obj.optJSONObject("artwork")?.text("480x480")?.takeIf { it.startsWith("https://") }
