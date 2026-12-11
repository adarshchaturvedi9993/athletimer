package com.luckydev.athletimer.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.map.TileLookupResult
import com.luckydev.athletimer.ui.components.Satellite3DMapView
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun RunTrackingMapCard(
    gpsTelemetry: GpsRunTelemetry,
    isRunning: Boolean,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    tileLookup: (Int, Int, Int) -> TileLookupResult?,
    bestRouteRightText: String?,
    onDownload10KmMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(
                        if (gpsTelemetry.splits.isNotEmpty()) {
                            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        } else {
                            RoundedCornerShape(20.dp)
                        }
                    )
            ) {
                Satellite3DMapView(
                    points = gpsTelemetry.routePoints,
                    currentLat = gpsTelemetry.currentLatitude,
                    currentLon = gpsTelemetry.currentLongitude,
                    currentBearingDeg = gpsTelemetry.currentBearingDeg,
                    isActive = isRunning,
                    animationsEnabled = settings.animationsEnabled,
                    mapState = offlineMapState,
                    tileLookup = tileLookup,
                    onDownload10Km = onDownload10KmMap,
                    onCancelDownload = onCancelMapDownload,
                    interactiveGestures = true,
                    onExpandClick = onExpandClick,
                    compactHud = true,
                    modifier = Modifier.fillMaxSize()
                )

                val mapMetaText = when {
                    gpsTelemetry.routePoints.isNotEmpty() -> stringResource(
                        R.string.map_meta_pts_speed_format,
                        gpsTelemetry.routePoints.size,
                        TimeFormatter.formatSpeedKmh(gpsTelemetry.topSpeedKmh)
                    )
                    !bestRouteRightText.isNullOrBlank() -> bestRouteRightText
                    else -> null
                }
                if (mapMetaText != null) {
                    Surface(
                        color = colors.background.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = mapMetaText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.primaryText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (gpsTelemetry.splits.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.cardBackground)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    gpsTelemetry.splits.forEach { split ->
                        Surface(
                            color = colors.secondaryBackground,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.split_chip_format,
                                    split.distanceMeters,
                                    TimeFormatter.formatPace(split.paceSecPerKm)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.primaryText,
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
