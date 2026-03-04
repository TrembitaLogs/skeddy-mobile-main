package com.skeddy.main.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun `formatTime returns 05 colon 00 for 300 seconds`() {
        assertEquals("05:00", TimeFormatter.formatTime(300))
    }

    @Test
    fun `formatTime returns 01 colon 05 for 65 seconds`() {
        assertEquals("01:05", TimeFormatter.formatTime(65))
    }

    @Test
    fun `formatTime returns 00 colon 00 for 0 seconds`() {
        assertEquals("00:00", TimeFormatter.formatTime(0))
    }

    @Test
    fun `formatTime returns 00 colon 59 for 59 seconds`() {
        assertEquals("00:59", TimeFormatter.formatTime(59))
    }

    @Test
    fun `formatTime returns 00 colon 00 for negative input`() {
        assertEquals("00:00", TimeFormatter.formatTime(-1))
    }

    @Test
    fun `formatTime returns 01 colon 00 for 60 seconds`() {
        assertEquals("01:00", TimeFormatter.formatTime(60))
    }

    @Test
    fun `formatTime returns 04 colon 59 for 299 seconds`() {
        assertEquals("04:59", TimeFormatter.formatTime(299))
    }
}
