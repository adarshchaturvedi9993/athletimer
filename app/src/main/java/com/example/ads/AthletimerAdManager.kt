package com.example.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference

enum class AdLoadStatus {
    IDLE,
    LOADING,
    READY,
    SHOWING,
    UNAVAILABLE
}

data class AdsUiState(
    val isSdkInitialized: Boolean = false,
    val isNetworkConnected: Boolean = true,
    val appOpenStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val interstitialStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val rewardedStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val rewardedInterstitialStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val isFocusModeActive: Boolean = false,
    val remainingFocusMinutes: Int = 0,
    val proInsightsUnlocked: Boolean = false
)

class AthletimerAdManager(
    private val application: Application,
    private val shouldBlockInterruptiveAd: () -> Boolean
) : Application.ActivityLifecycleCallbacks {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentActivityRef: WeakReference<Activity>? = null
    private var startedActivityCount = 0
    private var hasCompletedColdStart = false

    @Volatile
    private var uiSurfaceBlocked = false

    private var isMobileAdsInitialized = false
    private var isShowingFullScreenAd = false

    private var appOpenAd: AppOpenAd? = null
    private var appOpenLoadTimeMs = 0L
    private var appOpenRetryCount = 0
    private var lastAppOpenShownAtMs = 0L

    private var interstitialAd: InterstitialAd? = null
    private var interstitialRetryCount = 0
    private var lastInterstitialShownAtMs = 0L

    private var rewardedAd: RewardedAd? = null
    private var rewardedRetryCount = 0

    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var rewardedInterstitialRetryCount = 0

    private var lastAutoRunAdShownAtMs = 0L

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val _isSdkInitialized = MutableStateFlow(false)
    private val _isNetworkConnected = MutableStateFlow(true)
    val isNetworkConnected: StateFlow<Boolean> = _isNetworkConnected.asStateFlow()

    private val _appOpenStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val appOpenStatus: StateFlow<AdLoadStatus> = _appOpenStatus.asStateFlow()

    private val _interstitialStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val interstitialStatus: StateFlow<AdLoadStatus> = _interstitialStatus.asStateFlow()

    private val _rewardedStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val rewardedStatus: StateFlow<AdLoadStatus> = _rewardedStatus.asStateFlow()

    private val _rewardedInterstitialStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val rewardedInterstitialStatus: StateFlow<AdLoadStatus> = _rewardedInterstitialStatus.asStateFlow()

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

    private val adStatusesFlow = combine(
        _appOpenStatus,
        _interstitialStatus,
        _rewardedStatus,
        _rewardedInterstitialStatus
    ) { appOpen, interstitial, rewarded, rewardedInter ->
        listOf(appOpen, interstitial, rewarded, rewardedInter)
    }

    val adsUiState: StateFlow<AdsUiState> = combine(
        _isSdkInitialized,
        _isNetworkConnected,
        adStatusesFlow,
        _isFocusModeActive,
        _focusModeUntilMs
    ) { sdkReady, netConnected, statuses, focusActive, focusUntil ->
        val remainingMins = if (focusActive) {
            val diff = focusUntil - System.currentTimeMillis()
            if (diff <= 0L) 0 else ((diff + 59_999L) / 60_000L).toInt()
        } else {
            0
        }
        AdsUiState(
            isSdkInitialized = sdkReady,
            isNetworkConnected = netConnected,
            appOpenStatus = statuses[0],
            interstitialStatus = statuses[1],
            rewardedStatus = statuses[2],
            rewardedInterstitialStatus = statuses[3],
            isFocusModeActive = focusActive,
            remainingFocusMinutes = remainingMins,
            proInsightsUnlocked = _proInsightsUnlocked.value
        )
    }.combine(_proInsightsUnlocked) { state, proUnlocked ->
        state.copy(proInsightsUnlocked = proUnlocked)
    }.stateIn(scope, SharingStarted.Eagerly, AdsUiState())

    fun initialize() {
        application.registerActivityLifecycleCallbacks(this)
        registerNetworkMonitor()
        _isNetworkConnected.value = checkNetworkConnected()

        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    MobileAds.initialize(application)
                }
                isMobileAdsInitialized = true
                _isSdkInitialized.value = true
                preloadAll()
            } catch (t: Throwable) {
                Log.w(TAG, "MobileAds initialization skipped or failed: ${t.message}")
            }
        }

        // Periodically refresh focus-mode expiry state & retry unavailable ads when back online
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

    fun release() {
        try {
            application.unregisterActivityLifecycleCallbacks(this)
        } catch (_: Throwable) {
        }
        try {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            networkCallback?.let { cb -> cm?.unregisterNetworkCallback(cb) }
        } catch (_: Throwable) {
        }
        networkCallback = null
    }

    fun setUiSurfaceBlocked(blocked: Boolean) {
        uiSurfaceBlocked = blocked
    }

    private fun isInterruptiveBlocked(): Boolean {
        return uiSurfaceBlocked || shouldBlockInterruptiveAd()
    }

    private fun registerNetworkMonitor() {
        try {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch {
                        val wasOffline = !_isNetworkConnected.value
                        _isNetworkConnected.value = true
                        if (wasOffline || hasUnloadedAds()) {
                            resetRetryCounters()
                            preloadAll()
                        }
                    }
                }

                override fun onLost(network: Network) {
                    scope.launch {
                        _isNetworkConnected.value = checkNetworkConnected()
                    }
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            networkCallback = callback
        } catch (t: Throwable) {
            Log.d(TAG, "NetworkCallback registration unavailable: ${t.message}")
        }
    }

    private fun checkNetworkConnected(): Boolean {
        return try {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            true
        }
    }

    private fun hasUnloadedAds(): Boolean {
        return appOpenAd == null || interstitialAd == null || rewardedAd == null || rewardedInterstitialAd == null
    }

    private fun resetRetryCounters() {
        appOpenRetryCount = 0
        interstitialRetryCount = 0
        rewardedRetryCount = 0
        rewardedInterstitialRetryCount = 0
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

    /**
     * Marks cold start complete without immediately presenting an App Open ad
     * (used on first launch when OS permission prompts are about to appear).
     */
    fun enableForegroundAppOpenOnly() {
        hasCompletedColdStart = true
    }

    fun isAdFreeFocusActive(): Boolean {
        val active = _focusModeUntilMs.value > System.currentTimeMillis()
        if (_isFocusModeActive.value != active) {
            _isFocusModeActive.value = active
        }
        return active
    }

    fun canShowAutoRunAd(runElapsedMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isAdFreeFocusActive()) return false
        if (runElapsedMs < MIN_ELAPSED_FOR_POST_RUN_AD_MS) return false
        if (lastAutoRunAdShownAtMs > 0L && nowMs - lastAutoRunAdShownAtMs < AUTO_RUN_AD_COOLDOWN_MS) {
            return false
        }
        return true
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

    private fun scheduleRetry(attempt: Int, block: () -> Unit) {
        if (attempt >= MAX_LOAD_RETRIES) return
        val multiplier = 1 shl attempt.coerceIn(0, 2)
        val delayMs = (RETRY_BASE_DELAY_MS * multiplier).coerceAtMost(MAX_RETRY_DELAY_MS)
        scope.launch {
            delay(delayMs)
            if (_isNetworkConnected.value) {
                block()
            }
        }
    }

    // -------------------------------------------------------------------------
    // 1. APP OPEN AD
    // -------------------------------------------------------------------------
    fun loadAppOpenAd() {
        if (!isMobileAdsInitialized ||
            _appOpenStatus.value == AdLoadStatus.LOADING ||
            _appOpenStatus.value == AdLoadStatus.SHOWING ||
            isAppOpenAdAvailable()
        ) {
            return
        }
        _appOpenStatus.value = AdLoadStatus.LOADING
        try {
            AppOpenAd.load(
                application,
                AdUnitIds.APP_OPEN,
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        appOpenLoadTimeMs = System.currentTimeMillis()
                        appOpenRetryCount = 0
                        _appOpenStatus.value = AdLoadStatus.READY
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        appOpenAd = null
                        _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
                        Log.d(TAG, "AppOpen failed to load: ${loadAdError.message}")
                        appOpenRetryCount++
                        scheduleRetry(appOpenRetryCount - 1) { loadAppOpenAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
            Log.w(TAG, "AppOpen load error: ${t.message}")
        }
    }

    private fun isAppOpenAdAvailable(): Boolean {
        val ad = appOpenAd ?: return false
        val fourHoursMs = 4L * 3_600_000L
        val valid = System.currentTimeMillis() - appOpenLoadTimeMs < fourHoursMs
        if (!valid) {
            appOpenAd = null
            if (_appOpenStatus.value == AdLoadStatus.READY) {
                _appOpenStatus.value = AdLoadStatus.IDLE
            }
            return false
        }
        return ad != null
    }

    fun showAppOpenIfAvailable(activity: Activity, onComplete: () -> Unit = {}) {
        if (isShowingFullScreenAd || isAdFreeFocusActive() || isInterruptiveBlocked()) {
            onComplete()
            return
        }
        val now = System.currentTimeMillis()
        if (lastAppOpenShownAtMs > 0L && now - lastAppOpenShownAtMs < APP_OPEN_COOLDOWN_MS) {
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
        _appOpenStatus.value = AdLoadStatus.SHOWING
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingFullScreenAd = false
                _appOpenStatus.value = AdLoadStatus.IDLE
                lastAppOpenShownAtMs = System.currentTimeMillis()
                loadAppOpenAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                appOpenAd = null
                isShowingFullScreenAd = false
                _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
                loadAppOpenAd()
                onComplete()
            }

            override fun onAdShowedFullScreenContent() {
                lastAppOpenShownAtMs = System.currentTimeMillis()
            }
        }
        ad.show(activity)
    }

    // -------------------------------------------------------------------------
    // 2. INTERSTITIAL AD
    // -------------------------------------------------------------------------
    fun loadInterstitialAd() {
        if (!isMobileAdsInitialized ||
            _interstitialStatus.value == AdLoadStatus.LOADING ||
            _interstitialStatus.value == AdLoadStatus.SHOWING ||
            interstitialAd != null
        ) {
            return
        }
        _interstitialStatus.value = AdLoadStatus.LOADING
        try {
            InterstitialAd.load(
                application,
                AdUnitIds.INTERSTITIAL,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        interstitialRetryCount = 0
                        _isInterstitialReady.value = true
                        _interstitialStatus.value = AdLoadStatus.READY
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        interstitialAd = null
                        _isInterstitialReady.value = false
                        _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
                        Log.d(TAG, "Interstitial failed to load: ${loadAdError.message}")
                        interstitialRetryCount++
                        scheduleRetry(interstitialRetryCount - 1) { loadInterstitialAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            _isInterstitialReady.value = false
            _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
            Log.w(TAG, "Interstitial load error: ${t.message}")
        }
    }

    fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit = {}) {
        if (isShowingFullScreenAd || isAdFreeFocusActive()) {
            onComplete()
            return
        }
        val now = System.currentTimeMillis()
        if (lastInterstitialShownAtMs > 0L && now - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) {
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
        _interstitialStatus.value = AdLoadStatus.SHOWING
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _isInterstitialReady.value = false
                _interstitialStatus.value = AdLoadStatus.IDLE
                isShowingFullScreenAd = false
                lastInterstitialShownAtMs = System.currentTimeMillis()
                lastAutoRunAdShownAtMs = lastInterstitialShownAtMs
                loadInterstitialAd()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                _isInterstitialReady.value = false
                _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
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
    fun loadRewardedAd(forceRetry: Boolean = false) {
        if (!isMobileAdsInitialized ||
            _rewardedStatus.value == AdLoadStatus.LOADING ||
            _rewardedStatus.value == AdLoadStatus.SHOWING ||
            rewardedAd != null
        ) {
            return
        }
        if (forceRetry) rewardedRetryCount = 0
        _rewardedStatus.value = AdLoadStatus.LOADING
        try {
            RewardedAd.load(
                application,
                AdUnitIds.REWARDED,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        rewardedRetryCount = 0
                        _isRewardedReady.value = true
                        _rewardedStatus.value = AdLoadStatus.READY
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedAd = null
                        _isRewardedReady.value = false
                        _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
                        Log.d(TAG, "Rewarded failed to load: ${loadAdError.message}")
                        rewardedRetryCount++
                        scheduleRetry(rewardedRetryCount - 1) { loadRewardedAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            _isRewardedReady.value = false
            _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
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
            loadRewardedAd(forceRetry = true)
            onUnavailable()
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        isShowingFullScreenAd = true
        _rewardedStatus.value = AdLoadStatus.SHOWING
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
                _rewardedStatus.value = AdLoadStatus.IDLE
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
                _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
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

    /**
     * Plays a Rewarded Ad non-intrusively after a meaningful run completes,
     * respecting Focus Mode and cooldowns so short test taps or back-to-back runs stay smooth.
     */
    fun showRewardedOnRunCompleted(
        activity: Activity,
        runElapsedMs: Long = MIN_ELAPSED_FOR_POST_RUN_AD_MS,
        onComplete: () -> Unit = {}
    ) {
        if (isShowingFullScreenAd ||
            activity.isFinishing ||
            activity.isDestroyed ||
            !canShowAutoRunAd(runElapsedMs)
        ) {
            onComplete()
            return
        }
        val rAd = rewardedAd
        if (rAd != null) {
            isShowingFullScreenAd = true
            _rewardedStatus.value = AdLoadStatus.SHOWING
            rAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    rewardedAd = null
                    _isRewardedReady.value = false
                    _rewardedStatus.value = AdLoadStatus.IDLE
                    isShowingFullScreenAd = false
                    lastAutoRunAdShownAtMs = System.currentTimeMillis()
                    loadRewardedAd()
                    onComplete()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    rewardedAd = null
                    _isRewardedReady.value = false
                    _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
                    isShowingFullScreenAd = false
                    loadRewardedAd()
                    onComplete()
                }
            }
            rAd.show(activity) {
                _proInsightsUnlocked.value = true
            }
            return
        }

        // Fallback to Rewarded Interstitial if Rewarded is still loading
        loadRewardedAd()
        val riAd = rewardedInterstitialAd
        if (riAd != null) {
            isShowingFullScreenAd = true
            _rewardedInterstitialStatus.value = AdLoadStatus.SHOWING
            riAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    rewardedInterstitialAd = null
                    _isRewardedInterstitialReady.value = false
                    _rewardedInterstitialStatus.value = AdLoadStatus.IDLE
                    isShowingFullScreenAd = false
                    lastAutoRunAdShownAtMs = System.currentTimeMillis()
                    loadRewardedInterstitialAd()
                    onComplete()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    rewardedInterstitialAd = null
                    _isRewardedInterstitialReady.value = false
                    _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
                    isShowingFullScreenAd = false
                    loadRewardedInterstitialAd()
                    onComplete()
                }
            }
            riAd.show(activity) {
                _proInsightsUnlocked.value = true
            }
            return
        }

        // Final fallback to Interstitial if neither rewarded format is loaded yet
        loadRewardedInterstitialAd()
        showInterstitialAfterRun(activity, onComplete)
    }

    // -------------------------------------------------------------------------
    // 4. REWARDED INTERSTITIAL AD
    // -------------------------------------------------------------------------
    fun loadRewardedInterstitialAd(forceRetry: Boolean = false) {
        if (!isMobileAdsInitialized ||
            _rewardedInterstitialStatus.value == AdLoadStatus.LOADING ||
            _rewardedInterstitialStatus.value == AdLoadStatus.SHOWING ||
            rewardedInterstitialAd != null
        ) {
            return
        }
        if (forceRetry) rewardedInterstitialRetryCount = 0
        _rewardedInterstitialStatus.value = AdLoadStatus.LOADING
        try {
            RewardedInterstitialAd.load(
                application,
                AdUnitIds.REWARDED_INTERSTITIAL,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                        rewardedInterstitialRetryCount = 0
                        _isRewardedInterstitialReady.value = true
                        _rewardedInterstitialStatus.value = AdLoadStatus.READY
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedInterstitialAd = null
                        _isRewardedInterstitialReady.value = false
                        _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
                        Log.d(TAG, "RewardedInterstitial failed to load: ${loadAdError.message}")
                        rewardedInterstitialRetryCount++
                        scheduleRetry(rewardedInterstitialRetryCount - 1) { loadRewardedInterstitialAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            _isRewardedInterstitialReady.value = false
            _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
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
            loadRewardedInterstitialAd(forceRetry = true)
            onUnavailable()
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        isShowingFullScreenAd = true
        _rewardedInterstitialStatus.value = AdLoadStatus.SHOWING
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                _isRewardedInterstitialReady.value = false
                _rewardedInterstitialStatus.value = AdLoadStatus.IDLE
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
                _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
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
        private const val INTERSTITIAL_COOLDOWN_MS = 120_000L
        private const val AUTO_RUN_AD_COOLDOWN_MS = 120_000L
        private const val APP_OPEN_COOLDOWN_MS = 180_000L
        private const val MIN_ELAPSED_FOR_POST_RUN_AD_MS = 5_000L
        private const val RETRY_BASE_DELAY_MS = 15_000L
        private const val MAX_RETRY_DELAY_MS = 60_000L
        private const val MAX_LOAD_RETRIES = 4
        const val FOCUS_WINDOW_MINUTES = 15
    }
}
