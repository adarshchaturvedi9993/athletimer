package com.example.data.local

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
}
