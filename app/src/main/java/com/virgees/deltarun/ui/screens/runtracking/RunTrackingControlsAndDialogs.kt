package com.virgees.deltarun.ui.screens.runtracking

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
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.map.MapVisualStyle
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightShareData
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.FullScreenRunMapDialog
import com.virgees.deltarun.ui.components.LocationDisclosureMode
import com.virgees.deltarun.ui.components.LocationPermissionDisclosureDialog
import com.virgees.deltarun.ui.components.SessionInterruptedDialog
import com.virgees.deltarun.ui.components.ShareHighlightStudioDialog
import com.virgees.deltarun.ui.components.UnfinishedSessionActiveDialog
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter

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
    val colors = LocalDeltaRunColors.current
    val isDark = colors.isDark
    val pillHeight = btnHeight.coerceAtLeast(48.dp)

    when (status) {
        StopwatchStatus.READY -> {
            com.virgees.deltarun.ui.components.ReferencePrimaryPillButton(
                text = stringResource(R.string.action_start),
                leadingIcon = Icons.Filled.PlayArrow,
                onClick = onStartOrResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pillHeight)
                    .testTag("${tagPrefix}_start_button")
            )
        }

        StopwatchStatus.RUNNING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton(
                    text = stringResource(R.string.action_pause),
                    leadingIcon = Icons.Filled.Pause,
                    onClick = onPause,
                    modifier = Modifier
                        .weight(1f)
                        .height(pillHeight)
                        .testTag("${tagPrefix}_pause_button")
                )

                com.virgees.deltarun.ui.components.ReferenceDangerPillButton(
                    text = stringResource(R.string.hud_finish_run_cta),
                    leadingIcon = Icons.Filled.Stop,
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(pillHeight)
                        .testTag("${tagPrefix}_stop_button")
                )
            }
        }

        StopwatchStatus.PAUSED -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.virgees.deltarun.ui.components.ReferencePrimaryPillButton(
                    text = stringResource(R.string.action_resume),
                    leadingIcon = Icons.Filled.PlayArrow,
                    onClick = onStartOrResume,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(pillHeight)
                        .testTag("${tagPrefix}_resume_button")
                )

                com.virgees.deltarun.ui.components.ReferenceDangerPillButton(
                    text = stringResource(R.string.hud_finish_run_cta),
                    leadingIcon = Icons.Filled.Stop,
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(pillHeight)
                        .testTag("${tagPrefix}_stop_button")
                )

                com.virgees.deltarun.ui.components.ReferenceCircularIconButton(
                    icon = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.action_new_run),
                    onClick = onNewRun,
                    visualSize = pillHeight,
                    modifier = Modifier.testTag("${tagPrefix}_reset_button")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.virgees.deltarun.ui.components.ReferenceCreamPillButton(
                        text = if (routePointsCount >= 2) {
                            stringResource(R.string.share_highlight_cta)
                        } else {
                            stringResource(R.string.share_run_highlight_cta)
                        },
                        leadingIcon = Icons.Filled.Share,
                        onClick = onShareClick,
                        modifier = Modifier
                            .weight(1.15f)
                            .height(pillHeight)
                            .testTag("${tagPrefix}_share_button")
                    )

                    com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton(
                        text = stringResource(R.string.action_new_run),
                        leadingIcon = Icons.Filled.Refresh,
                        onClick = onNewRun,
                        modifier = Modifier
                            .weight(1f)
                            .height(pillHeight)
                            .testTag("${tagPrefix}_new_run_button")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.virgees.deltarun.ui.components.ReferencePrimaryPillButton(
                        text = stringResource(R.string.long_run_cooldown_pill),
                        leadingIcon = Icons.Filled.Spa,
                        onClick = onOpenCoolDown,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("${tagPrefix}_cooldown_button")
                    )

                    com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton(
                        text = stringResource(R.string.long_run_view_history),
                        onClick = onOpenHistory,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("${tagPrefix}_history_button")
                    )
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
    onConfirmStopWithMetadata: (SessionLogMetadata) -> Unit = { _ -> onConfirmStop() },
    onDiscardFromFinish: () -> Unit = {},
    onDismissStopConfirmation: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onSaveInterrupted: () -> Unit,
    onResumeInterrupted: () -> Unit,
    onDiscardInterrupted: () -> Unit,
    onToggleTheme: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current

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
            onToggleTheme = onToggleTheme,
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
        FinishRunSheetDialog(
            modeLabel = stopDialogModeName,
            uiState = uiState,
            gpsTelemetry = gpsTelemetry,
            settings = settings,
            offlineMapState = offlineMapState,
            onSave = onConfirmStopWithMetadata,
            onResume = onDismissStopConfirmation,
            onDiscard = {
                onDismissStopConfirmation()
                onDiscardFromFinish()
            }
        )
    }

    if (uiState.pendingDiscardConfirmation) {
        UnfinishedSessionActiveDialog(
            onConfirmDiscard = onConfirmDiscard,
            onDismissKeep = onDismissDiscard
        )
    }

    uiState.interruptedSession?.let { interrupted ->
        val formattedTime = TimeFormatter.formatStopwatch(interrupted.elapsedMs, settings.showCentiseconds)
        SessionInterruptedDialog(
            modeLabel = interrupted.distance.code,
            formattedTime = formattedTime,
            onResume = onResumeInterrupted,
            onDiscard = onDiscardInterrupted,
            onSaveRecord = onSaveInterrupted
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
