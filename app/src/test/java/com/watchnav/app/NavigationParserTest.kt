package com.watchnav.app

import org.junit.Assert.*
import org.junit.Test

class NavigationParserTest {
    @Test fun acceptsMapsInstruction() {
        assertEquals("Turn left", NavigationParser.parse("com.google.android.apps.maps", " Turn left ", "200 m")?.instruction)
    }
    @Test fun rejectsOtherAppsAndEmptyTitles() {
        assertNull(NavigationParser.parse("example.app", "Turn left", null))
        assertNull(NavigationParser.parse("com.google.android.apps.maps", " ", null))
    }
}
