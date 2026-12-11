package com.luckydev.athletimer.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeFormatter {

    fun formatStopwatch(elapsedMs: Long, showCentiseconds: Boolean = true): String {
        val safeMs = elapsedMs.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val centiseconds = (safeMs % 1000L) / 10L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else if (showCentiseconds) {
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centiseconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationCompact(elapsedMs: Long): String {
        val safeMs = elapsedMs.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatMainDigits(elapsedMs: Long): String {
        val safeMs = elapsedMs.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatCentiseconds(elapsedMs: Long): String {
        val safeMs = elapsedMs.coerceAtLeast(0L)
        val centiseconds = (safeMs % 1000L) / 10L
        return String.format(Locale.US, ".%02d", centiseconds)
    }

    fun formatPace(paceSecPerKm: Int): String {
        if (paceSecPerKm <= 0 || paceSecPerKm > 3599) return "--:--"
        val min = paceSecPerKm / 60
        val sec = paceSecPerKm % 60
        return String.format(Locale.US, "%02d:%02d", min, sec)
    }

    fun formatExactMeters(meters: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return "${formatter.format(meters.coerceAtLeast(0))} m"
    }

    fun formatCentimeterDistance(totalCm: Long): String {
        val safeCm = totalCm.coerceAtLeast(0L)
        val wholeMeters = safeCm / 100L
        val remCm = (safeCm % 100L).toInt()
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return String.format(Locale.US, "%s.%02d m", formatter.format(wholeMeters), remCm)
    }

    fun formatMetersIntegerPart(totalCm: Long): String {
        val wholeMeters = totalCm.coerceAtLeast(0L) / 100L
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return formatter.format(wholeMeters)
    }

    fun formatRemainderCm(totalCm: Long): String {
        val remCm = (totalCm.coerceAtLeast(0L) % 100L).toInt()
        return String.format(Locale.US, ".%02d m · %02d cm", remCm, remCm)
    }

    fun formatRemainderCmBadge(totalCm: Long): String {
        val remCm = (totalCm.coerceAtLeast(0L) % 100L).toInt()
        return String.format(Locale.US, "%02d cm", remCm)
    }

    fun formatCadence(spm: Int): String {
        return if (spm > 0) "$spm spm" else "-- spm"
    }

    fun formatKilometers(meters: Int): String {
        val km = meters.coerceAtLeast(0) / 1000.0
        return String.format(Locale.US, "%.2f km", km)
    }

    fun formatSpeedKmh(kmh: Float): String {
        return String.format(Locale.US, "%.1f km/h", kmh.coerceAtLeast(0f))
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
