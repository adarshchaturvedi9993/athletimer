package com.luckydev.deltarun

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.ResponseInfo
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.OnAdMetadataChangedListener
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.AdLoaderController
import com.luckydev.deltarun.ads.AdSdkGateway
import com.luckydev.deltarun.ads.AdShowRules
import com.luckydev.deltarun.ads.ConsentGateway
import com.luckydev.deltarun.ads.ConsentStatusSnapshot
import com.luckydev.deltarun.ads.DeltaRunAdManager
import com.luckydev.deltarun.ads.FullScreenAdPresenter
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RewardedAdsLogicTest {

    private class FakeFeatureFlagsProvider(
        override var enableHumanAnatomyRenderer: Boolean = DefaultFeatureFlagsProvider.enableHumanAnatomyRenderer,
        override var enable3DMapView: Boolean = DefaultFeatureFlagsProvider.enable3DMapView,
        override var enableBannerAds: Boolean = DefaultFeatureFlagsProvider.enableBannerAds,
        override var enablePostRunInterstitialAds: Boolean = DefaultFeatureFlagsProvider.enablePostRunInterstitialAds,
        override var enableRewardedAds: Boolean = true,
        override var enableRewardedInterstitialAds: Boolean = true,
        override var enableAppOpenAds: Boolean = DefaultFeatureFlagsProvider.enableAppOpenAds,
        override var enableNativeAds: Boolean = DefaultFeatureFlagsProvider.enableNativeAds,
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

    private enum class FakeRewardedOutcome {
        EARN_AND_DISMISS,
        DISMISS_WITHOUT_REWARD,
        DOUBLE_EARN_AND_DISMISS,
        FAIL_TO_SHOW,
        THROW_ON_SHOW,
        HOLD_OPEN
    }

    private class FakeRewardedAd(
        val id: Int,
        var outcome: FakeRewardedOutcome = FakeRewardedOutcome.EARN_AND_DISMISS
    ) : RewardedAd() {
        private var callback: FullScreenContentCallback? = null
        private var metadataListener: OnAdMetadataChangedListener? = null
        private var paidListener: OnPaidEventListener? = null
        private var placementIdValue: Long = 0L
        var showCount = 0
            private set

        fun completeDismiss() {
            callback?.onAdDismissedFullScreenContent()
        }

        override fun setServerSideVerificationOptions(options: ServerSideVerificationOptions?) = Unit
        override fun setOnAdMetadataChangedListener(listener: OnAdMetadataChangedListener?) {
            metadataListener = listener
        }
        override fun getOnAdMetadataChangedListener(): OnAdMetadataChangedListener? = metadataListener
        override fun getAdMetadata(): Bundle = Bundle.EMPTY
        override fun show(activity: Activity, listener: OnUserEarnedRewardListener) {
            showCount++
            when (outcome) {
                FakeRewardedOutcome.EARN_AND_DISMISS -> {
                    callback?.onAdShowedFullScreenContent()
                    listener.onUserEarnedReward(RewardItem.DEFAULT_REWARD)
                    callback?.onAdDismissedFullScreenContent()
                }
                FakeRewardedOutcome.DOUBLE_EARN_AND_DISMISS -> {
                    callback?.onAdShowedFullScreenContent()
                    listener.onUserEarnedReward(RewardItem.DEFAULT_REWARD)
                    listener.onUserEarnedReward(RewardItem.DEFAULT_REWARD)
                    callback?.onAdDismissedFullScreenContent()
                }
                FakeRewardedOutcome.DISMISS_WITHOUT_REWARD -> {
                    callback?.onAdShowedFullScreenContent()
                    callback?.onAdDismissedFullScreenContent()
                }
                FakeRewardedOutcome.FAIL_TO_SHOW -> {
                    callback?.onAdFailedToShowFullScreenContent(AdError(1, "Show failed", "test"))
                }
                FakeRewardedOutcome.THROW_ON_SHOW -> {
                    throw IllegalStateException("Show boom")
                }
                FakeRewardedOutcome.HOLD_OPEN -> {
                    callback?.onAdShowedFullScreenContent()
                }
            }
        }

        override fun getRewardItem(): RewardItem = RewardItem.DEFAULT_REWARD
        override fun getResponseInfo(): ResponseInfo = throw UnsupportedOperationException("unused")
        override fun setOnPaidEventListener(listener: OnPaidEventListener?) {
            paidListener = listener
        }
        override fun getOnPaidEventListener(): OnPaidEventListener? = paidListener
        override fun setFullScreenContentCallback(callback: FullScreenContentCallback?) {
            this.callback = callback
        }
        override fun getFullScreenContentCallback(): FullScreenContentCallback? = callback
        override fun getAdUnitId(): String = "test-rewarded"
        override fun setImmersiveMode(immersiveMode: Boolean) = Unit
        override fun getPlacementId(): Long = placementIdValue
        override fun setPlacementId(placementId: Long) {
            placementIdValue = placementId
        }
    }

    private class FakeRewardedInterstitialAd(
        val id: Int,
        var outcome: FakeRewardedOutcome = FakeRewardedOutcome.EARN_AND_DISMISS
    ) : RewardedInterstitialAd() {
        private var callback: FullScreenContentCallback? = null
        private var metadataListener: OnAdMetadataChangedListener? = null
        private var paidListener: OnPaidEventListener? = null
        private var placementIdValue: Long = 0L
        var showCount = 0
            private set

        override fun setServerSideVerificationOptions(options: ServerSideVerificationOptions) = Unit
        override fun setOnAdMetadataChangedListener(listener: OnAdMetadataChangedListener?) {
            metadataListener = listener
        }
        override fun getOnAdMetadataChangedListener(): OnAdMetadataChangedListener? = metadataListener
        override fun getAdMetadata(): Bundle = Bundle.EMPTY
        override fun show(activity: Activity, listener: OnUserEarnedRewardListener) {
            showCount++
            when (outcome) {
                FakeRewardedOutcome.EARN_AND_DISMISS -> {
                    callback?.onAdShowedFullScreenContent()
                    listener.onUserEarnedReward(RewardItem.DEFAULT_REWARD)
                    callback?.onAdDismissedFullScreenContent()
                }
                FakeRewardedOutcome.DOUBLE_EARN_AND_DISMISS -> {
                    callback?.onAdShowedFullScreenContent()
                    listener.onUserEarnedReward(RewardItem.DEFAULT_REWARD)
                    listener.onUserEarnedReward(RewardItem.DEFAULT_REWARD)
                    callback?.onAdDismissedFullScreenContent()
                }
                FakeRewardedOutcome.DISMISS_WITHOUT_REWARD -> {
                    callback?.onAdShowedFullScreenContent()
                    callback?.onAdDismissedFullScreenContent()
                }
                FakeRewardedOutcome.FAIL_TO_SHOW -> {
                    callback?.onAdFailedToShowFullScreenContent(AdError(1, "Backup show failed", "test"))
                }
                FakeRewardedOutcome.THROW_ON_SHOW -> {
                    throw IllegalStateException("Backup show boom")
                }
                FakeRewardedOutcome.HOLD_OPEN -> {
                    callback?.onAdShowedFullScreenContent()
                }
            }
        }

        override fun getRewardItem(): RewardItem = RewardItem.DEFAULT_REWARD
        override fun getResponseInfo(): ResponseInfo = throw UnsupportedOperationException("unused")
        override fun setOnPaidEventListener(listener: OnPaidEventListener?) {
            paidListener = listener
        }
        override fun getOnPaidEventListener(): OnPaidEventListener? = paidListener
        override fun setFullScreenContentCallback(callback: FullScreenContentCallback?) {
            this.callback = callback
        }
        override fun getFullScreenContentCallback(): FullScreenContentCallback? = callback
        override fun getAdUnitId(): String = "test-rewarded-interstitial"
        override fun setImmersiveMode(immersiveMode: Boolean) = Unit
        override fun getPlacementId(): Long = placementIdValue
        override fun setPlacementId(placementId: Long) {
            placementIdValue = placementId
        }
    }

    private class FakeInterstitialAd : InterstitialAd() {
        private var callback: FullScreenContentCallback? = null
        private var paidListener: OnPaidEventListener? = null
        private var placementIdValue: Long = 0L
        var showCount = 0
            private set

        override fun getAdUnitId(): String = "test-interstitial"
        override fun show(activity: Activity) {
            showCount++
            callback?.onAdShowedFullScreenContent()
            callback?.onAdDismissedFullScreenContent()
        }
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

    private class ControllableAdSdkGateway : AdSdkGateway {
        var rewardedLoadCalls = 0
            private set
        var rewardedInterstitialLoadCalls = 0
            private set
        var interstitialLoadCalls = 0
            private set
        var onRewardedLoadedPending: ((RewardedAd) -> Unit)? = null
        var onRewardedFailedPending: ((Int, String) -> Unit)? = null
        var onRewardedInterstitialLoadedPending: ((RewardedInterstitialAd) -> Unit)? = null
        var onRewardedInterstitialFailedPending: ((Int, String) -> Unit)? = null
        var autoDeliverRewarded: (() -> FakeRewardedAd)? = null
        var autoFailRewardedWithCode: Int? = null
        var autoDeliverRewardedInterstitial: (() -> FakeRewardedInterstitialAd)? = null
        var autoFailRewardedInterstitialWithCode: Int? = null
        var autoDeliverInterstitial: (() -> FakeInterstitialAd)? = null

        override fun initialize(onComplete: () -> Unit) = onComplete()

        override fun loadAppOpen(onLoaded: (AppOpenAd) -> Unit, onFailed: (Int, String) -> Unit) = Unit

        override fun loadInterstitial(onLoaded: (InterstitialAd) -> Unit, onFailed: (Int, String) -> Unit) {
            interstitialLoadCalls++
            autoDeliverInterstitial?.let { onLoaded(it()) }
        }

        override fun loadRewarded(onLoaded: (RewardedAd) -> Unit, onFailed: (Int, String) -> Unit) {
            rewardedLoadCalls++
            onRewardedLoadedPending = onLoaded
            onRewardedFailedPending = onFailed
            autoFailRewardedWithCode?.let {
                onFailed(it, "No fill")
                return
            }
            autoDeliverRewarded?.let {
                onLoaded(it())
            }
        }

        override fun loadRewardedInterstitial(onLoaded: (RewardedInterstitialAd) -> Unit, onFailed: (Int, String) -> Unit) {
            rewardedInterstitialLoadCalls++
            onRewardedInterstitialLoadedPending = onLoaded
            onRewardedInterstitialFailedPending = onFailed
            autoFailRewardedInterstitialWithCode?.let {
                onFailed(it, "No fill")
                return
            }
            autoDeliverRewardedInterstitial?.let {
                onLoaded(it())
            }
        }

        override fun loadNative(onLoaded: (NativeAd) -> Unit, onFailed: (Int, String) -> Unit) = Unit
    }

    private fun buildManager(
        scheduler: TestCoroutineScheduler,
        gateway: AdSdkGateway,
        flags: FeatureFlagsProvider = FakeFeatureFlagsProvider(),
        networkConnected: () -> Boolean = { true }
    ): Triple<DeltaRunAdManager, Activity, FakeLifecycleOwner> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val lifecycleOwner = FakeLifecycleOwner()
        val dispatcher = StandardTestDispatcher(scheduler)
        val manager = DeltaRunAdManager(
            application = app,
            shouldBlockInterruptiveAd = { false },
            processLifecycleOwner = lifecycleOwner,
            consentGateway = FakeGrantedConsentGateway(),
            adSdkGateway = gateway,
            networkChecker = networkConnected,
            clockMs = { scheduler.currentTime },
            mainDispatcher = dispatcher,
            featureFlags = flags
        )
        manager.initialize()
        manager.onActivityStarted(activity)
        lifecycleOwner.moveTo(Lifecycle.State.STARTED)
        scheduler.runCurrent()
        return Triple(manager, activity, lifecycleOwner)
    }

    @Test
    fun `rewarded ad grants reward once per earn, never on cancel or error, and reloads immediately`() {
        val scheduler = TestCoroutineScheduler()
        var nextId = 1
        var nextOutcome = FakeRewardedOutcome.EARN_AND_DISMISS
        val adsCreated = mutableListOf<FakeRewardedAd>()
        val gateway = ControllableAdSdkGateway().apply {
            autoDeliverRewarded = {
                FakeRewardedAd(nextId++, nextOutcome).also { adsCreated += it }
            }
        }
        val (adManager, activity, _) = buildManager(scheduler, gateway)
        try {
            assertEquals(1, gateway.rewardedLoadCalls)
            assertEquals(AdLoadStatus.READY, adManager.rewardedStatus.value)
            assertTrue(adManager.isRewardedReady.value)

            nextOutcome = FakeRewardedOutcome.DOUBLE_EARN_AND_DISMISS
            var rewards = 0
            var unavailable = 0
            var dismissed = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { rewards++ },
                onUnavailable = { unavailable++ },
                onDismissed = { dismissed++ }
            )
            scheduler.runCurrent()
            assertEquals(1, rewards)
            assertEquals(0, unavailable)
            assertEquals(1, dismissed)
            assertEquals(2, gateway.rewardedLoadCalls)
            assertEquals(AdLoadStatus.READY, adManager.rewardedStatus.value)

            adsCreated.last().outcome = FakeRewardedOutcome.DISMISS_WITHOUT_REWARD
            rewards = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { rewards++ },
                onUnavailable = { unavailable++ }
            )
            scheduler.runCurrent()
            assertEquals(0, rewards)
            assertEquals(0, unavailable)
            assertEquals(3, gateway.rewardedLoadCalls)

            adsCreated.last().outcome = FakeRewardedOutcome.FAIL_TO_SHOW
            rewards = 0
            unavailable = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { rewards++ },
                onUnavailable = { unavailable++ }
            )
            scheduler.runCurrent()
            assertEquals(0, rewards)
            assertEquals(1, unavailable)
            assertEquals(4, gateway.rewardedLoadCalls)

            adsCreated.last().outcome = FakeRewardedOutcome.THROW_ON_SHOW
            rewards = 0
            unavailable = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { rewards++ },
                onUnavailable = { unavailable++ }
            )
            scheduler.runCurrent()
            assertEquals(0, rewards)
            assertEquals(1, unavailable)
            assertEquals(5, gateway.rewardedLoadCalls)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `rewarded ad expires after 50 minutes and discards stale ad before reloading and showing fresh one`() {
        val scheduler = TestCoroutineScheduler()
        var nextId = 1
        val createdAds = mutableListOf<FakeRewardedAd>()
        val gateway = ControllableAdSdkGateway().apply {
            autoDeliverRewarded = {
                FakeRewardedAd(nextId++).also { createdAds += it }
            }
        }
        val (adManager, activity, lifecycleOwner) = buildManager(scheduler, gateway)
        try {
            val firstAd = createdAds[0]
            assertEquals(1, gateway.rewardedLoadCalls)

            scheduler.advanceTimeBy(AdLoaderController.REWARDED_EXPIRY_MS - 1_000L)
            var earned = 0
            adManager.showRewardedAd(activity, onRewardEarned = { earned++ }, onUnavailable = {})
            scheduler.runCurrent()
            assertEquals(1, earned)
            assertEquals(1, firstAd.showCount)
            assertEquals(2, gateway.rewardedLoadCalls)

            val secondAd = createdAds[1]
            scheduler.advanceTimeBy(AdLoaderController.REWARDED_EXPIRY_MS)

            lifecycleOwner.moveTo(Lifecycle.State.CREATED)
            scheduler.runCurrent()
            lifecycleOwner.moveTo(Lifecycle.State.STARTED)
            scheduler.runCurrent()
            assertEquals(0, secondAd.showCount)
            assertEquals(3, gateway.rewardedLoadCalls)

            val thirdAd = createdAds[2]
            scheduler.advanceTimeBy(AdLoaderController.REWARDED_EXPIRY_MS)
            var earnedFresh = 0
            adManager.showRewardedAd(activity, onRewardEarned = { earnedFresh++ }, onUnavailable = {})
            scheduler.runCurrent()
            assertEquals(0, thirdAd.showCount)
            assertEquals(1, earnedFresh)
            assertEquals(1, createdAds[3].showCount)
            assertEquals(5, gateway.rewardedLoadCalls)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `showRewardedAd waits up to 4 seconds for loading ad and fails cleanly at 4s timeout or when offline`() {
        val scheduler = TestCoroutineScheduler()
        var connected = true
        val gateway = ControllableAdSdkGateway()
        val (adManager, activity, _) = buildManager(scheduler, gateway, networkConnected = { connected })
        try {
            assertEquals(1, gateway.rewardedLoadCalls)
            assertEquals(AdLoadStatus.LOADING, adManager.rewardedStatus.value)

            var earned = 0
            var unavailable = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { earned++ },
                onUnavailable = { unavailable++ }
            )
            scheduler.advanceTimeBy(2_500L)
            scheduler.runCurrent()
            assertEquals(0, unavailable)

            val loadedAd = FakeRewardedAd(10)
            gateway.onRewardedLoadedPending!!.invoke(loadedAd)
            scheduler.advanceTimeBy(100L)
            scheduler.runCurrent()
            assertEquals(1, loadedAd.showCount)
            assertEquals(1, earned)
            assertEquals(0, unavailable)

            var timeoutEarned = 0
            var timeoutUnavailable = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { timeoutEarned++ },
                onUnavailable = { timeoutUnavailable++ }
            )
            scheduler.advanceTimeBy(FullScreenAdPresenter.REWARD_WAIT_TIMEOUT_MS - 200L)
            scheduler.runCurrent()
            assertEquals(0, timeoutUnavailable)

            scheduler.advanceTimeBy(200L)
            scheduler.runCurrent()
            assertEquals(0, timeoutEarned)
            assertEquals(1, timeoutUnavailable)

            connected = false
            var offlineEarned = 0
            var offlineUnavailable = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { offlineEarned++ },
                onUnavailable = { offlineUnavailable++ }
            )
            scheduler.runCurrent()
            assertEquals(0, offlineEarned)
            assertEquals(1, offlineUnavailable)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `rewarded has no cooldown daily cap or 3h app open gap and is only blocked by showing or loading wait`() {
        val fakeFlags = FakeFeatureFlagsProvider()
        val rules = AdShowRules(featureFlags = fakeFlags, shouldBlockInterruptiveAd = { true })
        val now = 5_000_000L

        rules.recordAppOpenShown(now)
        rules.recordInterstitialShown(now)
        rules.recordAutoRunAdShown(now)
        rules.grantFocusWindow(minutes = 15, nowMs = now)
        assertTrue(rules.isAdFreeFocusActive(now))
        assertTrue(rules.canShowRewardedForUnlock(isShowingFullScreenAd = false, isWaitingForFullScreenLoad = false))

        repeat(20) {
            rules.recordRewardedShown(now)
            assertTrue(rules.canShowRewardedForUnlock(isShowingFullScreenAd = false, isWaitingForFullScreenLoad = false))
        }

        assertFalse(rules.canShowRewardedForUnlock(isShowingFullScreenAd = true, isWaitingForFullScreenLoad = false))
        assertFalse(rules.canShowRewardedForUnlock(isShowingFullScreenAd = false, isWaitingForFullScreenLoad = true))
        fakeFlags.enableRewardedAds = false
        assertFalse(rules.canShowRewardedForUnlock(isShowingFullScreenAd = false, isWaitingForFullScreenLoad = false))

        val scheduler = TestCoroutineScheduler()
        var holdAd: FakeRewardedAd? = null
        val gateway = ControllableAdSdkGateway().apply {
            autoDeliverRewarded = {
                FakeRewardedAd(99, FakeRewardedOutcome.HOLD_OPEN).also { holdAd = it }
            }
        }
        val (adManager, activity, _) = buildManager(scheduler, gateway)
        try {
            var firstRewards = 0
            var firstUnavailable = 0
            adManager.showRewardedAd(activity, { firstRewards++ }, { firstUnavailable++ })
            scheduler.runCurrent()

            var blockedRewards = 0
            var blockedUnavailable = 0
            adManager.showRewardedAd(activity, { blockedRewards++ }, { blockedUnavailable++ })
            scheduler.runCurrent()
            assertEquals(0, blockedRewards)
            assertEquals(1, blockedUnavailable)

            holdAd!!.completeDismiss()
            scheduler.runCurrent()
            assertEquals(0, firstRewards)
            assertEquals(0, firstUnavailable)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `showRewardedOnRunCompleted uses rewarded only when preferred and available else falls back to interstitial`() {
        val scheduler = TestCoroutineScheduler()
        val flags = FakeFeatureFlagsProvider(preferRewardedOnRunCompleted = true)
        val interstitials = mutableListOf<FakeInterstitialAd>()
        val rewardedAds = mutableListOf<FakeRewardedAd>()
        val gateway = ControllableAdSdkGateway().apply {
            autoDeliverInterstitial = { FakeInterstitialAd().also { interstitials += it } }
            autoDeliverRewarded = { FakeRewardedAd(rewardedAds.size + 1).also { rewardedAds += it } }
        }
        val (adManager, activity, _) = buildManager(scheduler, gateway, flags = flags)
        try {
            var done = false
            adManager.showRewardedOnRunCompleted(activity, runElapsedMs = 30_000L) { done = true }
            scheduler.runCurrent()
            assertTrue(done)
            assertEquals(1, rewardedAds[0].showCount)
            assertTrue(adManager.proInsightsUnlocked.value)
            assertEquals(0, interstitials[0].showCount)

            scheduler.advanceTimeBy(AdLoaderController.REWARDED_EXPIRY_MS)
            gateway.autoDeliverRewarded = null
            var fallbackDone = false
            adManager.showRewardedOnRunCompleted(activity, runElapsedMs = 30_000L) { fallbackDone = true }
            scheduler.runCurrent()
            assertTrue(fallbackDone)
            assertEquals(0, interstitials[0].showCount)
            assertEquals(1, interstitials[1].showCount)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `ten consecutive rewarded ad shows succeed without cooldown and focus mode grants 15 minutes`() {
        val scheduler = TestCoroutineScheduler()
        scheduler.advanceTimeBy(1_000_000L)
        var nextId = 1
        val created = mutableListOf<FakeRewardedAd>()
        val gateway = ControllableAdSdkGateway().apply {
            autoDeliverRewarded = { FakeRewardedAd(nextId++).also { created += it } }
        }
        val (adManager, activity, _) = buildManager(scheduler, gateway)
        try {
            var earnedCount = 0
            repeat(10) {
                adManager.showRewardedAd(
                    activity = activity,
                    onRewardEarned = {
                        earnedCount++
                        adManager.grantFocusWindow(AdShowRules.FOCUS_WINDOW_MINUTES)
                    },
                    onUnavailable = {}
                )
                scheduler.runCurrent()
            }
            assertEquals(10, earnedCount)
            assertEquals(10, created.count { it.showCount == 1 })
            assertTrue(adManager.isAdFreeFocusActive())
            assertEquals(15, adManager.remainingFocusMinutes())
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `rewarded interstitial acts as automatic backup when primary rewarded is not loaded`() {
        val scheduler = TestCoroutineScheduler()
        scheduler.advanceTimeBy(1_000_000L)
        val primaryAds = mutableListOf<FakeRewardedAd>()
        val backupAds = mutableListOf<FakeRewardedInterstitialAd>()
        val gateway = ControllableAdSdkGateway().apply {
            // Primary fails to load initially, while backup loads cleanly
            autoFailRewardedWithCode = 3
            autoDeliverRewardedInterstitial = {
                FakeRewardedInterstitialAd(backupAds.size + 1).also { backupAds += it }
            }
        }
        val (adManager, activity, _) = buildManager(scheduler, gateway)
        try {
            assertEquals(AdLoadStatus.UNAVAILABLE, adManager.rewardedStatus.value)
            assertEquals(AdLoadStatus.READY, adManager.rewardedInterstitialStatus.value)
            assertTrue(adManager.isRewardedReady.value)
            assertEquals(AdLoadStatus.READY, adManager.adsUiState.value.effectiveRewardedStatus())

            // 1. Primary unavailable + backup ready -> shows backup immediately and grants reward once
            var earned = 0
            var unavailable = 0
            var dismissed = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { earned++ },
                onUnavailable = { unavailable++ },
                onDismissed = { dismissed++ }
            )
            scheduler.runCurrent()
            assertEquals(1, earned)
            assertEquals(0, unavailable)
            assertEquals(1, dismissed)
            assertEquals(1, backupAds[0].showCount)
            assertEquals(2, gateway.rewardedInterstitialLoadCalls)

            // 2. When primary IS ready, primary is preferred and backup is untouched
            gateway.autoFailRewardedWithCode = null
            gateway.autoDeliverRewarded = {
                FakeRewardedAd(primaryAds.size + 1).also { primaryAds += it }
            }
            adManager.loadRewardedAd(forceRetry = true)
            scheduler.runCurrent()
            assertEquals(AdLoadStatus.READY, adManager.rewardedStatus.value)

            var primaryEarned = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { primaryEarned++ },
                onUnavailable = {}
            )
            scheduler.runCurrent()
            assertEquals(1, primaryEarned)
            assertEquals(1, primaryAds[0].showCount)
            assertEquals(0, backupAds[1].showCount)

            // 3. Backup dismiss without earning grants zero reward; 50m expiry discards stale backup
            gateway.autoDeliverRewarded = null
            gateway.autoFailRewardedWithCode = 3
            scheduler.advanceTimeBy(AdLoaderController.REWARDED_EXPIRY_MS) // expires primaryAds[1] and backupAds[1]
            backupAds[1].outcome = FakeRewardedOutcome.EARN_AND_DISMISS
            var staleEarned = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { staleEarned++ },
                onUnavailable = {}
            )
            scheduler.runCurrent()
            assertEquals(1, staleEarned)
            assertEquals(0, backupAds[1].showCount) // expired backup discarded
            assertEquals(1, backupAds[2].showCount) // fresh backup loaded & shown

            // 4. Wait up to 4s when neither is initially ready: primary hangs, backup arrives after grace
            gateway.autoDeliverRewarded = null
            gateway.autoFailRewardedWithCode = null
            gateway.autoDeliverRewardedInterstitial = null
            // Consume/expire backupAds[3]
            scheduler.advanceTimeBy(AdLoaderController.REWARDED_EXPIRY_MS)

            var asyncBackupEarned = 0
            var asyncUnavailable = 0
            adManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { asyncBackupEarned++ },
                onUnavailable = { asyncUnavailable++ }
            )
            scheduler.advanceTimeBy(FullScreenAdPresenter.REWARD_BACKUP_GRACE_MS + 100L)
            scheduler.runCurrent()
            val delayedBackup = FakeRewardedInterstitialAd(99, FakeRewardedOutcome.DOUBLE_EARN_AND_DISMISS)
            gateway.onRewardedInterstitialLoadedPending!!.invoke(delayedBackup)
            scheduler.advanceTimeBy(150L)
            scheduler.runCurrent()
            assertEquals(1, asyncBackupEarned) // exact-once even with double earn callback
            assertEquals(0, asyncUnavailable)
            assertEquals(1, delayedBackup.showCount)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `showRewardedOnRunCompleted falls back from primary rewarded to rewarded interstitial backup before interstitial`() {
        val scheduler = TestCoroutineScheduler()
        val flags = FakeFeatureFlagsProvider(preferRewardedOnRunCompleted = true)
        val interstitials = mutableListOf<FakeInterstitialAd>()
        val backupAds = mutableListOf<FakeRewardedInterstitialAd>()
        val gateway = ControllableAdSdkGateway().apply {
            autoFailRewardedWithCode = 3
            autoDeliverRewardedInterstitial = {
                FakeRewardedInterstitialAd(backupAds.size + 1).also { backupAds += it }
            }
            autoDeliverInterstitial = { FakeInterstitialAd().also { interstitials += it } }
        }
        val (adManager, activity, _) = buildManager(scheduler, gateway, flags = flags)
        try {
            var done = false
            adManager.showRewardedOnRunCompleted(activity, runElapsedMs = 30_000L) { done = true }
            scheduler.runCurrent()
            assertTrue(done)
            assertEquals(1, backupAds[0].showCount)
            assertTrue(adManager.proInsightsUnlocked.value)
            assertEquals(0, interstitials[0].showCount)
        } finally {
            adManager.release()
        }
    }
}
