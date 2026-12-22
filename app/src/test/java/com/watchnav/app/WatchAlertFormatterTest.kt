package com.watchnav.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchAlertFormatterTest {
    @Test fun distanceHeadingBecomesManeuver() {
        val data = NavigationData("200 m", "Turn left onto Main Street", "maps", "left", "200 m")
        for (profile in listOf(WatchProfile.MI_BAND_9_ACTIVE, WatchProfile.HUAFIT_Q5)) {
            assertEquals(AlertText("Turn left · 200 m", "Turn left onto Main Street"), WatchAlertFormatter.format(data, profile))
        }
    }

    @Test fun keepsSpecificInstructionsAndAvoidsRepeatedDistance() {
        val data = NavigationData("Keep right for Exit 4", "500 m", "maps", "right", "500 m")
        assertEquals(AlertText("Keep right for Exit 4 · 500 m", ""), WatchAlertFormatter.format(data, WatchProfile.HUAFIT_Q5))
        assertEquals(AlertText(data.instruction, data.detail), WatchAlertFormatter.format(data, WatchProfile.GENERIC))
    }

    @Test fun retainsDetailWhenManeuverIsUnknown() {
        val data = NavigationData("200 m", "Take the exit", "maps", distance = "200 m")
        assertTrue(WatchAlertFormatter.format(data, WatchProfile.MI_BAND_9_ACTIVE).body.contains("Take the exit"))
    }
}
