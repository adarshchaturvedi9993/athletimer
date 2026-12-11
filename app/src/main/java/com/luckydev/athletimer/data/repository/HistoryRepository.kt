package com.luckydev.athletimer.data.repository

import com.luckydev.athletimer.data.local.StopwatchSessionDao
import com.luckydev.athletimer.data.local.StopwatchSessionEntity
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.util.TimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SessionHistoryRepository {
    val allSessions: Flow<List<StopwatchSession>>
    val totalSessionCount: Flow<Int>
    val longestRunSession: Flow<StopwatchSession?>
    val totalLongRunMeters: Flow<Int>

    fun getPersonalBest(distance: SprintDistance): Flow<StopwatchSession?>

    suspend fun saveSession(
        distance: SprintDistance,
        elapsedTimeMs: Long,
        timestampMs: Long = System.currentTimeMillis(),
        notes: String? = null,
        distanceMeters: Int = 0,
        distanceCm: Long = 0L,
        targetMeters: Int = 0,
        avgPaceSecPerKm: Int = 0,
        topSpeedKmh: Float = 0f,
        elevationGainMeters: Int = 0,
        caloriesKcal: Int = 0,
        cadenceSpm: Int = 0,
        stepsCount: Int = 0,
        routePoints: List<RoutePoint> = emptyList()
    ): Long

    suspend fun updateSessionNotes(id: Long, notes: String?)
    suspend fun deleteSession(id: Long)
    suspend fun clearAllHistory()
}

class HistoryRepository(private val dao: StopwatchSessionDao) : SessionHistoryRepository {

    override val allSessions: Flow<List<StopwatchSession>> = dao.getAllSessions().map { list ->
        list.map { it.toDomain() }
    }

    override val totalSessionCount: Flow<Int> = dao.getTotalSessionCount()

    override val longestRunSession: Flow<StopwatchSession?> = dao.getLongestRunSession().map { it?.toDomain() }

    override val totalLongRunMeters: Flow<Int> = dao.getTotalLongRunMeters()

    override fun getPersonalBest(distance: SprintDistance): Flow<StopwatchSession?> =
        if (distance == SprintDistance.LONG_RUN) {
            longestRunSession
        } else {
            dao.getPersonalBestForDistance(distance.code).map { it?.toDomain() }
        }

    override suspend fun saveSession(
        distance: SprintDistance,
        elapsedTimeMs: Long,
        timestampMs: Long,
        notes: String?,
        distanceMeters: Int,
        distanceCm: Long,
        targetMeters: Int,
        avgPaceSecPerKm: Int,
        topSpeedKmh: Float,
        elevationGainMeters: Int,
        caloriesKcal: Int,
        cadenceSpm: Int,
        stepsCount: Int,
        routePoints: List<RoutePoint>
    ): Long {
        val safeCm = distanceCm.coerceAtLeast(0L)
        val safeMeters = if (distanceMeters > 0) distanceMeters else (safeCm / 100L).toInt()
        val entity = StopwatchSessionEntity(
            distance = distance.code,
            elapsedTimeMs = elapsedTimeMs.coerceAtLeast(1L),
            sessionDate = TimeFormatter.formatStorageDate(timestampMs),
            sessionTimestamp = timestampMs,
            notes = notes?.takeIf { it.isNotBlank() },
            createdAt = timestampMs,
            distanceMeters = safeMeters.coerceAtLeast(0),
            distanceCm = safeCm,
            targetMeters = targetMeters.coerceAtLeast(0),
            avgPaceSecPerKm = avgPaceSecPerKm.coerceAtLeast(0),
            topSpeedKmh = topSpeedKmh.coerceAtLeast(0f),
            elevationGainMeters = elevationGainMeters.coerceAtLeast(0),
            caloriesKcal = caloriesKcal.coerceAtLeast(0),
            cadenceSpm = cadenceSpm.coerceAtLeast(0),
            stepsCount = stepsCount.coerceAtLeast(0),
            routePointsJson = GpsRunTracker.encodeRoutePoints(routePoints)
        )
        return dao.insertSession(entity)
    }

    override suspend fun updateSessionNotes(id: Long, notes: String?) {
        dao.updateNotes(id, notes?.trim()?.takeIf { it.isNotEmpty() })
    }

    override suspend fun deleteSession(id: Long) {
        dao.deleteSessionById(id)
    }

    override suspend fun clearAllHistory() {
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
            createdAt = createdAt,
            distanceMeters = distanceMeters,
            distanceCm = distanceCm,
            targetMeters = targetMeters,
            avgPaceSecPerKm = avgPaceSecPerKm,
            topSpeedKmh = topSpeedKmh,
            elevationGainMeters = elevationGainMeters,
            caloriesKcal = caloriesKcal,
            cadenceSpm = cadenceSpm,
            stepsCount = stepsCount,
            routePoints = GpsRunTracker.decodeRoutePoints(routePointsJson)
        )
    }
}
