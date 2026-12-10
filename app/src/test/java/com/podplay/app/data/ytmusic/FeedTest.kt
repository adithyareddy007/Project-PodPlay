package com.podplay.app.data.ytmusic

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class FeedTest {
    @Test fun skipsInvalidCardsAndKeepsAllTypes() {
        val fixture = javaClass.getResource("/feed.json")!!.readText()
        val shelf = parseFeed(Json.parseToJsonElement(fixture)).single()
        assertEquals("Favorites", shelf.title)
        assertEquals(Kind.entries, shelf.items.map { it.type })
        assertEquals(185000L, shelf.items.first().durationMs)
    }
}
