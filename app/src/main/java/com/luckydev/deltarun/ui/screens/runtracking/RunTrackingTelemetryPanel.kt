package com.luckydev.deltarun.ui.screens.runtracking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.luckydev.deltarun.ui.TargetPaceStatus
import com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark
import com.luckydev.deltarun.ui.components.ReferenceDangerPillButton
import com.luckydev.deltarun.ui.components.ReferenceDangerRed
import com.luckydev.deltarun.ui.components.ReferenceEmeraldBright
import com.luckydev.deltarun.ui.components.ReferenceEmeraldInk
import com.luckydev.deltarun.ui.components.ReferenceInsetBorderDark
import com.luckydev.deltarun.ui.components.ReferenceInsetFillDark
import com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
import com.luckydev.deltarun.ui.components.ReferenceModalFillDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryPillButton
import com.luckydev.deltarun.ui.components.ReferenceSecondaryBtnBorderDark
import com.luckydev.deltarun.ui.components.ReferenceSecondaryBtnDark
import com.luckydev.deltarun.ui.theme.RobotoCondensedFontFamily
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.util.TimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun RunTrackingDockedTelemetryPanel(
    tagPrefix: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    targetMeters: Int?,
    @Suppress("UNUSED_PARAMETER") targetTimeSecondsGoal: Int? = null,
    @Suppress("UNUSED_PARAMETER") progressFraction: Float,
    @Suppress("UNUSED_PARAMETER") remainingCm: Long,
    isRunning: Boolean,
    @Suppress("UNUSED_PARAMETER") isCompleted: Boolean,
    @Suppress("UNUSED_PARAMETER") isLocked: Boolean,
    @Suppress("UNUSED_PARAMETER") livePulse: Float,
    @Suppress("UNUSED_PARAMETER") dotScale: Float,
    metricsExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onRequestLocationPermission: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onEditTargetClick: (() -> Unit)?,
    onStartOrResume: (() -> Unit)? = null,
    onPause: (() -> Unit)? = null,
    onStop: (() -> Unit)? = null,
    onNewRun: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onToggleVoiceCoach: (() -> Unit)? = null
) {
    val creamInk = Color(0xFFF6ECE8)
    val mutedColor = ReferenceBodyMutedDark

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Real pace status banner (only shown when a target pace status is computed)
        if (uiState.targetPaceStatus != TargetPaceStatus.NONE && (targetMeters != null || isRunning)) {
            val (badgeText, badgeColor, badgeInk) = when (uiState.targetPaceStatus) {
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
                TargetPaceStatus.NONE -> Triple("", ReferenceEmeraldBright, ReferenceEmeraldInk)
            }
            val deltaText = if (uiState.paceDeltaSecPerKm <= 0) {
                stringResource(R.string.delta_seconds_per_km_format, uiState.paceDeltaSecPerKm)
            } else {
                stringResource(R.string.delta_seconds_per_km_plus_format, uiState.paceDeltaSecPerKm)
            }
            Surface(
                color = ReferenceInsetFillDark.copy(alpha = 0.88f),
                shape = CircleShape,
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = badgeColor,
                        shape = CircleShape
                    ) {
                        Text(
                            text = badgeText,
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.7.sp,
                                color = badgeInk
                            ),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = deltaText.uppercase(Locale.US),
                        style = TextStyle(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                            color = creamInk
                        )
                    )
                }
            }
        }

        // Real Split Chips Strip above Cockpit Card (shown when splits exist)
        if (gpsTelemetry.splits.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gpsTelemetry.splits.forEach { split ->
                    val distLabel = if (split.distanceMeters >= 1000 && split.distanceMeters % 1000 == 0) {
                        "${split.distanceMeters / 1000} KM"
                    } else {
                        "${split.distanceMeters} M"
                    }
                    Surface(
                        color = ReferenceModalFillDark.copy(alpha = 0.92f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ReferenceModalBorderDark)
                    ) {
                        Text(
                            text = "$distLabel ${TimeFormatter.formatPace(split.paceSecPerKm)}",
                            style = TextStyle(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum",
                                color = creamInk
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Dark Burgundy Cockpit Card matching 16_long_run_full_screen
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = ReferenceModalFillDark.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, ReferenceModalBorderDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Row: DISTANCE (left) | CURRENT PACE (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.testTag("${tagPrefix}_distance_readout")
                    ) {
                        Text(
                            text = stringResource(R.string.home_distance_col),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                color = mutedColor
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val distNum = if (gpsTelemetry.exactMeters >= 1000) {
                                String.format(Locale.US, "%.2f", gpsTelemetry.exactDistanceCm / 100_000.0)
                            } else {
                                String.format(Locale.US, "%.2f", gpsTelemetry.exactDistanceCm / 100_000.0)
                            }
                            Text(
                                text = distNum,
                                style = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 34.sp,
                                    lineHeight = 36.sp,
                                    letterSpacing = (-0.8).sp,
                                    fontFeatureSettings = "tnum",
                                    color = creamInk
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "KM",
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = mutedColor
                                ),
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.testTag("${tagPrefix}_duration_readout")
                    ) {
                        Text(
                            text = stringResource(R.string.hud_current_pace_col),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                color = mutedColor
                            )
                        )
                        val livePaceStr = TimeFormatter.formatPace(
                            gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 } ?: gpsTelemetry.avgPaceSecPerKm
                        )
                        Text(
                            text = stringResource(R.string.hud_pace_per_km_format, livePaceStr),
                            style = TextStyle(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                lineHeight = 28.sp,
                                fontFeatureSettings = "tnum",
                                color = creamInk
                            ),
                            maxLines = 1
                        )
                    }
                }

                HorizontalDivider(color = ReferenceModalBorderDark, thickness = 1.dp)

                // Middle Row: AVG PACE | SPEED | CADENCE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudStatCell(
                        label = stringResource(R.string.home_avg_pace_col),
                        value = TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm),
                        valueColor = creamInk,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.height(30.dp),
                        thickness = 1.dp,
                        color = ReferenceModalBorderDark
                    )
                    HudStatCell(
                        label = stringResource(R.string.home_speed_col),
                        value = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f).uppercase(Locale.US),
                        valueColor = creamInk,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.height(30.dp),
                        thickness = 1.dp,
                        color = ReferenceModalBorderDark
                    )
                    HudStatCell(
                        label = stringResource(R.string.home_cadence_col),
                        value = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm).uppercase(Locale.US),
                        valueColor = creamInk,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = ReferenceModalBorderDark, thickness = 1.dp)

                // Bottom Row: ELEVATION GAIN | CALORIES
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudStatCell(
                        label = stringResource(R.string.home_elev_gain_col),
                        value = "+${gpsTelemetry.elevationGainMeters} M",
                        valueColor = creamInk,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.height(30.dp),
                        thickness = 1.dp,
                        color = ReferenceModalBorderDark
                    )
                    HudStatCell(
                        label = stringResource(R.string.home_calories_col),
                        value = stringResource(R.string.home_calories_value_format, gpsTelemetry.caloriesKcal),
                        valueColor = creamInk,
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedVisibility(
                    visible = metricsExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        color = ReferenceInsetFillDark,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ReferenceInsetBorderDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.home_elapsed_label),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.7.sp,
                                    color = mutedColor
                                )
                            )
                            Text(
                                text = TimeFormatter.formatStopwatch(uiState.elapsedMs, settings.showCentiseconds),
                                style = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    fontFeatureSettings = "tnum",
                                    color = creamInk
                                )
                            )
                        }
                    }
                }

                // Secondary Action Pills: SPLITS toggle + COACH ON/OFF
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleExpanded,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ReferenceSecondaryBtnDark,
                            contentColor = creamInk
                        ),
                        border = BorderStroke(1.dp, ReferenceSecondaryBtnBorderDark),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("${tagPrefix}_expand_metrics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            tint = creamInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (metricsExpanded) R.string.hud_splits_hide else R.string.hud_splits_show
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            maxLines = 1
                        )
                    }

                    if (onToggleVoiceCoach != null) {
                        Button(
                            onClick = onToggleVoiceCoach,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ReferenceSecondaryBtnDark,
                                contentColor = creamInk
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (settings.voiceCoachEnabled) ReferenceEmeraldBright.copy(alpha = 0.45f)
                                else ReferenceSecondaryBtnBorderDark
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("${tagPrefix}_voice_coach_button")
                        ) {
                            Icon(
                                imageVector = if (settings.voiceCoachEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = null,
                                tint = creamInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (settings.voiceCoachEnabled) R.string.hud_coach_on else R.string.hud_coach_off
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Primary Action Pills embedded inside cockpit card
                if (onStartOrResume != null && onPause != null && onStop != null) {
                    when (uiState.status) {
                        StopwatchStatus.READY -> {
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.action_start),
                                onClick = onStartOrResume,
                                leadingIcon = Icons.Filled.PlayArrow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("${tagPrefix}_start_button")
                            )
                        }
                        StopwatchStatus.RUNNING -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onPause,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ReferenceSecondaryBtnDark,
                                        contentColor = creamInk
                                    ),
                                    border = BorderStroke(1.dp, ReferenceSecondaryBtnBorderDark),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("${tagPrefix}_pause_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = null,
                                        tint = creamInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_pause).uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.7.sp
                                        )
                                    )
                                }
                                ReferenceDangerPillButton(
                                    text = stringResource(R.string.action_stop),
                                    onClick = onStop,
                                    leadingIcon = Icons.Filled.Stop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("${tagPrefix}_stop_button")
                                )
                            }
                        }
                        StopwatchStatus.PAUSED -> {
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
                                        .testTag("${tagPrefix}_resume_button")
                                )
                                ReferenceDangerPillButton(
                                    text = stringResource(R.string.action_stop),
                                    onClick = onStop,
                                    leadingIcon = Icons.Filled.Stop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("${tagPrefix}_stop_button")
                                )
                            }
                        }
                        StopwatchStatus.COMPLETED -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (onShareClick != null) {
                                    ReferencePrimaryPillButton(
                                        text = stringResource(R.string.history_detail_share_cta),
                                        onClick = onShareClick,
                                        leadingIcon = Icons.Filled.Share,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("${tagPrefix}_share_button")
                                    )
                                }
                                if (onNewRun != null) {
                                    Button(
                                        onClick = onNewRun,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ReferenceSecondaryBtnDark,
                                            contentColor = creamInk
                                        ),
                                        border = BorderStroke(1.dp, ReferenceSecondaryBtnBorderDark),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("${tagPrefix}_new_run_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            tint = creamInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.action_new_run).uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.7.sp
                                            )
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
}

@Composable
private fun HudStatCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.7.sp,
                color = ReferenceBodyMutedDark
            )
        )
        Text(
            text = value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                fontFeatureSettings = "tnum",
                color = valueColor
            )
        )
    }
}
