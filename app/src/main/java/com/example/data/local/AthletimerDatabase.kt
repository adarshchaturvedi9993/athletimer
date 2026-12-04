package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [StopwatchSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AthletimerDatabase : RoomDatabase() {
    abstract fun stopwatchSessionDao(): StopwatchSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AthletimerDatabase? = null

        fun getInstance(context: Context): AthletimerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AthletimerDatabase::class.java,
                    "athletimer_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
