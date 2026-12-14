package com.luckydev.stopwatch.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StopwatchSessionDao {

    @Query("SELECT * FROM stopwatch_sessions ORDER BY session_timestamp DESC, id DESC")
    fun getAllSessions(): Flow<List<StopwatchSessionEntity>>

    @Query("SELECT * FROM stopwatch_sessions WHERE distance = :distance ORDER BY session_timestamp DESC, id DESC")
    fun getSessionsByDistance(distance: String): Flow<List<StopwatchSessionEntity>>

    @Query(
        "SELECT * FROM stopwatch_sessions " +
            "WHERE distance = :distance AND elapsed_time_ms > 0 " +
            "ORDER BY elapsed_time_ms ASC, session_timestamp ASC LIMIT 1"
    )
    fun getPersonalBestForDistance(distance: String): Flow<StopwatchSessionEntity?>

    @Query(
        "SELECT * FROM stopwatch_sessions " +
            "WHERE distance IN ('LONG', 'CUSTOM') AND (distance_meters > 0 OR distance_cm > 0) " +
            "ORDER BY (CASE WHEN distance_cm > distance_meters * 100 THEN distance_cm ELSE distance_meters * 100 END) DESC, elapsed_time_ms ASC LIMIT 1"
    )
    fun getLongestRunSession(): Flow<StopwatchSessionEntity?>

    @Query("SELECT COALESCE(SUM(distance_meters), 0) FROM stopwatch_sessions WHERE distance IN ('LONG', 'CUSTOM')")
    fun getTotalLongRunMeters(): Flow<Int>

    @Query("SELECT COUNT(*) FROM stopwatch_sessions")
    fun getTotalSessionCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: StopwatchSessionEntity): Long

    @Query("UPDATE stopwatch_sessions SET notes = :notes WHERE id = :id")
    suspend fun updateNotes(id: Long, notes: String?)

    @Query("DELETE FROM stopwatch_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM stopwatch_sessions")
    suspend fun deleteAllSessions()

    @Query("SELECT COUNT(*) FROM stopwatch_sessions")
    suspend fun getSessionCountOnce(): Int

    @Query("SELECT COUNT(*) FROM stopwatch_sessions WHERE route_points_json IS NOT NULL AND route_points_json != ''")
    suspend fun getRouteSessionCountOnce(): Int

    @Query("SELECT * FROM stopwatch_sessions ORDER BY session_timestamp DESC, id DESC LIMIT :limit OFFSET :offset")
    suspend fun getSessionsPage(limit: Int, offset: Int): List<StopwatchSessionEntity>

    @Query("SELECT session_timestamp AS sessionTimestamp, distance AS distanceCode, distance_meters AS distanceMeters, distance_cm AS distanceCm FROM stopwatch_sessions")
    suspend fun getExistingSessionMergeKeys(): List<SessionMergeKeyRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<StopwatchSessionEntity>): List<Long>
}

data class SessionMergeKeyRow(
    val sessionTimestamp: Long,
    val distanceCode: String,
    val distanceMeters: Int,
    val distanceCm: Long
)

