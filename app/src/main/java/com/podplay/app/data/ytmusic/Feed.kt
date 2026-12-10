package com.podplay.app.data.ytmusic

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

interface MusicRepository {
    suspend fun getHomeFeed(): List<FeedShelf>
}

enum class Kind { SONG, ALBUM, PLAYLIST, ARTIST, OTHER }

@Serializable
data class FeedShelf(val title: String, val items: List<FeedItem>)

@Serializable
data class FeedItem(val id: String, val title: String, val subtitle: String,
    val thumbnailUrl: String?, val type: Kind, val videoId: String?, val durationMs: Long)

private fun JsonElement?.findAll(key: String): List<JsonElement> = when (this) {
    is JsonObject -> listOfNotNull(get(key)) + values.flatMap { it.findAll(key) }
    is JsonArray -> flatMap { it.findAll(key) }
    else -> emptyList()
}

private fun JsonElement?.value(key: String) = findAll(key).firstNotNullOfOrNull {
    (it as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank)
}

private fun JsonElement?.label() = findAll("text").mapNotNull {
    (it as? JsonPrimitive)?.contentOrNull
}.joinToString("").ifBlank { value("simpleText").orEmpty() }

internal fun parseFeed(root: JsonElement) = root.findAll("musicCarouselShelfRenderer").mapNotNull { element ->
    val shelf = element as? JsonObject ?: return@mapNotNull null
    val title = shelf["header"].findAll("title").firstOrNull().label()
    val contents = shelf["contents"] as? JsonArray ?: return@mapNotNull null
    val items = contents.mapNotNull(::parseCard)
    if (items.isEmpty()) null else FeedShelf(title.ifBlank { "Music" }, items)
}

private fun parseCard(element: JsonElement): FeedItem? {
    val wrapper = element as? JsonObject ?: return null
    val card = (wrapper["musicTwoRowItemRenderer"] ?: wrapper["musicResponsiveListItemRenderer"]) as? JsonObject ?: return null
    val columns = card["flexColumns"] as? JsonArray
    val title = (card["title"] ?: columns?.getOrNull(0)).label().ifBlank { return null }
    val sub = (card["subtitle"] ?: columns?.getOrNull(1)).label()
    val endpoint = card["navigationEndpoint"] ?: card["title"] ?: columns?.firstOrNull()
    val browse = endpoint.value("browseId")
    val video = endpoint.value("videoId") ?: card["playlistItemData"].value("videoId")
    val page = endpoint.value("pageType").orEmpty()
    val type = when {
        video != null -> Kind.SONG
        "ALBUM" in page || browse?.startsWith("MPRE") == true -> Kind.ALBUM
        "PLAYLIST" in page || browse?.startsWith("VL") == true -> Kind.PLAYLIST
        "ARTIST" in page || browse?.startsWith("UC") == true -> Kind.ARTIST
        else -> Kind.OTHER
    }
    val id = video ?: browse ?: endpoint.value("playlistId") ?: return null
    val art = (card["thumbnailRenderer"] ?: card["thumbnail"]).findAll("url").lastOrNull()
    val time = Regex("""\b(?:\d{1,3}:)?\d{1,3}:\d{2}\b""").find(sub + " " + card["fixedColumns"].label())?.value
    val seconds = time?.split(':')?.fold(0L) { total, part -> total * 60 + part.toLong() } ?: 0L
    return FeedItem(id, title, sub, (art as? JsonPrimitive)?.contentOrNull, type, video, seconds * 1000)
}
