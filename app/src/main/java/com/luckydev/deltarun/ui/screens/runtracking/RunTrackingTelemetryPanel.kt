package com.luckydev.deltarun.ui.screens.runtracking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.RealisticRunnerCanvas
import com.luckydev.deltarun.ui.theme.DeltaRunAmberGold
import com.luckydev.deltarun.ui.theme.DeltaRunTrackAccent
import com.luckydev.deltarun.ui.theme.EmeraldSuccess
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.RunHudButtonBorder
import com.luckydev.deltarun.ui.theme.RunHudButtonDark
import com.luckydev.deltarun.ui.theme.RunHudGpsOffBg
import com.luckydev.deltarun.ui.theme.RunHudGpsOffText
import com.luckydev.deltarun.ui.theme.RunHudGpsReadyBg
import com.luckydev.deltarun.ui.theme.RunHudGpsReadyText
import com.luckydev.deltarun.ui.theme.RunHudGpsSearchingBg
import com.luckydev.deltarun.ui.theme.RunHudGpsSearchingText
import com.luckydev.deltarun.ui.theme.RunHudPanelDark
import com.luckydev.deltarun.ui.theme.RunHudSubText
import com.luckydev.deltarun.util.TimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
internal fun RunTrackingDockedTelemetryPanel(
    tagPrefix: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    targetMeters: Int?,
    targetTimeSecondsGoal: Int? = null,
    progressFraction: Float,
    remainingCm: Long,
    isRunning: Boolean,
    isCompleted: Boolean,
    isLocked: Boolean,
    livePulse: Float,
    dotScale: Float,
    metricsExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onEditTargetClick: (() -> Unit)?
) {
    val accuracy = gpsTelemetry.accuracyMeters?.roundToInt()
    val (gpsBg, gpsFg, gpsLabel) = when {
        !gpsTelemetry.hasPermission -> Triple(
            RunHudGpsOffBg,
            RunHudGpsOffText,
            stringResource(R.string.run_hud_gps_disabled)
        )
        gpsTelemetry.hasFix && accuracy != null -> Triple(
            RunHudGpsReadyBg,
            RunHudGpsReadyText,
            "${stringResource(R.string.run_hud_gps_acquired)} · ±${accuracy}m"
        )
        gpsTelemetry.hasFix -> Triple(
            RunHudGpsReadyBg,
            RunHudGpsReadyText,
            stringResource(R.string.run_hud_gps_acquired)
        )
        else -> Triple(
            RunHudGpsSearchingBg,
            RunHudGpsSearchingText,
            stringResource(R.string.run_hud_gps_acquiring)
        )
    }

    val isAutoPaused = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity
    val statusLabel = when {
        isAutoPaused -> stringResource(R.string.status_auto_paused)
        uiState.status == StopwatchStatus.READY -> stringResource(R.string.status_ready)
        uiState.status == StopwatchStatus.RUNNING -> stringResource(R.string.status_running)
        uiState.status == StopwatchStatus.PAUSED -> stringResource(R.string.status_paused)
        else -> stringResource(R.string.status_completed)
    }

    val panelBorderBrush = if (isRunning) {
        Brush.linearGradient(
            listOf(
                DeltaRunTrackAccent.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.28f),
                DeltaRunTrackAccent.copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                RunHudButtonBorder
            )
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = RunHudPanelDark.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isRunning) 1.15.dp else 0.85.dp,
            brush = panelBorderBrush
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Colored GPS Readiness Strip + Expand Metrics Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gpsBg)
                    .clickable(enabled = !gpsTelemetry.hasPermission, onClick = onRequestLocationPermission)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GpsFixed,
                        contentDescription = gpsLabel,
                        tint = gpsFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = gpsLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = gpsFg,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .scale(dotScale)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isRunning -> DeltaRunTrackAccent.copy(alpha = livePulse)
                                            isAutoPaused -> DeltaRunAmberGold
                                            else -> EmeraldSuccess
                                        }
                                    )
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }

                    if (isCompleted && uiState.lastCompletedIsPersonalBest) {
                        Surface(
                            color = DeltaRunTrackAccent,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = stringResource(R.string.badge_pb_short),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onToggleExpanded)
                            .testTag("${tagPrefix}_expand_metrics_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (metricsExpanded) Icons.Filled.UnfoldLess else Icons.Filled.UnfoldMore,
                            contentDescription = stringResource(
                                if (metricsExpanded) R.string.run_hud_collapse_metrics_desc
                                else R.string.run_hud_expand_metrics_desc
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            val hasTimeOnlyTarget = targetMeters == null && targetTimeSecondsGoal != null && targetTimeSecondsGoal > 0
            val remainingTimeMs = if (hasTimeOnlyTarget) {
                (targetTimeSecondsGoal.toLong() * 1000L - uiState.elapsedMs).coerceAtLeast(0L)
            } else {
                0L
            }
            if (targetMeters != null || hasTimeOnlyTarget) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = DeltaRunTrackAccent,
                        trackColor = RunHudButtonBorder
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                uiState.targetReached -> stringResource(R.string.target_reached_badge)
                                targetMeters != null -> stringResource(
                                    R.string.distance_remaining_format,
                                    TimeFormatter.formatCentimeterDistance(remainingCm)
                                )
                                else -> stringResource(
                                    R.string.target_time_remaining_format,
                                    TimeFormatter.formatDurationCompact(remainingTimeMs)
                                )
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (uiState.targetReached) EmeraldSuccess else RunHudSubText,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            )
                        )
                        val activePaceSecPerKm = gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 }
                            ?: gpsTelemetry.avgPaceSecPerKm
                        val projectedFinishMs = if (
                            targetMeters != null && !uiState.targetReached && remainingCm > 0L && activePaceSecPerKm > 0
                        ) {
                            uiState.elapsedMs + ((remainingCm / 100_000.0) * activePaceSecPerKm * 1000.0).roundToLong()
                        } else {
                            0L
                        }
                        val percentText = stringResource(R.string.percent_format, (progressFraction * 100f).roundToInt())
                        val rightTargetMeta = if (projectedFinishMs > 0L) {
                            "${stringResource(R.string.target_eta_format, TimeFormatter.formatDurationCompact(projectedFinishMs))} · $percentText"
                        } else {
                            percentText
                        }
                        Text(
                            text = rightTargetMeta,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = DeltaRunTrackAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                        )
                    }
                }
            }

            // 3-Column Primary Readout Row (Time | Avg Pace | Distance)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimaryHudColumn(
                    value = TimeFormatter.formatStopwatch(uiState.elapsedMs, settings.showCentiseconds),
                    label = stringResource(R.string.run_hud_time_col),
                    highlight = isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_duration_readout")
                )
                VerticalDivider(
                    modifier = Modifier.height(34.dp),
                    thickness = 0.5.dp,
                    color = RunHudButtonBorder
                )
                PrimaryHudColumn(
                    value = TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm),
                    label = stringResource(R.string.run_hud_avg_pace_col),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier.height(34.dp),
                    thickness = 0.5.dp,
                    color = RunHudButtonBorder
                )
                val distDisplay = if (gpsTelemetry.exactMeters >= 1000) {
                    String.format(Locale.US, "%.2f", gpsTelemetry.exactDistanceCm / 100_000.0)
                } else {
                    "${gpsTelemetry.exactMeters}"
                }
                val distLabel = if (gpsTelemetry.exactMeters >= 1000) {
                    stringResource(R.string.run_hud_distance_km_col)
                } else if (targetMeters != null) {
                    "${stringResource(R.string.run_hud_distance_m_col)} / $targetMeters"
                } else {
                    stringResource(R.string.run_hud_distance_m_col)
                }
                PrimaryHudColumn(
                    value = distDisplay,
                    label = distLabel,
                    highlight = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_distance_readout")
                )
            }

            AnimatedVisibility(
                visible = metricsExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (targetMeters != null && onEditTargetClick != null) {
                        UnifiedPaceHapticCoachCard(
                            targetTimeSeconds = uiState.customTargetTimeSeconds,
                            targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                            paceStatus = uiState.targetPaceStatus,
                            paceDeltaSecPerKm = uiState.paceDeltaSecPerKm,
                            currentPaceSecPerKm = gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 }
                                ?: gpsTelemetry.avgPaceSecPerKm,
                            isLocked = isLocked,
                            isCompactScreen = true,
                            onEditGoal = onEditTargetClick
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RunHudButtonDark)
                                .testTag("${tagPrefix}_live_runner_avatar"),
                            contentAlignment = Alignment.Center
                        ) {
                            RealisticRunnerCanvas(
                                isRunning = isRunning,
                                isAutoPaused = isAutoPaused,
                                speedMps = gpsTelemetry.currentSpeedMps,
                                cadenceSpm = gpsTelemetry.cadenceSpm,
                                animationsEnabled = settings.animationsEnabled,
                                accentColor = DeltaRunTrackAccent,
                                secondaryColor = DeltaRunAmberGold,
                                guideColor = RunHudButtonBorder,
                                modifier = Modifier.padding(2.dp)
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            UnifiedCleanMetricsStrip(
                                gpsTelemetry = gpsTelemetry,
                                isCompactScreen = true,
                                statTileValueSp = 17.sp
                            )
                        }
                    }

                    if (gpsTelemetry.splits.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            gpsTelemetry.splits.forEach { split ->
                                Surface(
                                    color = RunHudButtonDark,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.split_chip_format,
                                            split.distanceMeters,
                                            TimeFormatter.formatPace(split.paceSecPerKm)
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontFeatureSettings = "tnum",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryHudColumn(
    value: String,
    label: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                letterSpacing = (-0.5).sp,
                fontFeatureSettings = "tnum",
                color = if (highlight) DeltaRunTrackAccent else Color.White
            )
        )
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(
                color = RunHudSubText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
