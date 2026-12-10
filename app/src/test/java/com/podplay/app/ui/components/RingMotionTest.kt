package com.podplay.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class RingMotionTest {
    @Test fun clockwiseCrossesSeamAndKeepsRemainder() {
        val ring = RingMotion(170.0)
        assertEquals(0, ring.move(-170.0))
        assertEquals(1, ring.move(-160.0))
        assertEquals(1, ring.move(-140.0))
    }

    @Test fun reverseCancelsPartialStepAndHandlesFastMotion() {
        val ring = RingMotion(-170.0)
        assertEquals(0, ring.move(-155.0))
        assertEquals(-2, ring.move(135.0))
        assertEquals(-1, ring.move(115.0))
    }
}
