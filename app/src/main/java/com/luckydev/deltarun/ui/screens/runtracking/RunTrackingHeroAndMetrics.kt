package com.luckydev.deltarun.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.TargetPaceStatus
import com.luckydev.deltarun.ui.components.RealisticRunnerCanvas
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
import kotlin.math.roundToInt

@Composable
internal fun RunTrackingHeroCard(
    tagPrefix: String,
    distanceHeaderLabel: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    targetMeters: Int?,
    progressFraction: Float,
    remainingCm: Long,
    isRunning: Boolean,
    isCompleted: Boolean,
    livePulse: Float,
    dotScale: Float,
    primaryContentColor: Color,
    isCompactScreen: Boolean,
    heroMetersSp: TextUnit,
    heroCmSp: TextUnit,
    durationSp: TextUnit
) {
    val colors = LocalDeltaRunColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.glassFillElevated,
        shadowElevation = if (colors.isDark) 0.dp else 4.dp,
        border = BorderStroke(
            width = if (isRunning) 1.15.dp else 0.85.dp,
            brush = when {
                targetMeters != null && uiState.targetPaceStatus == TargetPaceStatus.SLOWER && isRunning ->
                    com.luckydev.deltarun.ui.components.rememberGlassBorderBrush(
                        highlighted = true,
                        accentColor = colors.danger
                    )
                isRunning ->
                    com.luckydev.deltarun.ui.components.rememberGlassBorderBrush(
                        highlighted = true,
                        accentColor = colors.accent.copy(alpha = if (settings.animationsEnabled) 0.45f + livePulse * 0.45f else 0.8f)
                    )
                else -> com.luckydev.deltarun.ui.components.rememberGlassBorderBrush()
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompactScreen) 14.dp else 18.dp,
                    vertical = if (isCompactScreen) 12.dp else 14.dp
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = distanceHeaderLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isAutoPaused = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity
                    val statusLabel = when {
                        isAutoPaused -> stringResource(R.string.status_auto_paused)
                        uiState.status == StopwatchStatus.READY -> stringResource(R.string.status_ready)
                        uiState.status == StopwatchStatus.RUNNING -> stringResource(R.string.status_running)
                        uiState.status == StopwatchStatus.PAUSED -> stringResource(R.string.status_paused)
                        else -> stringResource(R.string.status_completed)
                    }
                    Surface(
                        color = when {
                            isAutoPaused -> colors.secondaryAccent.copy(alpha = 0.16f)
                            isRunning -> colors.accent.copy(alpha = 0.15f)
                            else -> colors.surfaceSubtle
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .scale(dotScale)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isRunning -> colors.accent.copy(alpha = if (settings.animationsEnabled) livePulse else 1f)
                                            isAutoPaused -> colors.secondaryAccent
                                            else -> colors.secondaryText.copy(alpha = 0.7f)
                                        }
                                    )
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }

                    if (isCompleted && uiState.lastCompletedIsPersonalBest) {
                        Surface(
                            color = colors.accent,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = primaryContentColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = stringResource(R.string.badge_pb_short),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = primaryContentColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.testTag("${tagPrefix}_distance_readout")
                ) {
                    Text(
                        text = TimeFormatter.formatMetersIntegerPart(gpsTelemetry.exactDistanceCm),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = heroMetersSp,
                            lineHeight = heroMetersSp,
                            letterSpacing = 1.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        ),
                        maxLines = 1
                    )
                    Column(modifier = Modifier.padding(bottom = 4.dp)) {
                        Text(
                            text = TimeFormatter.formatRemainderCm(gpsTelemetry.exactDistanceCm),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = heroCmSp,
                                lineHeight = heroCmSp,
                                fontFeatureSettings = "tnum",
                                color = colors.accent
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = if (targetMeters != null) {
                                stringResource(R.string.target_slash_meters_format, targetMeters)
                            } else {
                                TimeFormatter.formatKilometers(gpsTelemetry.exactMeters)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontSize = 10.5.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(
                            width = if (isCompactScreen) 44.dp else 52.dp,
                            height = if (isCompactScreen) 54.dp else 62.dp
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceSubtle)
                        .testTag("${tagPrefix}_live_runner_avatar"),
                    contentAlignment = Alignment.Center
                ) {
                    RealisticRunnerCanvas(
                        isRunning = isRunning,
                        isAutoPaused = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity,
                        speedMps = gpsTelemetry.currentSpeedMps,
                        cadenceSpm = gpsTelemetry.cadenceSpm,
                        animationsEnabled = settings.animationsEnabled,
                        accentColor = colors.accent,
                        secondaryColor = colors.secondaryAccent,
                        guideColor = colors.divider,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.telemetry_time_label),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Text(
                        text = TimeFormatter.formatStopwatch(uiState.elapsedMs, settings.showCentiseconds),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = durationSp,
                            lineHeight = durationSp,
                            letterSpacing = 0.8.sp,
                            fontFeatureSettings = "tnum",
                            color = if (isRunning && colors.isDark) colors.accent else colors.primaryText
                        ),
                        maxLines = 1,
                        modifier = Modifier.testTag("${tagPrefix}_duration_readout")
                    )
                }
            }

            if (targetMeters != null) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = colors.accent,
                        trackColor = colors.divider.copy(alpha = 0.55f)
                    )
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
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (uiState.targetReached) colors.accent else colors.secondaryText,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Text(
                            text = stringResource(R.string.percent_format, (progressFraction * 100f).roundToInt()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

