package com.luckydev.deltarun

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.luckydev.deltarun.data.local.DeltaRunDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeltaRunDatabaseMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        DeltaRunDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun `migrate 1 to 2 preserves existing sprint records and adds gps telemetry columns`() {
        val dbName = "migration-test-1-to-2.db"
        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO stopwatch_sessions (id, distance, elapsed_time_ms, session_date, session_timestamp, notes, created_at)
                VALUES (10, '100m', 11240, '2026-11-01', 1730419200000, 'Track opener', 1730419200000)
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(dbName, 2, true, DeltaRunDatabase.MIGRATION_1_2).use { migratedDb ->
            migratedDb.query("SELECT * FROM stopwatch_sessions WHERE id = 10").use { cursor ->
                assertEquals(1, cursor.count)
                cursor.moveToFirst()
                assertEquals("100m", cursor.getString(cursor.getColumnIndexOrThrow("distance")))
                assertEquals(11240L, cursor.getLong(cursor.getColumnIndexOrThrow("elapsed_time_ms")))
                assertEquals("Track opener", cursor.getString(cursor.getColumnIndexOrThrow("notes")))
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("distance_meters")))
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("avg_pace_sec_per_km")))
                assertEquals(0.0f, cursor.getFloat(cursor.getColumnIndexOrThrow("top_speed_kmh")), 0.001f)
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("elevation_gain_m")))
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("calories_kcal")))
                assertNull(cursor.getString(cursor.getColumnIndexOrThrow("route_points_json")))
            }
        }
    }

    @Test
    fun `migrate 2 to 3 preserves gps run records and adds precision cm target and cadence columns`() {
        val dbName = "migration-test-2-to-3.db"
        helper.createDatabase(dbName, 2).use { db ->
            db.execSQL(
                """
                INSERT INTO stopwatch_sessions (
                    id, distance, elapsed_time_ms, session_date, session_timestamp, notes, created_at,
                    distance_meters, avg_pace_sec_per_km, top_speed_kmh, elevation_gain_m, calories_kcal, route_points_json
                ) VALUES (
                    25, 'long', 1500000, '2026-11-15', 1731628800000, 'Morning 5k', 1731628800000,
                    5000, 300, 15.5, 42, 330, '[]'
                )
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(dbName, 3, true, DeltaRunDatabase.MIGRATION_2_3).use { migratedDb ->
            migratedDb.query("SELECT * FROM stopwatch_sessions WHERE id = 25").use { cursor ->
                assertEquals(1, cursor.count)
                cursor.moveToFirst()
                assertEquals("long", cursor.getString(cursor.getColumnIndexOrThrow("distance")))
                assertEquals(5000, cursor.getInt(cursor.getColumnIndexOrThrow("distance_meters")))
                assertEquals(330, cursor.getInt(cursor.getColumnIndexOrThrow("calories_kcal")))
                assertEquals(0L, cursor.getLong(cursor.getColumnIndexOrThrow("distance_cm")))
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("target_meters")))
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("cadence_spm")))
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("steps_count")))
            }
        }
    }

    @Test
    fun `migrate 3 to 4 preserves sessions and adds target_time_seconds column`() {
        val dbName = "migration-test-3-to-4.db"
        helper.createDatabase(dbName, 3).use { db ->
            db.execSQL(
                """
                INSERT INTO stopwatch_sessions (
                    id, distance, elapsed_time_ms, session_date, session_timestamp, notes, created_at,
                    distance_meters, avg_pace_sec_per_km, top_speed_kmh, elevation_gain_m, calories_kcal,
                    distance_cm, target_meters, cadence_spm, steps_count, route_points_json
                ) VALUES (
                    31, 'custom', 300000, '2026-12-01', 1733011200000, '1K track', 1733011200000,
                    1000, 300, 14.0, 5, 65, 100000, 1000, 178, 950, '[]'
                )
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(dbName, 4, true, DeltaRunDatabase.MIGRATION_3_4).use { migratedDb ->
            migratedDb.query("SELECT * FROM stopwatch_sessions WHERE id = 31").use { cursor ->
                assertEquals(1, cursor.count)
                cursor.moveToFirst()
                assertEquals("custom", cursor.getString(cursor.getColumnIndexOrThrow("distance")))
                assertEquals(1000, cursor.getInt(cursor.getColumnIndexOrThrow("target_meters")))
                assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("target_time_seconds")))
            }
        }
    }

    @Test
    fun `migrate all 1 to 4 works end-to-end and opens cleanly with Room DAO`() = runTest {
        val dbName = "migration-test-1-to-4.db"
        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO stopwatch_sessions (id, distance, elapsed_time_ms, session_date, session_timestamp, notes, created_at)
                VALUES (1, '200m', 23540, '2026-10-01', 1727740800000, 'PB opener', 1727740800000)
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(
            dbName,
            4,
            true,
            DeltaRunDatabase.MIGRATION_1_2,
            DeltaRunDatabase.MIGRATION_2_3,
            DeltaRunDatabase.MIGRATION_3_4
        ).close()

        val roomDb = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            DeltaRunDatabase::class.java,
            dbName
        )
            .addMigrations(
                DeltaRunDatabase.MIGRATION_1_2,
                DeltaRunDatabase.MIGRATION_2_3,
                DeltaRunDatabase.MIGRATION_3_4
            )
            .allowMainThreadQueries()
            .build()
        try {
            val sessions = roomDb.stopwatchSessionDao().getAllSessions().first()
            assertEquals(1, sessions.size)
            assertEquals("200m", sessions.first().distance)
            assertEquals(23540L, sessions.first().elapsedTimeMs)
            assertEquals(0L, sessions.first().distanceCm)
            assertEquals(0, sessions.first().stepsCount)
            assertEquals(0, sessions.first().targetTimeSeconds)
        } finally {
            roomDb.close()
        }
    }
}
