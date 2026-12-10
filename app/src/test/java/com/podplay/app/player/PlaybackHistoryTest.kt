package com.podplay.app.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackHistoryTest {
    @Test
    fun readyWhilePausedIsRecordedOnFirstPlay() {
        val history = PlaybackHistory()
        assertFalse(history.shouldRecord(itemChanged = true, isPlaying = false))
        assertTrue(history.shouldRecord(itemChanged = false, isPlaying = true))
        assertFalse(history.shouldRecord(itemChanged = false, isPlaying = false))
        assertFalse(history.shouldRecord(itemChanged = false, isPlaying = true))
    }

    @Test
    fun repeatAndAutomaticTransitionsStartNewPlaybackAttempts() {
        val history = PlaybackHistory()
        assertTrue(history.shouldRecord(itemChanged = true, isPlaying = true))
        assertTrue(history.shouldRecord(itemChanged = true, isPlaying = true))
        assertFalse(history.shouldRecord(itemChanged = true, isPlaying = false))
        assertTrue(history.shouldRecord(itemChanged = false, isPlaying = true))
    }
}
