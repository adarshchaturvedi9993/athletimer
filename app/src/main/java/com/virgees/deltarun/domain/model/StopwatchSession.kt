package com.virgees.deltarun.domain.model

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val cumulativeMeters: Double = 0.0
)

data class RunSplit(
    val splitIndex: Int,
    val distanceMeters: Int,
    val splitTimeMs: Long,
    val paceSecPerKm: Int
)

data class GpsRunTelemetry(
    val hasPermission: Boolean = false,
    val hasFix: Boolean = false,
    val accuracyMeters: Float? = null,
    val exactMeters: Int = 0,
    val exactDistanceCm: Long = 0L,
    val rawDistanceMeters: Double = 0.0,
    val currentSpeedMps: Float = 0f,
    val topSpeedKmh: Float = 0f,
    val currentPaceSecPerKm: Int = 0,
    val avgPaceSecPerKm: Int = 0,
    val elevationGainMeters: Int = 0,
    val caloriesKcal: Int = 0,
    val cadenceSpm: Int = 0,
    val stepsCount: Int = 0,
    val sensorFusionActive: Boolean = false,
    val stationaryDurationMs: Long = 0L,
    val shouldAutoResume: Boolean = false,
    val routePoints: List<RoutePoint> = emptyList(),
    val splits: List<RunSplit> = emptyList(),
    val lastFixTimestampMs: Long = 0L,
    val currentLatitude: Double? = null,
    val currentLongitude: Double? = null,
    val currentBearingDeg: Float = 0f,
    val verticalAccuracyMeters: Float? = null,
    val satellitesUsed: Int = 0,
    val satellitesVisible: Int = 0,
    val meanCn0DbHz: Float = 0f,
    val hasDualFrequencyL5: Boolean = false,
    val hasCarrierPhaseAdr: Boolean = false,
    val constellationCount: Int = 0,
    val rawMeasurementsSupported: Boolean = false,
    val rejectedMultipathSpikes: Int = 0,
    val filteredUncertaintyMeters: Float? = null,
    val gnssCorrectionMode: String = "2D KALMAN + DOPPLER + IMU"
)

data class StopwatchSession(
    val id: Long = 0,
    val distance: SprintDistance,
    val elapsedTimeMs: Long,
    val sessionDate: String,
    val sessionTimestamp: Long,
    val notes: String? = null,
    val createdAt: Long,
    val distanceMeters: Int = 0,
    val distanceCm: Long = 0L,
    val targetMeters: Int = 0,
    val targetTimeSeconds: Int = 0,
    val avgPaceSecPerKm: Int = 0,
    val topSpeedKmh: Float = 0f,
    val elevationGainMeters: Int = 0,
    val caloriesKcal: Int = 0,
    val cadenceSpm: Int = 0,
    val stepsCount: Int = 0,
    val routePoints: List<RoutePoint> = emptyList()
) {
    val effectiveDistanceCm: Long
        get() = if (distanceCm > 0L) distanceCm else distanceMeters.toLong() * 100L

    val isTargetTimeOnly: Boolean
        get() = distance == SprintDistance.CUSTOM && targetMeters <= 0 && targetTimeSeconds > 0
}
