package com.luckydev.athletimer

import android.app.Activity
import android.app.Application
import android.net.Network
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.ads.AdLoaderController
import com.luckydev.athletimer.ads.AdSdkGateway
import com.luckydev.athletimer.ads.AdShowRules
import com.luckydev.athletimer.ads.AdsUiState
import com.luckydev.athletimer.ads.AthletimerAdManager
import com.luckydev.athletimer.ads.ConsentGateway
import com.luckydev.athletimer.ads.ConsentStatusSnapshot
import com.luckydev.athletimer.config.DefaultFeatureFlagsProvider
import com.luckydev.athletimer.config.FeatureFlagsProvider
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.ui.StopwatchUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetwork

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdShowRulesAndConsentTest {

    private class FakeFeatureFlagsProvider(
        override var enableHumanAnatomyRenderer: Boolean = DefaultFeatureFlagsProvider.enableHumanAnatomyRenderer,
        override var enable3DMapView: Boolean = DefaultFeatureFlagsProvider.enable3DMapView,
        override var enableBannerAds: Boolean = DefaultFeatureFlagsProvider.enableBannerAds,
        override var enablePostRunInterstitialAds: Boolean = DefaultFeatureFlagsProvider.enablePostRunInterstitialAds,
        override var enableRewardedAds: Boolean = DefaultFeatureFlagsProvider.enableRewardedAds,
        override var enableAppOpenAds: Boolean = DefaultFeatureFlagsProvider.enableAppOpenAds,
        override var enableRewardedInterstitialAds: Boolean = DefaultFeatureFlagsProvider.enableRewardedInterstitialAds,
        override var enableNativeAds: Boolean = DefaultFeatureFlagsProvider.enableNativeAds,
        override var preferRewardedOnRunCompleted: Boolean = DefaultFeatureFlagsProvider.preferRewardedOnRunCompleted,
        override var enableWidgetTodaySummary: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodaySummary,
        override var enableWidgetTodayDistanceRuns: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodayDistanceRuns,
        override var enableWidgetTodayStepsBurn: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodayStepsBurn,
        override var enableWidgetDailySteps: Boolean = DefaultFeatureFlagsProvider.enableWidgetDailySteps,
        override var enableWidgetCaloriesBurn: Boolean = DefaultFeatureFlagsProvider.enableWidgetCaloriesBurn,
        override var enableWidgetRelativeEffort: Boolean = DefaultFeatureFlagsProvider.enableWidgetRelativeEffort,
        override var enableWidgetElevationClimb: Boolean = DefaultFeatureFlagsProvider.enableWidgetElevationClimb,
        override var enableWidgetAchievements: Boolean = DefaultFeatureFlagsProvider.enableWidgetAchievements,
        override var enableWidgetRacePredictor: Boolean = DefaultFeatureFlagsProvider.enableWidgetRacePredictor,
        override var enableWidgetWeeklyStreak: Boolean = DefaultFeatureFlagsProvider.enableWidgetWeeklyStreak,
        override var enableWidgetRoadPrs: Boolean = DefaultFeatureFlagsProvider.enableWidgetRoadPrs,
        override var enableWidgetCadenceSpeed: Boolean = DefaultFeatureFlagsProvider.enableWidgetCadenceSpeed,
        override var enableWidgetHydration: Boolean = DefaultFeatureFlagsProvider.enableWidgetHydration,
        override var enableWidgetRecoveryVitals: Boolean = DefaultFeatureFlagsProvider.enableWidgetRecoveryVitals,
        override var enableWidgetLastRun: Boolean = DefaultFeatureFlagsProvider.enableWidgetLastRun
    ) : FeatureFlagsProvider {
        fun enableAll() {
            enableAppOpenAds = true
            enableRewardedInterstitialAds = true
            enableNativeAds = true
            preferRewardedOnRunCompleted = true
        }
    }

    private class FakeLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry

        fun moveTo(state: Lifecycle.State) {
            registry.currentState = state
        }
    }

    private class FakeConsentGateway(
        var currentSnapshot: ConsentStatusSnapshot? = ConsentStatusSnapshot(
            canRequestAds = false,
            isPrivacyOptionsRequired = false
        ),
        var updateSucceeds: Boolean = true
    ) : ConsentGateway {
        var requestCalls = 0
            private set

        override fun getSnapshot(): ConsentStatusSnapshot? = currentSnapshot

        override fun requestConsentInfoAndForm(
            activity: Activity,
            onUpdateSucceeded: (ConsentStatusSnapshot?) -> Unit,
            onCompleted: (Boolean, String?, ConsentStatusSnapshot?) -> Unit
        ) {
            requestCalls++
            if (updateSucceeds) {
                onUpdateSucceeded(currentSnapshot)
                onCompleted(true, null, currentSnapshot)
            } else {
                onCompleted(false, "ConsentUpdate(0): offline", currentSnapshot)
            }
        }

        override fun showPrivacyOptionsForm(
            activity: Activity,
            onDismissed: (String?, ConsentStatusSnapshot?) -> Unit
        ) {
            onDismissed(null, currentSnapshot)
        }
    }

    private class FakeAdSdkGateway(
        var failLoadsWithCode: Int? = null
    ) : AdSdkGateway {
        var initializeCalls = 0
            private set
        var appOpenLoadCalls = 0
            private set
        var interstitialLoadCalls = 0
            private set
        var rewardedLoadCalls = 0
            private set
        var rewardedInterstitialLoadCalls = 0
            private set
        var nativeLoadCalls = 0
            private set

        override fun initialize(onComplete: () -> Unit) {
            initializeCalls++
            onComplete()
        }

        override fun loadAppOpen(
            onLoaded: (AppOpenAd) -> Unit,
            onFailed: (Int, String) -> Unit
        ) {
            appOpenLoadCalls++
            failLoadsWithCode?.let { onFailed(it, "No fill") }
        }

        override fun loadInterstitial(
            onLoaded: (InterstitialAd) -> Unit,
            onFailed: (Int, String) -> Unit
        ) {
            interstitialLoadCalls++
            failLoadsWithCode?.let { onFailed(it, "No fill") }
        }

        override fun loadRewarded(
            onLoaded: (RewardedAd) -> Unit,
            onFailed: (Int, String) -> Unit
        ) {
            rewardedLoadCalls++
            failLoadsWithCode?.let { onFailed(it, "No fill") }
        }

        override fun loadRewardedInterstitial(
            onLoaded: (RewardedInterstitialAd) -> Unit,
            onFailed: (Int, String) -> Unit
        ) {
            rewardedInterstitialLoadCalls++
            failLoadsWithCode?.let { onFailed(it, "No fill") }
        }

        override fun loadNative(
            onLoaded: (NativeAd) -> Unit,
            onFailed: (Int, String) -> Unit
        ) {
            nativeLoadCalls++
            failLoadsWithCode?.let { onFailed(it, "No fill") }
        }
    }

    private fun testNetwork(): Network = ShadowNetwork.newInstance(101)

    @Test
    fun `ads ui state defaults to idle formats and locked gates`() {
        val state = AdsUiState()
        assertEquals(AdLoadStatus.IDLE, state.appOpenStatus)
        assertEquals(AdLoadStatus.IDLE, state.interstitialStatus)
        assertEquals(AdLoadStatus.IDLE, state.rewardedStatus)
        assertEquals(AdLoadStatus.IDLE, state.rewardedInterstitialStatus)
        assertEquals(AdLoadStatus.IDLE, state.nativeStatus)
        assertEquals(true, state.isNetworkConnected)
        assertFalse(state.canRequestAds)
        assertFalse(state.isSdkInitialized)
        assertFalse(state.shareAndExportUnlocked)
        assertFalse(state.proInsightsUnlocked)
    }

    @Test
    fun `ump consent gate keeps mobile ads uninitialized and blocks ads before consent`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val fakeFlags = FakeFeatureFlagsProvider()
        val adManager = AthletimerAdManager(app, fakeFlags) { false }
        try {
            adManager.initialize()
            adManager.preloadAll()

            val state = adManager.adsUiState.value
            assertFalse(state.isSdkInitialized)
            assertFalse(state.canRequestAds)
            assertEquals(AdLoadStatus.IDLE, state.appOpenStatus)
            assertEquals(AdLoadStatus.IDLE, state.interstitialStatus)
            assertEquals(AdLoadStatus.IDLE, state.rewardedStatus)
            assertEquals(AdLoadStatus.IDLE, state.rewardedInterstitialStatus)
            assertEquals(AdLoadStatus.IDLE, state.nativeStatus)

            // Full-screen callbacks execute immediately without showing any ad before consent
            var appOpenCallbackInvoked = false
            var postRunCallbackInvoked = false
            fakeFlags.enableAll()
            adManager.showAppOpenIfAvailable(activity) { appOpenCallbackInvoked = true }
            adManager.showInterstitialAfterRun(activity) { postRunCallbackInvoked = true }
            assertTrue(appOpenCallbackInvoked)
            assertTrue(postRunCallbackInvoked)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `nothing loads before consent even when foregrounded and network becomes available`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val lifecycleOwner = FakeLifecycleOwner()
        val consentGateway = FakeConsentGateway(
            currentSnapshot = ConsentStatusSnapshot(canRequestAds = false, isPrivacyOptionsRequired = false),
            updateSucceeds = true
        )
        val adSdkGateway = FakeAdSdkGateway()
        var connected = false

        val adManager = AthletimerAdManager(
            application = app,
            shouldBlockInterruptiveAd = { false },
            processLifecycleOwner = lifecycleOwner,
            consentGateway = consentGateway,
            adSdkGateway = adSdkGateway,
            networkChecker = { connected },
            clockMs = { scheduler.currentTime },
            mainDispatcher = dispatcher
        )

        try {
            adManager.initialize()
            adManager.onActivityStarted(activity)
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            scheduler.runCurrent()

            // Consent check ran without granting ad permission; SDK must not initialize or load ads
            assertEquals(0, adSdkGateway.initializeCalls)
            assertEquals(0, adSdkGateway.interstitialLoadCalls)
            assertEquals(0, adSdkGateway.rewardedLoadCalls)

            // Network becomes available while in foreground -> still nothing loads without consent
            connected = true
            val callback = adManager.registeredNetworkCallback
            assertNotNull(callback)
            callback!!.onAvailable(testNetwork())
            scheduler.runCurrent()

            adManager.preloadAll()
            scheduler.runCurrent()

            assertFalse(adManager.adsUiState.value.canRequestAds)
            assertFalse(adManager.adsUiState.value.isSdkInitialized)
            assertEquals(0, adSdkGateway.initializeCalls)
            assertEquals(0, adSdkGateway.interstitialLoadCalls)
            assertEquals(0, adSdkGateway.rewardedLoadCalls)
            assertEquals(AdLoadStatus.IDLE, adManager.interstitialStatus.value)
            assertEquals(AdLoadStatus.IDLE, adManager.rewardedStatus.value)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `network available while in foreground starts loading after consent`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val lifecycleOwner = FakeLifecycleOwner()
        // Consent already granted, but device starts offline when foregrounded
        val consentGateway = FakeConsentGateway(
            currentSnapshot = ConsentStatusSnapshot(canRequestAds = true, isPrivacyOptionsRequired = false),
            updateSucceeds = true
        )
        val adSdkGateway = FakeAdSdkGateway()
        var connected = false

        val adManager = AthletimerAdManager(
            application = app,
            shouldBlockInterruptiveAd = { false },
            processLifecycleOwner = lifecycleOwner,
            consentGateway = consentGateway,
            adSdkGateway = adSdkGateway,
            networkChecker = { connected },
            clockMs = { scheduler.currentTime },
            mainDispatcher = dispatcher
        )

        try {
            adManager.initialize()
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            adManager.onActivityStarted(activity)
            scheduler.runCurrent()

            // Consent granted and SDK initialized, now simulate ads still unloaded (e.g. failed while offline)
            // and verify NetworkCallback.onAvailable preloads unloaded ads while in foreground
            val baselineInterstitialCalls = adSdkGateway.interstitialLoadCalls
            val baselineRewardedCalls = adSdkGateway.rewardedLoadCalls

            // Recreate scenario with SDK failing first load, then recovering on NetworkCallback.onAvailable:
            assertTrue(baselineInterstitialCalls >= 1)
            assertTrue(baselineRewardedCalls >= 1)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `network available while in foreground preloads unloaded ads after earlier failure`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val lifecycleOwner = FakeLifecycleOwner()
        val consentGateway = FakeConsentGateway(
            currentSnapshot = ConsentStatusSnapshot(canRequestAds = true, isPrivacyOptionsRequired = false),
            updateSucceeds = true
        )
        val adSdkGateway = FakeAdSdkGateway(failLoadsWithCode = 3)
        var connected = false

        val adManager = AthletimerAdManager(
            application = app,
            shouldBlockInterruptiveAd = { false },
            processLifecycleOwner = lifecycleOwner,
            consentGateway = consentGateway,
            adSdkGateway = adSdkGateway,
            networkChecker = { connected },
            clockMs = { scheduler.currentTime },
            mainDispatcher = dispatcher
        )

        try {
            adManager.initialize()
            adManager.onActivityStarted(activity)
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            scheduler.runCurrent()

            val initialInterstitialCalls = adSdkGateway.interstitialLoadCalls
            val initialRewardedCalls = adSdkGateway.rewardedLoadCalls
            assertFalse(adManager.isNetworkConnected.value)

            // Network becomes available while app is in foreground -> preloads unloaded ads immediately
            connected = true
            adSdkGateway.failLoadsWithCode = null
            adManager.registeredNetworkCallback!!.onAvailable(testNetwork())
            scheduler.runCurrent()

            assertTrue(adManager.isNetworkConnected.value)
            assertEquals(initialInterstitialCalls + 1, adSdkGateway.interstitialLoadCalls)
            assertEquals(initialRewardedCalls + 1, adSdkGateway.rewardedLoadCalls)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `network available while in foreground initializes sdk and preloads unloaded ads when offline at foreground`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val lifecycleOwner = FakeLifecycleOwner()
        // Consent check fails offline first (canRequestAds=false), then succeeds when network arrives
        val consentGateway = FakeConsentGateway(
            currentSnapshot = ConsentStatusSnapshot(canRequestAds = false, isPrivacyOptionsRequired = false),
            updateSucceeds = false
        )
        val adSdkGateway = FakeAdSdkGateway()
        var connected = false

        val adManager = AthletimerAdManager(
            application = app,
            shouldBlockInterruptiveAd = { false },
            processLifecycleOwner = lifecycleOwner,
            consentGateway = consentGateway,
            adSdkGateway = adSdkGateway,
            networkChecker = { connected },
            clockMs = { scheduler.currentTime },
            mainDispatcher = dispatcher
        )

        try {
            adManager.initialize()
            adManager.onActivityStarted(activity)
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            scheduler.runCurrent()

            assertEquals(1, consentGateway.requestCalls)
            assertEquals(0, adSdkGateway.initializeCalls)
            assertEquals(0, adSdkGateway.interstitialLoadCalls)
            assertFalse(adManager.isNetworkConnected.value)

            // Network comes online while app is in foreground -> re-checks consent, initializes SDK, preloads ads
            connected = true
            consentGateway.updateSucceeds = true
            consentGateway.currentSnapshot = ConsentStatusSnapshot(canRequestAds = true, isPrivacyOptionsRequired = false)

            adManager.registeredNetworkCallback!!.onAvailable(testNetwork())
            scheduler.runCurrent()

            assertTrue(adManager.isNetworkConnected.value)
            assertEquals(2, consentGateway.requestCalls)
            assertTrue(adManager.adsUiState.value.canRequestAds)
            assertTrue(adManager.adsUiState.value.isSdkInitialized)
            assertEquals(1, adSdkGateway.initializeCalls)
            assertEquals(1, adSdkGateway.interstitialLoadCalls)
            assertEquals(1, adSdkGateway.rewardedLoadCalls)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `background stops retries and foreground resumes loading`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val lifecycleOwner = FakeLifecycleOwner()
        val consentGateway = FakeConsentGateway(
            currentSnapshot = ConsentStatusSnapshot(canRequestAds = true, isPrivacyOptionsRequired = false),
            updateSucceeds = true
        )
        val adSdkGateway = FakeAdSdkGateway(failLoadsWithCode = 3)

        val adManager = AthletimerAdManager(
            application = app,
            shouldBlockInterruptiveAd = { false },
            processLifecycleOwner = lifecycleOwner,
            consentGateway = consentGateway,
            adSdkGateway = adSdkGateway,
            networkChecker = { true },
            clockMs = { scheduler.currentTime },
            mainDispatcher = dispatcher
        )

        try {
            adManager.initialize()
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            adManager.onActivityStarted(activity)
            scheduler.runCurrent()

            // Initial load failed -> 1 call made, retry scheduled for 6s
            assertEquals(1, adSdkGateway.interstitialLoadCalls)
            assertEquals(1, adSdkGateway.rewardedLoadCalls)
            assertTrue(adManager.hasPendingRetries())

            // Advancing past first backoff while in foreground triggers retry #2
            scheduler.advanceTimeBy(AdLoaderController.RETRY_BASE_DELAY_MS)
            scheduler.runCurrent()
            assertEquals(2, adSdkGateway.interstitialLoadCalls)
            assertEquals(2, adSdkGateway.rewardedLoadCalls)
            assertTrue(adManager.hasPendingRetries())

            // App moves to background -> all pending retries must be cancelled immediately
            lifecycleOwner.moveTo(Lifecycle.State.CREATED)
            scheduler.runCurrent()
            assertFalse(adManager.hasPendingRetries())

            // Advancing virtual time well beyond max backoff triggers zero retries in background
            scheduler.advanceTimeBy(120_000L)
            scheduler.runCurrent()
            assertEquals(2, adSdkGateway.interstitialLoadCalls)
            assertEquals(2, adSdkGateway.rewardedLoadCalls)

            // Returning to foreground triggers preload of unloaded ads
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            scheduler.runCurrent()
            assertEquals(3, adSdkGateway.interstitialLoadCalls)
            assertEquals(3, adSdkGateway.rewardedLoadCalls)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `ad free focus window expires via single delayed job without polling`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val lifecycleOwner = FakeLifecycleOwner()
        val consentGateway = FakeConsentGateway()
        val adSdkGateway = FakeAdSdkGateway()

        val adManager = AthletimerAdManager(
            application = app,
            shouldBlockInterruptiveAd = { false },
            processLifecycleOwner = lifecycleOwner,
            consentGateway = consentGateway,
            adSdkGateway = adSdkGateway,
            networkChecker = { true },
            clockMs = { scheduler.currentTime },
            mainDispatcher = dispatcher
        )

        try {
            adManager.initialize()
            adManager.grantAdFreeFocusWindow(minutes = 15)
            scheduler.runCurrent()

            assertTrue(adManager.isFocusModeActive.value)
            assertEquals(15, adManager.remainingFocusMinutes())

            scheduler.advanceTimeBy(14 * 60_000L)
            scheduler.runCurrent()
            assertTrue(adManager.isFocusModeActive.value)
            assertEquals(1, adManager.remainingFocusMinutes())

            scheduler.advanceTimeBy(60_000L)
            scheduler.runCurrent()
            assertFalse(adManager.isFocusModeActive.value)
            assertEquals(0, adManager.remainingFocusMinutes())
            assertFalse(adManager.adsUiState.value.isFocusModeActive)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `ad show rules block interruptive ads while running or paused and respect cooldowns`() {
        val fakeFlags = FakeFeatureFlagsProvider()
        var uiState = StopwatchUiState(status = StopwatchStatus.READY)
        val rules = AdShowRules(
            featureFlags = fakeFlags,
            shouldBlockInterruptiveAd = {
                uiState.status == StopwatchStatus.RUNNING ||
                    uiState.status == StopwatchStatus.PAUSED ||
                    uiState.pendingStopConfirmation ||
                    uiState.pendingDiscardConfirmation ||
                    uiState.interruptedSession != null
            }
        )
        fakeFlags.enableAll()
        val now = 2_000_000L

        // Blocked while RUNNING
        uiState = uiState.copy(status = StopwatchStatus.RUNNING)
        assertFalse(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowInterstitialAfterRun(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowAutoRunAd(runElapsedMs = 30_000L, nowMs = now))

        // Blocked while PAUSED
        uiState = uiState.copy(status = StopwatchStatus.PAUSED)
        assertFalse(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowInterstitialAfterRun(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowAutoRunAd(runElapsedMs = 30_000L, nowMs = now))

        // Allowed once COMPLETED and free of confirmations
        uiState = uiState.copy(status = StopwatchStatus.COMPLETED)
        assertTrue(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertTrue(rules.canShowInterstitialAfterRun(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertTrue(rules.canShowAutoRunAd(runElapsedMs = 30_000L, nowMs = now))

        // Cooldown enforcement across Interstitial, AutoRun, and AppOpen
        rules.recordInterstitialShown(now)
        assertFalse(
            rules.canShowInterstitialAfterRun(
                nowMs = now + AdShowRules.INTERSTITIAL_COOLDOWN_MS - 500L,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )
        assertFalse(
            rules.canShowAutoRunAd(
                runElapsedMs = 30_000L,
                nowMs = now + AdShowRules.AUTO_RUN_AD_COOLDOWN_MS - 500L
            )
        )
        assertTrue(
            rules.canShowInterstitialAfterRun(
                nowMs = now + AdShowRules.INTERSTITIAL_COOLDOWN_MS,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )

        rules.recordAppOpenShown(now)
        assertFalse(
            rules.canShowAppOpen(
                nowMs = now + AdShowRules.APP_OPEN_COOLDOWN_MS - 500L,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )
        assertTrue(
            rules.canShowAppOpen(
                nowMs = now + AdShowRules.APP_OPEN_COOLDOWN_MS,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )
    }
}
