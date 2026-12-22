package com.virgees.deltarun.ui.screens.runtracking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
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
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.TargetPaceStatus
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceDangerPillButton
import com.virgees.deltarun.ui.components.ReferenceDangerRed
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceEmeraldInk
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnDark
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
import java.util.Locale

/**
 * Focused run telemetry dock.
 * By default displays ONLY the three core metrics: **Time**, **Current Pace**, and **Distance**,
 * paired with a **Maximize** button that expands full run details (avg pace, speed, top speed,
 * cadence, steps, elevation gain, calories, target remaining, splits, GNSS accuracy, and coach toggle).
 */
@Composable
internal fun RunTrackingDockedTelemetryPanel(
    tagPrefix: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    targetMeters: Int?,
    targetTimeSecondsGoal: Int? = null,
    @Suppress("UNUSED_PARAMETER") progressFraction: Float,
    remainingCm: Long,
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
    onToggleVoiceCoach: (() -> Unit)? = null,
    onOpenWarmUp: (() -> Unit)? = null,
    onOpenCoolDown: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val creamInk = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val panelFill = if (colors.isDark) ReferenceModalFillDark.copy(alpha = 0.95f) else colors.cardBackground.copy(alpha = 0.96f)
    val panelBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val insetFill = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val secondaryBtnBg = if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle
    val secondaryBtnBorder = if (colors.isDark) ReferenceSecondaryBtnBorderDark else colors.hairline

    val livePaceStr = TimeFormatter.formatPace(
        gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 } ?: gpsTelemetry.avgPaceSecPerKm
    )
    val distKmStr = String.format(Locale.US, "%.2f", gpsTelemetry.exactDistanceCm / 100_000.0)
    val elapsedTimeStr = TimeFormatter.formatStopwatch(uiState.elapsedMs, showCentiseconds = false)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = panelFill,
        border = BorderStroke(1.dp, panelBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Core Focused Header: TIME | CURRENT PACE | DISTANCE + MAXIMIZE toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CoreMetricBlock(
                    label = stringResource(R.string.hud_time_col),
                    value = elapsedTimeStr,
                    unit = null,
                    valueColor = creamInk,
                    mutedColor = mutedColor,
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("${tagPrefix}_duration_readout")
                )

                VerticalDivider(
                    modifier = Modifier.height(34.dp),
                    thickness = 1.dp,
                    color = panelBorder
                )

                CoreMetricBlock(
                    label = stringResource(R.string.hud_current_pace_col),
                    value = livePaceStr,
                    unit = "/KM",
                    valueColor = creamInk,
                    mutedColor = mutedColor,
                    modifier = Modifier.weight(1.05f)
                )

                VerticalDivider(
                    modifier = Modifier.height(34.dp),
                    thickness = 1.dp,
                    color = panelBorder
                )

                CoreMetricBlock(
                    label = stringResource(R.string.home_distance_col),
                    value = distKmStr,
                    unit = "KM",
                    valueColor = creamInk,
                    mutedColor = mutedColor,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("${tagPrefix}_distance_readout")
                )

                Spacer(modifier = Modifier.width(6.dp))

                // Prominent Maximize / Minimize button (48dp touch target)
                Surface(
                    onClick = onToggleExpanded,
                    shape = CircleShape,
                    color = if (metricsExpanded) {
                        if (colors.isDark) ReferenceEmeraldBright.copy(alpha = 0.18f) else colors.accent.copy(alpha = 0.14f)
                    } else {
                        secondaryBtnBg
                    },
                    border = BorderStroke(
                        1.dp,
                        if (metricsExpanded) {
                            if (colors.isDark) ReferenceEmeraldBright else colors.accent
                        } else {
                            secondaryBtnBorder
                        }
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${tagPrefix}_expand_metrics_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (metricsExpanded) Icons.Filled.CloseFullscreen else Icons.Filled.OpenInFull,
                            contentDescription = stringResource(
                                if (metricsExpanded) R.string.hud_minimize_desc else R.string.hud_maximize_desc
                            ),
                            tint = if (metricsExpanded && colors.isDark) ReferenceEmeraldBright else creamInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Expandable Complete Run Details (hidden by default so only Time, Current Pace, and Distance show)
            AnimatedVisibility(
                visible = metricsExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = panelBorder, thickness = 1.dp)

                    // Target pace status banner inside complete details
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
                            color = insetFill,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.75f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(color = badgeColor, shape = CircleShape) {
                                    Text(
                                        text = badgeText,
                                        style = TextStyle(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            letterSpacing = 0.7.sp,
                                            color = badgeInk
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = deltaText.uppercase(Locale.US),
                                    style = TextStyle(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum",
                                        color = creamInk
                                    )
                                )
                            }
                        }
                    }

                    // Row 1: AVG PACE | SPEED | TOP SPEED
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
                            modifier = Modifier.height(28.dp),
                            thickness = 1.dp,
                            color = panelBorder
                        )
                        HudStatCell(
                            label = stringResource(R.string.home_speed_col),
                            value = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f).uppercase(Locale.US),
                            valueColor = creamInk,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(28.dp),
                            thickness = 1.dp,
                            color = panelBorder
                        )
                        HudStatCell(
                            label = stringResource(R.string.hud_top_speed_col),
                            value = TimeFormatter.formatSpeedKmh(gpsTelemetry.topSpeedKmh).uppercase(Locale.US),
                            valueColor = creamInk,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = insetBorder, thickness = 0.8.dp)

                    // Row 2: CADENCE | ELEVATION | CALORIES
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudStatCell(
                            label = stringResource(R.string.home_cadence_col),
                            value = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm).uppercase(Locale.US),
                            valueColor = creamInk,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(28.dp),
                            thickness = 1.dp,
                            color = panelBorder
                        )
                        HudStatCell(
                            label = stringResource(R.string.home_elev_gain_col),
                            value = "+${gpsTelemetry.elevationGainMeters} M",
                            valueColor = creamInk,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(28.dp),
                            thickness = 1.dp,
                            color = panelBorder
                        )
                        HudStatCell(
                            label = stringResource(R.string.home_calories_col),
                            value = stringResource(R.string.home_calories_value_format, gpsTelemetry.caloriesKcal),
                            valueColor = creamInk,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = insetBorder, thickness = 0.8.dp)

                    // Row 3: STEPS | GNSS ACCURACY | REMAINING or ELAPSED
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudStatCell(
                            label = stringResource(R.string.hud_steps_col),
                            value = gpsTelemetry.stepsCount.toString(),
                            valueColor = creamInk,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(28.dp),
                            thickness = 1.dp,
                            color = panelBorder
                        )
                        val gnssText = gpsTelemetry.accuracyMeters?.let { formatCompactAccuracyText(it) } ?: "—"
                        HudStatCell(
                            label = stringResource(R.string.hud_gnss_label),
                            value = gnssText,
                            valueColor = accuracyTierColor(gpsTelemetry.accuracyMeters, colors.isDark),
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(28.dp),
                            thickness = 1.dp,
                            color = panelBorder
                        )
                        val thirdLabel = if (targetMeters != null || (targetTimeSecondsGoal ?: 0) > 0) {
                            stringResource(R.string.home_remaining_col)
                        } else {
                            stringResource(R.string.home_elapsed_label)
                        }
                        val thirdValue = when {
                            targetMeters != null -> TimeFormatter.formatCentimeterDistance(remainingCm)
                            (targetTimeSecondsGoal ?: 0) > 0 -> {
                                val remMs = (targetTimeSecondsGoal!!.toLong() * 1000L - uiState.elapsedMs).coerceAtLeast(0L)
                                TimeFormatter.formatDurationCompact(remMs)
                            }
                            else -> TimeFormatter.formatStopwatch(uiState.elapsedMs, settings.showCentiseconds)
                        }
                        HudStatCell(
                            label = thirdLabel,
                            value = thirdValue,
                            valueColor = creamInk,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Splits strip when splits exist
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
                                    color = insetFill,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, insetBorder)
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

                    // Utility row: Voice Coach toggle + Minimize pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onToggleVoiceCoach != null) {
                            Button(
                                onClick = onToggleVoiceCoach,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = secondaryBtnBg,
                                    contentColor = creamInk
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (settings.voiceCoachEnabled) {
                                        (if (colors.isDark) ReferenceEmeraldBright else colors.success).copy(alpha = 0.65f)
                                    } else {
                                        secondaryBtnBorder
                                    }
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
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.7.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Button(
                            onClick = onToggleExpanded,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = secondaryBtnBg,
                                contentColor = creamInk
                            ),
                            border = BorderStroke(1.dp, secondaryBtnBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("${tagPrefix}_minimize_metrics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloseFullscreen,
                                contentDescription = null,
                                tint = creamInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.hud_hide_details_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Primary Action Controls (always clean & accessible)
            if (onStartOrResume != null && onPause != null && onStop != null) {
                when (uiState.status) {
                    StopwatchStatus.READY -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onOpenWarmUp != null) {
                                Button(
                                    onClick = onOpenWarmUp,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = secondaryBtnBg,
                                        contentColor = creamInk
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        (if (colors.isDark) ReferenceAmber else colors.warning).copy(alpha = 0.6f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("${tagPrefix}_optional_warmup_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SelfImprovement,
                                        contentDescription = stringResource(R.string.hud_optional_warmup_cta),
                                        tint = if (colors.isDark) ReferenceAmber else colors.warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.hud_optional_warmup_cta),
                                        style = TextStyle(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            letterSpacing = 0.7.sp,
                                            color = creamInk
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.action_start),
                                onClick = onStartOrResume,
                                leadingIcon = Icons.Filled.PlayArrow,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("${tagPrefix}_start_button")
                            )
                        }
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
                                    containerColor = secondaryBtnBg,
                                    contentColor = creamInk
                                ),
                                border = BorderStroke(1.dp, secondaryBtnBorder),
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
                                    style = TextStyle(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        letterSpacing = 0.7.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                            ReferenceDangerPillButton(
                                text = stringResource(R.string.hud_finish_run_cta),
                                onClick = onStop,
                                leadingIcon = Icons.Filled.Flag,
                                modifier = Modifier
                                    .weight(1.15f)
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
                                text = stringResource(R.string.hud_finish_run_cta),
                                onClick = onStop,
                                leadingIcon = Icons.Filled.Flag,
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(52.dp)
                                    .testTag("${tagPrefix}_stop_button")
                            )
                        }
                    }

                    StopwatchStatus.COMPLETED -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                            .height(50.dp)
                                            .testTag("${tagPrefix}_share_button")
                                    )
                                }
                                if (onNewRun != null) {
                                    Button(
                                        onClick = onNewRun,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = secondaryBtnBg,
                                            contentColor = creamInk
                                        ),
                                        border = BorderStroke(1.dp, secondaryBtnBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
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
                                            style = TextStyle(
                                                fontFamily = RobotoCondensedFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                letterSpacing = 0.7.sp
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (onOpenCoolDown != null) {
                                Button(
                                    onClick = onOpenCoolDown,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = insetFill,
                                        contentColor = creamInk
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        (if (colors.isDark) ReferenceEmeraldBright else colors.success).copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("${tagPrefix}_optional_cooldown_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Spa,
                                        contentDescription = null,
                                        tint = if (colors.isDark) ReferenceEmeraldBright else colors.success,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text(
                                        text = stringResource(R.string.hud_optional_cooldown_cta),
                                        style = TextStyle(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            letterSpacing = 0.7.sp
                                        ),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "· ${stringResource(R.string.finish_run_cool_down_optional_hint)}",
                                        style = TextStyle(
                                            fontFamily = SoraFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 11.sp,
                                            color = mutedColor
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
private fun CoreMetricBlock(
    label: String,
    value: String,
    unit: String?,
    valueColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = mutedColor
            )
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 20.sp,
                    letterSpacing = (-0.5).sp,
                    fontFeatureSettings = "tnum",
                    color = valueColor
                )
            )
            if (unit != null) {
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = unit,
                    maxLines = 1,
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        color = mutedColor
                    ),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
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
    val labelColor = if (LocalDeltaRunColors.current.isDark) ReferenceBodyMutedDark else LocalDeltaRunColors.current.secondaryText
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
                fontSize = 9.5.sp,
                letterSpacing = 0.7.sp,
                color = labelColor
            )
        )
        Text(
            text = value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                fontFeatureSettings = "tnum",
                color = valueColor
            )
        )
    }
}
