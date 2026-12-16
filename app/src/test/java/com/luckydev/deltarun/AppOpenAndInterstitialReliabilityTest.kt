package com.luckydev.deltarun

import android.app.Activity
import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.ResponseInfo
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.AdLoaderController
import com.luckydev.deltarun.ads.AdSdkGateway
import com.luckydev.deltarun.ads.AdShowRules
import com.luckydev.deltarun.ads.AppOpenTimestampStorage
import com.luckydev.deltarun.ads.ConsentGateway
import com.luckydev.deltarun.ads.ConsentStatusSnapshot
import com.luckydev.deltarun.ads.DeltaRunAdManager
import com.luckydev.deltarun.ads.FullScreenAdPresenter
import com.luckydev.deltarun.ads.InMemoryAppOpenTimestampStorage
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppOpenAndInterstitialReliabilityTest {

    private class FakeFeatureFlagsProvider(
        override var enableHumanAnatomyRenderer: Boolean = DefaultFeatureFlagsProvider.enableHumanAnatomyRenderer,
        override var enable3DMapView: Boolean = DefaultFeatureFlagsProvider.enable3DMapView,
        override var enableBannerAds: Boolean = DefaultFeatureFlagsProvider.enableBannerAds,
        override var enablePostRunInterstitialAds: Boolean = true,
        override var enableRewardedAds: Boolean = true,
        override var enableRewardedInterstitialAds: Boolean = true,
        override var enableAppOpenAds: Boolean = true,
        override var enableNativeAds: Boolean = false,
        override var preferRewardedOnRunCompleted: Boolean = false,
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
    ) : FeatureFlagsProvider

    private class FakeLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
        fun moveTo(state: Lifecycle.State) {
            registry.currentState = state
        }
    }

    private class FakeGrantedConsentGateway : ConsentGateway {
        override fun getSnapshot() = ConsentStatusSnapshot(canRequestAds = true, isPrivacyOptionsRequired = false)
        override fun requestConsentInfoAndForm(
            activity: Activity,
            onUpdateSucceeded: (ConsentStatusSnapshot?) -> Unit,
            onCompleted: (Boolean, String?, ConsentStatusSnapshot?) -> Unit
        ) {
            val snap = getSnapshot()
            onUpdateSucceeded(snap)
            onCompleted(true, null, snap)
        }

        override fun showPrivacyOptionsForm(
            activity: Activity,
            onDismissed: (String?, ConsentStatusSnapshot?) -> Unit
        ) = onDismissed(null, getSnapshot())
    }

    private enum class ShowOutcome {
        SHOW_AND_DISMISS,
        FAIL_TO_SHOW,
        THROW_ON_SHOW,
        HOLD_OPEN
    }

    private class TrackingAppOpenAd(
        val id: Int,
        var outcome: ShowOutcome = ShowOutcome.SHOW_AND_DISMISS
    ) : AppOpenAd() {
        private var callback: FullScreenContentCallback? = null
        private var paidListener: OnPaidEventListener? = null
        private var placementIdValue: Long = 0L
        var showCount = 0
            private set

        override fun show(activity: Activity) {
            showCount++
            when (outcome) {
                ShowOutcome.SHOW_AND_DISMISS -> {
                    callback?.onAdShowedFullScreenContent()
                    callback?.onAdDismissedFullScreenContent()
                }
                ShowOutcome.FAIL_TO_SHOW -> {
                    callback?.onAdFailedToShowFullScreenContent(AdError(2, "AppOpen failed", "test"))
                }
                ShowOutcome.THROW_ON_SHOW -> throw IllegalStateException("AppOpen show boom")
                ShowOutcome.HOLD_OPEN -> callback?.onAdShowedFullScreenContent()
            }
        }

        override fun getAdUnitId(): String = "test-app-open"
        override fun setFullScreenContentCallback(callback: FullScreenContentCallback?) {
            this.callback = callback
        }
        override fun getFullScreenContentCallback(): FullScreenContentCallback? = callback
        override fun setImmersiveMode(immersiveMode: Boolean) = Unit
        override fun getResponseInfo(): ResponseInfo = throw UnsupportedOperationException("unused")
        override fun setOnPaidEventListener(listener: OnPaidEventListener?) {
            paidListener = listener
        }
        override fun getOnPaidEventListener(): OnPaidEventListener? = paidListener
        override fun getPlacementId(): Long = placementIdValue
        override fun setPlacementId(placementId: Long) {
            placementIdValue = placementId
        }
    }

    private class TrackingInterstitialAd(
        val id: Int,
        var outcome: ShowOutcome = ShowOutcome.SHOW_AND_DISMISS
    ) : InterstitialAd() {
        private var callback: FullScreenContentCallback? = null
        private var paidListener: OnPaidEventListener? = null
        private var placementIdValue: Long = 0L
        var showCount = 0
            private set
        var lastShownActivity: Activity? = null
            private set

        override fun show(activity: Activity) {
            showCount++
            lastShownActivity = activity
            when (outcome) {
                ShowOutcome.SHOW_AND_DISMISS -> {
                    callback?.onAdShowedFullScreenContent()
                    callback?.onAdDismissedFullScreenContent()
                }
                ShowOutcome.FAIL_TO_SHOW -> {
                    callback?.onAdFailedToShowFullScreenContent(AdError(3, "Interstitial failed", "test"))
                }
                ShowOutcome.THROW_ON_SHOW -> throw IllegalStateException("Interstitial show boom")
                ShowOutcome.HOLD_OPEN -> callback?.onAdShowedFullScreenContent()
            }
        }

        override fun getAdUnitId(): String = "test-interstitial"
        override fun setFullScreenContentCallback(callback: FullScreenContentCallback?) {
            this.callback = callback
        }
        override fun getFullScreenContentCallback(): FullScreenContentCallback? = callback
        override fun setImmersiveMode(immersiveMode: Boolean) = Unit
        override fun getResponseInfo(): ResponseInfo = throw UnsupportedOperationException("unused")
        override fun setOnPaidEventListener(listener: OnPaidEventListener?) {
            paidListener = listener
        }
        override fun getOnPaidEventListener(): OnPaidEventListener? = paidListener
        override fun getPlacementId(): Long = placementIdValue
        override fun setPlacementId(placementId: Long) {
            placementIdValue = placementId
        }
    }

    private class TestAdGateway : AdSdkGateway {
        var appOpenLoadCalls = 0
            private set
        var interstitialLoadCalls = 0
            private set
        var autoDeliverAppOpen: (() -> TrackingAppOpenAd)? = null
        var autoDeliverInterstitial: (() -> TrackingInterstitialAd)? = null
        var pendingInterstitialLoaded: ((InterstitialAd) -> Unit)? = null
        var autoFailInterstitialCode: Int? = null

        override fun initialize(onComplete: () -> Unit) = onComplete()

        override fun loadAppOpen(onLoaded: (AppOpenAd) -> Unit, onFailed: (Int, String) -> Unit) {
            appOpenLoadCalls++
            autoDeliverAppOpen?.let { onLoaded(it()) }
        }

        override fun loadInterstitial(onLoaded: (InterstitialAd) -> Unit, onFailed: (Int, String) -> Unit) {
            interstitialLoadCalls++
            pendingInterstitialLoaded = onLoaded
            autoFailInterstitialCode?.let {
                onFailed(it, "No interstitial fill")
                return
            }
            autoDeliverInterstitial?.let { onLoaded(it()) }
        }

        override fun loadRewarded(onLoaded: (RewardedAd) -> Unit, onFailed: (Int, String) -> Unit) = Unit
        override fun loadRewardedInterstitial(onLoaded: (RewardedInterstitialAd) -> Unit, onFailed: (Int, String) -> Unit) = Unit
        override fun loadNative(onLoaded: (NativeAd) -> Unit, onFailed: (Int, String) -> Unit) = Unit
    }

    private fun buildManager(
        scheduler: TestCoroutineScheduler,
        gateway: TestAdGateway,
        storage: AppOpenTimestampStorage = InMemoryAppOpenTimestampStorage(),
        networkConnected: () -> Boolean = { true },
        shouldBlockInterruptive: () -> Boolean = { false }
    ): Triple<DeltaRunAdManager, Activity, FakeLifecycleOwner> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val lifecycleOwner = FakeLifecycleOwner()
        val dispatcher = StandardTestDispatcher(scheduler)
        val manager = DeltaRunAdManager(
            application = app,
            shouldBlockInterruptiveAd = shouldBlockInterruptive,
            processLifecycleOwner = lifecycleOwner,
            consentGateway = FakeGrantedConsentGateway(),
            adSdkGateway = gateway,
            networkChecker = networkConnected,
            clockMs = { scheduler.currentTime },
            mainDispatcher = dispatcher,
            featureFlags = FakeFeatureFlagsProvider(),
            appOpenStorage = storage
        )
        manager.initialize()
        manager.onActivityStarted(activity)
        manager.onActivityResumed(activity)
        lifecycleOwner.moveTo(Lifecycle.State.STARTED)
        scheduler.runCurrent()
        return Triple(manager, activity, lifecycleOwner)
    }

    @Test
    fun `app open 3h cooldown persists across restarts, ignores future timestamps, and clears on reset`() = runBlocking {
        assertEquals(10_800_000L, AdShowRules.APP_OPEN_COOLDOWN_MS)

        // PreferencesRepository DataStore fake storage contract
        val fakePrefs = FakePreferencesRepository()
        fakePrefs.setLastAppOpenShownAtMs(12_345L)
        assertEquals(12_345L, fakePrefs.getLastAppOpenShownAtMs())
        fakePrefs.clearAll()
        assertEquals(0L, fakePrefs.getLastAppOpenShownAtMs())

        // Persisting & restoring 3-hour cooldown across DeltaRunAdManager instances
        val scheduler1 = TestCoroutineScheduler()
        scheduler1.advanceTimeBy(1_000_000L)
        val storage = InMemoryAppOpenTimestampStorage()
        val appOpenAds = mutableListOf<TrackingAppOpenAd>()
        val gateway1 = TestAdGateway().apply {
            autoDeliverAppOpen = { TrackingAppOpenAd(appOpenAds.size + 1).also { appOpenAds += it } }
        }
        val (manager1, activity1, _) = buildManager(scheduler1, gateway1, storage = storage)
        try {
            manager1.enableForegroundAppOpenOnly()
            scheduler1.runCurrent()
            // Background for 35 seconds -> shows app open and persists timestamp
            manager1.onActivityStopped(activity1)
            scheduler1.advanceTimeBy(35_000L)
            manager1.onActivityStarted(activity1)
            scheduler1.runCurrent()
            assertEquals(1, appOpenAds.count { it.showCount > 0 })
            val savedTs = storage.getLastAppOpenShownAtMs()
            assertEquals(1_035_000L, savedTs)
        } finally {
            manager1.release()
        }

        // Restart app 2h 59m later -> restored timestamp blocks app open until full 3h elapses
        val scheduler2 = TestCoroutineScheduler()
        scheduler2.advanceTimeBy(1_035_000L + AdShowRules.APP_OPEN_COOLDOWN_MS - 60_000L)
        val appOpenAds2 = mutableListOf<TrackingAppOpenAd>()
        val gateway2 = TestAdGateway().apply {
            autoDeliverAppOpen = { TrackingAppOpenAd(appOpenAds2.size + 1).also { appOpenAds2 += it } }
        }
        val (manager2, activity2, _) = buildManager(scheduler2, gateway2, storage = storage)
        try {
            manager2.enableForegroundAppOpenOnly()
            scheduler2.runCurrent()
            manager2.onActivityStopped(activity2)
            scheduler2.advanceTimeBy(35_000L)
            manager2.onActivityStarted(activity2)
            scheduler2.runCurrent()
            // Total elapsed = 2h 59m + 35s < 3h -> still blocked!
            assertEquals(0, appOpenAds2.sumOf { it.showCount })

            // Advance past 3h mark + background 35s -> allowed now!
            manager2.onActivityStopped(activity2)
            scheduler2.advanceTimeBy(35_000L)
            manager2.onActivityStarted(activity2)
            scheduler2.runCurrent()
            assertEquals(1, appOpenAds2.sumOf { it.showCount })

            // resetSessionRewards (Delete all my data) clears storage & cooldown
            manager2.resetSessionRewards()
            scheduler2.runCurrent()
            assertEquals(0L, storage.getLastAppOpenShownAtMs())
            assertEquals(0L, manager2.lastAppOpenShownAtMs())
        } finally {
            manager2.release()
        }

        // Future timestamp in storage (> nowMs) must be ignored
        val futureStorage = InMemoryAppOpenTimestampStorage(initialTimestampMs = 999_000_000L)
        val scheduler3 = TestCoroutineScheduler()
        scheduler3.advanceTimeBy(5_000_000L)
        val appOpenAds3 = mutableListOf<TrackingAppOpenAd>()
        val gateway3 = TestAdGateway().apply {
            autoDeliverAppOpen = { TrackingAppOpenAd(appOpenAds3.size + 1).also { appOpenAds3 += it } }
        }
        val (manager3, activity3, _) = buildManager(scheduler3, gateway3, storage = futureStorage)
        try {
            assertEquals(0L, manager3.lastAppOpenShownAtMs())
            manager3.enableForegroundAppOpenOnly()
            manager3.onActivityStopped(activity3)
            scheduler3.advanceTimeBy(35_000L)
            manager3.onActivityStarted(activity3)
            scheduler3.runCurrent()
            assertEquals(1, appOpenAds3.sumOf { it.showCount })
        } finally {
            manager3.release()
        }
    }

    @Test
    fun `suppressNextAppOpen skips foreground ad once, expires after 5m, and respects 3_5h proactive reload`() {
        val scheduler = TestCoroutineScheduler()
        scheduler.advanceTimeBy(1_000_000L)
        val appOpenAds = mutableListOf<TrackingAppOpenAd>()
        val gateway = TestAdGateway().apply {
            autoDeliverAppOpen = { TrackingAppOpenAd(appOpenAds.size + 1).also { appOpenAds += it } }
        }
        val (manager, activity, _) = buildManager(scheduler, gateway)
        try {
            manager.enableForegroundAppOpenOnly()
            scheduler.runCurrent()
            assertEquals(1, gateway.appOpenLoadCalls)

            // Suppress before launching external screen -> returning 45s later skips App Open and consumes flag
            manager.suppressNextAppOpen()
            manager.onActivityStopped(activity)
            scheduler.advanceTimeBy(45_000L)
            manager.onActivityStarted(activity)
            scheduler.runCurrent()
            assertEquals(0, appOpenAds.sumOf { it.showCount })

            // Subsequent normal 45s background return shows App Open because flag was consumed
            manager.onActivityStopped(activity)
            scheduler.advanceTimeBy(45_000L)
            manager.onActivityStarted(activity)
            scheduler.runCurrent()
            assertEquals(1, appOpenAds.sumOf { it.showCount })
            assertEquals(2, gateway.appOpenLoadCalls)

            // Wait 3h for cooldown, suppress, then stay in background >= 5 minutes -> suppression expires -> shows!
            scheduler.advanceTimeBy(AdShowRules.APP_OPEN_COOLDOWN_MS)
            manager.suppressNextAppOpen()
            manager.onActivityStopped(activity)
            scheduler.advanceTimeBy(AdShowRules.APP_OPEN_SUPPRESS_TTL_MS)
            manager.onActivityStarted(activity)
            scheduler.runCurrent()
            assertEquals(2, appOpenAds.sumOf { it.showCount })
            assertEquals(3, gateway.appOpenLoadCalls)

            // Test proactive reload at 3.5h: ad #3 loaded at current time
            // Before 3.5h (3h 29m), returning from <30s background should NOT discard/reload ad #3
            scheduler.advanceTimeBy(AdLoaderController.APP_OPEN_PROACTIVE_RELOAD_AGE_MS - 60_000L)
            manager.onActivityStopped(activity)
            scheduler.advanceTimeBy(5_000L) // 5s background (<30s, so does not show), age = 3h 29m 5s < 3.5h
            manager.onActivityStarted(activity)
            scheduler.runCurrent()
            assertEquals(3, gateway.appOpenLoadCalls)

            // Cross 3.5h threshold on a short <30s return -> proactively discards #3 and loads fresh #4!
            scheduler.advanceTimeBy(60_000L) // age = 3h 30m 5s >= 3.5h
            manager.onActivityStopped(activity)
            scheduler.advanceTimeBy(5_000L) // background 5s < 30s -> triggers preloadUnloadedAds without showing #3
            manager.onActivityStarted(activity)
            scheduler.runCurrent()
            assertEquals(4, gateway.appOpenLoadCalls)
            assertEquals(0, appOpenAds[2].showCount)

            // Subsequent >=30s return shows freshly reloaded ad #4!
            manager.onActivityStopped(activity)
            scheduler.advanceTimeBy(40_000L)
            manager.onActivityStarted(activity)
            scheduler.runCurrent()
            assertEquals(1, appOpenAds[3].showCount)
        } finally {
            manager.release()
        }
    }

    @Test
    fun `interstitial 50m expiry, 5s reload delay, 3s load wait exact-once onComplete, live activity, and 2m stuck reset`() {
        val scheduler = TestCoroutineScheduler()
        scheduler.advanceTimeBy(1_000_000L)
        val createdInterstitials = mutableListOf<TrackingInterstitialAd>()
        val gateway = TestAdGateway().apply {
            autoDeliverInterstitial = { TrackingInterstitialAd(createdInterstitials.size + 1).also { createdInterstitials += it } }
        }
        val (manager, activityA, lifecycleOwner) = buildManager(scheduler, gateway)
        try {
            assertEquals(1, gateway.interstitialLoadCalls)

            // 1. Live activity resolution: move activityB into RESUMED and pass stale activityA
            val activityB = Robolectric.buildActivity(Activity::class.java).create().get()
            manager.onActivityStarted(activityB)
            manager.onActivityResumed(activityB)

            var completeCalls = 0
            manager.showInterstitialAfterRun(activityA) { completeCalls++ }
            scheduler.runCurrent()
            assertEquals(1, completeCalls)
            assertSame(activityB, createdInterstitials[0].lastShownActivity)

            // 2. 5-second reload delay after dismiss (does NOT reload at 4,999ms, DOES reload at 5,000ms)
            scheduler.advanceTimeBy(FullScreenAdPresenter.INTERSTITIAL_RELOAD_DELAY_MS - 1L)
            scheduler.runCurrent()
            assertEquals(1, gateway.interstitialLoadCalls)
            scheduler.advanceTimeBy(1L)
            scheduler.runCurrent()
            assertEquals(2, gateway.interstitialLoadCalls)

            // 3. 50-minute expiry discards ad #2 and loads fresh #3 before showing
            scheduler.advanceTimeBy(AdLoaderController.INTERSTITIAL_EXPIRY_MS)
            var expiredFlowCompletes = 0
            manager.showInterstitialAfterRun(activityB) { expiredFlowCompletes++ }
            scheduler.runCurrent()
            assertEquals(1, expiredFlowCompletes)
            assertEquals(0, createdInterstitials[1].showCount)
            assertEquals(1, createdInterstitials[2].showCount)
            assertEquals(3, gateway.interstitialLoadCalls)

            // Wait 5s for ad #4 preload, then test FAIL_TO_SHOW -> calls onComplete once & waits 5s to preload #5
            scheduler.advanceTimeBy(FullScreenAdPresenter.INTERSTITIAL_RELOAD_DELAY_MS)
            scheduler.runCurrent()
            assertEquals(4, gateway.interstitialLoadCalls)
            createdInterstitials[3].outcome = ShowOutcome.FAIL_TO_SHOW
            scheduler.advanceTimeBy(AdShowRules.INTERSTITIAL_COOLDOWN_MS)
            var failCompletes = 0
            manager.showInterstitialAfterRun(activityB) { failCompletes++ }
            scheduler.runCurrent()
            assertEquals(1, failCompletes)
            scheduler.advanceTimeBy(FullScreenAdPresenter.INTERSTITIAL_RELOAD_DELAY_MS - 1L)
            scheduler.runCurrent()
            assertEquals(4, gateway.interstitialLoadCalls)
            scheduler.advanceTimeBy(1L)
            scheduler.runCurrent()
            assertEquals(5, gateway.interstitialLoadCalls)

            // 4. 3-second load wait & exact-once onComplete on timeout
            scheduler.advanceTimeBy(AdLoaderController.INTERSTITIAL_EXPIRY_MS) // expire #5
            gateway.autoDeliverInterstitial = null // next load hangs
            var timeoutCompletes = 0
            manager.showInterstitialAfterRun(activityB) { timeoutCompletes++ }
            scheduler.advanceTimeBy(FullScreenAdPresenter.INTERSTITIAL_WAIT_TIMEOUT_MS - 200L)
            scheduler.runCurrent()
            assertEquals(0, timeoutCompletes)
            scheduler.advanceTimeBy(200L)
            scheduler.runCurrent()
            assertEquals(1, timeoutCompletes)

            // 5. 2-minute stuck isShowingFullScreenAd resets on foreground return and reloads ad
            gateway.autoDeliverInterstitial = { TrackingInterstitialAd(createdInterstitials.size + 1).also { createdInterstitials += it } }
            val stuckAd = TrackingInterstitialAd(99, ShowOutcome.HOLD_OPEN)
            createdInterstitials += stuckAd
            gateway.pendingInterstitialLoaded?.invoke(stuckAd)
            scheduler.advanceTimeBy(AdShowRules.INTERSTITIAL_COOLDOWN_MS)
            var stuckCompletes = 0
            manager.showInterstitialAfterRun(activityB) { stuckCompletes++ }
            scheduler.runCurrent()
            assertTrue(manager.isShowingFullScreenAd())
            assertEquals(0, stuckCompletes)

            // Returning before 2 minutes keeps stuck flag intact
            lifecycleOwner.moveTo(Lifecycle.State.CREATED)
            manager.onActivityStopped(activityB)
            scheduler.advanceTimeBy(FullScreenAdPresenter.STUCK_FULLSCREEN_AD_TIMEOUT_MS - 5_000L)
            manager.onActivityStarted(activityB)
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            scheduler.runCurrent()
            assertTrue(manager.isShowingFullScreenAd())

            // Returning after >= 2 minutes resets flag and preloads interstitial again
            lifecycleOwner.moveTo(Lifecycle.State.CREATED)
            manager.onActivityStopped(activityB)
            scheduler.advanceTimeBy(10_000L)
            val loadsBeforeRecovery = gateway.interstitialLoadCalls
            manager.onActivityStarted(activityB)
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            scheduler.runCurrent()
            assertFalse(manager.isShowingFullScreenAd())
            assertEquals(loadsBeforeRecovery + 1, gateway.interstitialLoadCalls)
        } finally {
            manager.release()
        }
    }

    @Test
    fun `interstitial allowed after each of many completed runs separated by minimum gap`() {
        val scheduler = TestCoroutineScheduler()
        scheduler.advanceTimeBy(1_000_000L)
        val createdInterstitials = mutableListOf<TrackingInterstitialAd>()
        val gateway = TestAdGateway().apply {
            autoDeliverInterstitial = {
                TrackingInterstitialAd(createdInterstitials.size + 1).also { createdInterstitials += it }
            }
        }
        val (manager, activity, _) = buildManager(scheduler, gateway)
        try {
            val runCount = 10
            var completions = 0
            repeat(runCount) { index ->
                if (index > 0) {
                    val gapMs = maxOf(
                        AdShowRules.INTERSTITIAL_COOLDOWN_MS,
                        FullScreenAdPresenter.INTERSTITIAL_RELOAD_DELAY_MS
                    )
                    scheduler.advanceTimeBy(gapMs)
                    scheduler.runCurrent()
                }
                manager.showInterstitialAfterRun(activity) { completions++ }
                scheduler.runCurrent()
            }
            assertEquals(runCount, completions)
            assertEquals(runCount, createdInterstitials.sumOf { it.showCount })
        } finally {
            manager.release()
        }
    }
}
