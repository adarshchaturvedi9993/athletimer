package com.virgees.deltarun.ui.screens.settings

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.map.MapDownloadStatus
import com.virgees.deltarun.map.MapNetworkState
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.map.OfflineRegionSummary
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceEmeraldBgDark
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import java.util.Locale

@Composable
internal fun SettingsOfflineStatusBlock(
    offlineMapState: OfflineMapUiState
) {
    val colors = LocalDeltaRunColors.current
    val networkLabel = when (offlineMapState.networkState) {
        MapNetworkState.ONLINE_WIFI -> stringResource(R.string.settings_map_online_wifi)
        MapNetworkState.ONLINE_CELLULAR -> stringResource(R.string.settings_map_online_cell)
        MapNetworkState.OFFLINE -> stringResource(R.string.settings_map_offline)
    }
    val networkTint = when (offlineMapState.networkState) {
        MapNetworkState.OFFLINE -> colors.danger
        else -> colors.success
    }
    val downloadLabel = when (offlineMapState.downloadStatus) {
        MapDownloadStatus.READY_OFFLINE -> stringResource(R.string.map_status_ready)
        MapDownloadStatus.DOWNLOADING -> stringResource(R.string.map_status_syncing)
        MapDownloadStatus.WAITING_FOR_GPS -> stringResource(R.string.map_status_waiting_gps)
        MapDownloadStatus.WAITING_FOR_NETWORK -> stringResource(R.string.map_status_waiting_net)
        MapDownloadStatus.NOT_DOWNLOADED -> stringResource(R.string.map_status_not_cached)
        MapDownloadStatus.FAILED -> stringResource(R.string.settings_map_retry)
    }
    val downloadTint = when (offlineMapState.downloadStatus) {
        MapDownloadStatus.READY_OFFLINE -> colors.success
        MapDownloadStatus.DOWNLOADING -> colors.accent
        MapDownloadStatus.FAILED -> colors.danger
        else -> colors.secondaryAccent
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (offlineMapState.isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                contentDescription = null,
                tint = networkTint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = networkLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = networkTint,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Surface(
            color = downloadTint.copy(alpha = 0.16f),
            shape = CircleShape,
            border = BorderStroke(0.75.dp, downloadTint.copy(alpha = 0.5f))
        ) {
            Text(
                text = downloadLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = downloadTint,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Map,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(
                    R.string.settings_map_tiles_cached_format,
                    offlineMapState.regionCount,
                    offlineMapState.cachedSizeMbText
                ),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = colors.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (offlineMapState.isDataSaverActive) {
                        stringResource(R.string.settings_map_saver_format, offlineMapState.sessionDataText)
                    } else {
                        stringResource(R.string.settings_map_session_format, offlineMapState.sessionDataText)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SoraFontFamily,
                        fontFeatureSettings = "tnum",
                        color = colors.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            if (offlineMapState.centerLatitude != null && offlineMapState.centerLongitude != null) {
                Text(
                    text = String.format(
                        Locale.US,
                        "%.3f, %.3f",
                        offlineMapState.centerLatitude,
                        offlineMapState.centerLongitude
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SoraFontFamily,
                        fontFeatureSettings = "tnum",
                        color = colors.secondaryText
                    )
                )
            }
        }
    }

    if (offlineMapState.downloadStatus == MapDownloadStatus.DOWNLOADING) {
        val animatedProgress by animateFloatAsState(
            targetValue = offlineMapState.progressFraction.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            label = "offline_map_progress"
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            color = if (colors.isDark) ReferenceAmberSolid else colors.warning,
            trackColor = if (colors.isDark) ReferenceInsetFillDark else colors.divider,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
        Text(
            text = stringResource(
                R.string.settings_map_download_progress_format,
                offlineMapState.downloadedResources,
                offlineMapState.totalResources,
                (offlineMapState.progressFraction * 100).toInt()
            ),
            style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    val isFailed = offlineMapState.downloadStatus == MapDownloadStatus.FAILED
    val isOffline = offlineMapState.networkState == MapNetworkState.OFFLINE
    val statusDetailText = offlineMapState.errorMessage?.takeIf { it.isNotBlank() } ?: when {
        isFailed -> stringResource(R.string.settings_map_failed_hint)
        isOffline -> stringResource(R.string.settings_map_offline_hint)
        else -> null
    }
    if (statusDetailText != null) {
        val bannerColor = if (isFailed) colors.danger else colors.warning
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            color = bannerColor.copy(alpha = 0.11f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.5.dp, bannerColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isFailed) Icons.Filled.ErrorOutline else Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = bannerColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = statusDetailText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (colors.isDark) colors.primaryText else bannerColor,
                        lineHeight = 15.sp
                    )
                )
            }
        }
    }
}

@Composable
internal fun SettingsSavedRegionsList(
    regions: List<OfflineRegionSummary>,
    onDeleteRegion: (Long) -> Unit
) {
    if (regions.isEmpty()) return
    val colors = LocalDeltaRunColors.current
    HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
    Text(
        text = stringResource(R.string.map_saved_regions_title),
        style = MaterialTheme.typography.labelMedium.copy(
            color = colors.secondaryText,
            fontWeight = FontWeight.Bold
        )
    )
    Spacer(modifier = Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        regions.forEach { region ->
            Surface(
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                border = BorderStroke(0.75.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offline_region_row_${region.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = region.name,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val emeraldTone = if (colors.isDark) ReferenceEmeraldBright else colors.success
                            Surface(
                                color = if (colors.isDark) ReferenceEmeraldBgDark else colors.success.copy(alpha = 0.14f),
                                shape = CircleShape,
                                border = BorderStroke(0.5.dp, emeraldTone.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = emeraldTone,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.offline_saved_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = RobotoCondensedFontFamily,
                                            color = emeraldTone,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            letterSpacing = 0.5.sp
                                        )
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(
                                R.string.map_region_subtitle_format,
                                region.sizeMbText,
                                region.completedResourceCount,
                                region.requiredResourceCount
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onDeleteRegion(region.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_offline_region_${region.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.map_delete_region_desc),
                            tint = colors.danger
                        )
                    }
                }
            }
        }
    }
}
