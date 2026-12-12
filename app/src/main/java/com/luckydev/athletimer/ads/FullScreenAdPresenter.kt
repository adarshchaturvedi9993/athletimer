package com.luckydev.athletimer.ads

import android.app.Activity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.luckydev.athletimer.config.DefaultFeatureFlagsProvider
import com.luckydev.athletimer.config.FeatureFlagsProvider
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Coordinates full-screen ad presentation (App Open, Interstitial, Rewarded, Rewarded Interstitial)
 * strictly enforcing [AdShowRules] and [FeatureFlagsProvider].
 */
internal class FullScreenAdPresenter(
    private val scope: CoroutineScope,
    private val consent: AdConsentController,
    private val loader: AdLoaderController,
    private val rules: AdShowRules,
    private val checkNetworkConnected: () -> Boolean,
    private val onNetworkConnectedUpdated: (Boolean) -> Unit,
    private val onUnlockProAndShare: () -> Unit,
    private val onUnlockProOnly: () -> Unit,
    private val featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider
) {
    var isShowingFullScreenAd = false
        private set
    private var isWaitingForFullScreenLoad = false

    var hasCompletedColdStart = false
    var hasShownColdStartAppOpen = false
    var pendingColdStartShowUntilMs = 0L

    fun onAppOpenAdReady(activeActivityProvider: () -> Activity?) {
        val now = System.currentTimeMillis()
        if (featureFlags.enableAppOpenAds &&
            !hasShownColdStartAppOpen &&
            hasCompletedColdStart &&
            now <= pendingColdStartShowUntilMs
        ) {
            pendingColdStartShowUntilMs = 0L
            val activeActivity = activeActivityProvider()
            if (activeActivity != null &&
                !rules.isInterruptiveBlocked(consent.isConsentFlowInProgress) &&
                !rules.isAdFreeFocusActive(now)
            ) {
                hasShownColdStartAppOpen = true
                showAppOpenIfAvailable(activeActivity)
            }
        }
    }

    fun markColdStartSplashFinished(activity: Activity) {
        val isFirstColdStartCompletion = !hasCompletedColdStart
        hasCompletedColdStart = true
        if (!featureFlags.enableAppOpenAds || !consent.canRequestAdsNow() || !loader.isMobileAdsInitialized) {
            return
        }
        if (loader.isAppOpenAdAvailable() && !hasShownColdStartAppOpen) {
            hasShownColdStartAppOpen = true
            pendingColdStartShowUntilMs = 0L
            showAppOpenIfAvailable(activity)
        } else if (isFirstColdStartCompletion && !hasShownColdStartAppOpen) {
            pendingColdStartShowUntilMs = System.currentTimeMillis() + AdShowRules.COLD_START_APP_OPEN_WINDOW_MS
            loader.loadAppOpenAd()
        }
    }

    fun enableForegroundAppOpenOnly() {
        hasCompletedColdStart = true
        hasShownColdStartAppOpen = true
        pendingColdStartShowUntilMs = 0L
        if (featureFlags.enableAppOpenAds && consent.canRequestAdsNow() && loader.isMobileAdsInitialized) {
            loader.loadAppOpenAd()
        }
    }

    fun showAppOpenIfAvailable(activity: Activity, onComplete: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        if (!rules.canShowAppOpen(now, isShowingFullScreenAd, consent.isConsentFlowInProgress)) {
            onComplete()
            return
        }
        val ad = loader.appOpenAd
        if (ad == null || !loader.isAppOpenAdAvailable()) {
            loader.loadAppOpenAd()
            onComplete()
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onComplete()
            return
        }
        isShowingFullScreenAd = true
        hasShownColdStartAppOpen = true
        pendingColdStartShowUntilMs = 0L
        loader.setAppOpenStatus(AdLoadStatus.SHOWING)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.appOpenAd = null
                isShowingFullScreenAd = false
                loader.setAppOpenStatus(AdLoadStatus.IDLE)
                rules.recordAppOpenShown()
                loader.loadAppOpenAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.appOpenAd = null
                isShowingFullScreenAd = false
                loader.setAppOpenStatus(AdLoadStatus.UNAVAILABLE)
                loader.lastAdError.value = "AppOpen show(${adError.code}): ${adError.message}"
                loader.loadAppOpenAd()
                onComplete()
            }

            override fun onAdShowedFullScreenContent() {
                rules.recordAppOpenShown()
            }
        }
        try {
            ad.show(activity)
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "AppOpen show error", t)
            loader.appOpenAd = null
            isShowingFullScreenAd = false
            loader.setAppOpenStatus(AdLoadStatus.UNAVAILABLE)
            loader.lastAdError.value = "AppOpen show error: ${t.message}"
            loader.loadAppOpenAd()
            onComplete()
        }
    }

    fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        if (!rules.canShowInterstitialAfterRun(now, isShowingFullScreenAd, consent.isConsentFlowInProgress)) {
            onComplete()
            return
        }
        val ad = loader.interstitialAd
        if (ad == null) {
            loader.loadInterstitialAd()
            onComplete()
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onComplete()
            return
        }
        isShowingFullScreenAd = true
        loader.setInterstitialState(ad, ready = true, status = AdLoadStatus.SHOWING)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setInterstitialState(null, ready = false, status = AdLoadStatus.IDLE)
                isShowingFullScreenAd = false
                rules.recordInterstitialShown()
                loader.loadInterstitialAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                isShowingFullScreenAd = false
                loader.loadInterstitialAd()
                onComplete()
            }
        }
        try {
            ad.show(activity)
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Interstitial show error", t)
            loader.setInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            isShowingFullScreenAd = false
            loader.lastAdError.value = "Interstitial show error: ${t.message}"
            loader.loadInterstitialAd()
            onComplete()
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        if (!rules.canShowRewardedForUnlock(isShowingFullScreenAd, isWaitingForFullScreenLoad)) {
            onUnavailable()
            return
        }
        val readyAd = loader.rewardedAd
        if (readyAd != null) {
            presentRewardedAd(readyAd, activity, onRewardEarned, onUnavailable, onDismissed)
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        if (!checkNetworkConnected()) {
            onNetworkConnectedUpdated(false)
            onUnavailable()
            return
        }
        if (!consent.canRequestAdsNow()) {
            onUnavailable()
            return
        }
        if (!loader.isMobileAdsInitialized) {
            loader.initializeMobileAdsSdk()
        } else {
            loader.loadRewardedAd(forceRetry = true)
        }
        isWaitingForFullScreenLoad = true
        scope.launch {
            try {
                var waited = 0L
                while (waited < REWARD_WAIT_TIMEOUT_MS) {
                    val loaded = loader.rewardedAd
                    if (loaded != null && !isShowingFullScreenAd && !activity.isFinishing && !activity.isDestroyed) {
                        presentRewardedAd(loaded, activity, onRewardEarned, onUnavailable, onDismissed)
                        return@launch
                    }
                    if (waited >= 300L && loader.rewardedStatus.value == AdLoadStatus.UNAVAILABLE) {
                        break
                    }
                    delay(150L)
                    waited += 150L
                }
                onUnavailable()
            } finally {
                isWaitingForFullScreenLoad = false
            }
        }
    }

    private fun presentRewardedAd(
        ad: RewardedAd,
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit
    ) {
        if (isShowingFullScreenAd || activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        isShowingFullScreenAd = true
        loader.setRewardedState(ad, ready = true, status = AdLoadStatus.SHOWING)
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setRewardedState(null, ready = false, status = AdLoadStatus.IDLE)
                isShowingFullScreenAd = false
                loader.loadRewardedAd()
                if (rewardEarned) {
                    onUnlockProAndShare()
                    onRewardEarned()
                }
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setRewardedState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                isShowingFullScreenAd = false
                loader.loadRewardedAd()
                onUnavailable()
            }
        }
        try {
            ad.show(activity) {
                rewardEarned = true
                onUnlockProAndShare()
            }
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Rewarded show error", t)
            loader.setRewardedState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            isShowingFullScreenAd = false
            loader.lastAdError.value = "Rewarded show error: ${t.message}"
            loader.loadRewardedAd()
            onUnavailable()
        }
    }

    fun showRewardedOnRunCompleted(
        activity: Activity,
        runElapsedMs: Long,
        onComplete: () -> Unit = {}
    ) {
        if (isShowingFullScreenAd ||
            activity.isFinishing ||
            activity.isDestroyed ||
            !rules.canShowAutoRunAd(runElapsedMs, isConsentFlowInProgress = consent.isConsentFlowInProgress)
        ) {
            onComplete()
            return
        }

        // Default setup: show post-run Interstitial directly after a completed run
        if (!featureFlags.preferRewardedOnRunCompleted) {
            showInterstitialAfterRun(activity, onComplete)
            return
        }

        // Full legacy waterfall when preferRewardedOnRunCompleted = true
        val rAd = loader.rewardedAd
        if (featureFlags.enableRewardedAds && rAd != null) {
            showAutoCompletedRewarded(rAd, activity, onComplete)
            return
        }
        loader.loadRewardedAd()

        val riAd = loader.rewardedInterstitialAd
        if (featureFlags.enableRewardedInterstitialAds && riAd != null) {
            showAutoCompletedRewardedInterstitial(riAd, activity, onComplete)
            return
        }
        loader.loadRewardedInterstitialAd()
        showInterstitialAfterRun(activity, onComplete)
    }

    private fun showAutoCompletedRewarded(
        ad: RewardedAd,
        activity: Activity,
        onComplete: () -> Unit
    ) {
        isShowingFullScreenAd = true
        loader.setRewardedState(ad, ready = true, status = AdLoadStatus.SHOWING)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setRewardedState(null, ready = false, status = AdLoadStatus.IDLE)
                isShowingFullScreenAd = false
                rules.recordAutoRunAdShown()
                loader.loadRewardedAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setRewardedState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                isShowingFullScreenAd = false
                loader.loadRewardedAd()
                onComplete()
            }
        }
        try {
            ad.show(activity) { onUnlockProOnly() }
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Rewarded run-completed show error", t)
            loader.setRewardedState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            isShowingFullScreenAd = false
            loader.lastAdError.value = "Rewarded show error: ${t.message}"
            loader.loadRewardedAd()
            onComplete()
        }
    }

    private fun showAutoCompletedRewardedInterstitial(
        ad: RewardedInterstitialAd,
        activity: Activity,
        onComplete: () -> Unit
    ) {
        isShowingFullScreenAd = true
        loader.setRewardedInterstitialState(ad, ready = true, status = AdLoadStatus.SHOWING)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.IDLE)
                isShowingFullScreenAd = false
                rules.recordAutoRunAdShown()
                loader.loadRewardedInterstitialAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                isShowingFullScreenAd = false
                loader.loadRewardedInterstitialAd()
                onComplete()
            }
        }
        try {
            ad.show(activity) { onUnlockProOnly() }
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "RewardedInterstitial run-completed show error", t)
            loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            isShowingFullScreenAd = false
            loader.lastAdError.value = "RewardedInt show error: ${t.message}"
            loader.loadRewardedInterstitialAd()
            onComplete()
        }
    }

    fun showRewardedInterstitialAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        if (!rules.canShowRewardedInterstitial(isShowingFullScreenAd, isWaitingForFullScreenLoad)) {
            onUnavailable()
            return
        }
        val readyAd = loader.rewardedInterstitialAd
        if (readyAd != null) {
            presentRewardedInterstitialAd(readyAd, activity, onRewardEarned, onUnavailable, onDismissed)
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        if (!checkNetworkConnected()) {
            onNetworkConnectedUpdated(false)
            onUnavailable()
            return
        }
        if (!consent.canRequestAdsNow()) {
            onUnavailable()
            return
        }
        if (!loader.isMobileAdsInitialized) {
            loader.initializeMobileAdsSdk()
        } else {
            loader.loadRewardedInterstitialAd(forceRetry = true)
        }
        isWaitingForFullScreenLoad = true
        scope.launch {
            try {
                var waited = 0L
                while (waited < REWARD_WAIT_TIMEOUT_MS) {
                    val loaded = loader.rewardedInterstitialAd
                    if (loaded != null && !isShowingFullScreenAd && !activity.isFinishing && !activity.isDestroyed) {
                        presentRewardedInterstitialAd(loaded, activity, onRewardEarned, onUnavailable, onDismissed)
                        return@launch
                    }
                    if (waited >= 300L && loader.rewardedInterstitialStatus.value == AdLoadStatus.UNAVAILABLE) {
                        break
                    }
                    delay(150L)
                    waited += 150L
                }
                onUnavailable()
            } finally {
                isWaitingForFullScreenLoad = false
            }
        }
    }

    private fun presentRewardedInterstitialAd(
        ad: RewardedInterstitialAd,
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit
    ) {
        if (isShowingFullScreenAd || activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        isShowingFullScreenAd = true
        loader.setRewardedInterstitialState(ad, ready = true, status = AdLoadStatus.SHOWING)
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.IDLE)
                isShowingFullScreenAd = false
                loader.loadRewardedInterstitialAd()
                if (rewardEarned) {
                    rules.grantFocusWindow(AdShowRules.FOCUS_WINDOW_MINUTES)
                    onRewardEarned()
                }
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                isShowingFullScreenAd = false
                loader.loadRewardedInterstitialAd()
                onUnavailable()
            }
        }
        try {
            ad.show(activity) {
                rewardEarned = true
                rules.grantFocusWindow(AdShowRules.FOCUS_WINDOW_MINUTES)
            }
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "RewardedInterstitial show error", t)
            loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            isShowingFullScreenAd = false
            loader.lastAdError.value = "RewardedInt show error: ${t.message}"
            loader.loadRewardedInterstitialAd()
            onUnavailable()
        }
    }

    companion object {
        private const val TAG = "FullScreenAdPresenter"
        private const val REWARD_WAIT_TIMEOUT_MS = 4_500L
    }
}
