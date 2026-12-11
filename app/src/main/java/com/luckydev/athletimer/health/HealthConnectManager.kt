package com.luckydev.athletimer.health

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseRoute
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Velocity
import androidx.health.connect.client.units.Volume
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.util.AthletimerLog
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
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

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
        } catch (t: Throwable) {
            AthletimerLog.w("HealthConnectManager", "Failed checking Health Connect SDK status", t)
            HealthConnectAvailability.NOT_SUPPORTED
        }
    }

    private fun obtainClient(): HealthConnectClient? {
        if (readAvailability() != HealthConnectAvailability.AVAILABLE) return null
        return try {
            HealthConnectClient.getOrCreate(appContext)
        } catch (t: Throwable) {
            AthletimerLog.w("HealthConnectManager", "Failed obtaining HealthConnectClient", t)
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
        val client = obtainClient() ?: return false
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
                readDashboardSnapshotSafe(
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
            AthletimerLog.w("HealthConnectManager", "Failed refreshing Health Connect status", t)
            _uiState.update {
                it.copy(
                    lastError = t.localizedMessage,
                    hasCheckedPermissions = true
                )
            }
            false
        }
    }

    private data class DashboardReadResult(
        val todaySteps: Long = 0L,
        val todayDistanceMeters: Int = 0,
        val todayCaloriesKcal: Int = 0,
        val todayActiveCaloriesKcal: Int = 0,
        val todayActiveMinutes: Int = 0,
        val todayElevationGainMeters: Int = 0,
        val todayHydrationMl: Int = 0,
        val todayAvgHeartRateBpm: Int = 0,
        val todayMinHeartRateBpm: Int = 0,
        val todayMaxHeartRateBpm: Int = 0,
        val latestRestingHeartRateBpm: Int = 0,
        val lastNightSleepMinutes: Int = 0,
        val latestWeightKg: Float = 0f,
        val latestWeightDateLabel: String? = null,
        val dailyBuckets: List<DailyFitnessBucket> = emptyList(),
        val recentWorkouts: List<SyncedWorkoutSummary> = emptyList()
    )

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readDashboardSnapshotSafe(
        client: HealthConnectClient,
        canReadSteps: Boolean,
        canReadDistance: Boolean,
        canReadCalories: Boolean,
        canReadActiveCalories: Boolean,
        canReadExercise: Boolean,
        canReadElevation: Boolean,
        canReadHeartRate: Boolean,
        canReadRestingHr: Boolean,
        canReadSleep: Boolean,
        canReadHydration: Boolean,
        canReadWeight: Boolean
    ): DashboardReadResult {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startOfDayInstant = today.atStartOfDay(zone).toInstant()
        val nowInstant = Instant.now()

        // 1. Read recent exercise sessions (last 30 days) for workout counts & feed
        val thirtyDaysAgoInstant = today.minusDays(29).atStartOfDay(zone).toInstant()
        val recentExercises = if (canReadExercise) {
            readRecentExerciseSessionsSafe(client, thirtyDaysAgoInstant, nowInstant)
        } else {
            emptyList()
        }
        val workoutsPerDate = mutableMapOf<LocalDate, Int>()
        val workoutMinutesPerDate = mutableMapOf<LocalDate, Int>()
        val workoutSummaries = recentExercises.map { record ->
            val startMs = record.startTime.toEpochMilli()
            val endMs = record.endTime.toEpochMilli().coerceAtLeast(startMs)
            val durationMs = (endMs - startMs).coerceAtLeast(0L)
            val localDate = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()
            workoutsPerDate[localDate] = (workoutsPerDate[localDate] ?: 0) + 1
            workoutMinutesPerDate[localDate] = (workoutMinutesPerDate[localDate] ?: 0) +
                (durationMs / 60_000L).toInt()
            val pkg = record.metadata.dataOrigin.packageName
            SyncedWorkoutSummary(
                id = record.metadata.id,
                title = record.title?.takeIf { it.isNotBlank() }
                    ?: formatExerciseTypeLabel(record.exerciseType),
                exerciseTypeLabel = formatExerciseTypeLabel(record.exerciseType),
                startTimeMs = startMs,
                durationMs = durationMs,
                dataOriginPackage = pkg,
                isFromAthletimer = pkg == appContext.packageName
            )
        }.sortedByDescending { it.startTimeMs }.take(25)

        // 2. Group daily metrics across 30 days using Period.ofDays(1)
        val cumulativeMetrics = buildSet {
            if (canReadSteps) add(StepsRecord.COUNT_TOTAL)
            if (canReadDistance) add(DistanceRecord.DISTANCE_TOTAL)
            if (canReadCalories) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            if (canReadActiveCalories) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (canReadExercise) add(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
            if (canReadElevation) add(ElevationGainedRecord.ELEVATION_GAINED_TOTAL)
            if (canReadHydration) add(HydrationRecord.VOLUME_TOTAL)
        }

        val periodResultsByDate = mutableMapOf<LocalDate, AggregationResult>()
        if (cumulativeMetrics.isNotEmpty()) {
            try {
                val startLocal = today.minusDays(29).atStartOfDay()
                val endLocal = today.plusDays(1).atStartOfDay()
                val buckets = client.aggregateGroupByPeriod(
                    AggregateGroupByPeriodRequest(
                        metrics = cumulativeMetrics,
                        timeRangeFilter = TimeRangeFilter.between(startLocal, endLocal),
                        timeRangeSlicer = Period.ofDays(1)
                    )
                )
                buckets.forEach { bucket ->
                    val bucketDate = bucket.startTime.toLocalDate()
                    periodResultsByDate[bucketDate] = bucket.result
                }
            } catch (t: Throwable) {
                AthletimerLog.w("HealthConnectManager", "Failed 30-day period aggregate query", t)
            }
        }

        // Also query exact Today aggregate so real-time updates reflect immediately
        val todayAgg: AggregationResult? = if (cumulativeMetrics.isNotEmpty() && nowInstant.isAfter(startOfDayInstant)) {
            try {
                client.aggregate(
                    AggregateRequest(
                        metrics = cumulativeMetrics,
                        timeRangeFilter = TimeRangeFilter.between(startOfDayInstant, nowInstant)
                    )
                )
            } catch (t: Throwable) {
                AthletimerLog.w("HealthConnectManager", "Failed reading today aggregate metrics", t)
                null
            }
        } else {
            null
        }

        val shortFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        val fullFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        val dailyBuckets = (29 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val agg = if (date == today && todayAgg != null) todayAgg else periodResultsByDate[date]
            val steps = agg?.get(StepsRecord.COUNT_TOTAL) ?: 0L
            val distanceM = agg?.get(DistanceRecord.DISTANCE_TOTAL)?.inMeters?.roundToInt() ?: 0
            val totalCal = agg?.get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories?.roundToInt() ?: 0
            val activeCal = agg?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories?.roundToInt() ?: 0
            val aggMinutes = agg?.get(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)?.toMinutes()?.toInt() ?: 0
            val activeMin = maxOf(aggMinutes, workoutMinutesPerDate[date] ?: 0)
            val elevationM = agg?.get(ElevationGainedRecord.ELEVATION_GAINED_TOTAL)?.inMeters?.roundToInt() ?: 0
            val hydrationMl = ((agg?.get(HydrationRecord.VOLUME_TOTAL)?.inLiters ?: 0.0) * 1000.0).roundToInt()
            DailyFitnessBucket(
                dateIso = date.toString(),
                shortLabel = if (date == today) "TODAY" else date.format(shortFormatter).uppercase(Locale.getDefault()),
                fullLabel = date.format(fullFormatter),
                steps = steps,
                distanceMeters = distanceM,
                totalCaloriesKcal = maxOf(totalCal, activeCal),
                activeCaloriesKcal = activeCal,
                activeMinutes = activeMin,
                elevationGainMeters = elevationM,
                hydrationMl = hydrationMl,
                workoutsCount = workoutsPerDate[date] ?: 0
            )
        }
        val todayBucket = dailyBuckets.lastOrNull() ?: DailyFitnessBucket(
            dateIso = today.toString(),
            shortLabel = "TODAY",
            fullLabel = today.format(fullFormatter)
        )

        // 3. Read today's Heart Rate stats
        var avgHr = 0
        var minHr = 0
        var maxHr = 0
        if (canReadHeartRate && nowInstant.isAfter(startOfDayInstant)) {
            try {
                val hrAgg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(HeartRateRecord.BPM_AVG, HeartRateRecord.BPM_MIN, HeartRateRecord.BPM_MAX),
                        timeRangeFilter = TimeRangeFilter.between(startOfDayInstant, nowInstant)
                    )
                )
                avgHr = (hrAgg[HeartRateRecord.BPM_AVG] ?: 0L).toInt()
                minHr = (hrAgg[HeartRateRecord.BPM_MIN] ?: 0L).toInt()
                maxHr = (hrAgg[HeartRateRecord.BPM_MAX] ?: 0L).toInt()
            } catch (t: Throwable) {
                AthletimerLog.w("HealthConnectManager", "Failed reading today heart rate metrics", t)
            }
        }

        // 4. Read Resting Heart Rate (last 7 days avg)
        var restingHr = 0
        if (canReadRestingHr) {
            try {
                val weekStart = today.minusDays(6).atStartOfDay(zone).toInstant()
                val rhrAgg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(RestingHeartRateRecord.BPM_AVG),
                        timeRangeFilter = TimeRangeFilter.between(weekStart, nowInstant)
                    )
                )
                restingHr = (rhrAgg[RestingHeartRateRecord.BPM_AVG] ?: 0L).toInt()
            } catch (t: Throwable) {
                AthletimerLog.w("HealthConnectManager", "Failed reading resting heart rate", t)
            }
        }

        // 5. Read last night sleep (last 30 hours)
        var sleepMinutes = 0
        if (canReadSleep) {
            try {
                val sleepWindowStart = nowInstant.minusSeconds(30L * 3600L)
                val sleepAgg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(sleepWindowStart, nowInstant)
                    )
                )
                sleepMinutes = sleepAgg[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.toMinutes()?.toInt() ?: 0
            } catch (t: Throwable) {
                AthletimerLog.w("HealthConnectManager", "Failed reading sleep duration", t)
            }
        }

        // 6. Read latest Weight entry (last 30 days)
        var latestWeightKg = 0f
        var latestWeightDate: String? = null
        if (canReadWeight) {
            try {
                val weightResp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(thirtyDaysAgoInstant, nowInstant),
                        ascendingOrder = false,
                        pageSize = 1
                    )
                )
                weightResp.records.firstOrNull()?.let { w ->
                    latestWeightKg = w.weight.inKilograms.toFloat()
                    latestWeightDate = w.time.atZone(zone).toLocalDate().format(fullFormatter)
                }
            } catch (t: Throwable) {
                AthletimerLog.w("HealthConnectManager", "Failed reading weight records", t)
            }
        }

        return DashboardReadResult(
            todaySteps = todayBucket.steps,
            todayDistanceMeters = todayBucket.distanceMeters,
            todayCaloriesKcal = todayBucket.totalCaloriesKcal,
            todayActiveCaloriesKcal = todayBucket.activeCaloriesKcal,
            todayActiveMinutes = todayBucket.activeMinutes,
            todayElevationGainMeters = todayBucket.elevationGainMeters,
            todayHydrationMl = todayBucket.hydrationMl,
            todayAvgHeartRateBpm = avgHr,
            todayMinHeartRateBpm = minHr,
            todayMaxHeartRateBpm = maxHr,
            latestRestingHeartRateBpm = restingHr,
            lastNightSleepMinutes = sleepMinutes,
            latestWeightKg = latestWeightKg,
            latestWeightDateLabel = latestWeightDate,
            dailyBuckets = dailyBuckets,
            recentWorkouts = workoutSummaries
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readRecentExerciseSessionsSafe(
        client: HealthConnectClient,
        start: Instant,
        end: Instant
    ): List<ExerciseSessionRecord> {
        return try {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    ascendingOrder = false,
                    pageSize = 30
                )
            )
            response.records
        } catch (t: Throwable) {
            AthletimerLog.w("HealthConnectManager", "Failed reading recent exercise sessions", t)
            emptyList()
        }
    }

    fun logHydrationMlAsync(amountMl: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val clampedMl = amountMl.coerceIn(50, 5_000)
        scope.launch {
            val client = obtainClient() ?: return@launch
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
                        clientRecordId = "athletimer_hydration_${end.toEpochMilli()}"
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
                AthletimerLog.w("HealthConnectManager", "Failed logging hydration=${clampedMl}ml", t)
                _uiState.update { it.copy(lastError = t.localizedMessage) }
            }
        }
    }

    fun logWeightKgAsync(weightKg: Double) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val safeWeight = weightKg.coerceIn(20.0, 300.0)
        scope.launch {
            val client = obtainClient() ?: return@launch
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
                        clientRecordId = "athletimer_weight_${now.toEpochMilli()}"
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
                AthletimerLog.w("HealthConnectManager", "Failed logging weight=${safeWeight}kg", t)
                _uiState.update { it.copy(lastError = t.localizedMessage) }
            }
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
                AthletimerLog.w("HealthConnectManager", "Failed syncing session id=${session.id}", t)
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
                    val inserted = try {
                        insertSessionRecords(client, granted, session)
                    } catch (t: Throwable) {
                        AthletimerLog.w("HealthConnectManager", "Failed syncing session id=${session.id} during bulk sync", t)
                        false
                    }
                    if (inserted) {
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
                AthletimerLog.w("HealthConnectManager", "Bulk Health Connect history sync failed", t)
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

        val recordsToInsert = mutableListOf<Record>()

        val canWriteRoute = HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE in granted
        val validRoutePoints = session.routePoints.filter { pt ->
            pt.latitude.isFinite() &&
                pt.longitude.isFinite() &&
                pt.latitude in -90.0..90.0 &&
                pt.longitude in -180.0..180.0
        }
        val route = if (canWriteRoute && validRoutePoints.size >= 2) {
            val stepMs = (durationMs / validRoutePoints.size.coerceAtLeast(1)).coerceAtLeast(100L)
            val locations = validRoutePoints.mapIndexed { idx, pt ->
                val pointTime = Instant.ofEpochMilli(
                    (startMs + idx * stepMs).coerceAtMost(endMs)
                )
                val safeAltitude = pt.altitudeMeters
                    .takeIf { it.isFinite() }
                    ?.coerceIn(-10_000.0, 20_000.0)
                ExerciseRoute.Location(
                    time = pointTime,
                    latitude = pt.latitude,
                    longitude = pt.longitude,
                    altitude = safeAltitude?.let { Length.meters(it) }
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

        if (session.caloriesKcal > 0 && HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class) in granted) {
            recordsToInsert += ActiveCaloriesBurnedRecord(
                startTime = startInstant,
                startZoneOffset = zoneOffset,
                endTime = endInstant,
                endZoneOffset = zoneOffset,
                energy = Energy.kilocalories(session.caloriesKcal.toDouble()),
                metadata = Metadata.autoRecorded(
                    device = device,
                    clientRecordId = "${baseId}_active_calories"
                )
            )
        }

        if (session.elevationGainMeters > 0 && HealthPermission.getWritePermission(ElevationGainedRecord::class) in granted) {
            recordsToInsert += ElevationGainedRecord(
                startTime = startInstant,
                startZoneOffset = zoneOffset,
                endTime = endInstant,
                endZoneOffset = zoneOffset,
                elevation = Length.meters(session.elevationGainMeters.toDouble()),
                metadata = Metadata.autoRecorded(
                    device = device,
                    clientRecordId = "${baseId}_elevation"
                )
            )
        }

        if (effectiveMeters > 0.0 && HealthPermission.getWritePermission(SpeedRecord::class) in granted) {
            val avgMps = (effectiveMeters / (durationMs / 1000.0)).coerceIn(0.1, 15.0)
            val rawPeakMps = if (session.topSpeedKmh.isFinite() && session.topSpeedKmh > 0f) {
                session.topSpeedKmh / 3.6
            } else {
                avgMps
            }
            val peakMps = rawPeakMps.coerceIn(avgMps, 15.0)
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

    private fun formatExerciseTypeLabel(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Treadmill Run"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Hiking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Indoor Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING -> "Stretching"
        else -> "Workout"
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
            } catch (e: ActivityNotFoundException) {
                AthletimerLog.w("HealthConnectManager", "Play Store unavailable for Health Connect update; trying web URI", e)
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE_NAME")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                try {
                    context.startActivity(webIntent)
                    return
                } catch (t: Throwable) {
                    AthletimerLog.w("HealthConnectManager", "Failed opening Health Connect Play Store web fallback", t)
                }
            }
        }

        val settingsIntent = Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(settingsIntent)
        } catch (t: Throwable) {
            AthletimerLog.w("HealthConnectManager", "Failed opening Health Connect settings activity", t)
        }
    }

    fun release() {
        scope.cancel()
    }

    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

        val CORE_PERMISSIONS: Set<String> = setOf(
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
            HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(ElevationGainedRecord::class),
            HealthPermission.getWritePermission(ElevationGainedRecord::class)
        )

        val WELLNESS_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(RestingHeartRateRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(HydrationRecord::class),
            HealthPermission.getWritePermission(HydrationRecord::class),
            HealthPermission.getReadPermission(WeightRecord::class),
            HealthPermission.getWritePermission(WeightRecord::class)
        )

        val REQUIRED_PERMISSIONS: Set<String> = CORE_PERMISSIONS

        val ALL_PERMISSIONS: Set<String> = CORE_PERMISSIONS + WELLNESS_PERMISSIONS
    }
}
