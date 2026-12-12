package com.luckydev.athletimer.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.map.MapVisualStyle
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.share.HighlightShareData
import com.luckydev.athletimer.share.HighlightTemplateStyle
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.components.FullScreenRunMapDialog
import com.luckydev.athletimer.ui.components.LocationDisclosureMode
import com.luckydev.athletimer.ui.components.LocationPermissionDisclosureDialog
import com.luckydev.athletimer.ui.components.ShareHighlightStudioDialog
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun RunTrackingBottomControls(
    tagPrefix: String,
    status: StopwatchStatus,
    routePointsCount: Int,
    btnHeight: Dp,
    isCompactScreen: Boolean,
    primaryContentColor: Color,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onNewRun: () -> Unit,
    onShareClick: () -> Unit,
    onOpenCoolDown: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    when (status) {
        StopwatchStatus.READY -> {
            Button(
                onClick = onStartOrResume,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(btnHeight)
                    .testTag("${tagPrefix}_start_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_start),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        StopwatchStatus.RUNNING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPause,
                    border = BorderStroke(1.2.dp, colors.divider),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(btnHeight)
                        .testTag("${tagPrefix}_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = null,
                        tint = colors.primaryText
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_pause),
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(btnHeight)
                        .testTag("${tagPrefix}_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_stop),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        StopwatchStatus.PAUSED -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartOrResume,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(btnHeight)
                        .testTag("${tagPrefix}_resume_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_resume),
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(btnHeight)
                        .testTag("${tagPrefix}_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_stop),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onNewRun,
                    border = BorderStroke(1.dp, colors.divider),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(btnHeight)
                        .testTag("${tagPrefix}_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.action_new_run),
                        tint = colors.primaryText
                    )
                }
            }
        }

        StopwatchStatus.COMPLETED -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onShareClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = primaryContentColor
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(btnHeight)
                            .testTag("${tagPrefix}_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (routePointsCount >= 2) {
                                stringResource(R.string.share_highlight_cta)
                            } else {
                                stringResource(R.string.share_run_highlight_cta)
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompactScreen) 12.sp else 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onNewRun,
                        border = BorderStroke(1.dp, colors.divider),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(btnHeight)
                            .testTag("${tagPrefix}_new_run_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.action_new_run),
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompactScreen) 12.sp else 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCoolDown,
                        border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("${tagPrefix}_cooldown_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = null,
                            tint = colors.secondaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.long_run_cooldown_pill),
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isCompactScreen) 11.5.sp else 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenHistory,
                        border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("${tagPrefix}_history_button")
                    ) {
                        Text(
                            text = stringResource(R.string.long_run_view_history),
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isCompactScreen) 11.5.sp else 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RunTrackingDialogs(
    stopDialogModeName: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    isRunning: Boolean,
    primaryContentColor: Color,
    unlockedTemplateIds: Set<String>,
    rewardedAdStatus: AdLoadStatus,
    isNetworkConnected: Boolean,
    showFullScreenMap: Boolean,
    showShareHighlightDialog: Boolean,
    showLocationDisclosure: Boolean,
    onDismissFullScreenMap: () -> Unit,
    onShareFromMap: () -> Unit,
    onDismissShareHighlightDialog: () -> Unit,
    onContinueLocationDisclosure: () -> Unit,
    onDismissLocationDisclosure: () -> Unit,
    onDownloadMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onClearMapCache: () -> Unit,
    onSelectMapStyle: (MapVisualStyle) -> Unit = {},
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit,
    onConfirmStop: () -> Unit,
    onDismissStopConfirmation: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onSaveInterrupted: () -> Unit,
    onResumeInterrupted: () -> Unit,
    onDiscardInterrupted: () -> Unit
) {
    val colors = LocalAthletimerColors.current

    if (showFullScreenMap) {
        FullScreenRunMapDialog(
            points = gpsTelemetry.routePoints,
            currentLat = gpsTelemetry.currentLatitude,
            currentLon = gpsTelemetry.currentLongitude,
            currentBearingDeg = gpsTelemetry.currentBearingDeg,
            exactDistanceCm = gpsTelemetry.exactDistanceCm,
            avgPaceSecPerKm = gpsTelemetry.avgPaceSecPerKm,
            isActive = isRunning,
            animationsEnabled = settings.animationsEnabled,
            mapState = offlineMapState,
            initialVisualStyle = settings.mapVisualStyle,
            onVisualStyleSelected = onSelectMapStyle,
            onDownloadMap = onDownloadMap,
            onCancelDownload = onCancelMapDownload,
            onShareClick = onShareFromMap,
            onDismiss = onDismissFullScreenMap
        )
    }

    if (showShareHighlightDialog) {
        val shareData = remember(showShareHighlightDialog) {
            HighlightShareData.fromLiveRun(uiState, gpsTelemetry)
        }
        ShareHighlightStudioDialog(
            data = shareData,
            showCentiseconds = settings.showCentiseconds,
            unlockedTemplateIds = unlockedTemplateIds,
            rewardedAdStatus = rewardedAdStatus,
            isNetworkConnected = isNetworkConnected,
            onWatchAdToUnlockTemplate = onWatchAdToUnlockTemplate,
            onDismiss = onDismissShareHighlightDialog
        )
    }

    if (uiState.pendingStopConfirmation) {
        val formattedTime = TimeFormatter.formatStopwatch(uiState.elapsedMs, settings.showCentiseconds)
        AlertDialog(
            onDismissRequest = onDismissStopConfirmation,
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_stop_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_stop_message,
                        stopDialogModeName,
                        formattedTime
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    )
                ) {
                    Text(stringResource(R.string.action_save_record), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissStopConfirmation) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }

    if (uiState.pendingDiscardConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissDiscard,
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_discard_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(R.string.dialog_discard_message),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmDiscard,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.action_discard), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscard) {
                    Text(stringResource(R.string.action_keep_running), color = colors.accent)
                }
            }
        )
    }

    uiState.interruptedSession?.let { interrupted ->
        val formattedTime = TimeFormatter.formatStopwatch(interrupted.elapsedMs, settings.showCentiseconds)
        AlertDialog(
            onDismissRequest = {},
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_recovered_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_recovered_message,
                        interrupted.distance.code,
                        formattedTime
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSaveInterrupted,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = primaryContentColor
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.action_save_record), fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = onDiscardInterrupted,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.action_discard), color = colors.danger)
                        }
                        OutlinedButton(
                            onClick = onResumeInterrupted,
                            border = BorderStroke(1.dp, colors.divider),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.action_resume), color = colors.primaryText)
                        }
                    }
                }
            }
        )
    }

    if (showLocationDisclosure) {
        LocationPermissionDisclosureDialog(
            mode = LocationDisclosureMode.FOREGROUND,
            onContinue = onContinueLocationDisclosure,
            onDismiss = onDismissLocationDisclosure
        )
    }
}
