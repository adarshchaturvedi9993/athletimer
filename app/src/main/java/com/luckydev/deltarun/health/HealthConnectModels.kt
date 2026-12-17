package com.luckydev.deltarun.health

import android.content.Context
import com.luckydev.deltarun.R

enum class HealthConnectAvailability {
    AVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    NOT_SUPPORTED
}

enum class StatsTimeframe(val label: String, val daysCount: Int) {
    TODAY("TODAY", 1),
    WEEK_7D("7 DAYS", 7),
    MONTH_30D("30 DAYS", 30);

    fun localizedLabel(context: Context): String = when (this) {
        TODAY -> context.getString(R.string.share_img_timeframe_today)
        WEEK_7D -> context.getString(R.string.share_img_timeframe_7d)
        MONTH_30D -> context.getString(R.string.share_img_timeframe_30d)
    }
}

data class DailyFitnessBucket(
    val dateIso: String,
    val shortLabel: String,
    val fullLabel: String,
    val steps: Long = 0L,
    val distanceMeters: Int = 0,
    val totalCaloriesKcal: Int = 0,
    val activeCaloriesKcal: Int = 0,
    val activeMinutes: Int = 0,
    val elevationGainMeters: Int = 0,
    val hydrationMl: Int = 0,
    val workoutsCount: Int = 0
)

data class SyncedWorkoutSummary(
    val id: String,
    val title: String,
    val exerciseTypeLabel: String,
    val startTimeMs: Long,
    val durationMs: Long,
    val dataOriginPackage: String,
    val isFromDeltaRun: Boolean,
    val distanceMeters: Int = 0,
    val caloriesKcal: Int = 0,
    val stepsCount: Int = 0,
    val elevationGainMeters: Int = 0,
    val avgHeartRateBpm: Int = 0,
    val notes: String? = null
)

data class HealthConnectUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val grantedPermissionsCount: Int = 0,
    val totalPermissionsCount: Int = HealthConnectManager.ALL_PERMISSIONS.size,
    val grantedCoreCount: Int = 0,
    val totalCoreCount: Int = HealthConnectManager.CORE_PERMISSIONS.size,
    val grantedWellnessCount: Int = 0,
    val totalWellnessCount: Int = HealthConnectManager.WELLNESS_PERMISSIONS.size,
    val hasAllPermissions: Boolean = false,
    val hasCorePermissions: Boolean = false,
    val hasAnyReadPermission: Boolean = false,
    val canReadSteps: Boolean = false,
    val canReadDistance: Boolean = false,
    val canReadCalories: Boolean = false,
    val canReadExercise: Boolean = false,
    val canReadHeartRate: Boolean = false,
    val canReadSleep: Boolean = false,
    val canReadHydration: Boolean = false,
    val canWriteHydration: Boolean = false,
    val canReadWeight: Boolean = false,
    val canWriteWeight: Boolean = false,
    val canReadElevation: Boolean = false,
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
    val recentWorkouts: List<SyncedWorkoutSummary> = emptyList(),
    val syncedSessionsCount: Int = 0,
    val isSyncing: Boolean = false,
    val lastSyncMessage: String? = null,
    val lastError: String? = null,
    val lastRefreshedAtMs: Long = 0L,
    val hasCheckedPermissions: Boolean = false
) {
    val canLaunchPermissionFlow: Boolean
        get() = availability == HealthConnectAvailability.AVAILABLE

    val needsInstallOrUpdate: Boolean
        get() = availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
}
