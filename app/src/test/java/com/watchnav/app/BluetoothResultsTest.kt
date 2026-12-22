package com.watchnav.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BluetoothResultsTest {
    @Test fun countsPagesIncludingPartialLastPage() {
        assertEquals(0, bluetoothPageCount(0))
        assertEquals(1, bluetoothPageCount(5))
        assertEquals(2, bluetoothPageCount(6))
        assertEquals(3, bluetoothPageCount(15))
        assertEquals(4, bluetoothPageCount(16))
    }
}
