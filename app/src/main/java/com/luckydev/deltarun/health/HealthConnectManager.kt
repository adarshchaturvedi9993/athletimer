package com.luckydev.deltarun.health

import android.content.Context
import android.os.Build
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import com.luckydev.deltarun.data.local.UserPreferencesRepository
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.util.DeltaRunLog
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
import java.time.ZoneId
import java.util.Locale

data class HealthSyncBatchResult(
    val attemptedCount: Int = 0,
    val syncedCount: Int = 0,
    val missingWritePermission: Boolean = false
)

class HealthConnectManager(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository? = null
) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(
        HealthConnectUiState(availability = readHealthConnectAvailability(appContext))
    )
    val uiState: StateFlow<HealthConnectUiState> = _uiState.asStateFlow()

    init {
        refreshStatus()
    }

    fun refreshStatus() {
        val currentAvailability = readHealthConnectAvailability(appContext)
        _uiState.update { it.copy(availability = currentAvailability, lastError = null) }
        if (currentAvailability != HealthConnectAvailability.AVAILABLE ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O
        ) {
            _uiState.update {
                it.copy(
                    grantedPermissionsCount = 0,
                    grantedCoreCount = 0,
                    grantedWellnessCount = 0,
                    hasAllPermissions = false,
                    hasCorePermissions = false,
                    hasAnyReadPermission = false,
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
        val client = obtainHealthConnectClient(appContext) ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            val grantedCore = CORE_PERMISSIONS.count { it in granted }
            val grantedWellness = WELLNESS_PERMISSIONS.count { it in granted }
            val grantedAll = ALL_PERMISSIONS.count { it in granted }
            val hasCore = granted.containsAll(CORE_PERMISSIONS)
            val hasAll = granted.containsAll(ALL_PERMISSIONS)

            val canReadSteps = HealthPermission.getReadPermission(StepsRecord::class) in granted
            val canReadDistance = HealthPermission.getReadPermission(DistanceRecord::class) in granted
            val canReadCalories = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted
            val canReadActiveCalories = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted
            val canReadExercise = HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted
            val canReadElevation = HealthPermission.getReadPermission(ElevationGainedRecord::class) in granted
            val canReadHeartRate = HealthPermission.getReadPermission(HeartRateRecord::class) in granted
            val canReadRestingHr = HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted
            val canReadSleep = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted
            val canReadHydration = HealthPermission.getReadPermission(HydrationRecord::class) in granted
            val canWriteHydration = HealthPermission.getWritePermission(HydrationRecord::class) in granted
            val canReadWeight = HealthPermission.getReadPermission(WeightRecord::class) in granted
            val canWriteWeight = HealthPermission.getWritePermission(WeightRecord::class) in granted

            val hasAnyRead = canReadSteps || canReadDistance || canReadCalories ||
                canReadActiveCalories || canReadExercise || canReadElevation ||
                canReadHeartRate || canReadRestingHr || canReadSleep ||
                canReadHydration || canReadWeight

            val snapshot = if (hasAnyRead) {
                readHealthConnectDashboardSnapshot(
                    appContext = appContext,
                    client = client,
                    canReadSteps = canReadSteps,
                    canReadDistance = canReadDistance,
                    canReadCalories = canReadCalories,
                    canReadActiveCalories = canReadActiveCalories,
                    canReadExercise = canReadExercise,
                    canReadElevation = canReadElevation,
                    canReadHeartRate = canReadHeartRate,
                    canReadRestingHr = canReadRestingHr,
                    canReadSleep = canReadSleep,
                    canReadHydration = canReadHydration,
                    canReadWeight = canReadWeight
                )
            } else {
                DashboardReadResult()
            }

            _uiState.update {
                it.copy(
                    availability = HealthConnectAvailability.AVAILABLE,
                    grantedPermissionsCount = grantedAll,
                    totalPermissionsCount = ALL_PERMISSIONS.size,
                    grantedCoreCount = grantedCore,
                    totalCoreCount = CORE_PERMISSIONS.size,
                    grantedWellnessCount = grantedWellness,
                    totalWellnessCount = WELLNESS_PERMISSIONS.size,
                    hasAllPermissions = hasAll,
                    hasCorePermissions = hasCore,
                    hasAnyReadPermission = hasAnyRead,
                    canReadSteps = canReadSteps,
                    canReadDistance = canReadDistance,
                    canReadCalories = canReadCalories || canReadActiveCalories,
                    canReadExercise = canReadExercise,
                    canReadHeartRate = canReadHeartRate || canReadRestingHr,
                    canReadSleep = canReadSleep,
                    canReadHydration = canReadHydration,
                    canWriteHydration = canWriteHydration,
                    canReadWeight = canReadWeight,
                    canWriteWeight = canWriteWeight,
                    canReadElevation = canReadElevation,
                    todaySteps = snapshot.todaySteps,
                    todayDistanceMeters = snapshot.todayDistanceMeters,
                    todayCaloriesKcal = snapshot.todayCaloriesKcal,
                    todayActiveCaloriesKcal = snapshot.todayActiveCaloriesKcal,
                    todayActiveMinutes = snapshot.todayActiveMinutes,
                    todayElevationGainMeters = snapshot.todayElevationGainMeters,
                    todayHydrationMl = snapshot.todayHydrationMl,
                    todayAvgHeartRateBpm = snapshot.todayAvgHeartRateBpm,
                    todayMinHeartRateBpm = snapshot.todayMinHeartRateBpm,
                    todayMaxHeartRateBpm = snapshot.todayMaxHeartRateBpm,
                    latestRestingHeartRateBpm = snapshot.latestRestingHeartRateBpm,
                    lastNightSleepMinutes = snapshot.lastNightSleepMinutes,
                    latestWeightKg = snapshot.latestWeightKg,
                    latestWeightDateLabel = snapshot.latestWeightDateLabel,
                    dailyBuckets = snapshot.dailyBuckets,
                    recentWorkouts = snapshot.recentWorkouts,
                    lastRefreshedAtMs = System.currentTimeMillis(),
                    lastError = null,
                    hasCheckedPermissions = true
                )
            }
            hasCore
        } catch (t: Throwable) {
            DeltaRunLog.w("HealthConnectManager", "Failed refreshing Health Connect status", t)
            _uiState.update {
                it.copy(
                    lastError = t.localizedMessage,
                    hasCheckedPermissions = true
                )
            }
            false
        }
    }

    fun logHydrationMlAsync(amountMl: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val clampedMl = amountMl.coerceIn(50, 5_000)
        scope.launch {
            val client = obtainHealthConnectClient(appContext) ?: return@launch
            try {
                val granted = client.permissionController.getGrantedPermissions()
                if (HealthPermission.getWritePermission(HydrationRecord::class) !in granted) {
                    _uiState.update { it.copy(lastSyncMessage = "Grant Hydration write access in Health Connect") }
                    return@launch
                }
                val end = Instant.now()
                val start = end.minusSeconds(1L)
                val zoneOffset = ZoneId.systemDefault().rules.getOffset(end)
                val record = HydrationRecord(
                    startTime = start,
                    startZoneOffset = zoneOffset,
                    endTime = end,
                    endZoneOffset = zoneOffset,
                    volume = Volume.liters(clampedMl / 1000.0),
                    metadata = Metadata.manualEntry(
                        device = Device(type = Device.TYPE_PHONE),
                        clientRecordId = "deltarun_hydration_${end.toEpochMilli()}"
                    )
                )
                client.insertRecords(listOf(record))
                _uiState.update {
                    it.copy(
                        lastSyncMessage = "Logged +${clampedMl}ml water to Health Connect",
                        lastError = null
                    )
                }
                refreshStatusSuspend()
            } catch (t: Throwable) {
                DeltaRunLog.w("HealthConnectManager", "Failed logging hydration=${clampedMl}ml", t)
                _uiState.update { it.copy(lastError = t.localizedMessage) }
            }
        }
    }

    fun logWeightKgAsync(weightKg: Double) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val safeWeight = weightKg.coerceIn(20.0, 300.0)
        scope.launch {
            val client = obtainHealthConnectClient(appContext) ?: return@launch
            try {
                val granted = client.permissionController.getGrantedPermissions()
                if (HealthPermission.getWritePermission(WeightRecord::class) !in granted) {
                    _uiState.update { it.copy(lastSyncMessage = "Grant Weight write access in Health Connect") }
                    return@launch
                }
                val now = Instant.now()
                val zoneOffset = ZoneId.systemDefault().rules.getOffset(now)
                val record = WeightRecord(
                    time = now,
                    zoneOffset = zoneOffset,
                    weight = Mass.kilograms(safeWeight),
                    metadata = Metadata.manualEntry(
                        device = Device(type = Device.TYPE_PHONE),
                        clientRecordId = "deltarun_weight_${now.toEpochMilli()}"
                    )
                )
                client.insertRecords(listOf(record))
                _uiState.update {
                    it.copy(
                        lastSyncMessage = String.format(Locale.US, "Saved %.1f kg to Health Connect", safeWeight),
                        lastError = null
                    )
                }
                refreshStatusSuspend()
            } catch (t: Throwable) {
                DeltaRunLog.w("HealthConnectManager", "Failed logging weight=${safeWeight}kg", t)
                _uiState.update { it.copy(lastError = t.localizedMessage) }
            }
        }
    }

    fun syncSessionAsync(session: StopwatchSession) {
        syncSingleSessionAsync(session)
    }

    fun syncSingleSessionAsync(session: StopwatchSession) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (session.elapsedTimeMs < 1_000L) return
        scope.launch {
            val client = obtainHealthConnectClient(appContext) ?: run {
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
                val synced = insertHealthConnectSessionRecords(client, granted, session)
                if (synced) {
                    if (session.id > 0L) {
                        preferencesRepository?.markHealthConnectSessionsSynced(setOf(session.id))
                    }
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            syncedSessionsCount = it.syncedSessionsCount + 1,
                            lastSyncMessage = "Synced ${session.distance.code} run to Health Connect",
                            lastError = null
                        )
                    }
                    refreshStatusSuspend()
                } else {
                    _uiState.update { it.copy(isSyncing = false) }
                }
            } catch (t: Throwable) {
                DeltaRunLog.w("HealthConnectManager", "Failed syncing session id=${session.id}", t)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        lastError = t.localizedMessage
                    )
                }
            }
        }
    }

    fun syncAllHistoryAsync(sessions: List<StopwatchSession>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        scope.launch {
            syncPendingAndAllSessionsSuspend(
                sessions = sessions,
                forceAllIfNonePending = true
            )
        }
    }

    suspend fun syncPendingAndAllSessionsSuspend(
        sessions: List<StopwatchSession>,
        forceAllIfNonePending: Boolean = true
    ): HealthSyncBatchResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthSyncBatchResult()
        }
        val client = obtainHealthConnectClient(appContext) ?: run {
            _uiState.update { it.copy(lastError = "Health Connect unavailable on this device") }
            return HealthSyncBatchResult()
        }
        _uiState.update { it.copy(isSyncing = true, lastError = null) }
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (HealthPermission.getWritePermission(ExerciseSessionRecord::class) !in granted) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        lastSyncMessage = "Grant Health Connect write access first"
                    )
                }
                return HealthSyncBatchResult(missingWritePermission = true)
            }

            val syncedIds = preferencesRepository?.getSyncedHealthConnectSessionIds().orEmpty()
            val eligible = sessions.filter { it.elapsedTimeMs >= 1_000L }
            val unsynced = eligible.filter { it.id <= 0L || !syncedIds.contains(it.id.toString()) }
            val targets = when {
                unsynced.isNotEmpty() -> unsynced
                forceAllIfNonePending -> eligible
                else -> emptyList()
            }

            if (targets.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        lastSyncMessage = "All runs already synced to Health Connect",
                        lastError = null
                    )
                }
                return HealthSyncBatchResult(attemptedCount = 0, syncedCount = 0)
            }

            var syncedTotal = 0
            val newlySyncedIds = mutableSetOf<Long>()
            targets.forEach { session ->
                val inserted = try {
                    insertHealthConnectSessionRecords(client, granted, session)
                } catch (t: Throwable) {
                    DeltaRunLog.w("HealthConnectManager", "Failed syncing session id=${session.id} during batch sync", t)
                    false
                }
                if (inserted) {
                    syncedTotal += 1
                    if (session.id > 0L) {
                        newlySyncedIds.add(session.id)
                    }
                }
            }
            if (newlySyncedIds.isNotEmpty()) {
                preferencesRepository?.markHealthConnectSessionsSynced(newlySyncedIds)
            }
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    syncedSessionsCount = syncedTotal,
                    lastSyncMessage = if (syncedTotal == 1) {
                        "Synced 1 run to Health Connect"
                    } else {
                        "Synced $syncedTotal workouts to Health Connect"
                    },
                    lastError = null
                )
            }
            refreshStatusSuspend()
            HealthSyncBatchResult(
                attemptedCount = targets.size,
                syncedCount = syncedTotal
            )
        } catch (t: Throwable) {
            DeltaRunLog.w("HealthConnectManager", "Health Connect batch sync failed", t)
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    lastError = t.localizedMessage
                )
            }
            HealthSyncBatchResult()
        }
    }

    fun openHealthConnectSettingsOrInstall(context: Context) {
        launchHealthConnectSettingsOrInstall(appContext, context)
    }

    fun release() {
        scope.cancel()
    }

    companion object {
        const val PROVIDER_PACKAGE_NAME = HealthConnectPermissionCatalog.PROVIDER_PACKAGE_NAME
        val CORE_PERMISSIONS: Set<String> = HealthConnectPermissionCatalog.CORE_PERMISSIONS
        val WELLNESS_PERMISSIONS: Set<String> = HealthConnectPermissionCatalog.WELLNESS_PERMISSIONS
        val REQUIRED_PERMISSIONS: Set<String> = CORE_PERMISSIONS
        val ALL_PERMISSIONS: Set<String> = HealthConnectPermissionCatalog.ALL_PERMISSIONS
    }
}
