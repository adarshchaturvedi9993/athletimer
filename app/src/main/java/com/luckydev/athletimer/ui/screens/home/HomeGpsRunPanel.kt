package com.luckydev.athletimer.ui.screens.home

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
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.map.MapVisualStyle
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.TargetPaceStatus
import com.luckydev.athletimer.ui.components.FullScreenRunMapDialog
import com.luckydev.athletimer.ui.components.RealisticRunnerCanvas
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import kotlin.math.roundToInt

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
    onSelectMapStyle: (MapVisualStyle) -> Unit = {}
) {
    val colors = LocalAthletimerColors.current
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val isCustomTarget = uiState.selectedDistance == SprintDistance.CUSTOM
    val targetMeters = uiState.customTargetMeters.coerceAtLeast(1)
    val targetCm = targetMeters.toLong() * 100L
    val progressFraction = if (isCustomTarget && targetCm > 0L) {
        (gpsTelemetry.exactDistanceCm.toFloat() / targetCm.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingCm = (targetCm - gpsTelemetry.exactDistanceCm).coerceAtLeast(0L)
    var showFullScreenMap by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("long_run_telemetry_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.cardBackground,
            border = BorderStroke(
                width = if (isRunning) 1.5.dp else 1.dp,
                color = if (isRunning) colors.accent.copy(alpha = 0.65f) else colors.divider
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCustomTarget) {
                            stringResource(R.string.distance_target_upper_format, targetMeters)
                        } else {
                            stringResource(R.string.gps_distance_label)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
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
                            letterSpacing = 1.8.sp,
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
                            guideColor = colors.divider,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (isCustomTarget) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.targetReached) {
                                    stringResource(R.string.target_reached_badge)
                                } else {
                                    stringResource(
                                        R.string.distance_remaining_format,
                                        TimeFormatter.formatCentimeterDistance(remainingCm)
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (uiState.targetReached) colors.accent else colors.secondaryText,
                                    fontWeight = FontWeight.Bold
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
                            trackColor = colors.divider
                        )

                        if (uiState.customTargetTimeSeconds > 0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            TargetPaceStatusBar(
                                targetTimeSeconds = uiState.customTargetTimeSeconds,
                                targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                                paceStatus = uiState.targetPaceStatus,
                                paceDeltaSecPerKm = uiState.paceDeltaSecPerKm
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
    val colors = LocalAthletimerColors.current
    val accuracy = gpsTelemetry.accuracyMeters?.roundToInt()

    val (text, tint) = when {
        !gpsTelemetry.hasPermission -> stringResource(R.string.gps_grant_permission) to colors.danger
        gpsTelemetry.hasFix && accuracy != null ->
            stringResource(R.string.gps_signal_ready, accuracy) to colors.accent
        else -> stringResource(R.string.gps_signal_searching) to colors.secondaryAccent
    }

    Surface(
        color = colors.secondaryBackground,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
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
                    color = tint,
                    fontWeight = FontWeight.Bold,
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
    paceDeltaSecPerKm: Int
) {
    val colors = LocalAthletimerColors.current
    val (statusLabel, badgeColor) = when (paceStatus) {
        TargetPaceStatus.AHEAD -> stringResource(R.string.pace_status_ahead) to colors.accent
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_target_pace_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = badgeColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
        ) {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (badgeColor == colors.accent && !colors.isDark) colors.primaryText else badgeColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                ),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
        Text(
            text = stringResource(
                R.string.target_goal_delta_format,
                TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L),
                deltaText
            ),
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.secondaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp
            )
        )
    }
}
