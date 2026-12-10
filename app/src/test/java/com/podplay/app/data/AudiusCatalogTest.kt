package com.podplay.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AudiusCatalogTest {
    @Test
    fun malformedAndUnavailableEntriesDoNotHidePlayableTracks() {
        val payload = """
            {"data":[
              null, 42, "wrong",
              {"id":"missingFlag","title":"Unavailable"},
              {"id":"badFlag","title":"Unavailable","is_streamable":"true"},
              {"id":"gated","title":"Unavailable","is_streamable":true,"is_stream_gated":true},
              {"id":"nullTitle","title":null,"is_streamable":true},
              {"id":"badId!","title":"Unavailable","is_streamable":true},
              {"id":"track1","title":"Playable","is_streamable":true,"duration":12,"user":{"name":"Artist"}}
            ]}
        """.trimIndent()

        val tracks = parseAudiusItems(payload).mapNotNull { parseAudiusTrack(it) }
        val track = tracks.single()
        assertEquals("audius:track1", track.id)
        assertEquals("Playable", track.title)
        assertEquals("Artist", track.artist)
        assertEquals(12_000L, track.durationMs)
    }

    @Test
    fun anEmptyCatalogIsDifferentFromAnInvalidResponse() {
        assertTrue(parseAudiusItems("""{"data":[]}""").isEmpty())
        assertThrows(IOException::class.java) { parseAudiusItems("""{"data":null}""") }
        assertThrows(IOException::class.java) { parseAudiusItems("""{"error":"Missing data"}""") }
    }
}
