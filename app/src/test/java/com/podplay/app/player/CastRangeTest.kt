package com.podplay.app.player

import org.junit.Assert.*
import org.junit.Test

class CastRangeTest {
    @Test fun supportsOpenEndedSuffixAndClampedRanges() {
        assertEquals(10L..99L, parseRange("bytes=10-", 100))
        assertEquals(80L..99L, parseRange("bytes=-20", 100))
        assertEquals(0L..99L, parseRange("bytes=0-999", 100))
        assertEquals(0L..0L, parseRange("bytes=0-0", 100))
    }

    @Test fun rejectsInvalidAndUnsatisfiableRequests() {
        listOf("bytes=100-", "bytes=-0", "bytes=9-8", "bytes=abc", "bytes=0-2,4-5").forEach {
            assertNull(parseRange(it, 100))
        }
    }
}
