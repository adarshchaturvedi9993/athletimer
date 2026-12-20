package com.luckydev.deltarun.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.map.MapVisualStyle
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.TargetPaceStatus
import com.luckydev.deltarun.ui.components.FullScreenRunMapDialog
import com.luckydev.deltarun.ui.components.ReferenceAmberInk
import com.luckydev.deltarun.ui.components.ReferenceAmberSolid
import com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark
import com.luckydev.deltarun.ui.components.ReferenceCreamPillButton
import com.luckydev.deltarun.ui.components.ReferenceDangerPillButton
import com.luckydev.deltarun.ui.components.ReferenceDangerRed
import com.luckydev.deltarun.ui.components.ReferenceEmeraldBright
import com.luckydev.deltarun.ui.components.ReferenceEmeraldInk
import com.luckydev.deltarun.ui.components.ReferenceInsetBorderDark
import com.luckydev.deltarun.ui.components.ReferenceInsetFillDark
import com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
import com.luckydev.deltarun.ui.components.ReferenceModalCard
import com.luckydev.deltarun.ui.components.ReferencePrimaryPillButton
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.RobotoCondensedFontFamily
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.util.TimeFormatter
import java.util.Locale

@Composable
internal fun LongRunTelemetryDeck(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    showCentiseconds: Boolean,
    animationsEnabled: Boolean,
    @Suppress("UNUSED_PARAMETER") backgroundReadiness: BackgroundReadinessState,
    offlineMapState: OfflineMapUiState,
    onDownloadMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onClearMapCache: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenBackgroundPermissions: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onRequestPermission: () -> Unit,
    mapVisualStyle: MapVisualStyle = MapVisualStyle.AUTO,
    onSelectMapStyle: (MapVisualStyle) -> Unit = {},
    showLiveMapPreview: Boolean = true,
    onStartOrResume: (() -> Unit)? = null,
    onPause: (() -> Unit)? = null,
    onStop: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isPaused = uiState.status == StopwatchStatus.PAUSED
    val isReady = uiState.status == StopwatchStatus.READY
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val isCustomTarget = uiState.selectedDistance == SprintDistance.CUSTOM
    val hasDistanceGoal = isCustomTarget && uiState.customTargetMeters > 0
    val hasTimeOnlyGoal = isCustomTarget && uiState.customTargetMeters <= 0 && uiState.customTargetTimeSeconds > 0
    val isTargetMode = hasDistanceGoal || hasTimeOnlyGoal
    val targetMeters = uiState.customTargetMeters.coerceAtLeast(0)
    val targetCm = targetMeters.toLong() * 100L
    val targetTimeMs = uiState.customTargetTimeSeconds.toLong() * 1000L

    val progressFraction = when {
        hasDistanceGoal && targetCm > 0L ->
            (gpsTelemetry.exactDistanceCm.toFloat() / targetCm.toFloat()).coerceIn(0f, 1f)
        hasTimeOnlyGoal && targetTimeMs > 0L ->
            (uiState.elapsedMs.toFloat() / targetTimeMs.toFloat()).coerceIn(0f, 1f)
        uiState.elapsedMs > 0L ->
            ((uiState.elapsedMs % 60_000L) / 60_000f).coerceAtLeast(0.05f)
        else -> 0f
    }
    val remainingTimeMs = (targetTimeMs - uiState.elapsedMs).coerceAtLeast(0L)
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    val targetRingAccent = when {
        isPaused -> ReferenceAmberSolid
        isCompleted && uiState.targetReached -> ReferenceAmberSolid
        isRunning || isTargetMode -> ReferenceDangerRed
        colors.isDark -> ReferenceDangerRed.copy(alpha = 0.85f)
        else -> colors.accent
    }
    val ringAccent by animateColorAsState(
        targetValue = targetRingAccent,
        animationSpec = tween(if (animationsEnabled) 220 else 0),
        label = "gps_dial_ring_accent"
    )
    val rawSweep = when {
        isCompleted -> 360f
        progressFraction > 0f -> (progressFraction * 360f).coerceIn(10f, 360f)
        else -> 0f
    }
    val animatedSweep by animateFloatAsState(
        targetValue = rawSweep,
        animationSpec = tween(if (animationsEnabled && !isRunning) 240 else 0),
        label = "gps_dial_sweep"
    )

    var showFullScreenMap by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("long_run_telemetry_deck"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Centerpiece Burgundy Dial Card (matches 07_home_long_run_gps & 10_home_target_run)
        ReferenceModalCard(
            shape = RoundedCornerShape(28.dp),
            borderColor = if (colors.isDark) ReferenceModalBorderDark else colors.hairline,
            borderWidth = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Target Run top pill row (TARGET 800M · 3:20 + TARGET REACHED)
                if (isTargetMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val goalText = when {
                            hasDistanceGoal && uiState.customTargetTimeSeconds > 0 -> stringResource(
                                R.string.home_target_pill_format,
                                targetMeters,
                                TimeFormatter.formatDurationCompact(targetTimeMs)
                            )
                            hasDistanceGoal -> stringResource(
                                R.string.home_target_pill_dist_format,
                                targetMeters
                            )
                            else -> stringResource(
                                R.string.distance_custom_time_title,
                                TimeFormatter.formatDurationCompact(targetTimeMs)
                            ).uppercase(Locale.US)
                        }
                        Surface(
                            color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, ReferenceAmberSolid.copy(alpha = 0.78f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TrackChanges,
                                    contentDescription = null,
                                    tint = ReferenceAmberSolid,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = goalText,
                                    style = TextStyle(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.6.sp,
                                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (uiState.targetReached) {
                            Surface(
                                color = ReferenceAmberSolid,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = stringResource(R.string.target_reached_badge).uppercase(Locale.US),
                                    style = TextStyle(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.6.sp,
                                        color = ReferenceAmberInk
                                    ),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Circular Progress Ring Dial
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val dialDiameter = minOf(maxWidth * 0.84f, 240.dp).coerceAtLeast(196.dp)
                    val dialScale = (dialDiameter / 240.dp).coerceIn(0.80f, 1.02f)

                    Box(
                        modifier = Modifier.size(dialDiameter),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val trackRadius = size.minDimension / 2f - 7.dp.toPx()
                            drawCircle(
                                color = if (colors.isDark) {
                                    Color.White.copy(alpha = 0.08f)
                                } else {
                                    colors.hairline.copy(alpha = 0.55f)
                                },
                                radius = trackRadius,
                                center = center,
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                            if (animatedSweep > 0f) {
                                drawArc(
                                    color = ringAccent,
                                    startAngle = -90f,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                                    size = Size(trackRadius * 2f, trackRadius * 2f),
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.home_elapsed_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isPaused) ReferenceAmberSolid else mutedColor,
                                    letterSpacing = 1.4.sp,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isPaused) FontWeight.Bold else FontWeight.Normal
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.testTag("stopwatch_display")
                            ) {
                                Text(
                                    text = TimeFormatter.formatMainDigits(uiState.elapsedMs),
                                    style = TextStyle(
                                        fontFamily = SoraFontFamily,
                                        fontSize = (42f * dialScale).sp,
                                        lineHeight = (46f * dialScale).sp,
                                        letterSpacing = (-0.5).sp,
                                        fontFeatureSettings = "tnum",
                                        color = titleColor
                                    ),
                                    maxLines = 1
                                )
                                if (showCentiseconds) {
                                    Text(
                                        text = TimeFormatter.formatCentiseconds(uiState.elapsedMs),
                                        style = TextStyle(
                                            fontFamily = SoraFontFamily,
                                            fontSize = (22f * dialScale).sp,
                                            lineHeight = (26f * dialScale).sp,
                                            fontFeatureSettings = "tnum",
                                            color = titleColor.copy(alpha = 0.88f)
                                        ),
                                        maxLines = 1,
                                        modifier = Modifier.padding(bottom = (4f * dialScale).dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Inner Pill: "400M / 800M" (Target Run) or "5.42 KM · 5:44 /KM" (Long Run)
                            val innerPillText = if (hasDistanceGoal) {
                                "${gpsTelemetry.exactMeters}M / ${targetMeters}M"
                            } else {
                                val distKm = String.format(Locale.US, "%.2f KM", gpsTelemetry.exactDistanceCm / 100_000.0)
                                val paceVal = gpsTelemetry.avgPaceSecPerKm.takeIf { it > 0 }
                                    ?.let { "${TimeFormatter.formatPace(it)} /KM" }
                                    ?: "--:-- /KM"
                                "$distKm · $paceVal"
                            }
                            Surface(
                                color = if (colors.isDark) Color.White.copy(alpha = 0.06f) else colors.surfaceSubtle,
                                shape = CircleShape,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (colors.isDark) Color.White.copy(alpha = 0.12f) else colors.hairline
                                ),
                                modifier = Modifier
                                    .testTag("gps_exact_meters_readout")
                                    .semantics {
                                        contentDescription = TimeFormatter.formatCentimeterDistance(gpsTelemetry.exactDistanceCm)
                                    }
                            ) {
                                Text(
                                    text = innerPillText,
                                    style = TextStyle(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.5.sp,
                                        fontFeatureSettings = "tnum",
                                        color = mutedColor
                                    ),
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                        .testTag("gps_exact_cm_readout"),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Target Run Pace Status Bar + 3-Col Inset Metric Tiles
                if (isTargetMode) {
                    TargetPaceStatusBar(
                        targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                        paceStatus = uiState.targetPaceStatus,
                        currentPaceSecPerKm = gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 }
                            ?: gpsTelemetry.avgPaceSecPerKm
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val distanceVal = String.format(Locale.US, "%.2f KM", gpsTelemetry.exactDistanceCm / 100_000.0)
                        val targetPaceVal = if (uiState.targetPaceSecPerKm > 0) {
                            "${TimeFormatter.formatPace(uiState.targetPaceSecPerKm)} /KM"
                        } else {
                            "--:-- /KM"
                        }
                        val remainingVal = when {
                            hasTimeOnlyGoal || uiState.customTargetTimeSeconds > 0 ->
                                TimeFormatter.formatDurationCompact(remainingTimeMs)
                            hasDistanceGoal -> {
                                val remM = (targetMeters - gpsTelemetry.exactMeters).coerceAtLeast(0)
                                "${remM} M"
                            }
                            else -> "--"
                        }
                        TargetInsetTile(
                            label = stringResource(R.string.home_distance_col),
                            value = distanceVal,
                            valueColor = titleColor,
                            modifier = Modifier.weight(1f)
                        )
                        TargetInsetTile(
                            label = stringResource(R.string.home_target_pace_col),
                            value = targetPaceVal,
                            valueColor = titleColor,
                            modifier = Modifier.weight(1f)
                        )
                        TargetInsetTile(
                            label = stringResource(R.string.home_remaining_col),
                            value = remainingVal,
                            valueColor = ReferenceAmberSolid,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Embedded Card Controls: START (Ready) / PAUSE+STOP (Running) / RESUME+STOP (Paused)
                when {
                    isReady && onStartOrResume != null -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.action_start),
                                onClick = onStartOrResume,
                                leadingIcon = Icons.Filled.PlayArrow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("start_button")
                            )
                            Text(
                                text = stringResource(R.string.home_gps_fusion_hint),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = mutedColor,
                                    letterSpacing = 0.9.sp,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                    isRunning && onPause != null && onStop != null -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReferenceCreamPillButton(
                                text = stringResource(R.string.action_pause),
                                onClick = onPause,
                                leadingIcon = Icons.Filled.Pause,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("pause_button")
                            )
                            ReferenceDangerPillButton(
                                text = stringResource(R.string.action_stop),
                                onClick = onStop,
                                leadingIcon = Icons.Filled.Stop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("stop_button")
                            )
                        }
                    }
                    isPaused && onStartOrResume != null && onStop != null -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.action_resume),
                                onClick = onStartOrResume,
                                leadingIcon = Icons.Filled.PlayArrow,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("resume_button")
                            )
                            ReferenceDangerPillButton(
                                text = stringResource(R.string.action_stop),
                                onClick = onStop,
                                leadingIcon = Icons.Filled.Stop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("stop_button")
                            )
                        }
                    }
                }
            }
        }

        // Long Run GPS Mode: 2x3 Metric Tiles + Full-Width Calories Bar + Live Terrain Map
        if (!isTargetMode) {
            HomeTelemetryMetricsCard(
                uiState = uiState,
                gpsTelemetry = gpsTelemetry,
                showCentiseconds = showCentiseconds,
                isRunning = isRunning
            )
        }

        if (showLiveMapPreview && !isTargetMode) {
            HomeLiveMapCard(
                gpsTelemetry = gpsTelemetry,
                isRunning = isRunning,
                animationsEnabled = animationsEnabled,
                offlineMapState = offlineMapState,
                mapVisualStyle = mapVisualStyle,
                onDownloadMap = onDownloadMap,
                onCancelMapDownload = onCancelMapDownload,
                onExpandMap = { showFullScreenMap = true }
            )
        }
    }

    if (showFullScreenMap) {
        FullScreenRunMapDialog(
            points = gpsTelemetry.routePoints,
            currentLat = gpsTelemetry.currentLatitude,
            currentLon = gpsTelemetry.currentLongitude,
            currentBearingDeg = gpsTelemetry.currentBearingDeg,
            exactDistanceCm = gpsTelemetry.exactDistanceCm,
            avgPaceSecPerKm = gpsTelemetry.avgPaceSecPerKm,
            isActive = isRunning,
            animationsEnabled = animationsEnabled,
            mapState = offlineMapState,
            initialVisualStyle = mapVisualStyle,
            onVisualStyleSelected = onSelectMapStyle,
            onDownloadMap = onDownloadMap,
            onCancelDownload = onCancelMapDownload,
            onDismiss = { showFullScreenMap = false }
        )
    }
}

@Composable
private fun TargetInsetTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    Surface(
        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = mutedColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    fontFeatureSettings = "tnum",
                    color = valueColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TargetPaceStatusBar(
    targetPaceSecPerKm: Int,
    paceStatus: TargetPaceStatus,
    currentPaceSecPerKm: Int
) {
    val (statusLabel, bgColor, inkColor) = when (paceStatus) {
        TargetPaceStatus.AHEAD -> Triple(
            stringResource(R.string.hud_ahead_of_pace),
            ReferenceEmeraldBright,
            ReferenceEmeraldInk
        )
        TargetPaceStatus.ON_PACE -> Triple(
            stringResource(R.string.hud_on_target_pace),
            ReferenceEmeraldBright,
            ReferenceEmeraldInk
        )
        TargetPaceStatus.SLOWER -> Triple(
            stringResource(R.string.hud_behind_pace),
            ReferenceDangerRed,
            Color.White
        )
        TargetPaceStatus.NONE -> Triple(
            stringResource(R.string.hud_on_target_pace),
            ReferenceEmeraldBright,
            ReferenceEmeraldInk
        )
    }
    val rightPace = when {
        currentPaceSecPerKm > 0 -> "${TimeFormatter.formatPace(currentPaceSecPerKm)} /KM"
        targetPaceSecPerKm > 0 -> "${TimeFormatter.formatPace(targetPaceSecPerKm)} /KM"
        else -> "--:-- /KM"
    }

    Surface(
        color = bgColor,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_target_pace_status_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(inkColor)
                )
                Text(
                    text = statusLabel,
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.7.sp,
                        color = inkColor
                    ),
                    maxLines = 1
                )
            }
            Text(
                text = rightPace,
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                    color = inkColor
                ),
                maxLines = 1
            )
        }
    }
}
