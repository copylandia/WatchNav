package com.watchnav.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test fun comparesNumericVersionComponents() {
        assertTrue(compareVersions("0.5.10", "0.5.2") > 0)
        assertTrue(compareVersions("1.0.0", "0.9.9") > 0)
        assertTrue(compareVersions("0.5.1", "0.5.2") < 0)
        assertEquals(0, compareVersions("1.2", "1.2.0"))
    }
}
