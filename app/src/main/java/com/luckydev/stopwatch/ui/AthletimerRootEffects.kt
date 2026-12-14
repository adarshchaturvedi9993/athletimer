package com.luckydev.stopwatch.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.ads.AdManager
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.StopwatchStatus
import com.luckydev.stopwatch.ui.components.SprintStartSequenceOverlay
import com.luckydev.stopwatch.ui.components.UpdateAvailableDialog
import com.luckydev.stopwatch.ui.components.WhatsNewDialog
import com.luckydev.stopwatch.ui.legal.LegalDocumentType
import com.luckydev.stopwatch.ui.screens.LegalDocumentDialog
import com.luckydev.stopwatch.ui.screens.settings.openExternalLink
import com.luckydev.stopwatch.update.GitHubReleaseInfo
import kotlinx.coroutines.delay

@Composable
internal fun AthletimerRootLifecycleEffects(
    activity: ComponentActivity,
    viewModel: AthletimerViewModel,
    settingsViewModel: SettingsViewModel,
    adManager: AdManager,
    stopwatchState: StopwatchUiState,
    settings: AppSettings,
    isDark: Boolean,
    showSplash: Boolean,
    needsLegalConsent: Boolean,
    showWarmUpGuide: Boolean,
    showCoolDownGuide: Boolean,
    hasActiveModal: Boolean,
    autoAvailableUpdate: GitHubReleaseInfo?,
    snackbarHostState: SnackbarHostState,
    onShowCoolDownGuide: () -> Unit
) {
    val hostView = LocalView.current
    LaunchedEffect(isDark) {
        val controller = WindowCompat.getInsetsController(activity.window, hostView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }

    LaunchedEffect(
        showSplash,
        needsLegalConsent,
        showWarmUpGuide,
        showCoolDownGuide,
        hasActiveModal,
        stopwatchState.isStartSequenceActive
    ) {
        adManager.setUiSurfaceBlocked(
            showSplash ||
                needsLegalConsent ||
                showWarmUpGuide ||
                showCoolDownGuide ||
                hasActiveModal ||
                stopwatchState.isStartSequenceActive
        )
    }

    val shouldKeepAwake = settings.keepScreenAwake || stopwatchState.isStartSequenceActive
    DisposableEffect(shouldKeepAwake) {
        if (shouldKeepAwake) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val latestIsCountingDown by rememberUpdatedState(stopwatchState.isStartSequenceCountingDown)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && latestIsCountingDown) {
                viewModel.cancelStartSequence(fromVolume = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(activity) {
        val screenOffReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF && latestIsCountingDown) {
                    viewModel.cancelStartSequence(fromVolume = false)
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.registerReceiver(screenOffReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            activity.registerReceiver(screenOffReceiver, filter)
        }
        onDispose {
            runCatching { activity.unregisterReceiver(screenOffReceiver) }
        }
    }

    val latestStatus by rememberUpdatedState(stopwatchState.status)
    val latestDistance by rememberUpdatedState(stopwatchState.selectedDistance)
    val latestCoolDownEnabled by rememberUpdatedState(settings.coolDownGuideEnabled)
    var previousStopwatchStatus by remember { mutableStateOf(stopwatchState.status) }
    LaunchedEffect(stopwatchState.status) {
        val prev = previousStopwatchStatus
        val current = stopwatchState.status
        previousStopwatchStatus = current
        if ((prev == StopwatchStatus.RUNNING || prev == StopwatchStatus.PAUSED) &&
            current == StopwatchStatus.COMPLETED
        ) {
            val wasLongRun = stopwatchState.selectedDistance == SprintDistance.LONG_RUN
            val completedElapsedMs = stopwatchState.elapsedMs
            delay(450L)
            if (latestStatus != StopwatchStatus.COMPLETED) return@LaunchedEffect
            adManager.showRewardedOnRunCompleted(
                activity = activity,
                runElapsedMs = completedElapsedMs
            ) {
                if (wasLongRun &&
                    latestStatus == StopwatchStatus.COMPLETED &&
                    latestDistance == SprintDistance.LONG_RUN &&
                    latestCoolDownEnabled
                ) {
                    onShowCoolDownGuide()
                }
            }
        }
    }

    LaunchedEffect(autoAvailableUpdate, showSplash, needsLegalConsent) {
        val release = autoAvailableUpdate ?: return@LaunchedEffect
        if (!showSplash && !needsLegalConsent) {
            val res = snackbarHostState.showSnackbar(
                message = activity.getString(R.string.update_snackbar_available_format, release.displayVersion),
                actionLabel = activity.getString(R.string.update_snackbar_view_cta),
                duration = SnackbarDuration.Long
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.openAutoUpdateDetails(release)
            } else {
                viewModel.dismissAutoUpdateBanner()
            }
        }
    }

    AthletimerFeedbackEffects(
        activity = activity,
        viewModel = viewModel,
        settingsViewModel = settingsViewModel,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun AthletimerRootStageDialogs(
    activity: ComponentActivity,
    viewModel: AthletimerViewModel,
    stopwatchState: StopwatchUiState,
    animationsEnabled: Boolean,
    showSplash: Boolean,
    needsLegalConsent: Boolean,
    showWarmUpGuide: Boolean,
    showCoolDownGuide: Boolean,
    hasOtherModal: Boolean,
    showVolumeMusicDialog: Boolean,
    showWhatsNewDialog: Boolean,
    whatsNewMinVersionExclusive: Int?,
    onboardingLegalDoc: LegalDocumentType?,
    autoUpdateDialogRelease: GitHubReleaseInfo?,
    onDismissOnboardingLegalDoc: () -> Unit
) {
    onboardingLegalDoc?.let { docType ->
        LegalDocumentDialog(
            docType = docType,
            onDismiss = onDismissOnboardingLegalDoc
        )
    }

    if (!showSplash &&
        !needsLegalConsent &&
        !showWarmUpGuide &&
        !showCoolDownGuide &&
        !hasOtherModal &&
        !showVolumeMusicDialog &&
        showWhatsNewDialog
    ) {
        WhatsNewDialog(
            minVersionCodeExclusive = whatsNewMinVersionExclusive,
            onDismiss = viewModel::dismissWhatsNewDialog
        )
    }

    autoUpdateDialogRelease?.let { release ->
        val openErrorMsg = activity.getString(R.string.connect_open_error)
        UpdateAvailableDialog(
            release = release,
            onOpenDownloadPage = { url ->
                openExternalLink(activity, url, openErrorMsg)
            },
            onDismiss = viewModel::dismissAutoUpdateDetails
        )
    }

    if (!showSplash && !needsLegalConsent) {
        SprintStartSequenceOverlay(
            phase = stopwatchState.startSequencePhase,
            animationsEnabled = animationsEnabled,
            onCancel = { viewModel.cancelStartSequence(fromVolume = false) }
        )
    }
}
