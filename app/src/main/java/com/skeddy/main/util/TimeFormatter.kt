package com.skeddy.main.util

/**
 * Formats a duration in seconds into a MM:SS display string for countdown timers.
 */
object TimeFormatter {

    /**
     * Converts total seconds into a "MM:SS" formatted string with leading zeros.
     *
     * @param seconds Total number of seconds (negative values are treated as 0).
     * @return Formatted string in "MM:SS" format.
     */
    fun formatTime(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val minutes = safe / 60
        val remainingSeconds = safe % 60
        return "%02d:%02d".format(minutes, remainingSeconds)
    }
}
