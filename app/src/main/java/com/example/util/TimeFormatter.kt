package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeFormatter {

    fun formatStopwatch(elapsedMs: Long, showCentiseconds: Boolean = true): String {
        val safeMs = elapsedMs.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val centiseconds = (safeMs % 1000L) / 10L
        return if (showCentiseconds) {
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centiseconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatMainDigits(elapsedMs: Long): String {
        val safeMs = elapsedMs.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatCentiseconds(elapsedMs: Long): String {
        val safeMs = elapsedMs.coerceAtLeast(0L)
        val centiseconds = (safeMs % 1000L) / 10L
        return String.format(Locale.US, ".%02d", centiseconds)
    }

    fun formatDateUpper(timestampMs: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return sdf.format(Date(timestampMs)).uppercase(Locale.US)
    }

    fun formatTimeOfDay(timestampMs: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.US)
        return sdf.format(Date(timestampMs)).uppercase(Locale.US)
    }

    fun formatStorageDate(timestampMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(timestampMs))
    }
}
