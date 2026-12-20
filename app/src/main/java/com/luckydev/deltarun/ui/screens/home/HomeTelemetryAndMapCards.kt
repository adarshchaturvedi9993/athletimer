package com.luckydev.deltarun.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.luckydev.deltarun.ui.components.ReferenceAmberSolid
import com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark
import com.luckydev.deltarun.ui.components.ReferenceInsetFillDark
import com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
import com.luckydev.deltarun.ui.components.ReferenceModalFillDark
import com.luckydev.deltarun.ui.components.RunMapView
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.RobotoCondensedFontFamily
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.util.TimeFormatter
import java.util.Locale

@Composable
internal fun HomeTelemetryMetricsCard(
    @Suppress("UNUSED_PARAMETER") uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    @Suppress("UNUSED_PARAMETER") showCentiseconds: Boolean,
    @Suppress("UNUSED_PARAMETER") isRunning: Boolean
) {
    val colors = LocalDeltaRunColors.current
    val cardBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val cardBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    val distanceKm = String.format(Locale.US, "%.2f KM", gpsTelemetry.exactDistanceCm / 100_000.0)
    val livePace = TimeFormatter.formatPace(gpsTelemetry.currentPaceSecPerKm)
    val avgPace = TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm)
    val speedVal = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f).uppercase(Locale.US)
    val cadenceVal = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm).uppercase(Locale.US)
    val elevVal = "+${gpsTelemetry.elevationGainMeters} M"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTileCard(
                label = stringResource(R.string.home_distance_col),
                value = distanceKm,
                cardBg = cardBg,
                cardBorder = cardBorder,
                titleColor = titleColor,
                mutedColor = mutedColor,
                modifier = Modifier.weight(1f)
            )
            MetricTileCard(
                label = stringResource(R.string.home_pace_col),
                value = livePace,
                cardBg = cardBg,
                cardBorder = cardBorder,
                titleColor = titleColor,
                mutedColor = mutedColor,
                modifier = Modifier.weight(1f)
            )
            MetricTileCard(
                label = stringResource(R.string.home_avg_pace_col),
                value = avgPace,
                cardBg = cardBg,
                cardBorder = cardBorder,
                titleColor = titleColor,
                mutedColor = mutedColor,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTileCard(
                label = stringResource(R.string.home_speed_col),
                value = speedVal,
                cardBg = cardBg,
                cardBorder = cardBorder,
                titleColor = titleColor,
                mutedColor = mutedColor,
                modifier = Modifier.weight(1f)
            )
            MetricTileCard(
                label = stringResource(R.string.home_cadence_col),
                value = cadenceVal,
                cardBg = cardBg,
                cardBorder = cardBorder,
                titleColor = titleColor,
                mutedColor = mutedColor,
                modifier = Modifier.weight(1f)
            )
            MetricTileCard(
                label = stringResource(R.string.home_elev_gain_col),
                value = elevVal,
                cardBg = cardBg,
                cardBorder = cardBorder,
                titleColor = titleColor,
                mutedColor = mutedColor,
                modifier = Modifier.weight(1f)
            )
        }

        // Full-width Calories Bar matching 07_home_long_run_gps
        Surface(
            color = cardBg,
            shape = CircleShape,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_calories_col),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp,
                        color = mutedColor
                    )
                )
                Text(
                    text = stringResource(R.string.home_calories_value_format, gpsTelemetry.caloriesKcal),
                    style = TextStyle(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        fontFeatureSettings = "tnum",
                        color = ReferenceAmberSolid
                    )
                )
            }
        }
    }
}

@Composable
private fun MetricTileCard(
    label: String,
    value: String,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = cardBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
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
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum",
                    color = titleColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
    val cardBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val cardBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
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

                // Top-left LIVE TERRAIN badge pill matching 07_home_long_run_gps
                Surface(
                    color = if (colors.isDark) ReferenceInsetFillDark.copy(alpha = 0.88f) else colors.cardBackground.copy(alpha = 0.9f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_live_terrain_label),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.8.sp,
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                        ),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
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
                            color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                            shape = CircleShape,
                            border = BorderStroke(0.75.dp, cardBorder)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.split_chip_format,
                                    split.distanceMeters,
                                    TimeFormatter.formatPace(split.paceSecPerKm)
                                ),
                                style = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                                ),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
