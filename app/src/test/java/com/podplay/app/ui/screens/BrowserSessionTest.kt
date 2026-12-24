package com.podplay.app.ui.screens

import com.podplay.app.data.model.Track
import org.junit.Assert.*
import org.junit.Test

class BrowserSessionTest {
    @Test
    fun changingCatalogKeepsTheDraftAndSavesEachChangeOnce() {
        val saved = mutableListOf<SearchCatalog>()
        val session = BrowserSession(SearchCatalog.YOUTUBE_MUSIC) { saved.add(it) }
        session.edit("  unfinished query ")

        session.chooseCatalog(SearchCatalog.AUDIUS)
        session.chooseCatalog(SearchCatalog.AUDIUS)

        assertEquals(SearchCatalog.AUDIUS, session.catalog)
        assertEquals(Results(input = "  unfinished query "), session.search.value)
        assertEquals(listOf(SearchCatalog.AUDIUS), saved)

        session.chooseCatalog(SearchCatalog.YOUTUBE_MUSIC)
        assertEquals(listOf(SearchCatalog.AUDIUS, SearchCatalog.YOUTUBE_MUSIC), saved)
    }

    @Test
    fun choosingTheSavedCatalogLeavesTheSearchAlone() {
        val session = BrowserSession(SearchCatalog.AUDIUS) { fail("Unexpected preference write") }
        session.edit("draft")
        val original = session.search.value

        session.chooseCatalog(SearchCatalog.AUDIUS)

        assertEquals(SearchCatalog.AUDIUS, session.catalog)
        assertSame(original, session.search.value)
    }

    @Test
    fun localMatchesStayInTheSelectedCatalog() {
        val youtube = Track("abc123", "Title", "Artist", "Album")
        val audius = youtube.copy(id = "audius:abc123")
        val library = listOf(youtube, audius)

        for (query in listOf("TITLE", "artist", "lbu")) {
            assertEquals(listOf(youtube), library.filter { SearchCatalog.YOUTUBE_MUSIC.matches(it, query) })
            assertEquals(listOf(audius), library.filter { SearchCatalog.AUDIUS.matches(it, query) })
        }
        assertFalse(SearchCatalog.AUDIUS.matches(audius, "missing"))
        assertFalse(SearchCatalog.YOUTUBE_MUSIC.matches(youtube, "missing"))
    }
}
