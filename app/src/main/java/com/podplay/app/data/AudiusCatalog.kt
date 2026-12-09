package com.podplay.app.data

import com.podplay.app.data.model.PlaylistSummary
import com.podplay.app.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class AudiusCatalog(private val client: OkHttpClient) {
    private suspend fun items(path: String, query: String? = null): List<JSONObject> =
        withContext(Dispatchers.IO) {
            val url = "https://api.audius.co/v1/".toHttpUrl().newBuilder()
                .addPathSegments(path).addQueryParameter("app_name", "PodPlay")
                .addQueryParameter("limit", "50")
            query?.let { url.addQueryParameter("query", it) }
            client.newCall(Request.Builder().url(url.build()).build()).execute().use { response ->
                check(response.isSuccessful) { "Audius returned HTTP ${response.code}" }
                val data = JSONObject(checkNotNull(response.body).string()).optJSONArray("data") ?: JSONArray()
                List(data.length()) { data.getJSONObject(it) }
            }
        }

    suspend fun songs(query: String? = null): List<Track> =
        items(if (query == null) "tracks/trending" else "tracks/search", query).mapNotNull { track(it) }

    suspend fun collections(albums: Boolean): List<PlaylistSummary> =
        items(if (albums) "playlists/new-releases" else "playlists/trending")
            .filter { it.optBoolean("is_album") == albums }
            .mapNotNull {
                val id = it.optString("id").takeIf { id -> id.isNotBlank() } ?: return@mapNotNull null
                val title = it.optString("playlist_name").ifBlank { it.optString("title") }
                if (title.isBlank()) return@mapNotNull null
                PlaylistSummary(
                    id = "audius:$id",
                    title = title,
                    subtitle = it.optJSONObject("user")?.optString("name").orEmpty(),
                    artworkUrl = artwork(it)
                )
            }

    suspend fun tracks(collection: PlaylistSummary, isAlbum: Boolean): List<Track> =
        items("playlists/${collection.id.removePrefix("audius:")}/tracks").mapNotNull {
            track(it, if (isAlbum) collection.title else "")
        }

    private fun artwork(obj: JSONObject): String? =
        obj.optJSONObject("artwork")?.optString("480x480")?.takeIf { it.startsWith("https://") }

    private fun track(obj: JSONObject, album: String = ""): Track? {
        if (!obj.optBoolean("is_streamable", true) || obj.optBoolean("is_stream_gated")) return null
        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val title = obj.optString("title").takeIf { it.isNotBlank() } ?: return null
        return Track(
            id = "audius:$id",
            title = title,
            artist = obj.optJSONObject("user")?.optString("name").orEmpty(),
            album = album.ifBlank { obj.optJSONObject("album_backlink")?.optString("playlist_name").orEmpty() },
            durationMs = obj.optLong("duration", 0L) * 1000,
            artworkUrl = artwork(obj)
        )
    }
}
