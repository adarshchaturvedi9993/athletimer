package com.luckydev.deltarun

import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.AdManager
import com.luckydev.deltarun.ads.AdsUiState
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.engine.StartSequencePhase
import com.luckydev.deltarun.engine.StopwatchCoordinator
import com.luckydev.deltarun.engine.StopwatchEngine
import com.luckydev.deltarun.health.HealthConnectManager
import com.luckydev.deltarun.location.GpsRunTracker
import com.luckydev.deltarun.map.MapNetworkState
import com.luckydev.deltarun.map.OfflineMapRepository
import com.luckydev.deltarun.ui.DeltaRunRootLifecycleEffects
import com.luckydev.deltarun.ui.DeltaRunViewModel
import com.luckydev.deltarun.ui.POST_RUN_DIALOG_WAIT_TIMEOUT_MS
import com.luckydev.deltarun.ui.SettingsViewModel
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import com.luckydev.deltarun.update.GitHubUpdateChecker
import com.luckydev.deltarun.update.HttpResponse
import com.luckydev.deltarun.update.HttpTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PostRunInterstitialEffectsUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class RecordingAdManager : AdManager {
        var loadInterstitialCalls = 0
            private set
        var showRunCompletedCalls = 0
            private set

        override val canRequestAdsFlow: StateFlow<Boolean> = MutableStateFlow(true)
        override val isPrivacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false)
        override val isNetworkConnected: StateFlow<Boolean> = MutableStateFlow(true)
        override val appOpenStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val interstitialStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.READY)
        override val rewardedStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val rewardedInterstitialStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val nativeStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val nativeAd: StateFlow<NativeAd?> = MutableStateFlow(null)
        override val isRewardedReady: StateFlow<Boolean> = MutableStateFlow(false)
        override val isInterstitialReady: StateFlow<Boolean> = MutableStateFlow(true)
        override val proInsightsUnlocked: StateFlow<Boolean> = MutableStateFlow(false)
        override val shareAndExportUnlocked: StateFlow<Boolean> = MutableStateFlow(false)
        override val focusModeUntilMs: StateFlow<Long> = MutableStateFlow(0L)
        override val isFocusModeActive: StateFlow<Boolean> = MutableStateFlow(false)
        override val adsUiState: StateFlow<AdsUiState> = MutableStateFlow(AdsUiState())

        override fun initialize() = Unit
        override fun release() = Unit
        override fun requestConsentAndInitializeAds(activity: Activity) = Unit
        override fun showPrivacyOptionsForm(activity: Activity, onComplete: (String?) -> Unit) = onComplete(null)
        override fun resetSessionRewards() = Unit
        override fun setUiSurfaceBlocked(blocked: Boolean) = Unit
        override fun preloadAll() = Unit
        override fun retryAllAds() = Unit
        override fun markColdStartSplashFinished(activity: Activity) = Unit
        override fun enableForegroundAppOpenOnly() = Unit
        override fun suppressNextAppOpen() = Unit
        override fun isAdFreeFocusActive(): Boolean = false
        override fun canShowAutoRunAd(runElapsedMs: Long, nowMs: Long): Boolean = true
        override fun grantFocusWindow(minutes: Int) = Unit
        override fun remainingFocusMinutes(): Int = 0
        override fun loadAppOpenAd() = Unit
        override fun showAppOpenIfAvailable(activity: Activity, onComplete: () -> Unit) = onComplete()
        override fun loadInterstitialAd() {
            loadInterstitialCalls++
        }
        override fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit) = onComplete()
        override fun loadRewardedAd(forceRetry: Boolean) = Unit
        override fun loadRewardedInterstitialAd(forceRetry: Boolean) = Unit
        override fun showRewardedAd(
            activity: Activity,
            onRewardEarned: () -> Unit,
            onUnavailable: () -> Unit,
            onDismissed: () -> Unit
        ) = Unit
        override fun showRewardedOnRunCompleted(activity: Activity, runElapsedMs: Long, onComplete: () -> Unit) {
            showRunCompletedCalls++
            onComplete()
        }
        override fun loadNativeAd(forceRetry: Boolean) = Unit
    }

    private data class Deps(
        val mainVm: DeltaRunViewModel,
        val settingsVm: SettingsViewModel,
        val mapRepo: OfflineMapRepository,
        val hc: HealthConnectManager
    ) {
        fun close() {
            mapRepo.release()
            hc.release()
        }
    }

    private fun buildDeps(): Deps {
        val fakePrefs = FakePreferencesRepository()
        val fakeHistory = FakeHistoryRepository()
        val fakeClock = FakeMonotonicClock()
        val mapRepo = OfflineMapRepository(context, FakeOfflineMapBackend()) { MapNetworkState.OFFLINE }
        val hc = HealthConnectManager(context)
        val coordinator = StopwatchCoordinator(
            appContext = context,
            engine = StopwatchEngine(clock = fakeClock),
            gpsRunTracker = GpsRunTracker(),
            historyRepository = fakeHistory,
            preferencesRepository = fakePrefs,
            tickSoundPlayer = FakeTickSoundPlayer(),
            voiceCoach = FakeVoiceCoach(),
            offlineMapRepository = mapRepo,
            healthConnectManager = hc,
            clock = fakeClock
        )
        val checker = GitHubUpdateChecker(
            transport = HttpTransport { _, _, _ -> HttpResponse(200, "{}") },
            ioDispatcher = testDispatcher,
            clock = { 1_000L },
            distributionChannel = DistributionChannel.PLAY
        )
        return Deps(
            mainVm = DeltaRunViewModel(coordinator, fakeHistory, fakePrefs, fakeClock, DistributionChannel.PLAY, checker, testDispatcher),
            settingsVm = SettingsViewModel(coordinator, fakeHistory, fakePrefs, DistributionChannel.PLAY, checker, testDispatcher),
            mapRepo = mapRepo,
            hc = hc
        )
    }

    @Test
    fun `run start preloads interstitial, COMPLETED waits 450ms and for dialog closure, skips on 5s timeout or discarded run`() = runTest(testDispatcher) {
        val deps = buildDeps()
        advanceUntilIdle()
        val adManager = RecordingAdManager()
        var stopwatchState by mutableStateOf(
            StopwatchUiState(selectedDistance = SprintDistance.LONG_RUN, status = StopwatchStatus.READY)
        )
        var dialogOpen by mutableStateOf(false)
        var coolDownCalls = 0
        val snackbarHostState = SnackbarHostState()

        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                DeltaRunRootLifecycleEffects(
                    activity = composeRule.activity,
                    viewModel = deps.mainVm,
                    settingsViewModel = deps.settingsVm,
                    adManager = adManager,
                    stopwatchState = stopwatchState,
                    settings = AppSettings(coolDownGuideEnabled = true),
                    isDark = false,
                    showSplash = false,
                    needsLegalConsent = false,
                    showWarmUpGuide = false,
                    showCoolDownGuide = false,
                    hasActiveModal = false,
                    isResultScreenVisible = true,
                    hasAnyRunDialogOpen = dialogOpen,
                    supportsSelfUpdateCheck = false,
                    autoAvailableUpdate = null,
                    snackbarHostState = snackbarHostState,
                    onShowCoolDownGuide = { coolDownCalls++ }
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, adManager.loadInterstitialCalls)

        fun advanceEffectsClock(ms: Long) {
            ShadowLooper.idleMainLooper(ms, TimeUnit.MILLISECONDS)
            composeRule.mainClock.advanceTimeBy(ms)
            composeRule.waitForIdle()
        }

        // 0. Cancelled start sequence preloads ad on start-sequence entry but NEVER shows interstitial on cancel
        stopwatchState = stopwatchState.copy(startSequencePhase = StartSequencePhase.MARKS)
        composeRule.waitForIdle()
        assertEquals(1, adManager.loadInterstitialCalls)
        stopwatchState = stopwatchState.copy(startSequencePhase = StartSequencePhase.NONE, status = StopwatchStatus.READY)
        advanceEffectsClock(1_000L)
        assertEquals(0, adManager.showRunCompletedCalls)

        // 1. Run start transitions into RUNNING
        stopwatchState = stopwatchState.copy(status = StopwatchStatus.RUNNING)
        composeRule.waitForIdle()
        assertEquals(2, adManager.loadInterstitialCalls)

        // 2. Incomplete paused run never shows interstitial
        stopwatchState = stopwatchState.copy(status = StopwatchStatus.PAUSED, elapsedMs = 20_000L)
        advanceEffectsClock(1_000L)
        assertEquals(0, adManager.showRunCompletedCalls)

        // 3. Completing run while dialog is open holds after 450ms until dialog closes (<5s)
        dialogOpen = true
        stopwatchState = stopwatchState.copy(status = StopwatchStatus.COMPLETED, elapsedMs = 25_000L)
        composeRule.waitForIdle()
        advanceEffectsClock(600L)
        assertEquals(0, adManager.showRunCompletedCalls)

        dialogOpen = false
        composeRule.waitForIdle()
        advanceEffectsClock(250L)
        assertEquals(1, adManager.showRunCompletedCalls)
        assertEquals(1, coolDownCalls)

        // 4. Discarding from PAUSED -> READY never shows interstitial
        stopwatchState = stopwatchState.copy(status = StopwatchStatus.RUNNING)
        composeRule.waitForIdle()
        stopwatchState = stopwatchState.copy(status = StopwatchStatus.PAUSED)
        composeRule.waitForIdle()
        stopwatchState = stopwatchState.copy(status = StopwatchStatus.READY)
        composeRule.waitForIdle()
        advanceEffectsClock(1_000L)
        assertEquals(1, adManager.showRunCompletedCalls)

        // 5. Dialog open for full 5 seconds -> skips ad silently, still calls cool-down guide
        stopwatchState = stopwatchState.copy(status = StopwatchStatus.RUNNING)
        composeRule.waitForIdle()
        dialogOpen = true
        stopwatchState = stopwatchState.copy(status = StopwatchStatus.COMPLETED, elapsedMs = 30_000L)
        composeRule.waitForIdle()
        advanceEffectsClock(450L + POST_RUN_DIALOG_WAIT_TIMEOUT_MS + 300L)
        assertEquals(1, adManager.showRunCompletedCalls)
        assertEquals(2, coolDownCalls)

        deps.close()
    }
}
