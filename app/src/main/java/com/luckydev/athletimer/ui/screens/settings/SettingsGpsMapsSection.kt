package com.luckydev.athletimer.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.map.MapDownloadStatus
import com.luckydev.athletimer.map.MapNetworkState
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import java.util.Locale

@Composable
internal fun SettingsGpsMapsSection(
    offlineMapState: OfflineMapUiState,
    autoDownloadOfflineMap: Boolean,
    onSetAutoDownloadOfflineMap: (Boolean) -> Unit,
    onDownload10KmMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onClearMapCache: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    SettingsSection(title = stringResource(R.string.map_section_title)) {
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
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, downloadTint.copy(alpha = 0.45f))
            ) {
                Text(
                    text = downloadLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = downloadTint,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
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
                    imageVector = Icons.Filled.SatelliteAlt,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(
                        R.string.settings_map_tiles_cached_format,
                        offlineMapState.cachedTileCount,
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
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = if (offlineMapState.isDataSaverActive) {
                            stringResource(R.string.settings_map_saver_format, offlineMapState.sessionDataText)
                        } else {
                            stringResource(R.string.settings_map_session_format, offlineMapState.sessionDataText)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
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
                    offlineMapState.downloadedTiles,
                    offlineMapState.totalTiles,
                    (offlineMapState.progressFraction * 100).toInt()
                ),
                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        offlineMapState.errorMessage?.let { errorMsg ->
            Text(
                text = errorMsg,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.danger),
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

        SettingsToggleRow(
            title = stringResource(R.string.map_auto_download_title),
            subtitle = stringResource(R.string.map_auto_download_desc),
            checked = autoDownloadOfflineMap,
            onCheckedChange = onSetAutoDownloadOfflineMap,
            testTag = "switch_auto_download_map"
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (offlineMapState.downloadStatus == MapDownloadStatus.DOWNLOADING) {
                OutlinedButton(
                    onClick = onCancelMapDownload,
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cancel_10km_map_button")
                ) {
                    Text(
                        text = stringResource(R.string.map_cancel_cta),
                        color = colors.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onDownload10KmMap,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = if (colors.isDark) colors.background else Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("download_10km_map_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (offlineMapState.downloadStatus == MapDownloadStatus.READY_OFFLINE) {
                            stringResource(R.string.map_redownload_10km_cta)
                        } else {
                            stringResource(R.string.map_download_10km_cta)
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onClearMapCache,
                enabled = offlineMapState.cachedTileCount > 0,
                border = BorderStroke(1.dp, colors.divider),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("clear_10km_map_button")
            ) {
                Text(
                    text = stringResource(R.string.map_clear_cache_cta),
                    color = if (offlineMapState.cachedTileCount > 0) colors.primaryText else colors.secondaryText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
