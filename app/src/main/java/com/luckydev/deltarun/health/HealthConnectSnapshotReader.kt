package com.luckydev.deltarun.health

import android.content.Context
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
import androidx.health.connect.client.units.Velocity
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.util.DeltaRunLog
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

internal data class DashboardReadResult(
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
internal suspend fun readHealthConnectDashboardSnapshot(
    appContext: Context,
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
    val thirtyDaysAgoInstant = today.minusDays(29).atStartOfDay(zone).toInstant()

    val recentExercises = if (canReadExercise) {
        readRecentExerciseSessionsSafe(client, thirtyDaysAgoInstant, nowInstant)
    } else {
        emptyList()
    }
    val workoutsPerDate = mutableMapOf<LocalDate, Int>()
    val workoutMinutesPerDate = mutableMapOf<LocalDate, Int>()
    val workoutMetrics = buildSet {
        if (canReadDistance) add(DistanceRecord.DISTANCE_TOTAL)
        if (canReadCalories) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
        if (canReadActiveCalories) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
        if (canReadSteps) add(StepsRecord.COUNT_TOTAL)
        if (canReadElevation) add(ElevationGainedRecord.ELEVATION_GAINED_TOTAL)
        if (canReadHeartRate) add(HeartRateRecord.BPM_AVG)
    }
    var enrichedExternalCount = 0
    val workoutSummaries = recentExercises
        .sortedByDescending { it.startTime.toEpochMilli() }
        .take(25)
        .map { record ->
            val startMs = record.startTime.toEpochMilli()
            val endMs = record.endTime.toEpochMilli().coerceAtLeast(startMs)
            val durationMs = (endMs - startMs).coerceAtLeast(0L)
            val localDate = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()
            workoutsPerDate[localDate] = (workoutsPerDate[localDate] ?: 0) + 1
            workoutMinutesPerDate[localDate] = (workoutMinutesPerDate[localDate] ?: 0) +
                (durationMs / 60_000L).toInt()
            val pkg = record.metadata.dataOrigin.packageName
            val isFromDeltaRun = pkg == appContext.packageName
            val shouldEnrich = !isFromDeltaRun &&
                workoutMetrics.isNotEmpty() &&
                endMs > startMs &&
                enrichedExternalCount < 12
            val agg = if (shouldEnrich) {
                enrichedExternalCount++
                runCatching {
                    client.aggregate(
                        AggregateRequest(
                            metrics = workoutMetrics,
                            timeRangeFilter = TimeRangeFilter.between(record.startTime, record.endTime)
                        )
                    )
                }.getOrNull()
            } else {
                null
            }
            val distM = agg?.get(DistanceRecord.DISTANCE_TOTAL)?.inMeters?.roundToInt() ?: 0
            val totalCal = agg?.get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories?.roundToInt() ?: 0
            val activeCal = agg?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories?.roundToInt() ?: 0
            val steps = (agg?.get(StepsRecord.COUNT_TOTAL) ?: 0L).toInt().coerceAtLeast(0)
            val elev = agg?.get(ElevationGainedRecord.ELEVATION_GAINED_TOTAL)?.inMeters?.roundToInt() ?: 0
            val avgHr = (agg?.get(HeartRateRecord.BPM_AVG) ?: 0L).toInt().coerceAtLeast(0)
            SyncedWorkoutSummary(
                id = record.metadata.id,
                title = record.title?.takeIf { it.isNotBlank() }
                    ?: formatExerciseTypeLabel(record.exerciseType),
                exerciseTypeLabel = formatExerciseTypeLabel(record.exerciseType),
                startTimeMs = startMs,
                durationMs = durationMs,
                dataOriginPackage = pkg,
                isFromDeltaRun = isFromDeltaRun,
                distanceMeters = distM,
                caloriesKcal = maxOf(totalCal, activeCal),
                stepsCount = steps,
                elevationGainMeters = elev,
                avgHeartRateBpm = avgHr,
                notes = record.notes?.takeIf { it.isNotBlank() }
            )
        }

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
            DeltaRunLog.w("HealthConnectManager", "Failed 30-day period aggregate query", t)
        }
    }

    val todayAgg: AggregationResult? = if (cumulativeMetrics.isNotEmpty() && nowInstant.isAfter(startOfDayInstant)) {
        try {
            client.aggregate(
                AggregateRequest(
                    metrics = cumulativeMetrics,
                    timeRangeFilter = TimeRangeFilter.between(startOfDayInstant, nowInstant)
                )
            )
        } catch (t: Throwable) {
            DeltaRunLog.w("HealthConnectManager", "Failed reading today aggregate metrics", t)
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
            DeltaRunLog.w("HealthConnectManager", "Failed reading today heart rate metrics", t)
        }
    }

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
            DeltaRunLog.w("HealthConnectManager", "Failed reading resting heart rate", t)
        }
    }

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
            DeltaRunLog.w("HealthConnectManager", "Failed reading sleep duration", t)
        }
    }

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
            DeltaRunLog.w("HealthConnectManager", "Failed reading weight records", t)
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
        DeltaRunLog.w("HealthConnectManager", "Failed reading recent exercise sessions", t)
        emptyList()
    }
}

@RequiresApi(Build.VERSION_CODES.O)
internal suspend fun insertHealthConnectSessionRecords(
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
    val baseId = "deltarun_${session.id}_${session.sessionTimestamp}"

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
            val pointTime = Instant.ofEpochMilli((startMs + idx * stepMs).coerceAtMost(endMs))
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
        SprintDistance.LONG_RUN -> "DeltaRun Long Run"
        SprintDistance.CUSTOM -> when {
            session.targetMeters > 0 -> "DeltaRun ${session.targetMeters}m Run"
            session.targetTimeSeconds > 0 ->
                "DeltaRun ${com.luckydev.deltarun.util.TimeFormatter.formatDurationCompact(session.targetTimeSeconds * 1000L)} Run"
            else -> "DeltaRun Target Run"
        }
        else -> "DeltaRun ${session.distance.code} Sprint"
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
