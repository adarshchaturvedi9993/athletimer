package com.luckydev.deltarun.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.map.MapDownloadStatus
import com.luckydev.deltarun.map.MapNetworkState
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.map.OfflineRegionSummary
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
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
            color = downloadTint.copy(alpha = 0.14f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = downloadLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = downloadTint,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
                        fontFamily = JetBrainsMonoFontFamily,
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
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum",
                        color = colors.secondaryText
                    )
                )
            }
        }
    }

    if (offlineMapState.downloadStatus == MapDownloadStatus.DOWNLOADING) {
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { offlineMapState.progressFraction },
            color = colors.accent,
            trackColor = colors.divider,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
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
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offline_region_row_${region.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = region.name,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
