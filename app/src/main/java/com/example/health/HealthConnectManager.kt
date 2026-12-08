package com.example.health

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseRoute
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Velocity
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class HealthConnectAvailability {
    AVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    NOT_SUPPORTED
}

data class HealthConnectUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val grantedPermissionsCount: Int = 0,
    val totalPermissionsCount: Int = HealthConnectManager.REQUIRED_PERMISSIONS.size,
    val hasAllPermissions: Boolean = false,
    val todaySteps: Long = 0L,
    val todayDistanceMeters: Int = 0,
    val todayCaloriesKcal: Int = 0,
    val syncedSessionsCount: Int = 0,
    val isSyncing: Boolean = false,
    val lastSyncMessage: String? = null,
    val lastError: String? = null,
    val hasCheckedPermissions: Boolean = false
) {
    val canLaunchPermissionFlow: Boolean
        get() = availability == HealthConnectAvailability.AVAILABLE

    val needsInstallOrUpdate: Boolean
        get() = availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
}

class HealthConnectManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(
        HealthConnectUiState(availability = readAvailability())
    )
    val uiState: StateFlow<HealthConnectUiState> = _uiState.asStateFlow()

    init {
        refreshStatus()
    }

    private fun readAvailability(): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailability.NOT_SUPPORTED
        }
        return try {
            when (HealthConnectClient.getSdkStatus(appContext, PROVIDER_PACKAGE_NAME)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
                else -> HealthConnectAvailability.NOT_SUPPORTED
            }
        } catch (_: Throwable) {
            HealthConnectAvailability.NOT_SUPPORTED
        }
    }

    private fun obtainClient(): HealthConnectClient? {
        if (readAvailability() != HealthConnectAvailability.AVAILABLE) return null
        return try {
            HealthConnectClient.getOrCreate(appContext)
        } catch (_: Throwable) {
            null
        }
    }

    fun refreshStatus() {
        val currentAvailability = readAvailability()
        _uiState.update { it.copy(availability = currentAvailability, lastError = null) }
        if (currentAvailability != HealthConnectAvailability.AVAILABLE ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O
        ) {
            _uiState.update {
                it.copy(
                    grantedPermissionsCount = 0,
                    hasAllPermissions = false,
                    hasCheckedPermissions = true
                )
            }
            return
        }

        scope.launch {
            refreshStatusSuspend()
        }
    }

    private suspend fun refreshStatusSuspend(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val client = obtainClient() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            val grantedCount = REQUIRED_PERMISSIONS.count { it in granted }
            val allGranted = granted.containsAll(REQUIRED_PERMISSIONS)

            var stepsToday = _uiState.value.todaySteps
            var distanceToday = _uiState.value.todayDistanceMeters
            var caloriesToday = _uiState.value.todayCaloriesKcal

            if (grantedCount > 0) {
                val readSummary = readTodaySummarySafe(client, granted)
                stepsToday = readSummary.first
                distanceToday = readSummary.second
                caloriesToday = readSummary.third
            }

            _uiState.update {
                it.copy(
                    availability = HealthConnectAvailability.AVAILABLE,
                    grantedPermissionsCount = grantedCount,
                    totalPermissionsCount = REQUIRED_PERMISSIONS.size,
                    hasAllPermissions = allGranted,
                    todaySteps = stepsToday,
                    todayDistanceMeters = distanceToday,
                    todayCaloriesKcal = caloriesToday,
                    lastError = null,
                    hasCheckedPermissions = true
                )
            }
            allGranted
        } catch (t: Throwable) {
            _uiState.update {
                it.copy(
                    lastError = t.localizedMessage,
                    hasCheckedPermissions = true
                )
            }
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readTodaySummarySafe(
        client: HealthConnectClient,
        granted: Set<String>
    ): Triple<Long, Int, Int> {
        val zone = ZoneId.systemDefault()
        val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val now = Instant.now()
        if (!now.isAfter(startOfDay)) return Triple(0L, 0, 0)

        val metrics = buildSet {
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                add(StepsRecord.COUNT_TOTAL)
            }
            if (HealthPermission.getReadPermission(DistanceRecord::class) in granted) {
                add(DistanceRecord.DISTANCE_TOTAL)
            }
            if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) {
                add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            }
        }
        if (metrics.isEmpty()) return Triple(0L, 0, 0)

        return try {
            val response = client.aggregate(
                AggregateRequest(
                    metrics = metrics,
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                )
            )
            val steps = response[StepsRecord.COUNT_TOTAL] ?: 0L
            val distanceM = response[DistanceRecord.DISTANCE_TOTAL]?.inMeters?.roundToInt() ?: 0
            val kcal = response[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories?.roundToInt() ?: 0
            Triple(steps, distanceM, kcal)
        } catch (_: Throwable) {
            Triple(0L, 0, 0)
        }
    }

    fun syncSessionAsync(session: StopwatchSession) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (session.elapsedTimeMs < 1_000L) return
        scope.launch {
            val client = obtainClient() ?: return@launch
            try {
                val granted = client.permissionController.getGrantedPermissions()
                val synced = insertSessionRecords(client, granted, session)
                if (synced) {
                    _uiState.update {
                        it.copy(
                            syncedSessionsCount = it.syncedSessionsCount + 1,
                            lastSyncMessage = "Synced ${session.distance.code} run to Health Connect",
                            lastError = null
                        )
                    }
                    refreshStatusSuspend()
                }
            } catch (t: Throwable) {
                _uiState.update { it.copy(lastError = t.localizedMessage) }
            }
        }
    }

    fun syncAllHistoryAsync(sessions: List<StopwatchSession>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        scope.launch {
            val client = obtainClient() ?: run {
                _uiState.update { it.copy(lastError = "Health Connect unavailable on this device") }
                return@launch
            }
            _uiState.update { it.copy(isSyncing = true, lastError = null) }
            try {
                val granted = client.permissionController.getGrantedPermissions()
                if (HealthPermission.getWritePermission(ExerciseSessionRecord::class) !in granted) {
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            lastSyncMessage = "Grant Health Connect write access first"
                        )
                    }
                    return@launch
                }

                var syncedTotal = 0
                sessions.filter { it.elapsedTimeMs >= 1_000L }.forEach { session ->
                    if (insertSessionRecords(client, granted, session)) {
                        syncedTotal += 1
                    }
                }
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncedSessionsCount = syncedTotal,
                        lastSyncMessage = "Synced $syncedTotal workouts to Health Connect",
                        lastError = null
                    )
                }
                refreshStatusSuspend()
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        lastError = t.localizedMessage
                    )
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun insertSessionRecords(
        client: HealthConnectClient,
        granted: Set<String>,
        session: StopwatchSession
    ): Boolean {
        val canWriteExercise = HealthPermission.getWritePermission(ExerciseSessionRecord::class) in granted
        if (!canWriteExercise) return false

        val endMs = session.sessionTimestamp.coerceAtLeast(session.createdAt)
        val durationMs = session.elapsedTimeMs.coerceAtLeast(1_000L)
        val startMs = (endMs - durationMs).coerceAtLeast(1L)
        val startInstant = Instant.ofEpochMilli(startMs)
        val endInstant = Instant.ofEpochMilli(endMs)
        val zoneOffset = ZoneId.systemDefault().rules.getOffset(startInstant)
        val device = Device(type = Device.TYPE_PHONE)
        val baseId = "athletimer_${session.id}_${session.sessionTimestamp}"

        val recordsToInsert = mutableListOf<androidx.health.connect.client.records.Record>()

        val canWriteRoute = HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE in granted
        val route = if (canWriteRoute && session.routePoints.size >= 2) {
            val stepMs = (durationMs / session.routePoints.size.coerceAtLeast(1)).coerceAtLeast(100L)
            val locations = session.routePoints.mapIndexed { idx, pt ->
                val pointTime = Instant.ofEpochMilli(
                    (startMs + idx * stepMs).coerceAtMost(endMs)
                )
                ExerciseRoute.Location(
                    time = pointTime,
                    latitude = pt.latitude,
                    longitude = pt.longitude,
                    altitude = Length.meters(pt.altitudeMeters)
                )
            }
            ExerciseRoute(route = locations)
        } else {
            null
        }

        val sessionTitle = when (session.distance) {
            SprintDistance.LONG_RUN -> "Athletimer Long Run"
            SprintDistance.CUSTOM -> "Athletimer ${session.targetMeters}m Run"
            else -> "Athletimer ${session.distance.code} Sprint"
        }

        recordsToInsert += ExerciseSessionRecord(
            startTime = startInstant,
            startZoneOffset = zoneOffset,
            endTime = endInstant,
            endZoneOffset = zoneOffset,
            exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            title = sessionTitle,
            notes = session.notes,
            exerciseRoute = route,
            metadata = Metadata.autoRecorded(
                device = device,
                clientRecordId = "${baseId}_exercise"
            )
        )

        val effectiveMeters = when {
            session.effectiveDistanceCm > 0L -> session.effectiveDistanceCm / 100.0
            session.distance == SprintDistance.CUSTOM && session.targetMeters > 0 -> session.targetMeters.toDouble()
            session.distance == SprintDistance.D100M -> 100.0
            session.distance == SprintDistance.D200M -> 200.0
            session.distance == SprintDistance.D400M -> 400.0
            else -> 0.0
        }

        if (effectiveMeters > 0.0 && HealthPermission.getWritePermission(DistanceRecord::class) in granted) {
            recordsToInsert += DistanceRecord(
                startTime = startInstant,
                startZoneOffset = zoneOffset,
                endTime = endInstant,
                endZoneOffset = zoneOffset,
                distance = Length.meters(effectiveMeters),
                metadata = Metadata.autoRecorded(
                    device = device,
                    clientRecordId = "${baseId}_distance"
                )
            )
        }

        if (session.stepsCount > 0 && HealthPermission.getWritePermission(StepsRecord::class) in granted) {
            recordsToInsert += StepsRecord(
                startTime = startInstant,
                startZoneOffset = zoneOffset,
                endTime = endInstant,
                endZoneOffset = zoneOffset,
                count = session.stepsCount.toLong(),
                metadata = Metadata.autoRecorded(
                    device = device,
                    clientRecordId = "${baseId}_steps"
                )
            )
        }

        if (session.caloriesKcal > 0 && HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class) in granted) {
            recordsToInsert += TotalCaloriesBurnedRecord(
                startTime = startInstant,
                startZoneOffset = zoneOffset,
                endTime = endInstant,
                endZoneOffset = zoneOffset,
                energy = Energy.kilocalories(session.caloriesKcal.toDouble()),
                metadata = Metadata.autoRecorded(
                    device = device,
                    clientRecordId = "${baseId}_calories"
                )
            )
        }

        if (effectiveMeters > 0.0 && HealthPermission.getWritePermission(SpeedRecord::class) in granted) {
            val avgMps = (effectiveMeters / (durationMs / 1000.0)).coerceIn(0.1, 15.0)
            val peakMps = (session.topSpeedKmh / 3.6).coerceIn(avgMps, 15.0)
            val midInstant = Instant.ofEpochMilli(startMs + durationMs / 2L)
            recordsToInsert += SpeedRecord(
                startTime = startInstant,
                startZoneOffset = zoneOffset,
                endTime = endInstant,
                endZoneOffset = zoneOffset,
                samples = listOf(
                    SpeedRecord.Sample(time = startInstant, speed = Velocity.metersPerSecond(avgMps)),
                    SpeedRecord.Sample(time = midInstant, speed = Velocity.metersPerSecond(peakMps)),
                    SpeedRecord.Sample(time = endInstant, speed = Velocity.metersPerSecond(avgMps))
                ),
                metadata = Metadata.autoRecorded(
                    device = device,
                    clientRecordId = "${baseId}_speed"
                )
            )
        }

        client.insertRecords(recordsToInsert)
        return true
    }

    fun openHealthConnectSettingsOrInstall(context: Context) {
        val availability = readAvailability()
        if (availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED) {
            val marketUri = Uri.parse(
                "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
            )
            val marketIntent = Intent(Intent.ACTION_VIEW, marketUri).apply {
                setPackage("com.android.vending")
                putExtra("overlay", true)
                putExtra("callerId", context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(marketIntent)
                return
            } catch (_: ActivityNotFoundException) {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE_NAME")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                try {
                    context.startActivity(webIntent)
                    return
                } catch (_: Throwable) {
                }
            }
        }

        val settingsIntent = Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(settingsIntent)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        scope.cancel()
    }

    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

        val REQUIRED_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            HealthPermission.getWritePermission(ExerciseSessionRecord::class),
            HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE,
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getWritePermission(StepsRecord::class),
            HealthPermission.getReadPermission(DistanceRecord::class),
            HealthPermission.getWritePermission(DistanceRecord::class),
            HealthPermission.getReadPermission(SpeedRecord::class),
            HealthPermission.getWritePermission(SpeedRecord::class),
            HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
            HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class)
        )
    }
}
