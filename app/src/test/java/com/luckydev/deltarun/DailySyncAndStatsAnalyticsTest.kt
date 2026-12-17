package com.luckydev.deltarun

import com.luckydev.deltarun.health.DailyHealthSyncScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime
import java.time.ZoneId
import java.util.TimeZone

class DailySyncAndStatsAnalyticsTest {

    private val utcZone = ZoneId.of("UTC")
    private val utcTz = TimeZone.getTimeZone("UTC")

    @Test
    fun `computeNext11PmEpochMs targets 23_00 same day when before 11 PM`() {
        val nowMs = ZonedDateTime.of(2026, 5, 15, 14, 25, 10, 0, utcZone).toInstant().toEpochMilli()
        val expectedMs = ZonedDateTime.of(2026, 5, 15, 23, 0, 0, 0, utcZone).toInstant().toEpochMilli()

        val actualMs = DailyHealthSyncScheduler.computeNext11PmEpochMs(nowMs = nowMs, timeZone = utcTz)

        assertEquals(expectedMs, actualMs)
    }

    @Test
    fun `computeNext11PmEpochMs rolls to next day 23_00 when at or past 11 PM`() {
        val atElevenPm = ZonedDateTime.of(2026, 5, 31, 23, 0, 0, 0, utcZone).toInstant().toEpochMilli()
        val afterElevenPm = ZonedDateTime.of(2026, 5, 31, 23, 42, 15, 0, utcZone).toInstant().toEpochMilli()
        val expectedNextDayMs = ZonedDateTime.of(2026, 6, 1, 23, 0, 0, 0, utcZone).toInstant().toEpochMilli()

        assertEquals(expectedNextDayMs, DailyHealthSyncScheduler.computeNext11PmEpochMs(atElevenPm, utcTz))
        assertEquals(expectedNextDayMs, DailyHealthSyncScheduler.computeNext11PmEpochMs(afterElevenPm, utcTz))
    }

    @Test
    fun `FakePreferencesRepository tracks synced Health Connect session ids and last daily sync epoch`() = runBlocking {
        val prefs = FakePreferencesRepository()

        assertTrue(prefs.getSyncedHealthConnectSessionIds().isEmpty())
        assertEquals(0L, prefs.getLastDailyHealthSyncEpochMs())

        prefs.markHealthConnectSessionsSynced(setOf(11L, 22L))
        prefs.markHealthConnectSessionsSynced(setOf(22L, 33L))
        prefs.setLastDailyHealthSyncEpochMs(1_778_886_000_000L)

        assertEquals(setOf("11", "22", "33"), prefs.getSyncedHealthConnectSessionIds())
        assertEquals(setOf("11", "22", "33"), prefs.syncedHealthConnectSessionIdsFlow.first())
        assertEquals(1_778_886_000_000L, prefs.getLastDailyHealthSyncEpochMs())

        prefs.clearAll()
        assertTrue(prefs.getSyncedHealthConnectSessionIds().isEmpty())
        assertEquals(0L, prefs.getLastDailyHealthSyncEpochMs())
    }
}
