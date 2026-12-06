package com.example.ads

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference

class AthletimerAdManager(
    private val application: Application,
    private val shouldBlockInterruptiveAd: () -> Boolean
) : Application.ActivityLifecycleCallbacks {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentActivityRef: WeakReference<Activity>? = null
    private var startedActivityCount = 0
    private var hasCompletedColdStart = false

    private var isMobileAdsInitialized = false
    private var isShowingFullScreenAd = false

    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAppOpen = false
    private var appOpenLoadTimeMs = 0L

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false
    private var lastInterstitialShownAtMs = 0L

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false

    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var isLoadingRewardedInterstitial = false

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isRewardedInterstitialReady = MutableStateFlow(false)
    val isRewardedInterstitialReady: StateFlow<Boolean> = _isRewardedInterstitialReady.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private val _proInsightsUnlocked = MutableStateFlow(false)
    val proInsightsUnlocked: StateFlow<Boolean> = _proInsightsUnlocked.asStateFlow()

    private val _focusModeUntilMs = MutableStateFlow(0L)
    val focusModeUntilMs: StateFlow<Long> = _focusModeUntilMs.asStateFlow()

    private val _isFocusModeActive = MutableStateFlow(false)
    val isFocusModeActive: StateFlow<Boolean> = _isFocusModeActive.asStateFlow()

    fun initialize() {
        application.registerActivityLifecycleCallbacks(this)
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    MobileAds.initialize(application)
                }
                isMobileAdsInitialized = true
                preloadAll()
            } catch (t: Throwable) {
                Log.w(TAG, "MobileAds initialization skipped or failed: ${t.message}")
            }
        }

        // Periodically refresh focus-mode expiry state
        scope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                val active = _focusModeUntilMs.value > now
                if (_isFocusModeActive.value != active) {
                    _isFocusModeActive.value = active
                }
                delay(5_000L)
            }
        }
    }

    fun preloadAll() {
        if (!isMobileAdsInitialized) return
        loadAppOpenAd()
        loadInterstitialAd()
        loadRewardedAd()
        loadRewardedInterstitialAd()
    }

    fun markColdStartSplashFinished(activity: Activity) {
        hasCompletedColdStart = true
        showAppOpenIfAvailable(activity)
    }

    fun isAdFreeFocusActive(): Boolean {
        val active = _focusModeUntilMs.value > System.currentTimeMillis()
        if (_isFocusModeActive.value != active) {
            _isFocusModeActive.value = active
        }
        return active
    }

    fun remainingFocusMinutes(): Int {
        val diff = _focusModeUntilMs.value - System.currentTimeMillis()
        if (diff <= 0L) return 0
        return ((diff + 59_999L) / 60_000L).toInt()
    }

    private fun grantFocusWindow(minutes: Int = FOCUS_WINDOW_MINUTES) {
        val until = System.currentTimeMillis() + minutes * 60_000L
        _focusModeUntilMs.value = until
        _isFocusModeActive.value = true
    }

    // -------------------------------------------------------------------------
    // 1. APP OPEN AD
    // -------------------------------------------------------------------------
    fun loadAppOpenAd() {
        if (!isMobileAdsInitialized || isLoadingAppOpen || isAppOpenAdAvailable()) return
        isLoadingAppOpen = true
        try {
            AppOpenAd.load(
                application,
                AdUnitIds.APP_OPEN,
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        appOpenLoadTimeMs = System.currentTimeMillis()
                        isLoadingAppOpen = false
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        isLoadingAppOpen = false
                        Log.d(TAG, "AppOpen failed to load: ${loadAdError.message}")
                    }
                }
            )
        } catch (t: Throwable) {
            isLoadingAppOpen = false
            Log.w(TAG, "AppOpen load error: ${t.message}")
        }
    }

    private fun isAppOpenAdAvailable(): Boolean {
        val ad = appOpenAd ?: return false
        val fourHoursMs = 4L * 3_600_000L
        val valid = System.currentTimeMillis() - appOpenLoadTimeMs < fourHoursMs
        if (!valid) {
            appOpenAd = null
            return false
        }
        return ad != null
    }

    fun showAppOpenIfAvailable(activity: Activity, onComplete: () -> Unit = {}) {
        if (isShowingFullScreenAd || isAdFreeFocusActive() || shouldBlockInterruptiveAd()) {
            onComplete()
            return
        }
        val ad = appOpenAd
        if (ad == null || !isAppOpenAdAvailable()) {
            loadAppOpenAd()
            onComplete()
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onComplete()
            return
        }
        isShowingFullScreenAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingFullScreenAd = false
                loadAppOpenAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                appOpenAd = null
                isShowingFullScreenAd = false
                loadAppOpenAd()
                onComplete()
            }

            override fun onAdShowedFullScreenContent() {
                // Shown
            }
        }
        ad.show(activity)
    }

    // -------------------------------------------------------------------------
    // 2. INTERSTITIAL AD
    // -------------------------------------------------------------------------
    fun loadInterstitialAd() {
        if (!isMobileAdsInitialized || isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        try {
            InterstitialAd.load(
                application,
                AdUnitIds.INTERSTITIAL,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingInterstitial = false
                        _isInterstitialReady.value = true
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        interstitialAd = null
                        isLoadingInterstitial = false
                        _isInterstitialReady.value = false
                        Log.d(TAG, "Interstitial failed to load: ${loadAdError.message}")
                    }
                }
            )
        } catch (t: Throwable) {
            isLoadingInterstitial = false
            _isInterstitialReady.value = false
            Log.w(TAG, "Interstitial load error: ${t.message}")
        }
    }

    fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit = {}) {
        if (isShowingFullScreenAd || isAdFreeFocusActive()) {
            onComplete()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) {
            onComplete()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            loadInterstitialAd()
            onComplete()
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onComplete()
            return
        }
        isShowingFullScreenAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _isInterstitialReady.value = false
                isShowingFullScreenAd = false
                lastInterstitialShownAtMs = System.currentTimeMillis()
                loadInterstitialAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                _isInterstitialReady.value = false
                isShowingFullScreenAd = false
                loadInterstitialAd()
                onComplete()
            }
        }
        ad.show(activity)
    }

    // -------------------------------------------------------------------------
    // 3. REWARDED AD
    // -------------------------------------------------------------------------
    fun loadRewardedAd() {
        if (!isMobileAdsInitialized || isLoadingRewarded || rewardedAd != null) return
        isLoadingRewarded = true
        try {
            RewardedAd.load(
                application,
                AdUnitIds.REWARDED,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoadingRewarded = false
                        _isRewardedReady.value = true
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedAd = null
                        isLoadingRewarded = false
                        _isRewardedReady.value = false
                        Log.d(TAG, "Rewarded failed to load: ${loadAdError.message}")
                    }
                }
            )
        } catch (t: Throwable) {
            isLoadingRewarded = false
            _isRewardedReady.value = false
            Log.w(TAG, "Rewarded load error: ${t.message}")
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        if (isShowingFullScreenAd) {
            onUnavailable()
            return
        }
        val ad = rewardedAd
        if (ad == null) {
            loadRewardedAd()
            onUnavailable()
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        isShowingFullScreenAd = true
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
                isShowingFullScreenAd = false
                loadRewardedAd()
                if (rewardEarned) {
                    _proInsightsUnlocked.value = true
                    onRewardEarned()
                }
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _isRewardedReady.value = false
                isShowingFullScreenAd = false
                loadRewardedAd()
                onUnavailable()
            }
        }
        ad.show(activity) {
            rewardEarned = true
            _proInsightsUnlocked.value = true
        }
    }

    // -------------------------------------------------------------------------
    // 4. REWARDED INTERSTITIAL AD
    // -------------------------------------------------------------------------
    fun loadRewardedInterstitialAd() {
        if (!isMobileAdsInitialized || isLoadingRewardedInterstitial || rewardedInterstitialAd != null) return
        isLoadingRewardedInterstitial = true
        try {
            RewardedInterstitialAd.load(
                application,
                AdUnitIds.REWARDED_INTERSTITIAL,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                        isLoadingRewardedInterstitial = false
                        _isRewardedInterstitialReady.value = true
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedInterstitialAd = null
                        isLoadingRewardedInterstitial = false
                        _isRewardedInterstitialReady.value = false
                        Log.d(TAG, "RewardedInterstitial failed to load: ${loadAdError.message}")
                    }
                }
            )
        } catch (t: Throwable) {
            isLoadingRewardedInterstitial = false
            _isRewardedInterstitialReady.value = false
            Log.w(TAG, "RewardedInterstitial load error: ${t.message}")
        }
    }

    fun showRewardedInterstitialAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        if (isShowingFullScreenAd) {
            onUnavailable()
            return
        }
        val ad = rewardedInterstitialAd
        if (ad == null) {
            loadRewardedInterstitialAd()
            onUnavailable()
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        isShowingFullScreenAd = true
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                _isRewardedInterstitialReady.value = false
                isShowingFullScreenAd = false
                loadRewardedInterstitialAd()
                if (rewardEarned) {
                    grantFocusWindow(FOCUS_WINDOW_MINUTES)
                    onRewardEarned()
                }
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedInterstitialAd = null
                _isRewardedInterstitialReady.value = false
                isShowingFullScreenAd = false
                loadRewardedInterstitialAd()
                onUnavailable()
            }
        }
        ad.show(activity) {
            rewardEarned = true
            grantFocusWindow(FOCUS_WINDOW_MINUTES)
        }
    }

    // -------------------------------------------------------------------------
    // ActivityLifecycleCallbacks for App Open Ads on foreground return
    // -------------------------------------------------------------------------
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

    override fun onActivityStarted(activity: Activity) {
        val wasInBackground = startedActivityCount == 0
        startedActivityCount++
        if (!isShowingFullScreenAd) {
            currentActivityRef = WeakReference(activity)
        }
        if (wasInBackground && hasCompletedColdStart) {
            showAppOpenIfAvailable(activity)
        }
    }

    override fun onActivityResumed(activity: Activity) {
        if (!isShowingFullScreenAd) {
            currentActivityRef = WeakReference(activity)
        }
    }

    override fun onActivityPaused(activity: Activity) {}

    override fun onActivityStopped(activity: Activity) {
        startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivityRef?.get() === activity) {
            currentActivityRef = null
        }
    }

    companion object {
        private const val TAG = "AthletimerAdManager"
        private const val INTERSTITIAL_COOLDOWN_MS = 45_000L
        const val FOCUS_WINDOW_MINUTES = 15
    }
}
