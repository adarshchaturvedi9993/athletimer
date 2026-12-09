package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AthletimerDatabase
import com.example.data.repository.HistoryRepository
import com.example.data.local.PreferencesRepository
import com.example.domain.model.RoutePoint
import com.example.domain.model.SprintDistance
import com.example.location.GpsRunTracker
import com.example.location.GpsSample
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersistenceAndSecurityTest {

    private lateinit var context: Context
    private lateinit var prefs: PreferencesRepository
    private val dbFileNames = mutableListOf<String>()

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext<Application>()
        prefs = PreferencesRepository(context)
        prefs.resetSettings()
        prefs.clearActiveSessionCheckpoint()
    }

    @After
    fun tearDown() = runBlocking {
        prefs.clearActiveSessionCheckpoint()
        prefs.resetSettings()
        dbFileNames.forEach { name ->
            context.deleteDatabase(name)
            File(context.getDatabasePath(name).path + "-wal").delete()
            File(context.getDatabasePath(name).path + "-shm").delete()
        }
    }

    @Test
    fun `room migrations v1 to v4 preserve legacy records and create required performance indices`() = runBlocking {
        val dbName = "migration_test_${System.nanoTime()}.db"
        dbFileNames += dbName
        val dbPath = context.getDatabasePath(dbName)
        dbPath.parentFile?.mkdirs()

        // Step 1: Seed a genuine v1 SQLite database before any v2/v3/v4 columns or indices exist
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `stopwatch_sessions` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `distance` TEXT NOT NULL,
                                `elapsed_time_ms` INTEGER NOT NULL,
                                `session_date` TEXT NOT NULL,
                                `session_timestamp` INTEGER NOT NULL,
                                `notes` TEXT,
                                `created_at` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `stopwatch_sessions`
                            (`id`, `distance`, `elapsed_time_ms`, `session_date`, `session_timestamp`, `notes`, `created_at`)
                            VALUES (42, '200M', 22890, '2025-11-01', 1730419200000, 'Legacy track session', 1730419200000)
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.use { sqlDb ->
            sqlDb.query("SELECT COUNT(*) FROM stopwatch_sessions").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
        }
        helper.close()

        // Step 2: Open with Room AthletimerDatabase running MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4
        val migratedDb = Room.databaseBuilder(context, AthletimerDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(
                AthletimerDatabase.MIGRATION_1_2,
                AthletimerDatabase.MIGRATION_2_3,
                AthletimerDatabase.MIGRATION_3_4
            )
            .build()
        try {
            val repo = HistoryRepository(migratedDb.stopwatchSessionDao())
            val sessions = repo.allSessions.first()
            assertEquals(1, sessions.size)
            val legacy = sessions.single()
            assertEquals(42L, legacy.id)
            assertEquals(SprintDistance.D200M, legacy.distance)
            assertEquals(22_890L, legacy.elapsedTimeMs)
            assertEquals("Legacy track session", legacy.notes)
            assertEquals(0, legacy.distanceMeters)
            assertEquals(0L, legacy.distanceCm)
            assertEquals(0, legacy.stepsCount)

            // Verify all 3 v4 performance indices were created cleanly
            val indexNames = mutableSetOf<String>()
            migratedDb.openHelper.readableDatabase.query("PRAGMA index_list('stopwatch_sessions')").use { cursor ->
                val nameCol = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameCol >= 0) indexNames += cursor.getString(nameCol)
                }
            }
            assertTrue("idx_sessions_timestamp_id missing from $indexNames", "idx_sessions_timestamp_id" in indexNames)
            assertTrue("idx_sessions_distance_elapsed missing from $indexNames", "idx_sessions_distance_elapsed" in indexNames)
            assertTrue("idx_sessions_distance_meters missing from $indexNames", "idx_sessions_distance_meters" in indexNames)
        } finally {
            migratedDb.close()
        }
    }

    @Test
    fun `history repository sanitizes speed notes elapsed duration and distance bounds`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AthletimerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = HistoryRepository(db.stopwatchSessionDao())
            val longNote = "  ${"x".repeat(620)}  "
            val id = repo.saveSession(
                distance = SprintDistance.CUSTOM,
                elapsedTimeMs = -250L,
                timestampMs = 1_733_600_000_000L,
                notes = longNote,
                distanceMeters = 0,
                distanceCm = 123_456L,
                targetMeters = -10,
                topSpeedKmh = Float.NaN,
                elevationGainMeters = -5,
                caloriesKcal = -20,
                cadenceSpm = -100,
                stepsCount = -50
            )
            val saved = repo.allSessions.first().single { it.id == id }
            assertEquals(1L, saved.elapsedTimeMs)
            assertEquals(1_234, saved.distanceMeters)
            assertEquals(123_456L, saved.distanceCm)
            assertEquals(0f, saved.topSpeedKmh, 0.001f)
            assertEquals(0, saved.targetMeters)
            assertEquals(0, saved.elevationGainMeters)
            assertEquals(0, saved.caloriesKcal)
            assertEquals(0, saved.cadenceSpm)
            assertEquals(0, saved.stepsCount)
            assertEquals(500, saved.notes?.length)

            // Blank notes normalize to null
            repo.updateSessionNotes(id, "    ")
            assertNull(repo.allSessions.first().single { it.id == id }.notes)

            // Huge non-finite speed gets clamped cleanly to 150 km/h ceiling on save
            val speedId = repo.saveSession(
                distance = SprintDistance.LONG_RUN,
                elapsedTimeMs = 60_000L,
                topSpeedKmh = 420f
            )
            assertEquals(150f, repo.allSessions.first().single { it.id == speedId }.topSpeedKmh, 0.001f)
        } finally {
            db.close()
        }
    }

    @Test
    fun `preferences repository recovers running checkpoint handles reboot delta and bounds settings`() = runBlocking {
        prefs.setCustomRunConfig(targetMeters = 250_000, gpsEnabled = true, targetTimeSeconds = -50)
        prefs.setDailyFitnessGoals(
            stepsGoal = 100,
            distanceGoalMeters = 10,
            caloriesGoalKcal = 50_000,
            activeMinutesGoal = 5,
            hydrationGoalMl = 99_999
        )
        val settings = prefs.getInitialSettings()
        assertEquals(100_000, settings.customTargetMeters)
        assertEquals(0, settings.customTargetTimeSeconds)
        assertEquals(1_000, settings.dailyStepsGoal)
        assertEquals(500, settings.dailyDistanceGoalMeters)
        assertEquals(10_000, settings.dailyCaloriesGoalKcal)
        assertEquals(10, settings.dailyActiveMinutesGoal)
        assertEquals(10_000, settings.dailyHydrationGoalMl)

        val routeJson = GpsRunTracker.encodeRoutePoints(
            listOf(
                RoutePoint(28.6139, 77.2090, 210.0, 0.0),
                RoutePoint(28.6149, 77.2095, 212.0, 120.0)
            )
        )
        prefs.saveActiveSessionCheckpoint(
            distance = SprintDistance.LONG_RUN,
            accumulatedMs = 180_000L,
            startedElapsedRealtimeMs = 1_000_000L,
            isRunning = true,
            targetMeters = 5000,
            targetTimeSeconds = 1200,
            gpsEnabled = true,
            distanceCm = 245_080L,
            topSpeedKmh = 16.5f,
            elevationGainMeters = 18,
            caloriesKcal = 175,
            stepsCount = 2_100,
            routePointsJson = routeJson,
            autoPausedByInactivity = false
        )

        // 1. Active running delta advances elapsedMs accurately
        val activeSnapshot = prefs.readInterruptedSession(currentElapsedRealtimeMs = 1_045_000L)
        assertNotNull(activeSnapshot)
        assertEquals(225_000L, activeSnapshot!!.elapsedMs)
        assertEquals(245_080L, activeSnapshot.distanceCm)
        assertEquals(2450, activeSnapshot.distanceMeters)
        assertEquals(2_100, activeSnapshot.stepsCount)
        assertEquals(2, GpsRunTracker.decodeRoutePoints(activeSnapshot.routePointsJson).size)

        // 2. Reboot fallback (currentElapsedRealtimeMs < startedElapsedRealtimeMs) preserves last checkpoint safely
        val postRebootSnapshot = prefs.readInterruptedSession(currentElapsedRealtimeMs = 12_000L)
        assertNotNull(postRebootSnapshot)
        assertEquals(180_000L, postRebootSnapshot!!.elapsedMs)

        // 3. Clearing active checkpoint prevents ghost recovery prompt
        prefs.clearActiveSessionCheckpoint()
        assertNull(prefs.readInterruptedSession(currentElapsedRealtimeMs = 1_050_000L))
    }

    @Test
    fun `gps run tracker restoreSession preserves telemetry and continues monotonically`() {
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        val priorRoute = listOf(
            RoutePoint(28.6139, 77.2090, 205.0, 0.0),
            RoutePoint(28.6144, 77.2090, 207.0, 55.6)
        )
        tracker.restoreSession(
            distanceCm = 5_560L,
            elevationGainMeters = 12,
            topSpeedKmh = 15.2f,
            stepsCount = 72,
            routePoints = priorRoute,
            elapsedMs = 15_000L,
            monitorForAutoResume = true
        )

        val restored = tracker.snapshot()
        assertEquals(5_560L, restored.exactDistanceCm)
        assertEquals(55, restored.exactMeters)
        assertEquals(12, restored.elevationGainMeters)
        assertEquals(15.2f, restored.topSpeedKmh, 0.01f)
        assertEquals(72, restored.stepsCount)
        assertEquals(2, restored.routePoints.size)
        assertFalse(restored.shouldAutoResume)

        tracker.resumeSession()
        // First anchor after resume sets GPS baseline
        tracker.onActiveSample(
            GpsSample(28.6144, 77.2090, 207.0, 4f, 3.6f, 10_000_000_000L, 20_000L),
            elapsedRunMs = 16_000L
        )
        // Running +33m further North keeps distance strictly >= restored 55.6m
        val continued = tracker.onActiveSample(
            GpsSample(28.6147, 77.2090, 209.0, 4f, 3.8f, 18_000_000_000L, 28_000L),
            elapsedRunMs = 24_000L
        )
        assertTrue(
            "Expected distance >= 80m after +33m post-resume, got ${continued.exactMeters}",
            continued.exactMeters >= 80
        )
    }
}
