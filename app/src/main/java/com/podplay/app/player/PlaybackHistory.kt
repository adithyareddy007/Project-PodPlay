package com.podplay.app.player

/** Accumulates audible time independently of seeks and buffering. */
internal class PlaybackHistory {
    private var started: Long? = null
    private var elapsed = 0L
    private var counted = false

    fun sample(now: Long, playing: Boolean, duration: Long): Boolean {
        started?.let { elapsed += now - it }
        started = if (playing) now else null
        val threshold = if (duration > 0) minOf(30_000L, (duration + 1) / 2) else 30_000L
        if (counted || elapsed < threshold) return false
        counted = true
        return true
    }
}
