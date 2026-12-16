package com.luckydev.deltarun.data.local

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
    val createdAt: Long,
    @ColumnInfo(name = "distance_meters", defaultValue = "0")
    val distanceMeters: Int = 0,
    @ColumnInfo(name = "avg_pace_sec_per_km", defaultValue = "0")
    val avgPaceSecPerKm: Int = 0,
    @ColumnInfo(name = "top_speed_kmh", defaultValue = "0.0")
    val topSpeedKmh: Float = 0f,
    @ColumnInfo(name = "elevation_gain_m", defaultValue = "0")
    val elevationGainMeters: Int = 0,
    @ColumnInfo(name = "calories_kcal", defaultValue = "0")
    val caloriesKcal: Int = 0,
    @ColumnInfo(name = "distance_cm", defaultValue = "0")
    val distanceCm: Long = 0L,
    @ColumnInfo(name = "target_meters", defaultValue = "0")
    val targetMeters: Int = 0,
    @ColumnInfo(name = "target_time_seconds", defaultValue = "0")
    val targetTimeSeconds: Int = 0,
    @ColumnInfo(name = "cadence_spm", defaultValue = "0")
    val cadenceSpm: Int = 0,
    @ColumnInfo(name = "steps_count", defaultValue = "0")
    val stepsCount: Int = 0,
    @ColumnInfo(name = "route_points_json")
    val routePointsJson: String? = null
)
