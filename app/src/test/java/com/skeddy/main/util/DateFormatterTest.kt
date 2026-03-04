package com.skeddy.main.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class DateFormatterTest {

    private val now = Instant.parse("2026-02-12T12:00:00Z")

    @Test
    fun `relativeTime returns null for null input`() {
        assertNull(DateFormatter.relativeTime(null, now))
    }

    @Test
    fun `relativeTime returns null for unparseable input`() {
        assertNull(DateFormatter.relativeTime("not-a-date", now))
    }

    @Test
    fun `relativeTime returns seconds for less than 60s`() {
        assertEquals("30s", DateFormatter.relativeTime("2026-02-12T11:59:30Z", now))
    }

    @Test
    fun `relativeTime returns 0s for same instant`() {
        assertEquals("0s", DateFormatter.relativeTime("2026-02-12T12:00:00Z", now))
    }

    @Test
    fun `relativeTime returns 0s for future timestamp`() {
        assertEquals("0s", DateFormatter.relativeTime("2026-02-12T12:05:00Z", now))
    }

    @Test
    fun `relativeTime returns minutes for 1 to 59 minutes`() {
        assertEquals("1m", DateFormatter.relativeTime("2026-02-12T11:59:00Z", now))
        assertEquals("15m", DateFormatter.relativeTime("2026-02-12T11:45:00Z", now))
        assertEquals("59m", DateFormatter.relativeTime("2026-02-12T11:01:00Z", now))
    }

    @Test
    fun `relativeTime returns hours for 1 to 23 hours`() {
        assertEquals("1h", DateFormatter.relativeTime("2026-02-12T11:00:00Z", now))
        assertEquals("12h", DateFormatter.relativeTime("2026-02-12T00:00:00Z", now))
        assertEquals("23h", DateFormatter.relativeTime("2026-02-11T13:00:00Z", now))
    }

    @Test
    fun `relativeTime returns days for 24 hours and more`() {
        assertEquals("1d", DateFormatter.relativeTime("2026-02-11T12:00:00Z", now))
        assertEquals("7d", DateFormatter.relativeTime("2026-02-05T12:00:00Z", now))
    }

    @Test
    fun `relativeTime returns 59s at boundary`() {
        assertEquals("59s", DateFormatter.relativeTime("2026-02-12T11:59:01Z", now))
    }

    // ==================== formatTime Tests ====================

    private val utc = ZoneId.of("UTC")
    private val eastern = ZoneId.of("America/New_York")

    @Test
    fun `formatTime returns null for null input`() {
        assertNull(DateFormatter.formatTime(null, zone = utc))
    }

    @Test
    fun `formatTime returns null for unparseable input`() {
        assertNull(DateFormatter.formatTime("not-a-date", zone = utc))
    }

    @Test
    fun `formatTime 12h format in UTC zone`() {
        assertEquals("12:00:00 PM", DateFormatter.formatTime("2026-02-12T12:00:00Z", zone = utc))
    }

    @Test
    fun `formatTime 12h converts UTC to local timezone`() {
        // 12:00 UTC = 7:00 AM Eastern (EST, UTC-5)
        assertEquals("7:00:00 AM", DateFormatter.formatTime("2026-02-12T12:00:00Z", zone = eastern))
    }

    @Test
    fun `formatTime 12h includes seconds`() {
        assertEquals("7:43:15 AM", DateFormatter.formatTime("2026-02-12T12:43:15Z", zone = eastern))
    }

    @Test
    fun `formatTime 24h format`() {
        assertEquals("19:43:15", DateFormatter.formatTime("2026-02-12T00:43:15Z", is24Hour = true, zone = eastern))
    }

    @Test
    fun `formatTime 24h midnight`() {
        assertEquals("00:00:00", DateFormatter.formatTime("2026-02-12T05:00:00Z", is24Hour = true, zone = eastern))
    }

    @Test
    fun `formatTime formats PM correctly`() {
        assertEquals("3:30:45 PM", DateFormatter.formatTime("2026-02-12T20:30:45Z", zone = eastern))
    }
}
