package com.podplay.app.player

/** Records each playlist transition once, when the item first becomes audible. */
internal class PlaybackHistory {
    private var recorded = false

    fun shouldRecord(itemChanged: Boolean, isPlaying: Boolean): Boolean {
        if (itemChanged) recorded = false
        if (!isPlaying || recorded) return false
        recorded = true
        return true
    }
}
