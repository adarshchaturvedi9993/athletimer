package com.luckydev.athletimer

import com.luckydev.athletimer.util.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun `formatStopwatch handles sub-minute minutes hours negative clamping and centiseconds toggle`() {
        assertEquals("00:00.00", TimeFormatter.formatStopwatch(-50L, showCentiseconds = true))
        assertEquals("00:12.45", TimeFormatter.formatStopwatch(12_459L, showCentiseconds = true))
        assertEquals("01:05.09", TimeFormatter.formatStopwatch(65_091L, showCentiseconds = true))
        assertEquals("01:05", TimeFormatter.formatStopwatch(65_091L, showCentiseconds = false))
        assertEquals("1:02:03", TimeFormatter.formatStopwatch(3_723_450L, showCentiseconds = true))
    }

    @Test
    fun `compact digits and centiseconds format accurately`() {
        assertEquals("00:00", TimeFormatter.formatDurationCompact(-10L))
        assertEquals("04:32", TimeFormatter.formatDurationCompact(272_999L))
        assertEquals("1:00:05", TimeFormatter.formatDurationCompact(3_605_000L))

        assertEquals("04:32", TimeFormatter.formatMainDigits(272_999L))
        assertEquals("1:00:05", TimeFormatter.formatMainDigits(3_605_000L))
        assertEquals(".99", TimeFormatter.formatCentiseconds(272_999L))
        assertEquals(".00", TimeFormatter.formatCentiseconds(-1L))
    }

    @Test
    fun `pace distance centimeter cadence speed and date helpers format cleanly`() {
        assertEquals("--:--", TimeFormatter.formatPace(0))
        assertEquals("--:--", TimeFormatter.formatPace(4_000))
        assertEquals("04:15", TimeFormatter.formatPace(255))

        assertEquals("0 m", TimeFormatter.formatExactMeters(-25))
        assertEquals("5,240 m", TimeFormatter.formatExactMeters(5_240))

        assertEquals("0.00 m", TimeFormatter.formatCentimeterDistance(-5L))
        assertEquals("1,234.07 m", TimeFormatter.formatCentimeterDistance(123_407L))
        assertEquals("1,234", TimeFormatter.formatMetersIntegerPart(123_407L))
        assertEquals(".07 m · 07 cm", TimeFormatter.formatRemainderCm(123_407L))
        assertEquals("07 cm", TimeFormatter.formatRemainderCmBadge(123_407L))

        assertEquals("-- spm", TimeFormatter.formatCadence(0))
        assertEquals("178 spm", TimeFormatter.formatCadence(178))

        assertEquals("5.25 km", TimeFormatter.formatKilometers(5_250))
        assertEquals("0.00 km", TimeFormatter.formatKilometers(-100))

        assertEquals("14.8 km/h", TimeFormatter.formatSpeedKmh(14.84f))
        assertEquals("0.0 km/h", TimeFormatter.formatSpeedKmh(-3.2f))

        val dateUpper = TimeFormatter.formatDateUpper(1_733_600_000_000L)
        val timeOfDay = TimeFormatter.formatTimeOfDay(1_733_600_000_000L)
        val storageDate = TimeFormatter.formatStorageDate(1_733_600_000_000L)
        assertTrue(dateUpper.matches(Regex("\\d{2} [A-Z]{3} \\d{4}")))
        assertTrue(timeOfDay.endsWith("AM") || timeOfDay.endsWith("PM"))
        assertTrue(storageDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
