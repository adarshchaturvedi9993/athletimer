package com.virgees.deltarun.ui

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
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdManager
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.ui.components.SprintStartSequenceOverlay
import com.virgees.deltarun.ui.components.UpdateAvailableDialog
import com.virgees.deltarun.ui.components.WhatsNewDialog
import com.virgees.deltarun.ui.legal.LegalDocumentType
import com.virgees.deltarun.ui.screens.LegalDocumentDialog
import com.virgees.deltarun.ui.screens.settings.openExternalLink
import com.virgees.deltarun.update.GitHubReleaseInfo
import kotlinx.coroutines.delay

@Composable
internal fun DeltaRunRootLifecycleEffects(
    activity: ComponentActivity,
    viewModel: DeltaRunViewModel,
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
    isResultScreenVisible: Boolean = true,
    hasAnyRunDialogOpen: Boolean = false,
    supportsSelfUpdateCheck: Boolean,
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
        if (!showSplash && !needsLegalConsent) {
            adManager.markColdStartSplashFinished(activity)
        }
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
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                Lifecycle.Event.ON_STOP -> {
                    if (latestIsCountingDown) {
                        viewModel.cancelStartSequence(fromVolume = false)
                    }
                    viewModel.onAppBackgrounded()
                }
                else -> Unit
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

    LaunchedEffect(stopwatchState.isStartSequenceActive) {
        if (stopwatchState.isStartSequenceActive) {
            adManager.loadInterstitialAd()
        }
    }

    val latestStatus by rememberUpdatedState(stopwatchState.status)
    val latestDistance by rememberUpdatedState(stopwatchState.selectedDistance)
    val latestCoolDownEnabled by rememberUpdatedState(settings.coolDownGuideEnabled)
    val latestIsResultScreenVisible by rememberUpdatedState(isResultScreenVisible)
    val latestHasAnyRunDialogOpen by rememberUpdatedState(hasAnyRunDialogOpen)
    var previousStopwatchStatus by remember { mutableStateOf(stopwatchState.status) }
    LaunchedEffect(stopwatchState.status) {
        val prev = previousStopwatchStatus
        val current = stopwatchState.status
        previousStopwatchStatus = current
        if (current == StopwatchStatus.RUNNING && prev != StopwatchStatus.RUNNING) {
            adManager.loadInterstitialAd()
        }
        if ((prev == StopwatchStatus.RUNNING || prev == StopwatchStatus.PAUSED) &&
            current == StopwatchStatus.COMPLETED
        ) {
            val wasLongRun = stopwatchState.selectedDistance == SprintDistance.LONG_RUN
            val completedElapsedMs = stopwatchState.elapsedMs
            delay(450L)
            if (latestStatus != StopwatchStatus.COMPLETED) return@LaunchedEffect
            val triggerCoolDownIfEligible = {
                if (wasLongRun &&
                    latestStatus == StopwatchStatus.COMPLETED &&
                    latestDistance == SprintDistance.LONG_RUN &&
                    latestCoolDownEnabled
                ) {
                    onShowCoolDownGuide()
                }
            }
            fun canPresentPostRunInterstitialUi(): Boolean {
                return latestStatus == StopwatchStatus.COMPLETED &&
                    latestIsResultScreenVisible &&
                    !latestHasAnyRunDialogOpen &&
                    lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            }
            if (!canPresentPostRunInterstitialUi()) {
                var waitedMs = 0L
                while (waitedMs < POST_RUN_DIALOG_WAIT_TIMEOUT_MS &&
                    latestStatus == StopwatchStatus.COMPLETED &&
                    !canPresentPostRunInterstitialUi()
                ) {
                    delay(POST_RUN_DIALOG_WAIT_POLL_MS)
                    waitedMs += POST_RUN_DIALOG_WAIT_POLL_MS
                }
            }
            if (latestStatus != StopwatchStatus.COMPLETED) return@LaunchedEffect
            if (!canPresentPostRunInterstitialUi()) {
                triggerCoolDownIfEligible()
                return@LaunchedEffect
            }
            adManager.showRewardedOnRunCompleted(
                activity = activity,
                runElapsedMs = completedElapsedMs
            ) {
                triggerCoolDownIfEligible()
            }
        }
    }

    LaunchedEffect(supportsSelfUpdateCheck, autoAvailableUpdate, showSplash, needsLegalConsent) {
        if (!supportsSelfUpdateCheck) return@LaunchedEffect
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

    DeltaRunFeedbackEffects(
        activity = activity,
        viewModel = viewModel,
        settingsViewModel = settingsViewModel,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun DeltaRunRootStageDialogs(
    activity: ComponentActivity,
    viewModel: DeltaRunViewModel,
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
    supportsSelfUpdateCheck: Boolean,
    autoUpdateDialogRelease: GitHubReleaseInfo?,
    onDismissOnboardingLegalDoc: () -> Unit,
    onToggleTheme: (() -> Unit)? = null
) {
    onboardingLegalDoc?.let { docType ->
        LegalDocumentDialog(
            docType = docType,
            onDismiss = onDismissOnboardingLegalDoc,
            onToggleTheme = onToggleTheme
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

    if (supportsSelfUpdateCheck) {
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
    }

    if (!showSplash && !needsLegalConsent) {
        SprintStartSequenceOverlay(
            phase = stopwatchState.startSequencePhase,
            animationsEnabled = animationsEnabled,
            onCancel = { viewModel.cancelStartSequence(fromVolume = false) },
            onToggleTheme = onToggleTheme
        )
    }
}

internal const val POST_RUN_DIALOG_WAIT_TIMEOUT_MS = 5_000L
private const val POST_RUN_DIALOG_WAIT_POLL_MS = 100L
