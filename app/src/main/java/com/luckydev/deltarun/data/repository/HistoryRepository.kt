package com.luckydev.deltarun.data.repository

import androidx.room.withTransaction
import com.luckydev.deltarun.data.local.DeltaRunDatabase
import com.luckydev.deltarun.data.local.StopwatchSessionDao
import com.luckydev.deltarun.data.local.StopwatchSessionEntity
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.location.GpsRunTracker
import com.luckydev.deltarun.util.TimeFormatter
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class RestoreMode {
    MERGE,
    REPLACE
}

data class SessionMergeKey(
    val sessionTimestamp: Long,
    val distanceCode: String,
    val effectiveDistanceCm: Long
) {
    companion object {
        fun from(
            sessionTimestamp: Long,
            distanceCode: String,
            distanceMeters: Int,
            distanceCm: Long
        ): SessionMergeKey {
            val effectiveCm = if (distanceCm > 0L) distanceCm else distanceMeters.toLong().coerceAtLeast(0L) * 100L
            return SessionMergeKey(
                sessionTimestamp = sessionTimestamp,
                distanceCode = distanceCode,
                effectiveDistanceCm = effectiveCm
            )
        }

        fun fromSession(session: StopwatchSession): SessionMergeKey = from(
            sessionTimestamp = session.sessionTimestamp,
            distanceCode = session.distance.code,
            distanceMeters = session.distanceMeters,
            distanceCm = session.distanceCm
        )
    }
}

data class BackupImportCounts(
    val importedCount: Int,
    val skippedDuplicateCount: Int
)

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
        targetTimeSeconds: Int = 0,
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

    suspend fun getSessionCountOnce(): Int
    suspend fun getRouteSessionCountOnce(): Int
    suspend fun getSessionsPage(limit: Int, offset: Int): List<StopwatchSession>
    suspend fun importSessionsTransactionally(
        mode: RestoreMode,
        streamBatches: suspend (onBatch: suspend (List<StopwatchSession>) -> Unit) -> Unit
    ): BackupImportCounts
}

class HistoryRepository(
    private val dao: StopwatchSessionDao,
    private val database: DeltaRunDatabase? = null
) : SessionHistoryRepository {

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
        targetTimeSeconds: Int,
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
            targetTimeSeconds = targetTimeSeconds.coerceAtLeast(0),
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

    override suspend fun getSessionCountOnce(): Int = dao.getSessionCountOnce()

    override suspend fun getRouteSessionCountOnce(): Int = dao.getRouteSessionCountOnce()

    override suspend fun getSessionsPage(limit: Int, offset: Int): List<StopwatchSession> {
        return dao.getSessionsPage(limit, offset).map { it.toDomain() }
    }

    override suspend fun importSessionsTransactionally(
        mode: RestoreMode,
        streamBatches: suspend (onBatch: suspend (List<StopwatchSession>) -> Unit) -> Unit
    ): BackupImportCounts {
        val block: suspend () -> BackupImportCounts = {
            if (mode == RestoreMode.REPLACE) {
                dao.deleteAllSessions()
            }
            val existingKeys = if (mode == RestoreMode.MERGE) {
                dao.getExistingSessionMergeKeys().mapTo(HashSet()) { row ->
                    SessionMergeKey.from(
                        sessionTimestamp = row.sessionTimestamp,
                        distanceCode = row.distanceCode,
                        distanceMeters = row.distanceMeters,
                        distanceCm = row.distanceCm
                    )
                }
            } else {
                null
            }

            var importedCount = 0
            var skippedCount = 0
            streamBatches { batch ->
                currentCoroutineContext().ensureActive()
                val toInsert = if (existingKeys != null) {
                    batch.filter { session ->
                        val isNew = existingKeys.add(SessionMergeKey.fromSession(session))
                        if (!isNew) skippedCount++
                        isNew
                    }
                } else {
                    batch
                }
                if (toInsert.isNotEmpty()) {
                    dao.insertSessions(toInsert.map { it.toEntityForInsert() })
                    importedCount += toInsert.size
                }
            }
            BackupImportCounts(importedCount = importedCount, skippedDuplicateCount = skippedCount)
        }
        return if (database != null) {
            database.withTransaction { block() }
        } else {
            block()
        }
    }

    private fun StopwatchSession.toEntityForInsert(): StopwatchSessionEntity {
        val safeCm = distanceCm.coerceAtLeast(0L)
        val safeMeters = if (distanceMeters > 0) distanceMeters else (safeCm / 100L).toInt()
        return StopwatchSessionEntity(
            id = 0L,
            distance = distance.code,
            elapsedTimeMs = elapsedTimeMs.coerceAtLeast(1L),
            sessionDate = sessionDate.ifBlank { TimeFormatter.formatStorageDate(sessionTimestamp) },
            sessionTimestamp = sessionTimestamp,
            notes = notes?.takeIf { it.isNotBlank() },
            createdAt = if (createdAt > 0L) createdAt else sessionTimestamp,
            distanceMeters = safeMeters.coerceAtLeast(0),
            distanceCm = safeCm,
            targetMeters = targetMeters.coerceAtLeast(0),
            targetTimeSeconds = targetTimeSeconds.coerceAtLeast(0),
            avgPaceSecPerKm = avgPaceSecPerKm.coerceAtLeast(0),
            topSpeedKmh = topSpeedKmh.coerceAtLeast(0f),
            elevationGainMeters = elevationGainMeters.coerceAtLeast(0),
            caloriesKcal = caloriesKcal.coerceAtLeast(0),
            cadenceSpm = cadenceSpm.coerceAtLeast(0),
            stepsCount = stepsCount.coerceAtLeast(0),
            routePointsJson = GpsRunTracker.encodeRoutePoints(routePoints)
        )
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
            targetTimeSeconds = targetTimeSeconds,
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
