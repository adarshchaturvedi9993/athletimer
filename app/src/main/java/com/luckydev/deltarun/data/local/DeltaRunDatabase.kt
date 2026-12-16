package com.luckydev.deltarun.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StopwatchSessionEntity::class],
    version = 4,
    exportSchema = true
)
abstract class DeltaRunDatabase : RoomDatabase() {
    abstract fun stopwatchSessionDao(): StopwatchSessionDao

    companion object {
        @Volatile
        private var INSTANCE: DeltaRunDatabase? = null

        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN distance_meters INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN avg_pace_sec_per_km INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN top_speed_kmh REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN elevation_gain_m INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN calories_kcal INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN route_points_json TEXT")
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN distance_cm INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN target_meters INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN cadence_spm INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN steps_count INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stopwatch_sessions ADD COLUMN target_time_seconds INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): DeltaRunDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeltaRunDatabase::class.java,
                    "deltarun_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
