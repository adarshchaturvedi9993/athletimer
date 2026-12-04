package com.example.data.repository

import com.example.data.local.StopwatchSessionDao
import com.example.data.local.StopwatchSessionEntity
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.util.TimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HistoryRepository(private val dao: StopwatchSessionDao) {

    val allSessions: Flow<List<StopwatchSession>> = dao.getAllSessions().map { list ->
        list.map { it.toDomain() }
    }

    val totalSessionCount: Flow<Int> = dao.getTotalSessionCount()

    fun getPersonalBest(distance: SprintDistance): Flow<StopwatchSession?> =
        dao.getPersonalBestForDistance(distance.code).map { it?.toDomain() }

    suspend fun saveSession(
        distance: SprintDistance,
        elapsedTimeMs: Long,
        timestampMs: Long = System.currentTimeMillis(),
        notes: String? = null
    ): Long {
        val entity = StopwatchSessionEntity(
            distance = distance.code,
            elapsedTimeMs = elapsedTimeMs.coerceAtLeast(1L),
            sessionDate = TimeFormatter.formatStorageDate(timestampMs),
            sessionTimestamp = timestampMs,
            notes = notes?.takeIf { it.isNotBlank() },
            createdAt = timestampMs
        )
        return dao.insertSession(entity)
    }

    suspend fun updateSessionNotes(id: Long, notes: String?) {
        dao.updateNotes(id, notes?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun deleteSession(id: Long) {
        dao.deleteSessionById(id)
    }

    suspend fun clearAllHistory() {
        dao.deleteAllSessions()
    }

    private fun StopwatchSessionEntity.toDomain(): StopwatchSession {
        return StopwatchSession(
            id = id,
            distance = SprintDistance.fromCode(distance),
            elapsedTimeMs = elapsedTimeMs,
            sessionDate = sessionDate,
            sessionTimestamp = sessionTimestamp,
            notes = notes,
            createdAt = createdAt
        )
    }
}
