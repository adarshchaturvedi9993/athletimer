package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stopwatch_sessions")
data class StopwatchSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "distance")
    val distance: String,
    @ColumnInfo(name = "elapsed_time_ms")
    val elapsedTimeMs: Long,
    @ColumnInfo(name = "session_date")
    val sessionDate: String,
    @ColumnInfo(name = "session_timestamp")
    val sessionTimestamp: Long,
    @ColumnInfo(name = "notes")
    val notes: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
