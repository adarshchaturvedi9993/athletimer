package com.luckydev.deltarun.ads

import android.app.Activity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import com.luckydev.deltarun.util.DeltaRunLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Coordinates full-screen ad presentation (App Open, Interstitial, Rewarded)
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
    private val activeActivityProvider: () -> Activity? = { null },
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider
) {
    var isShowingFullScreenAd = false
        private set
    private var fullScreenAdStartedAtMs = 0L
    private var isWaitingForFullScreenLoad = false
    private var delayedInterstitialReloadJob: Job? = null

    var hasCompletedColdStart = false
    var hasShownColdStartAppOpen = false
    var pendingColdStartShowUntilMs = 0L

    private fun setShowingFullScreen(showing: Boolean) {
        isShowingFullScreenAd = showing
        fullScreenAdStartedAtMs = if (showing) clockMs() else 0L
    }

    private fun resolveLiveActivity(fallback: Activity): Activity? {
        val current = activeActivityProvider()
        if (current != null && !current.isFinishing && !current.isDestroyed) {
            return current
        }
        return fallback.takeIf { !it.isFinishing && !it.isDestroyed }
    }

    fun resetIfStuckShowingFullScreenAd(nowMs: Long = clockMs()): Boolean {
        if (!isShowingFullScreenAd || fullScreenAdStartedAtMs <= 0L) return false
        if (nowMs - fullScreenAdStartedAtMs < STUCK_FULLSCREEN_AD_TIMEOUT_MS) return false
        setShowingFullScreen(false)
        if (loader.appOpenStatus.value == AdLoadStatus.SHOWING) {
            loader.appOpenAd = null
            loader.setAppOpenStatus(AdLoadStatus.IDLE)
        }
        if (loader.interstitialStatus.value == AdLoadStatus.SHOWING) {
            loader.setInterstitialState(null, ready = false, status = AdLoadStatus.IDLE)
        }
        if (loader.rewardedStatus.value == AdLoadStatus.SHOWING) {
            loader.setRewardedState(null, ready = false, status = AdLoadStatus.IDLE)
        }
        if (loader.rewardedInterstitialStatus.value == AdLoadStatus.SHOWING) {
            loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.IDLE)
        }
        DeltaRunLog.w(TAG, "Reset stuck isShowingFullScreenAd flag after 2-minute timeout")
        return true
    }

    fun cancelPendingJobs() {
        delayedInterstitialReloadJob?.cancel()
        delayedInterstitialReloadJob = null
    }

    private fun scheduleDelayedInterstitialPreload() {
        delayedInterstitialReloadJob?.cancel()
        delayedInterstitialReloadJob = scope.launch {
            delay(INTERSTITIAL_RELOAD_DELAY_MS)
            loader.loadInterstitialAd()
        }
    }

    fun onAppOpenAdReady(activeActivityProvider: () -> Activity?) {
        val now = clockMs()
        if (featureFlags.enableAppOpenAds &&
            !hasShownColdStartAppOpen &&
            hasCompletedColdStart &&
            now <= pendingColdStartShowUntilMs
        ) {
            val activeActivity = activeActivityProvider()
            if (activeActivity != null &&
                rules.canShowAppOpen(now, isShowingFullScreenAd, consent.isConsentFlowInProgress)
            ) {
                pendingColdStartShowUntilMs = 0L
                showAppOpenIfAvailable(activeActivity)
            }
        }
    }

    fun onUiSurfaceUnblocked(activeActivityProvider: () -> Activity?) {
        if (featureFlags.enableAppOpenAds && hasCompletedColdStart && !hasShownColdStartAppOpen) {
            val now = clockMs()
            if (pendingColdStartShowUntilMs > 0L && now <= pendingColdStartShowUntilMs) {
                if (loader.isAppOpenAdAvailable()) {
                    onAppOpenAdReady(activeActivityProvider)
                } else if (consent.canRequestAdsNow() && loader.isMobileAdsInitialized) {
                    loader.loadAppOpenAd()
                }
            } else if (pendingColdStartShowUntilMs > 0L && now > pendingColdStartShowUntilMs) {
                hasShownColdStartAppOpen = true
                pendingColdStartShowUntilMs = 0L
            }
        }
    }

    fun markColdStartSplashFinished(activity: Activity) {
        val isFirstColdStartCompletion = !hasCompletedColdStart
        hasCompletedColdStart = true
        if (!featureFlags.enableAppOpenAds) {
            return
        }
        val now = clockMs()
        if (isFirstColdStartCompletion && !hasShownColdStartAppOpen && pendingColdStartShowUntilMs == 0L) {
            pendingColdStartShowUntilMs = now + AdShowRules.COLD_START_APP_OPEN_WINDOW_MS
        } else if (!hasShownColdStartAppOpen && pendingColdStartShowUntilMs > 0L && now > pendingColdStartShowUntilMs) {
            hasShownColdStartAppOpen = true
            pendingColdStartShowUntilMs = 0L
        }
        if (!consent.canRequestAdsNow() || !loader.isMobileAdsInitialized) {
            return
        }
        if (loader.isAppOpenAdAvailable() && !hasShownColdStartAppOpen && now <= pendingColdStartShowUntilMs) {
            if (rules.canShowAppOpen(now, isShowingFullScreenAd, consent.isConsentFlowInProgress)) {
                pendingColdStartShowUntilMs = 0L
                showAppOpenIfAvailable(activity)
            }
        } else if (isFirstColdStartCompletion && !hasShownColdStartAppOpen) {
            loader.loadAppOpenAd(forceRetry = true)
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
        val now = clockMs()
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
        val liveActivity = resolveLiveActivity(activity)
        if (liveActivity == null) {
            onComplete()
            return
        }
        setShowingFullScreen(true)
        hasShownColdStartAppOpen = true
        pendingColdStartShowUntilMs = 0L
        loader.setAppOpenStatus(AdLoadStatus.SHOWING)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.appOpenAd = null
                setShowingFullScreen(false)
                loader.setAppOpenStatus(AdLoadStatus.IDLE)
                rules.recordAppOpenShown()
                loader.loadAppOpenAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.appOpenAd = null
                setShowingFullScreen(false)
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
            ad.show(liveActivity)
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "AppOpen show error", t)
            loader.appOpenAd = null
            setShowingFullScreen(false)
            loader.setAppOpenStatus(AdLoadStatus.UNAVAILABLE)
            loader.lastAdError.value = "AppOpen show error: ${t.message}"
            loader.loadAppOpenAd()
            onComplete()
        }
    }

    fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit = {}) {
        var completed = false
        val completeOnce: () -> Unit = {
            if (!completed) {
                completed = true
                onComplete()
            }
        }
        val now = clockMs()
        if (!rules.canShowInterstitialAfterRun(now, isShowingFullScreenAd, consent.isConsentFlowInProgress)) {
            completeOnce()
            return
        }
        val readyAd = if (loader.isInterstitialAdAvailable()) loader.interstitialAd else null
        if (readyAd != null) {
            presentInterstitialAd(readyAd, activity, completeOnce)
            return
        }
        if (isWaitingForFullScreenLoad) {
            completeOnce()
            return
        }
        if (!checkNetworkConnected()) {
            onNetworkConnectedUpdated(false)
            completeOnce()
            return
        }
        if (!consent.canRequestAdsNow()) {
            completeOnce()
            return
        }
        if (!loader.isMobileAdsInitialized) {
            loader.initializeMobileAdsSdk()
        } else {
            loader.loadInterstitialAd(forceRetry = true)
        }
        isWaitingForFullScreenLoad = true
        scope.launch {
            try {
                var waited = 0L
                while (true) {
                    val loaded = if (loader.isInterstitialAdAvailable()) loader.interstitialAd else null
                    val liveActivity = resolveLiveActivity(activity)
                    if (loaded != null &&
                        liveActivity != null &&
                        rules.canShowInterstitialAfterRun(
                            clockMs(),
                            isShowingFullScreenAd,
                            consent.isConsentFlowInProgress
                        )
                    ) {
                        isWaitingForFullScreenLoad = false
                        presentInterstitialAd(loaded, liveActivity, completeOnce)
                        return@launch
                    }
                    if (waited >= INTERSTITIAL_WAIT_TIMEOUT_MS) {
                        break
                    }
                    if (waited >= 300L && loader.interstitialStatus.value == AdLoadStatus.UNAVAILABLE) {
                        break
                    }
                    delay(INTERSTITIAL_WAIT_POLL_MS)
                    waited += INTERSTITIAL_WAIT_POLL_MS
                }
                completeOnce()
            } finally {
                isWaitingForFullScreenLoad = false
            }
        }
    }

    private fun presentInterstitialAd(
        ad: com.google.android.gms.ads.interstitial.InterstitialAd,
        activity: Activity,
        onComplete: () -> Unit
    ) {
        val liveActivity = resolveLiveActivity(activity)
        if (isShowingFullScreenAd || liveActivity == null) {
            onComplete()
            return
        }
        setShowingFullScreen(true)
        loader.setInterstitialState(ad, ready = true, status = AdLoadStatus.SHOWING)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setInterstitialState(null, ready = false, status = AdLoadStatus.IDLE)
                setShowingFullScreen(false)
                rules.recordInterstitialShown()
                scheduleDelayedInterstitialPreload()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                setShowingFullScreen(false)
                loader.lastAdError.value = "Interstitial show(${adError.code}): ${adError.message}"
                scheduleDelayedInterstitialPreload()
                onComplete()
            }
        }
        try {
            ad.show(liveActivity)
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Interstitial show error", t)
            loader.setInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            setShowingFullScreen(false)
            loader.lastAdError.value = "Interstitial show error: ${t.message}"
            scheduleDelayedInterstitialPreload()
            onComplete()
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        val canPrimary = rules.canShowRewardedForUnlock(isShowingFullScreenAd, isWaitingForFullScreenLoad)
        val canBackup = rules.canShowRewardedInterstitialBackup(isShowingFullScreenAd, isWaitingForFullScreenLoad)
        if (!canPrimary && !canBackup) {
            onUnavailable()
            return
        }
        if (resolveLiveActivity(activity) == null) {
            onUnavailable()
            return
        }
        val readyPrimary = if (canPrimary && loader.isRewardedAdAvailable()) loader.rewardedAd else null
        if (readyPrimary != null) {
            presentRewardedAd(readyPrimary, activity, onRewardEarned, onUnavailable, onDismissed)
            return
        }
        // Primary Rewarded is not loaded right now -> fall back to ready Rewarded Interstitial immediately
        val readyBackup = if (canBackup && loader.isRewardedInterstitialAdAvailable()) loader.rewardedInterstitialAd else null
        if (readyBackup != null) {
            if (canPrimary && checkNetworkConnected() && consent.canRequestAdsNow() && loader.isMobileAdsInitialized) {
                loader.loadRewardedAd()
            }
            presentRewardedInterstitialAd(readyBackup, activity, onRewardEarned, onUnavailable, onDismissed)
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
            if (canPrimary) loader.loadRewardedAd(forceRetry = true)
            if (canBackup) loader.loadRewardedInterstitialAd(forceRetry = true)
        }
        isWaitingForFullScreenLoad = true
        scope.launch {
            try {
                var waited = 0L
                while (true) {
                    val loadedPrimary = if (canPrimary && loader.isRewardedAdAvailable()) loader.rewardedAd else null
                    val liveActivity = resolveLiveActivity(activity)
                    if (loadedPrimary != null && !isShowingFullScreenAd && liveActivity != null) {
                        isWaitingForFullScreenLoad = false
                        presentRewardedAd(loadedPrimary, liveActivity, onRewardEarned, onUnavailable, onDismissed)
                        return@launch
                    }
                    val loadedBackup = if (canBackup && loader.isRewardedInterstitialAdAvailable()) {
                        loader.rewardedInterstitialAd
                    } else {
                        null
                    }
                    val primaryUnavailableOrGraceElapsed =
                        !canPrimary ||
                            loader.rewardedStatus.value == AdLoadStatus.UNAVAILABLE ||
                            waited >= REWARD_BACKUP_GRACE_MS
                    if (loadedBackup != null &&
                        primaryUnavailableOrGraceElapsed &&
                        !isShowingFullScreenAd &&
                        liveActivity != null
                    ) {
                        isWaitingForFullScreenLoad = false
                        presentRewardedInterstitialAd(loadedBackup, liveActivity, onRewardEarned, onUnavailable, onDismissed)
                        return@launch
                    }
                    if (waited >= REWARD_WAIT_TIMEOUT_MS) {
                        if (loadedBackup != null && !isShowingFullScreenAd && liveActivity != null) {
                            isWaitingForFullScreenLoad = false
                            presentRewardedInterstitialAd(loadedBackup, liveActivity, onRewardEarned, onUnavailable, onDismissed)
                            return@launch
                        }
                        break
                    }
                    val primaryDoneFailed = !canPrimary || loader.rewardedStatus.value == AdLoadStatus.UNAVAILABLE
                    val backupDoneFailed = !canBackup || loader.rewardedInterstitialStatus.value == AdLoadStatus.UNAVAILABLE
                    if (waited >= 300L && primaryDoneFailed && backupDoneFailed) {
                        break
                    }
                    delay(REWARD_WAIT_POLL_MS)
                    waited += REWARD_WAIT_POLL_MS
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
        val liveActivity = resolveLiveActivity(activity)
        if (isShowingFullScreenAd || liveActivity == null) {
            onUnavailable()
            return
        }
        setShowingFullScreen(true)
        loader.setRewardedState(ad, ready = true, status = AdLoadStatus.SHOWING)
        var rewardEarned = false
        var rewardGranted = false
        fun grantEarnedRewardOnce() {
            if (rewardEarned && !rewardGranted) {
                rewardGranted = true
                onUnlockProAndShare()
                onRewardEarned()
            }
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setRewardedState(null, ready = false, status = AdLoadStatus.IDLE)
                setShowingFullScreen(false)
                rules.recordRewardedShown()
                loader.loadRewardedAd(forceRetry = true)
                grantEarnedRewardOnce()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setRewardedState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                setShowingFullScreen(false)
                loader.lastAdError.value = "Rewarded show(${adError.code}): ${adError.message}"
                loader.loadRewardedAd(forceRetry = true)
                onUnavailable()
            }
        }
        try {
            ad.show(liveActivity) {
                rewardEarned = true
            }
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Rewarded show error", t)
            loader.setRewardedState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            setShowingFullScreen(false)
            loader.lastAdError.value = "Rewarded show error: ${t.message}"
            loader.loadRewardedAd(forceRetry = true)
            onUnavailable()
        }
    }

    private fun presentRewardedInterstitialAd(
        ad: RewardedInterstitialAd,
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit
    ) {
        val liveActivity = resolveLiveActivity(activity)
        if (isShowingFullScreenAd || liveActivity == null) {
            onUnavailable()
            return
        }
        setShowingFullScreen(true)
        loader.setRewardedInterstitialState(ad, ready = true, status = AdLoadStatus.SHOWING)
        var rewardEarned = false
        var rewardGranted = false
        fun grantEarnedRewardOnce() {
            if (rewardEarned && !rewardGranted) {
                rewardGranted = true
                onUnlockProAndShare()
                onRewardEarned()
            }
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.IDLE)
                setShowingFullScreen(false)
                rules.recordRewardedInterstitialShown()
                loader.loadRewardedInterstitialAd(forceRetry = true)
                if (featureFlags.enableRewardedAds) {
                    loader.loadRewardedAd()
                }
                grantEarnedRewardOnce()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                setShowingFullScreen(false)
                loader.lastAdError.value = "RewardedInterstitial show(${adError.code}): ${adError.message}"
                loader.loadRewardedInterstitialAd(forceRetry = true)
                onUnavailable()
            }
        }
        try {
            ad.show(liveActivity) {
                rewardEarned = true
            }
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "RewardedInterstitial show error", t)
            loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            setShowingFullScreen(false)
            loader.lastAdError.value = "RewardedInterstitial show error: ${t.message}"
            loader.loadRewardedInterstitialAd(forceRetry = true)
            onUnavailable()
        }
    }

    fun showRewardedOnRunCompleted(
        activity: Activity,
        runElapsedMs: Long,
        onComplete: () -> Unit = {}
    ) {
        var completed = false
        val completeOnce: () -> Unit = {
            if (!completed) {
                completed = true
                onComplete()
            }
        }
        val liveActivity = resolveLiveActivity(activity)
        if (isShowingFullScreenAd ||
            liveActivity == null ||
            !rules.canShowAutoRunAd(runElapsedMs, isConsentFlowInProgress = consent.isConsentFlowInProgress)
        ) {
            completeOnce()
            return
        }

        // Default setup: show post-run Interstitial directly after a completed run
        if (!featureFlags.preferRewardedOnRunCompleted) {
            showInterstitialAfterRun(liveActivity, completeOnce)
            return
        }

        if (featureFlags.enableRewardedAds && loader.isRewardedAdAvailable()) {
            val rAd = loader.rewardedAd
            if (rAd != null) {
                showAutoCompletedRewarded(rAd, liveActivity, completeOnce)
                return
            }
        }
        if (featureFlags.enableRewardedInterstitialAds && loader.isRewardedInterstitialAdAvailable()) {
            val backupAd = loader.rewardedInterstitialAd
            if (backupAd != null) {
                loader.loadRewardedAd()
                showAutoCompletedRewardedInterstitial(backupAd, liveActivity, completeOnce)
                return
            }
        }
        loader.loadRewardedAd()
        loader.loadRewardedInterstitialAd()
        showInterstitialAfterRun(liveActivity, completeOnce)
    }

    private fun showAutoCompletedRewarded(
        ad: RewardedAd,
        activity: Activity,
        onComplete: () -> Unit
    ) {
        val liveActivity = resolveLiveActivity(activity)
        if (isShowingFullScreenAd || liveActivity == null) {
            onComplete()
            return
        }
        setShowingFullScreen(true)
        loader.setRewardedState(ad, ready = true, status = AdLoadStatus.SHOWING)
        var rewardEarned = false
        var rewardGranted = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setRewardedState(null, ready = false, status = AdLoadStatus.IDLE)
                setShowingFullScreen(false)
                rules.recordAutoRunAdShown()
                loader.loadRewardedAd(forceRetry = true)
                if (rewardEarned && !rewardGranted) {
                    rewardGranted = true
                    onUnlockProOnly()
                }
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setRewardedState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                setShowingFullScreen(false)
                loader.lastAdError.value = "Rewarded show(${adError.code}): ${adError.message}"
                loader.loadRewardedAd(forceRetry = true)
                onComplete()
            }
        }
        try {
            ad.show(liveActivity) {
                rewardEarned = true
            }
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Rewarded run-completed show error", t)
            loader.setRewardedState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            setShowingFullScreen(false)
            loader.lastAdError.value = "Rewarded show error: ${t.message}"
            loader.loadRewardedAd(forceRetry = true)
            onComplete()
        }
    }

    private fun showAutoCompletedRewardedInterstitial(
        ad: RewardedInterstitialAd,
        activity: Activity,
        onComplete: () -> Unit
    ) {
        val liveActivity = resolveLiveActivity(activity)
        if (isShowingFullScreenAd || liveActivity == null) {
            onComplete()
            return
        }
        setShowingFullScreen(true)
        loader.setRewardedInterstitialState(ad, ready = true, status = AdLoadStatus.SHOWING)
        var rewardEarned = false
        var rewardGranted = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.IDLE)
                setShowingFullScreen(false)
                rules.recordAutoRunAdShown()
                loader.loadRewardedInterstitialAd(forceRetry = true)
                if (rewardEarned && !rewardGranted) {
                    rewardGranted = true
                    onUnlockProOnly()
                }
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
                setShowingFullScreen(false)
                loader.lastAdError.value = "RewardedInterstitial show(${adError.code}): ${adError.message}"
                loader.loadRewardedInterstitialAd(forceRetry = true)
                onComplete()
            }
        }
        try {
            ad.show(liveActivity) {
                rewardEarned = true
            }
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "RewardedInterstitial run-completed show error", t)
            loader.setRewardedInterstitialState(null, ready = false, status = AdLoadStatus.UNAVAILABLE)
            setShowingFullScreen(false)
            loader.lastAdError.value = "RewardedInterstitial show error: ${t.message}"
            loader.loadRewardedInterstitialAd(forceRetry = true)
            onComplete()
        }
    }

    companion object {
        private const val TAG = "FullScreenAdPresenter"
        internal const val INTERSTITIAL_WAIT_TIMEOUT_MS = 3_000L
        private const val INTERSTITIAL_WAIT_POLL_MS = 150L
        internal const val INTERSTITIAL_RELOAD_DELAY_MS = 5_000L
        internal const val STUCK_FULLSCREEN_AD_TIMEOUT_MS = 120_000L
        internal const val REWARD_WAIT_TIMEOUT_MS = 4_000L
        internal const val REWARD_BACKUP_GRACE_MS = 1_500L
        private const val REWARD_WAIT_POLL_MS = 100L
    }
}
