package com.luckydev.deltarun.share

import android.content.Context
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.RunSplit
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.util.TimeFormatter

enum class HighlightTemplateStyle(
    val id: String,
    val displayName: String,
    val isTransparent: Boolean,
    val isFeaturedNew: Boolean = false,
    val isFree: Boolean = false
) {
    LIGHT_MAP_POSTER("light_map_poster", "Map Card", isTransparent = false, isFree = true),
    DARK_FRAME_INSET_MAP("dark_frame_inset", "Poster Frame", isTransparent = false, isFree = true),
    STICKER_HUD_3COL("sticker_hud_3col", "3-Stat HUD", isTransparent = true, isFree = true),
    STICKER_HUD_6COL("sticker_hud_6col", "6-Stat HUD", isTransparent = true, isFree = true),
    START_TIME_PILL("start_time_pill", "Start Time", isTransparent = true, isFeaturedNew = true, isFree = true),
    LOCATION_BADGE("location_badge", "Location Tag", isTransparent = true, isFeaturedNew = true, isFree = true),
    STAMP_TICKET("stamp_ticket", "Run Stamp", isTransparent = true),
    VERTICAL_ROUTE_EDGE("vertical_route_edge", "Route Edge", isTransparent = true),
    VERTICAL_EDGE_CLEAN("vertical_edge_clean", "Clean Edge", isTransparent = true),
    ROUTE_DOTTED_RECEIPT("route_dotted_receipt", "Route Receipt", isTransparent = true),
    RECEIPT_CLEAN("receipt_clean", "Stat Receipt", isTransparent = true),
    CENTER_STACK_OVER_ROUTE("center_stack_route", "Overlay Stack", isTransparent = true),
    VERTICAL_STACK_PURE("vertical_stack_pure", "Vertical Stack", isTransparent = true),
    CAPSULE_CLUSTER("capsule_cluster", "Pill Collage", isTransparent = true),
    KM_SPLITS_BARS("km_splits_bars", "KM Splits", isTransparent = true),
    HERO_TRIO_MINI_ROUTE("hero_trio_mini", "Hero Trio", isTransparent = true),
    ROUTE_TRIO_SHOE("route_trio_shoe", "Route Trio", isTransparent = true),
    MINIMAL_ROUTE_MARK("minimal_route_mark", "Pure Route", isTransparent = true),
    SATELLITE_FLYOVER_POSTER("map_flyover", "Map 3D", isTransparent = false),
    LIGHT_MAP_MINIMAL_REPLAY("light_map_replay", "Minimal Map", isTransparent = false);

    companion object {
        val freeTemplates: List<HighlightTemplateStyle>
            get() = entries.filter { it.isFree }

        val proTemplates: List<HighlightTemplateStyle>
            get() = entries.filter { !it.isFree }

        fun isTemplateUnlocked(
            style: HighlightTemplateStyle,
            unlockedTemplateIds: Set<String>
        ): Boolean = style.isFree || unlockedTemplateIds.contains(style.id)
    }
}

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
    val showPromoFooter: Boolean = true,
    val templateStyle: HighlightTemplateStyle? = null,
    val locationTitle: String = "",
    val locationSubtitle: String = ""
) {
    val isEffectivelyTransparent: Boolean
        get() = templateStyle?.isTransparent ?: (theme == HighlightCardTheme.TRANSPARENT_STICKER)
}

data class HighlightShareData(
    val sessionId: Long = 0L,
    val distance: SprintDistance,
    val elapsedTimeMs: Long,
    val timestampMs: Long,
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
            distance == SprintDistance.CUSTOM && targetTimeSeconds > 0 ->
                "TARGET ${TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)}"
            else -> distance.title
        }

    fun modeBadgeLabel(context: Context): String = when (distance) {
        SprintDistance.D100M -> context.getString(R.string.distance_100m_title)
        SprintDistance.D200M -> context.getString(R.string.distance_200m_title)
        SprintDistance.D400M -> context.getString(R.string.distance_400m_title)
        SprintDistance.CUSTOM -> when {
            targetMeters > 0 -> context.getString(R.string.distance_target_upper_format, targetMeters)
            targetTimeSeconds > 0 -> context.getString(
                R.string.distance_custom_time_title,
                TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)
            )
            else -> context.getString(R.string.distance_custom)
        }
        SprintDistance.LONG_RUN -> context.getString(R.string.distance_long_run_title)
    }

    fun defaultHeadline(): String = when {
        isPersonalBest -> "NEW PERSONAL BEST"
        distance == SprintDistance.LONG_RUN && effectiveDistanceCm >= 1_000_000L -> "10K+ ENDURANCE PUSH"
        distance == SprintDistance.LONG_RUN && effectiveDistanceCm >= 500_000L -> "5K+ ROAD SESSION"
        distance == SprintDistance.LONG_RUN -> "OUTDOOR GPS RUN"
        distance == SprintDistance.CUSTOM && targetMeters > 0 -> "TARGET ${targetMeters}M PUSH"
        distance == SprintDistance.CUSTOM && targetTimeSeconds > 0 ->
            "TIMED ${TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)} PUSH"
        distance == SprintDistance.CUSTOM -> "TARGET RUN"
        else -> "${distance.code} TRACK SPRINT"
    }

    fun defaultHeadline(context: Context): String = when {
        isPersonalBest -> context.getString(R.string.share_img_headline_new_pb)
        distance == SprintDistance.LONG_RUN && effectiveDistanceCm >= 1_000_000L ->
            context.getString(R.string.share_img_headline_10k_push)
        distance == SprintDistance.LONG_RUN && effectiveDistanceCm >= 500_000L ->
            context.getString(R.string.share_img_headline_5k_session)
        distance == SprintDistance.LONG_RUN ->
            context.getString(R.string.share_img_headline_outdoor_gps)
        distance == SprintDistance.CUSTOM && targetMeters > 0 ->
            context.getString(R.string.share_img_headline_target_push_format, targetMeters)
        distance == SprintDistance.CUSTOM ->
            context.getString(R.string.custom_run_screen_title)
        else -> context.getString(R.string.share_img_headline_track_sprint_upper_format, distance.code)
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
                targetTimeSeconds = session.targetTimeSeconds,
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
                targetTimeSeconds = if (uiState.selectedDistance == SprintDistance.CUSTOM) uiState.customTargetTimeSeconds else 0,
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
        append("\nTracked free on Android with DeltaRun")
        append("\n#DeltaRun #RunWithDeltaRun #RunningHighlight")
    }
}
