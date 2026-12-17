package com.luckydev.deltarun.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
import com.luckydev.deltarun.ui.components.RealisticRunnerCanvas
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
import kotlin.math.roundToInt
import kotlin.math.roundToLong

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
    onRequestPermission: () -> Unit,
    mapVisualStyle: MapVisualStyle = MapVisualStyle.AUTO,
    onSelectMapStyle: (MapVisualStyle) -> Unit = {},
    showLiveMapPreview: Boolean = true
) {
    val colors = LocalDeltaRunColors.current
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val isCustomTarget = uiState.selectedDistance == SprintDistance.CUSTOM
    val hasDistanceGoal = isCustomTarget && uiState.customTargetMeters > 0
    val hasTimeOnlyGoal = isCustomTarget && uiState.customTargetMeters <= 0 && uiState.customTargetTimeSeconds > 0
    val targetMeters = uiState.customTargetMeters.coerceAtLeast(0)
    val targetCm = targetMeters.toLong() * 100L
    val targetTimeMs = uiState.customTargetTimeSeconds.toLong() * 1000L
    val progressFraction = when {
        hasDistanceGoal && targetCm > 0L ->
            (gpsTelemetry.exactDistanceCm.toFloat() / targetCm.toFloat()).coerceIn(0f, 1f)
        hasTimeOnlyGoal && targetTimeMs > 0L ->
            (uiState.elapsedMs.toFloat() / targetTimeMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val remainingCm = (targetCm - gpsTelemetry.exactDistanceCm).coerceAtLeast(0L)
    val remainingTimeMs = (targetTimeMs - uiState.elapsedMs).coerceAtLeast(0L)
    var showFullScreenMap by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("long_run_telemetry_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        com.luckydev.deltarun.ui.components.GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            elevated = true,
            highlighted = isRunning,
            tintOverlay = if (isRunning) colors.brandAccent.copy(alpha = 0.08f) else androidx.compose.ui.graphics.Color.Transparent
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            hasDistanceGoal ->
                                stringResource(R.string.distance_target_upper_format, targetMeters)
                            hasTimeOnlyGoal ->
                                stringResource(
                                    R.string.distance_custom_time_title,
                                    TimeFormatter.formatDurationCompact(targetTimeMs)
                                )
                            else -> stringResource(R.string.gps_distance_label)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )

                    GpsSignalChip(
                        gpsTelemetry = gpsTelemetry,
                        onRequestPermission = onRequestPermission
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("gps_exact_meters_readout")
                ) {
                    Text(
                        text = TimeFormatter.formatMetersIntegerPart(gpsTelemetry.exactDistanceCm),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 62.sp,
                            lineHeight = 62.sp,
                            letterSpacing = 1.6.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        )
                    )
                    Column(
                        modifier = Modifier.padding(bottom = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = TimeFormatter.formatRemainderCm(gpsTelemetry.exactDistanceCm),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 24.sp,
                                lineHeight = 24.sp,
                                letterSpacing = 1.sp,
                                fontFeatureSettings = "tnum",
                                color = colors.accent
                            ),
                            modifier = Modifier.testTag("gps_exact_cm_readout")
                        )
                        Text(
                            text = TimeFormatter.formatKilometers(gpsTelemetry.exactMeters),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier.size(width = 50.dp, height = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RealisticRunnerCanvas(
                            isRunning = isRunning,
                            isAutoPaused = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity,
                            speedMps = gpsTelemetry.currentSpeedMps,
                            cadenceSpm = gpsTelemetry.cadenceSpm,
                            animationsEnabled = animationsEnabled,
                            accentColor = colors.accent,
                            secondaryColor = colors.secondaryAccent,
                            guideColor = colors.hairline,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (hasDistanceGoal || hasTimeOnlyGoal) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    uiState.targetReached -> stringResource(R.string.target_reached_badge)
                                    hasDistanceGoal -> stringResource(
                                        R.string.distance_remaining_format,
                                        TimeFormatter.formatCentimeterDistance(remainingCm)
                                    )
                                    else -> stringResource(
                                        R.string.target_time_remaining_format,
                                        TimeFormatter.formatDurationCompact(remainingTimeMs)
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (uiState.targetReached) colors.accent else colors.secondaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = stringResource(R.string.percent_format, (progressFraction * 100f).roundToInt()),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = colors.accent,
                            trackColor = colors.surfaceSubtle
                        )

                        if (hasDistanceGoal && uiState.customTargetTimeSeconds > 0 && uiState.targetPaceSecPerKm > 0) {
                            val activePaceSecPerKm = gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 }
                                ?: gpsTelemetry.avgPaceSecPerKm
                            val projectedFinishMs = if (!uiState.targetReached && remainingCm > 0L && activePaceSecPerKm > 0) {
                                uiState.elapsedMs + ((remainingCm / 100_000.0) * activePaceSecPerKm * 1000.0).roundToLong()
                            } else {
                                0L
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            TargetPaceStatusBar(
                                targetTimeSeconds = uiState.customTargetTimeSeconds,
                                targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                                paceStatus = uiState.targetPaceStatus,
                                paceDeltaSecPerKm = uiState.paceDeltaSecPerKm,
                                projectedFinishMs = projectedFinishMs
                            )
                        }
                    }
                }

                StatusPill(
                    status = uiState.status,
                    isPersonalBest = isCompleted && uiState.lastCompletedIsPersonalBest,
                    animationsEnabled = animationsEnabled
                )
            }
        }

        HomeTelemetryMetricsCard(
            uiState = uiState,
            gpsTelemetry = gpsTelemetry,
            showCentiseconds = showCentiseconds,
            isRunning = isRunning
        )

        if (showLiveMapPreview) {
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
private fun GpsSignalChip(
    gpsTelemetry: GpsRunTelemetry,
    onRequestPermission: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val accuracy = gpsTelemetry.accuracyMeters?.roundToInt()

    val (text, tint) = when {
        !gpsTelemetry.hasPermission -> stringResource(R.string.gps_grant_permission) to colors.danger
        gpsTelemetry.hasFix && accuracy != null ->
            stringResource(R.string.gps_signal_ready, accuracy) to colors.success
        else -> stringResource(R.string.gps_signal_searching) to colors.warning
    }

    Surface(
        color = tint.copy(alpha = if (colors.isDark) 0.13f else 0.10f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !gpsTelemetry.hasPermission, onClick = onRequestPermission)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.GpsFixed,
                contentDescription = text,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (!colors.isDark && tint != colors.danger) colors.primaryText else tint,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                )
            )
        }
    }
}

@Composable
private fun TargetPaceStatusBar(
    targetTimeSeconds: Int,
    targetPaceSecPerKm: Int,
    paceStatus: TargetPaceStatus,
    paceDeltaSecPerKm: Int,
    projectedFinishMs: Long = 0L
) {
    val colors = LocalDeltaRunColors.current
    val (statusLabel, badgeColor) = when (paceStatus) {
        TargetPaceStatus.AHEAD -> stringResource(R.string.pace_status_ahead) to colors.success
        TargetPaceStatus.ON_PACE -> stringResource(R.string.pace_status_on_pace) to colors.accent
        TargetPaceStatus.SLOWER -> stringResource(R.string.pace_status_slower) to colors.danger
        TargetPaceStatus.NONE -> stringResource(
            R.string.target_goal_status_format,
            TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)
        ) to colors.secondaryAccent
    }
    val deltaText = when (paceStatus) {
        TargetPaceStatus.AHEAD -> stringResource(R.string.delta_seconds_per_km_format, paceDeltaSecPerKm)
        TargetPaceStatus.ON_PACE -> if (paceDeltaSecPerKm <= 0) {
            stringResource(R.string.delta_seconds_per_km_format, paceDeltaSecPerKm)
        } else {
            stringResource(R.string.delta_seconds_per_km_plus_format, paceDeltaSecPerKm)
        }
        TargetPaceStatus.SLOWER -> stringResource(R.string.delta_seconds_per_km_plus_format, paceDeltaSecPerKm)
        TargetPaceStatus.NONE -> stringResource(
            R.string.pace_per_km_spaced_format,
            TimeFormatter.formatPace(targetPaceSecPerKm)
        )
    }
    val goalDeltaText = stringResource(
        R.string.target_goal_delta_format,
        TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L),
        deltaText
    )
    val rightSummary = if (projectedFinishMs > 0L) {
        "$goalDeltaText · ${stringResource(R.string.target_eta_format, TimeFormatter.formatDurationCompact(projectedFinishMs))}"
    } else {
        goalDeltaText
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_target_pace_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = badgeColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (!colors.isDark && badgeColor != colors.danger) colors.primaryText else badgeColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp
                ),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
        Text(
            text = rightSummary,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.secondaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp
            )
        )
    }
}
