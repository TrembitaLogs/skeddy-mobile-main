package com.skeddy.main.util

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Formats ISO 8601 timestamps for display.
 */
object DateFormatter {

    private val timeFormatter12h: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm:ss a")

    private val timeFormatter24h: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm:ss")

    /**
     * Converts an ISO 8601 UTC timestamp (e.g. "2026-02-09T14:58:30Z") into a
     * short relative duration like "30s", "15m", "2h", or "3d".
     *
     * @param isoTimestamp ISO 8601 timestamp string, or null.
     * @param now Reference instant for calculating the elapsed duration (defaults to current time).
     * @return Formatted relative string, or null if input is null or unparseable.
     */
    fun relativeTime(isoTimestamp: String?, now: Instant = Instant.now()): String? {
        if (isoTimestamp == null) return null
        return try {
            val instant = Instant.parse(isoTimestamp)
            val duration = Duration.between(instant, now)
            formatDuration(duration)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    /**
     * Formats an ISO 8601 UTC timestamp as local time with seconds.
     *
     * Converts from UTC to the device's default timezone so the displayed
     * time matches what the user expects. Avoids clock-skew issues that
     * occur when computing a relative duration against [Instant.now].
     *
     * @param isoTimestamp ISO 8601 timestamp string, or null.
     * @param is24Hour true for "14:43:15", false for "2:43:15 PM". Defaults to 12-hour (US market).
     * @param zone Timezone for formatting (defaults to device timezone).
     * @return Formatted time string, or null if input is null or unparseable.
     */
    fun formatTime(
        isoTimestamp: String?,
        is24Hour: Boolean = false,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String? {
        if (isoTimestamp == null) return null
        return try {
            val instant = Instant.parse(isoTimestamp)
            val formatter = if (is24Hour) timeFormatter24h else timeFormatter12h
            instant.atZone(zone).format(formatter)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private fun formatDuration(duration: Duration): String {
        val seconds = duration.seconds.coerceAtLeast(0)
        return when {
            seconds < 60 -> "${seconds}s"
            seconds < 3600 -> "${seconds / 60}m"
            seconds < 86400 -> "${seconds / 3600}h"
            else -> "${seconds / 86400}d"
        }
    }
}
