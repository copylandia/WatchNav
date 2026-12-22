package com.watchnav.app

import com.watchnav.app.bluetooth.NavigationFrames
import org.junit.Assert.*
import org.junit.Test

class NavigationFramesTest {
    @Test fun framesPreserveUtf8AcrossBoundaries() {
        val message = "Turn left onto Straße 🧭"
        val frames = NavigationFrames.encode(message)
        assertTrue(frames.all { it.size <= 20 })
        frames.forEachIndexed { index, frame ->
            assertEquals(index, frame[0].toInt() and 255)
            assertEquals(frames.size, frame[1].toInt() and 255)
        }
        val bytes = frames.flatMap { it.drop(2) }.toByteArray()
        assertEquals(message, bytes.toString(Charsets.UTF_8))
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyMessage() { NavigationFrames.encode("") }
}
