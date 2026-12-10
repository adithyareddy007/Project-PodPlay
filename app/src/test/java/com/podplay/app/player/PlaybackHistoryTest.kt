package com.podplay.app.player

import org.junit.Assert.*
import org.junit.Test

class PlaybackHistoryTest {
    @Test fun pausesDoNotCount() {
        val play = PlaybackHistory()
        assertFalse(play.sample(0, true, 120000))
        assertFalse(play.sample(10000, false, 120000))
        assertFalse(play.sample(60000, true, 120000))
        assertTrue(play.sample(80000, true, 120000))
        assertFalse(play.sample(110000, true, 120000))
    }

    @Test fun shortSongsCountAtHalfOnEachPlay() {
        repeat(2) {
            val play = PlaybackHistory()
            assertFalse(play.sample(0, true, 20000))
            assertFalse(play.sample(9999, true, 20000))
            assertTrue(play.sample(10000, true, 20000))
        }
    }
}
