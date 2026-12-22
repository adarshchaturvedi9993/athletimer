package com.virgees.deltarun.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightShareData
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.LocalReportRunDialogOpen
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.CustomTargetConfigModalSheet
import com.virgees.deltarun.ui.components.LocationDisclosureMode
import com.virgees.deltarun.ui.components.LocationPermissionDisclosureDialog
import com.virgees.deltarun.ui.components.SessionInterruptedDialog
import com.virgees.deltarun.ui.components.ShareHighlightStudioDialog
import com.virgees.deltarun.ui.components.UnfinishedSessionActiveDialog
import com.virgees.deltarun.ui.screens.runtracking.FinishRunSheetDialog
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeDialogs(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    showTargetConfigSheet: Boolean,
    showShareHighlightDialog: Boolean,
    showLocationDisclosure: Boolean,
    unlockedTemplateIds: Set<String>,
    rewardedAdStatus: AdLoadStatus,
    isNetworkConnected: Boolean,
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit,
    onConfirmCustomRun: (Int, Boolean, Int) -> Unit,
    onDismissTargetConfig: () -> Unit,
    onDismissShareHighlight: () -> Unit,
    onConfirmStop: () -> Unit,
    onConfirmStopWithMetadata: (SessionLogMetadata) -> Unit = { _ -> onConfirmStop() },
    onDiscardFromFinish: () -> Unit = {},
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    onDismissStopConfirmation: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onSaveInterrupted: () -> Unit,
    onResumeInterrupted: () -> Unit,
    onDiscardInterrupted: () -> Unit,
    onContinueLocationDisclosure: () -> Unit,
    onDismissLocationDisclosure: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val reportRunDialogOpen = LocalReportRunDialogOpen.current
    val anyHomeModalOpen = showTargetConfigSheet || showShareHighlightDialog || showLocationDisclosure
    DisposableEffect(anyHomeModalOpen) {
        reportRunDialogOpen("home_dialogs", anyHomeModalOpen)
        onDispose { reportRunDialogOpen("home_dialogs", false) }
    }

    if (showTargetConfigSheet) {
        CustomTargetConfigModalSheet(
            initialCustomMeters = uiState.customTargetMeters,
            initialCustomTargetTimeSeconds = uiState.customTargetTimeSeconds,
            initialCustomGpsEnabled = uiState.customGpsEnabled,
            onConfirmCustomRun = onConfirmCustomRun,
            onDismiss = onDismissTargetConfig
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
            onDismiss = onDismissShareHighlight
        )
    }

    if (uiState.pendingStopConfirmation) {
        FinishRunSheetDialog(
            modeLabel = uiState.selectedDistance.code,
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
