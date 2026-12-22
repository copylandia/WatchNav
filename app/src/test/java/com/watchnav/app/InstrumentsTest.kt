package com.watchnav.app

import org.junit.Assert.assertEquals
import org.junit.Test

class InstrumentsTest {
    @Test fun cardinalDirectionsWrapAtNorth() {
        assertEquals("N", cardinalDirection(359))
        assertEquals("NE", cardinalDirection(45))
        assertEquals("E", cardinalDirection(90))
        assertEquals("S", cardinalDirection(180))
        assertEquals("W", cardinalDirection(270))
    }
}
