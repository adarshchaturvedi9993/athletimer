package com.luckydev.deltarun.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.map.MapVisualStyle
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.RunMapView
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.PlusJakartaFontFamily
import com.luckydev.deltarun.util.TimeFormatter

@Composable
internal fun HomeTelemetryMetricsCard(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    showCentiseconds: Boolean,
    isRunning: Boolean
) {
    val colors = LocalDeltaRunColors.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isTight = (maxWidth / 3f) < 106.dp
        com.luckydev.deltarun.ui.components.GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    TelemetryStatCell(
                        label = stringResource(R.string.telemetry_duration_label),
                        value = TimeFormatter.formatStopwatch(uiState.elapsedMs, showCentiseconds),
                        highlight = isRunning,
                        isTight = isTight,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(color = colors.glassRimBottom, thickness = 0.75.dp)
                    TelemetryStatCell(
                        label = stringResource(R.string.gps_pace_label),
                        value = stringResource(
                            R.string.pace_per_km_spaced_format,
                            TimeFormatter.formatPace(gpsTelemetry.currentPaceSecPerKm)
                        ),
                        highlight = gpsTelemetry.currentPaceSecPerKm > 0,
                        isTight = isTight,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(color = colors.glassRimBottom, thickness = 0.75.dp)
                    TelemetryStatCell(
                        label = stringResource(R.string.gps_avg_pace_label),
                        value = stringResource(
                            R.string.pace_per_km_spaced_format,
                            TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm)
                        ),
                        highlight = false,
                        isTight = isTight,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = colors.glassRimBottom, thickness = 0.75.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    TelemetryStatCell(
                        label = stringResource(R.string.gps_speed_label),
                        value = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f),
                        highlight = false,
                        isTight = isTight,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(color = colors.glassRimBottom, thickness = 0.75.dp)
                    TelemetryStatCell(
                        label = if (gpsTelemetry.stepsCount > 0) {
                            stringResource(R.string.telemetry_cadence_steps_format, gpsTelemetry.stepsCount)
                        } else {
                            stringResource(R.string.gps_cadence_label)
                        },
                        value = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm),
                        highlight = gpsTelemetry.cadenceSpm > 0,
                        isTight = isTight,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(color = colors.glassRimBottom, thickness = 0.75.dp)
                    TelemetryStatCell(
                        label = stringResource(R.string.telemetry_elev_kcal_label),
                        value = stringResource(
                            R.string.telemetry_elev_kcal_value_format,
                            gpsTelemetry.elevationGainMeters,
                            gpsTelemetry.caloriesKcal
                        ),
                        highlight = false,
                        isTight = isTight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatCell(
    label: String,
    value: String,
    highlight: Boolean,
    isTight: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    Column(
        modifier = modifier
            .padding(horizontal = if (isTight) 6.dp else 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = colors.secondaryText,
                fontSize = if (isTight) 8.5.sp else 9.5.sp,
                letterSpacing = 0.7.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isTight) 14.sp else 16.sp,
                letterSpacing = (-0.2).sp,
                fontFeatureSettings = "tnum",
                color = when {
                    highlight && colors.isDark -> colors.accent
                    highlight -> colors.brandAccent
                    else -> colors.primaryText
                }
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun HomeLiveMapCard(
    gpsTelemetry: GpsRunTelemetry,
    isRunning: Boolean,
    animationsEnabled: Boolean,
    offlineMapState: OfflineMapUiState,
    mapVisualStyle: MapVisualStyle = MapVisualStyle.AUTO,
    onDownloadMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onExpandMap: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    com.luckydev.deltarun.ui.components.GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        highlighted = isRunning
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                RunMapView(
                    points = gpsTelemetry.routePoints,
                    currentLat = gpsTelemetry.currentLatitude,
                    currentLon = gpsTelemetry.currentLongitude,
                    currentBearingDeg = gpsTelemetry.currentBearingDeg,
                    isActive = isRunning,
                    animationsEnabled = animationsEnabled,
                    mapState = offlineMapState,
                    onDownloadMap = onDownloadMap,
                    onCancelDownload = onCancelMapDownload,
                    interactiveGestures = true,
                    onExpandClick = onExpandMap,
                    compactHud = true,
                    visualStyleOverride = mapVisualStyle,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (gpsTelemetry.splits.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gpsTelemetry.splits.forEach { split ->
                        Surface(
                            color = colors.glassFillSubtle,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                0.75.dp,
                                com.luckydev.deltarun.ui.components.rememberGlassBorderBrush()
                            )
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.split_chip_format,
                                    split.distanceMeters,
                                    TimeFormatter.formatPace(split.paceSecPerKm)
                                ),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                    color = colors.primaryText
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
