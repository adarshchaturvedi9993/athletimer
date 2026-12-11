package com.luckydev.athletimer.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.CreamAccent
import com.luckydev.athletimer.ui.theme.CreamPrimaryText
import com.luckydev.athletimer.ui.theme.EmeraldBadge
import com.luckydev.athletimer.ui.theme.EmeraldBadgeDarkText
import com.luckydev.athletimer.ui.theme.EmeraldMintText
import com.luckydev.athletimer.ui.theme.MaroonAccent
import com.luckydev.athletimer.ui.theme.MaroonPrimary
import com.luckydev.athletimer.ui.theme.MaroonPrimaryText
import com.luckydev.athletimer.ui.theme.WidgetBurgundyActionStroke
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgBottom
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgMid
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgTop
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBorder
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBg
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBorder
import com.luckydev.athletimer.ui.theme.WidgetBurgundyPillBg
import com.luckydev.athletimer.ui.theme.WidgetChampagneText
import com.luckydev.athletimer.ui.theme.WidgetCreamAvatarBg
import com.luckydev.athletimer.ui.theme.WidgetCreamCardBottom
import com.luckydev.athletimer.ui.theme.WidgetCreamCardMid
import com.luckydev.athletimer.ui.theme.WidgetCreamCardTop
import com.luckydev.athletimer.ui.theme.WidgetCreamCellBg
import com.luckydev.athletimer.ui.theme.WidgetCreamCellBorder
import com.luckydev.athletimer.ui.theme.WidgetCreamHeroGradBottom
import com.luckydev.athletimer.ui.theme.WidgetCreamHeroGradTop
import com.luckydev.athletimer.ui.theme.WidgetCreamMutedText
import com.luckydev.athletimer.ui.theme.WidgetCrimsonAccent
import com.luckydev.athletimer.ui.theme.WidgetCrimsonAccentBar
import com.luckydev.athletimer.ui.theme.WidgetCrimsonCtaBottom
import com.luckydev.athletimer.ui.theme.WidgetCrimsonCtaTop
import com.luckydev.athletimer.ui.theme.WidgetNeutralMuted
import com.luckydev.athletimer.ui.theme.WidgetRoseAccentBar
import com.luckydev.athletimer.ui.theme.WidgetRoseSubtle
import com.luckydev.athletimer.ui.theme.WidgetStatusAmberDim
import com.luckydev.athletimer.ui.theme.WidgetStatusCompletedLight
import com.luckydev.athletimer.ui.theme.WidgetStatusGreenDot
import com.luckydev.athletimer.ui.theme.WidgetStatusPausedAmber
import com.luckydev.athletimer.ui.theme.WidgetStatusPausedCream
import com.luckydev.athletimer.ui.theme.WidgetStopBtnBottom
import com.luckydev.athletimer.ui.theme.WidgetStopBtnTop
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun StopwatchWidgetMiniPreview(
    uiState: StopwatchUiState = StopwatchUiState(),
    showCentiseconds: Boolean = true
) {
    val dotColor = when (uiState.status) {
        StopwatchStatus.RUNNING -> WidgetStatusGreenDot
        StopwatchStatus.PAUSED -> WidgetStatusPausedAmber
        StopwatchStatus.COMPLETED -> WidgetRoseAccentBar
        StopwatchStatus.READY -> WidgetNeutralMuted
    }
    val statusTextColor = when (uiState.status) {
        StopwatchStatus.RUNNING -> EmeraldMintText
        StopwatchStatus.PAUSED -> WidgetStatusPausedCream
        StopwatchStatus.COMPLETED -> WidgetStatusCompletedLight
        StopwatchStatus.READY -> WidgetRoseSubtle
    }
    val primaryActionText = when (uiState.status) {
        StopwatchStatus.RUNNING -> stringResource(R.string.widget_preview_cta_pause)
        StopwatchStatus.PAUSED -> stringResource(R.string.widget_preview_cta_resume)
        StopwatchStatus.COMPLETED -> stringResource(R.string.widget_preview_cta_new_run)
        StopwatchStatus.READY -> stringResource(R.string.widget_preview_action_start_run)
    }
    val showSecondaryStop = uiState.status == StopwatchStatus.RUNNING || uiState.status == StopwatchStatus.PAUSED

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, WidgetBurgundyBorder),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(WidgetBurgundyBgTop, WidgetBurgundyBgMid, WidgetBurgundyBgBottom)
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(WidgetBurgundyPillBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = CreamAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.widget_preview_brand_upper),
                            color = CreamPrimaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = uiState.status.name,
                                color = statusTextColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaroonPrimary,
                    border = BorderStroke(1.dp, WidgetBurgundyActionStroke)
                ) {
                    Text(
                        text = uiState.selectedDistance.code,
                        color = CreamPrimaryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = WidgetBurgundyCellBg,
                border = BorderStroke(1.dp, WidgetBurgundyCellBorder)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.widget_preview_track_chronograph),
                        color = WidgetNeutralMuted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = TimeFormatter.formatStopwatch(uiState.elapsedMs, showCentiseconds),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 30.sp,
                            letterSpacing = 1.5.sp,
                            color = WidgetChampagneText
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(WidgetCreamHeroGradTop, WidgetCreamHeroGradBottom))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = primaryActionText,
                        color = MaroonPrimaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    )
                }
                if (showSecondaryStop) {
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(listOf(WidgetStopBtnTop, WidgetStopBtnBottom))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.widget_preview_action_stop),
                            color = CreamPrimaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LiveRunWidgetMiniPreview(
    uiState: StopwatchUiState = StopwatchUiState(),
    gpsTelemetry: GpsRunTelemetry = GpsRunTelemetry()
) {
    val isLiveGpsStatus = uiState.status == StopwatchStatus.RUNNING || gpsTelemetry.hasFix
    val statusDotColor = when {
        uiState.status == StopwatchStatus.RUNNING && gpsTelemetry.hasFix -> EmeraldBadge
        uiState.status == StopwatchStatus.RUNNING -> WidgetStatusAmberDim
        gpsTelemetry.hasFix -> EmeraldBadge
        else -> WidgetCreamMutedText
    }
    val statusTextColor = if (isLiveGpsStatus) EmeraldBadgeDarkText else WidgetCreamMutedText
    val statusLabel = when {
        uiState.status == StopwatchStatus.RUNNING && gpsTelemetry.hasFix -> stringResource(R.string.widget_preview_status_running_gps)
        uiState.status == StopwatchStatus.RUNNING -> stringResource(R.string.widget_preview_status_running_acquiring)
        uiState.status == StopwatchStatus.PAUSED -> stringResource(R.string.widget_preview_status_paused_standby)
        gpsTelemetry.hasFix -> stringResource(R.string.widget_preview_status_ready_locked)
        gpsTelemetry.hasPermission -> stringResource(R.string.widget_preview_status_ready_standby)
        else -> stringResource(R.string.widget_preview_status_tap_gps)
    }
    val ctaLabel = when (uiState.status) {
        StopwatchStatus.RUNNING -> stringResource(R.string.widget_preview_cta_pause_stop)
        StopwatchStatus.PAUSED -> stringResource(R.string.widget_preview_cta_resume_stop)
        StopwatchStatus.COMPLETED -> stringResource(R.string.widget_preview_cta_new_long)
        StopwatchStatus.READY -> stringResource(R.string.widget_preview_cta_start_long)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, MaroonAccent),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(WidgetCreamCardTop, WidgetCreamCardMid, WidgetCreamCardBottom)
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(WidgetCreamAvatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = MaroonAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.widget_preview_live_run_header),
                            color = MaroonAccent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor)
                            )
                            Text(
                                text = statusLabel,
                                color = statusTextColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaroonPrimary
                ) {
                    Text(
                        text = stringResource(
                            R.string.widget_preview_elev_plus_m_format,
                            gpsTelemetry.elevationGainMeters
                        ),
                        color = CreamPrimaryText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniTelemetryCell(
                    label = stringResource(R.string.widget_preview_distance),
                    value = TimeFormatter.formatCentimeterDistance(gpsTelemetry.exactDistanceCm),
                    subValue = TimeFormatter.formatKilometers(gpsTelemetry.exactMeters),
                    subColor = WidgetCrimsonAccent,
                    modifier = Modifier.weight(1.2f)
                )
                MiniTelemetryCell(
                    label = stringResource(R.string.widget_preview_avg_pace),
                    value = TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm),
                    subValue = stringResource(R.string.widget_preview_per_km_unit),
                    subColor = WidgetCreamMutedText,
                    modifier = Modifier.weight(0.95f)
                )
                MiniTelemetryCell(
                    label = stringResource(R.string.widget_preview_duration),
                    value = TimeFormatter.formatDurationCompact(uiState.elapsedMs),
                    subValue = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f),
                    subColor = WidgetCreamMutedText,
                    valueColor = MaroonAccent,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(WidgetCrimsonCtaTop, WidgetCrimsonCtaBottom))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ctaLabel,
                    color = CreamPrimaryText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }
        }
    }
}

@Composable
private fun MiniTelemetryCell(
    label: String,
    value: String,
    subValue: String,
    subColor: Color,
    modifier: Modifier = Modifier,
    valueColor: Color = MaroonPrimaryText
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = WidgetCreamCellBg,
        border = BorderStroke(1.dp, WidgetCreamCellBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(WidgetCrimsonAccentBar)
            )
            Text(
                text = label,
                color = WidgetCreamMutedText,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subValue,
                color = subColor,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

