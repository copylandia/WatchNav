package com.watchnav.app

import org.junit.Assert.*
import org.junit.Test

class NavigationParserTest {
    @Test fun preservesPreviouslyWorkingMapsTitleAndText() {
        val data = NavigationParser.parse(NavigationParser.MAPS_PACKAGE, " 200 m ", "Turn left onto Main Street",
            navigationCategory = true, legacyFields = true)!!
        assertEquals("200 m", data.instruction)
        assertEquals("Turn left onto Main Street", data.detail)
        assertEquals("left", data.maneuver)
        assertEquals("200 m", data.distance)
    }
    @Test fun readsExpandedNotificationWithoutNavigationCategory() {
        val data = NavigationParser.parse(
            NavigationParser.MAPS_PACKAGE, "200 m", "Main Street",
            bigText = "Turn right onto Main Street", lines = listOf("Arrival 9:15 AM"),
            navigationCategory = false, ongoing = true
        )!!
        assertEquals("Turn right onto Main Street", data.instruction)
        assertEquals("right", data.maneuver)
        assertEquals("200 m", data.distance)
        assertEquals("9:15 AM", data.eta)
    }
    @Test fun rejectsUnrelatedMapsNotifications() {
        assertNull(NavigationParser.parse(NavigationParser.MAPS_PACKAGE, "Your timeline", "See your visits",
            navigationCategory = false, ongoing = true))
        assertNull(NavigationParser.parse(NavigationParser.MAPS_PACKAGE, "Turn on location", null,
            navigationCategory = false, ongoing = true))
    }
    @Test fun handlesUTurnAndExpandedTitle() {
        val data = NavigationParser.parse(NavigationParser.MAPS_PACKAGE, null, null,
            bigTitle = "Make a U-turn in 1 km")!!
        assertEquals("uturn", data.maneuver)
        assertEquals("1 km", data.distance)
    }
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
