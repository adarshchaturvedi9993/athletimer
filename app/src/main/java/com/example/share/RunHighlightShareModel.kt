package com.example.share

import com.example.domain.model.GpsRunTelemetry
import com.example.domain.model.RoutePoint
import com.example.domain.model.RunSplit
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.ui.StopwatchUiState
import com.example.util.TimeFormatter

enum class HighlightCardTheme(val id: String) {
    SATELLITE_CRIMSON("satellite_crimson"),
    DRONE_MONO("drone_mono"),
    EDITORIAL_CREAM("editorial_cream"),
    TRANSPARENT_STICKER("transparent_sticker")
}

enum class HighlightAspectRatio(
    val widthPx: Int,
    val heightPx: Int,
    val ratio: Float
) {
    STORY_9_16(1080, 1920, 9f / 16f),
    FEED_4_5(1080, 1350, 4f / 5f),
    SQUARE_1_1(1080, 1080, 1f)
}

data class HighlightShareConfig(
    val theme: HighlightCardTheme = HighlightCardTheme.SATELLITE_CRIMSON,
    val aspectRatio: HighlightAspectRatio = HighlightAspectRatio.STORY_9_16,
    val headline: String = "",
    val showRouteProfile: Boolean = true,
    val showSecondaryMetrics: Boolean = true,
    val showPromoFooter: Boolean = true
)

data class HighlightShareData(
    val sessionId: Long = 0L,
    val distance: SprintDistance,
    val elapsedTimeMs: Long,
    val timestampMs: Long,
    val distanceMeters: Int = 0,
    val distanceCm: Long = 0L,
    val targetMeters: Int = 0,
    val avgPaceSecPerKm: Int = 0,
    val topSpeedKmh: Float = 0f,
    val elevationGainMeters: Int = 0,
    val caloriesKcal: Int = 0,
    val cadenceSpm: Int = 0,
    val stepsCount: Int = 0,
    val isPersonalBest: Boolean = false,
    val routePoints: List<RoutePoint> = emptyList(),
    val splits: List<RunSplit> = emptyList(),
    val notes: String? = null
) {
    val effectiveDistanceCm: Long
        get() = if (distanceCm > 0L) distanceCm else distanceMeters.toLong() * 100L

    val hasGpsRoute: Boolean
        get() = routePoints.size >= 2

    val modeBadgeLabel: String
        get() = when {
            distance == SprintDistance.CUSTOM && targetMeters > 0 -> "TARGET ${targetMeters}M"
            else -> distance.title
        }

    fun defaultHeadline(): String = when {
        isPersonalBest -> "NEW PERSONAL BEST"
        distance == SprintDistance.LONG_RUN && effectiveDistanceCm >= 1_000_000L -> "10K+ ENDURANCE PUSH"
        distance == SprintDistance.LONG_RUN && effectiveDistanceCm >= 500_000L -> "5K+ ROAD SESSION"
        distance == SprintDistance.LONG_RUN -> "OUTDOOR GPS RUN"
        distance == SprintDistance.CUSTOM -> "TARGET ${targetMeters.coerceAtLeast(1)}M PUSH"
        else -> "${distance.code} TRACK SPRINT"
    }

    companion object {
        fun fromSession(
            session: StopwatchSession,
            isPersonalBest: Boolean = false
        ): HighlightShareData {
            return HighlightShareData(
                sessionId = session.id,
                distance = session.distance,
                elapsedTimeMs = session.elapsedTimeMs,
                timestampMs = session.sessionTimestamp,
                distanceMeters = session.distanceMeters,
                distanceCm = session.distanceCm,
                targetMeters = session.targetMeters,
                avgPaceSecPerKm = session.avgPaceSecPerKm,
                topSpeedKmh = session.topSpeedKmh,
                elevationGainMeters = session.elevationGainMeters,
                caloriesKcal = session.caloriesKcal,
                cadenceSpm = session.cadenceSpm,
                stepsCount = session.stepsCount,
                isPersonalBest = isPersonalBest,
                routePoints = session.routePoints,
                splits = emptyList(),
                notes = session.notes
            )
        }

        fun fromLiveRun(
            uiState: StopwatchUiState,
            gpsTelemetry: GpsRunTelemetry,
            timestampMs: Long = System.currentTimeMillis()
        ): HighlightShareData {
            val isGps = uiState.isGpsActiveForCurrentRun || gpsTelemetry.routePoints.size >= 2
            val effectiveMeters = if (isGps) {
                gpsTelemetry.exactMeters
            } else {
                when (uiState.selectedDistance) {
                    SprintDistance.D100M -> 100
                    SprintDistance.D200M -> 200
                    SprintDistance.D400M -> 400
                    SprintDistance.CUSTOM -> uiState.customTargetMeters
                    SprintDistance.LONG_RUN -> gpsTelemetry.exactMeters
                }
            }
            val effectiveCm = if (isGps) {
                gpsTelemetry.exactDistanceCm
            } else {
                effectiveMeters.toLong() * 100L
            }
            return HighlightShareData(
                sessionId = timestampMs,
                distance = uiState.selectedDistance,
                elapsedTimeMs = uiState.elapsedMs,
                timestampMs = timestampMs,
                distanceMeters = effectiveMeters,
                distanceCm = effectiveCm,
                targetMeters = if (uiState.selectedDistance == SprintDistance.CUSTOM) uiState.customTargetMeters else 0,
                avgPaceSecPerKm = gpsTelemetry.avgPaceSecPerKm,
                topSpeedKmh = gpsTelemetry.topSpeedKmh,
                elevationGainMeters = gpsTelemetry.elevationGainMeters,
                caloriesKcal = gpsTelemetry.caloriesKcal,
                cadenceSpm = gpsTelemetry.cadenceSpm,
                stepsCount = gpsTelemetry.stepsCount,
                isPersonalBest = uiState.lastCompletedIsPersonalBest,
                routePoints = gpsTelemetry.routePoints,
                splits = gpsTelemetry.splits
            )
        }
    }
}

fun buildPromoShareCaption(
    data: HighlightShareData,
    headline: String,
    showCentiseconds: Boolean = true
): String {
    val cleanTitle = headline.trim().ifEmpty { data.defaultHeadline() }
    val pbTag = if (data.isPersonalBest) " [PERSONAL BEST]" else ""
    val timeText = TimeFormatter.formatStopwatch(data.elapsedTimeMs, showCentiseconds)

    return buildString {
        append(cleanTitle)
        append(pbTag)
        append('\n')
        if (data.distance.isGpsTracked && data.effectiveDistanceCm > 0L) {
            append(TimeFormatter.formatKilometers(data.distanceMeters))
            append(" (")
            append(TimeFormatter.formatCentimeterDistance(data.effectiveDistanceCm))
            append(") · ")
            append(timeText)
            if (data.avgPaceSecPerKm > 0) {
                append(" · ")
                append(TimeFormatter.formatPace(data.avgPaceSecPerKm))
                append("/km")
            }
            if (data.elevationGainMeters > 0) {
                append(" · +")
                append(data.elevationGainMeters)
                append("m elev")
            }
        } else {
            append(data.modeBadgeLabel)
            append(" · ")
            append(timeText)
        }
        append("\nTracked free on Android with Athletimer")
        append("\n#Athletimer #RunWithAthletimer #RunningHighlight")
    }
}
