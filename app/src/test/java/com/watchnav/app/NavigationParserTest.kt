package com.watchnav.app

import org.junit.Assert.*
import org.junit.Test

class NavigationParserTest {
    @Test fun extractsEnglishNavigationFields() {
        val data = NavigationParser.parse("com.google.android.apps.maps", "Turn left in 200 m", "Arrival 8:45 PM")!!
        assertEquals("left", data.maneuver)
        assertEquals("200 m", data.distance)
        assertEquals("8:45 PM", data.eta)
    }
    @Test fun acceptsMapsInstruction() {
        assertEquals("Turn left", NavigationParser.parse("com.google.android.apps.maps", " Turn left ", "200 m")?.instruction)
    }
    @Test fun rejectsOtherAppsAndEmptyTitles() {
        assertNull(NavigationParser.parse("example.app", "Turn left", null))
        assertNull(NavigationParser.parse("com.google.android.apps.maps", " ", null))
    }
}
