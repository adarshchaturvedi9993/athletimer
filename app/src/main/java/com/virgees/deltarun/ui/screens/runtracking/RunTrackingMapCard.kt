package com.virgees.deltarun.ui.screens.runtracking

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import com.virgees.deltarun.ui.components.RunMapView
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter

@Composable
internal fun RunTrackingMapCard(
    gpsTelemetry: GpsRunTelemetry,
    isRunning: Boolean,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    bestRouteRightText: String?,
    onDownloadMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val isDark = colors.isDark
    ReferenceModalCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(
                        if (gpsTelemetry.splits.isNotEmpty()) {
                            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        } else {
                            RoundedCornerShape(24.dp)
                        }
                    )
            ) {
                RunMapView(
                    points = gpsTelemetry.routePoints,
                    currentLat = gpsTelemetry.currentLatitude,
                    currentLon = gpsTelemetry.currentLongitude,
                    currentBearingDeg = gpsTelemetry.currentBearingDeg,
                    isActive = isRunning,
                    animationsEnabled = settings.animationsEnabled,
                    mapState = offlineMapState,
                    onDownloadMap = onDownloadMap,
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
                        color = (if (isDark) ReferenceModalFillDark else colors.cardBackground).copy(alpha = 0.88f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (isDark) ReferenceInsetBorderDark else colors.hairline),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = mapMetaText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SoraFontFamily,
                                fontFeatureSettings = "tnum",
                                color = if (isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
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
                        .background(if (isDark) ReferenceModalFillDark else colors.cardBackground)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    gpsTelemetry.splits.forEach { split ->
                        Surface(
                            color = if (isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                            shape = CircleShape,
                            border = BorderStroke(0.8.dp, if (isDark) ReferenceInsetBorderDark else colors.hairline)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.split_chip_format,
                                    split.distanceMeters,
                                    TimeFormatter.formatPace(split.paceSecPerKm)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SoraFontFamily,
                                    fontFeatureSettings = "tnum",
                                    color = if (isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
