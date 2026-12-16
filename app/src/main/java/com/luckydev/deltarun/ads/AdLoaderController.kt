package com.luckydev.deltarun.ads

import android.app.Application
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import com.luckydev.deltarun.util.DeltaRunLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Google Mobile Ads SDK initialization, conditional ad preloading (respecting FeatureFlags),
 * exponential-backoff retries (foreground-only), and cached ad inventory state.
 */
internal class AdLoaderController(
    application: Application,
    private val scope: CoroutineScope,
    private val consent: AdConsentController,
    private val checkNetworkConnected: () -> Boolean,
    private val onNetworkConnectedUpdated: (Boolean) -> Unit,
    private val onAppOpenLoaded: () -> Unit,
    private val isAppInForeground: () -> Boolean = { true },
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val adSdkGateway: AdSdkGateway = MobileAdsSdkGateway(application),
    private val featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider
) {
    var isMobileAdsInitialized = false
        private set
    var isMobileAdsInitializing = false
        private set

    var appOpenAd: AppOpenAd? = null
    private var appOpenLoadTimeMs = 0L
    private var appOpenRetryCount = 0

    var interstitialAd: InterstitialAd? = null
    private var interstitialLoadTimeMs = 0L
    private var interstitialRetryCount = 0

    var rewardedAd: RewardedAd? = null
    private var rewardedLoadTimeMs = 0L
    private var rewardedRetryCount = 0

    var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var rewardedInterstitialLoadTimeMs = 0L
    private var rewardedInterstitialRetryCount = 0

    private var cachedNativeAd: NativeAd? = null
    private var nativeRetryCount = 0

    private val retryJobs = mutableMapOf<String, Job>()
    private var initWatchdogJob: Job? = null

    val isSdkInitialized = MutableStateFlow(false)
    val lastAdError = MutableStateFlow<String?>(null)

    private val _appOpenStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val appOpenStatus: StateFlow<AdLoadStatus> = _appOpenStatus.asStateFlow()

    private val _interstitialStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val interstitialStatus: StateFlow<AdLoadStatus> = _interstitialStatus.asStateFlow()

    private val _rewardedStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val rewardedStatus: StateFlow<AdLoadStatus> = _rewardedStatus.asStateFlow()

    private val _rewardedInterstitialStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val rewardedInterstitialStatus: StateFlow<AdLoadStatus> = _rewardedInterstitialStatus.asStateFlow()

    private val _nativeStatus = MutableStateFlow(AdLoadStatus.IDLE)
    val nativeStatus: StateFlow<AdLoadStatus> = _nativeStatus.asStateFlow()

    private val _nativeAd = MutableStateFlow<NativeAd?>(null)
    val nativeAd: StateFlow<NativeAd?> = _nativeAd.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isRewardedInterstitialReady = MutableStateFlow(false)
    val isRewardedInterstitialReady: StateFlow<Boolean> = _isRewardedInterstitialReady.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    fun setAppOpenStatus(status: AdLoadStatus) { _appOpenStatus.value = status }
    fun setInterstitialState(ad: InterstitialAd?, ready: Boolean, status: AdLoadStatus) {
        interstitialAd = ad
        if (ad == null) {
            interstitialLoadTimeMs = 0L
        } else if (interstitialLoadTimeMs == 0L) {
            interstitialLoadTimeMs = clockMs()
        }
        _isInterstitialReady.value = ready
        _interstitialStatus.value = status
    }
    fun setRewardedState(ad: RewardedAd?, ready: Boolean, status: AdLoadStatus) {
        rewardedAd = ad
        if (ad == null) {
            rewardedLoadTimeMs = 0L
        } else if (rewardedLoadTimeMs == 0L) {
            rewardedLoadTimeMs = clockMs()
        }
        _isRewardedReady.value = ready
        _rewardedStatus.value = status
    }
    fun setRewardedInterstitialState(ad: RewardedInterstitialAd?, ready: Boolean, status: AdLoadStatus) {
        rewardedInterstitialAd = ad
        if (ad == null) {
            rewardedInterstitialLoadTimeMs = 0L
        } else if (rewardedInterstitialLoadTimeMs == 0L) {
            rewardedInterstitialLoadTimeMs = clockMs()
        }
        _isRewardedInterstitialReady.value = ready
        _rewardedInterstitialStatus.value = status
    }

    fun initializeMobileAdsSdk() {
        if (!consent.canRequestAdsNow()) return
        if (isMobileAdsInitialized || isMobileAdsInitializing) return
        isMobileAdsInitializing = true
        initWatchdogJob?.cancel()
        initWatchdogJob = scope.launch {
            delay(SDK_INIT_WATCHDOG_MS)
            if (!isMobileAdsInitialized) {
                isMobileAdsInitializing = false
            }
        }
        scope.launch {
            if (!consent.canRequestAdsNow()) {
                initWatchdogJob?.cancel()
                isMobileAdsInitializing = false
                return@launch
            }
            try {
                adSdkGateway.initialize {
                    scope.launch {
                        initWatchdogJob?.cancel()
                        isMobileAdsInitializing = false
                        if (consent.canRequestAdsNow()) {
                            isMobileAdsInitialized = true
                            isSdkInitialized.value = true
                            lastAdError.value = null
                            preloadAll()
                        } else {
                            clearAdsAfterConsentRevoked()
                        }
                    }
                }
            } catch (t: Throwable) {
                initWatchdogJob?.cancel()
                isMobileAdsInitializing = false
                DeltaRunLog.w(TAG, "MobileAds initialization skipped or failed", t)
                lastAdError.value = t.message
            }
        }
    }

    fun clearAdsAfterConsentRevoked() {
        initWatchdogJob?.cancel()
        isMobileAdsInitializing = false
        isMobileAdsInitialized = false
        isSdkInitialized.value = false
        resetRetryCounters()
        appOpenAd = null
        appOpenLoadTimeMs = 0L
        interstitialAd = null
        interstitialLoadTimeMs = 0L
        rewardedAd = null
        rewardedLoadTimeMs = 0L
        rewardedInterstitialAd = null
        rewardedInterstitialLoadTimeMs = 0L
        destroyNativeAd()
        _isRewardedReady.value = false
        _isRewardedInterstitialReady.value = false
        _isInterstitialReady.value = false
        _appOpenStatus.value = AdLoadStatus.IDLE
        _interstitialStatus.value = AdLoadStatus.IDLE
        _rewardedStatus.value = AdLoadStatus.IDLE
        _rewardedInterstitialStatus.value = AdLoadStatus.IDLE
        _nativeStatus.value = AdLoadStatus.IDLE
    }

    fun release() {
        initWatchdogJob?.cancel()
        cancelPendingRetries()
        destroyNativeAd()
    }

    private fun destroyNativeAd() {
        try {
            cachedNativeAd?.destroy()
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Failed destroying native ad", t)
        }
        cachedNativeAd = null
        _nativeAd.value = null
    }

    fun isAppOpenAdStaleForReload(): Boolean {
        return appOpenAd != null && clockMs() - appOpenLoadTimeMs >= APP_OPEN_PROACTIVE_RELOAD_AGE_MS
    }

    private fun discardAppOpenIfOlderThanReloadAge() {
        if (_appOpenStatus.value == AdLoadStatus.SHOWING || _appOpenStatus.value == AdLoadStatus.LOADING) {
            return
        }
        if (isAppOpenAdStaleForReload()) {
            appOpenAd = null
            appOpenLoadTimeMs = 0L
            if (_appOpenStatus.value == AdLoadStatus.READY) {
                _appOpenStatus.value = AdLoadStatus.IDLE
            }
        }
    }

    fun hasUnloadedAds(): Boolean {
        return (featureFlags.enableAppOpenAds && (!isAppOpenAdAvailable() || isAppOpenAdStaleForReload())) ||
            (featureFlags.enablePostRunInterstitialAds && !isInterstitialAdAvailable()) ||
            (featureFlags.enableRewardedAds && !isRewardedAdAvailable()) ||
            (featureFlags.enableRewardedInterstitialAds && !isRewardedInterstitialAdAvailable()) ||
            (featureFlags.enableNativeAds && cachedNativeAd == null)
    }

    fun cancelPendingRetries() {
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
    }

    fun hasPendingRetries(): Boolean = retryJobs.values.any { it.isActive }

    fun resetRetryCounters() {
        cancelPendingRetries()
        appOpenRetryCount = 0
        interstitialRetryCount = 0
        rewardedRetryCount = 0
        rewardedInterstitialRetryCount = 0
        nativeRetryCount = 0
    }

    fun preloadAll() {
        if (!consent.canRequestAdsNow()) return
        if (!isMobileAdsInitialized) {
            initializeMobileAdsSdk()
            return
        }
        loadAppOpenAd()
        loadInterstitialAd()
        loadRewardedAd()
        loadRewardedInterstitialAd()
        loadNativeAd()
    }

    fun preloadUnloadedAds() {
        if (!consent.canRequestAdsNow()) return
        if (!isMobileAdsInitialized) {
            initializeMobileAdsSdk()
            return
        }
        discardAppOpenIfOlderThanReloadAge()
        if (featureFlags.enableAppOpenAds && appOpenAd == null && _appOpenStatus.value != AdLoadStatus.LOADING) {
            loadAppOpenAd()
        }
        if (featureFlags.enablePostRunInterstitialAds && !isInterstitialAdAvailable() && _interstitialStatus.value != AdLoadStatus.LOADING) {
            loadInterstitialAd()
        }
        if (featureFlags.enableRewardedAds && !isRewardedAdAvailable() && _rewardedStatus.value != AdLoadStatus.LOADING) {
            loadRewardedAd()
        }
        if (featureFlags.enableRewardedInterstitialAds &&
            !isRewardedInterstitialAdAvailable() &&
            _rewardedInterstitialStatus.value != AdLoadStatus.LOADING
        ) {
            loadRewardedInterstitialAd()
        }
        if (featureFlags.enableNativeAds && cachedNativeAd == null && _nativeStatus.value != AdLoadStatus.LOADING) {
            loadNativeAd()
        }
    }

    fun isAppOpenAdAvailable(): Boolean {
        if (appOpenAd == null) return false
        val valid = clockMs() - appOpenLoadTimeMs < APP_OPEN_EXPIRY_MS
        if (!valid) {
            appOpenAd = null
            appOpenLoadTimeMs = 0L
            if (_appOpenStatus.value == AdLoadStatus.READY) {
                _appOpenStatus.value = AdLoadStatus.IDLE
            }
            return false
        }
        return true
    }

    fun loadAppOpenAd(forceRetry: Boolean = false) {
        discardAppOpenIfOlderThanReloadAge()
        if (!featureFlags.enableAppOpenAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
            _appOpenStatus.value == AdLoadStatus.LOADING ||
            _appOpenStatus.value == AdLoadStatus.SHOWING ||
            isAppOpenAdAvailable()
        ) {
            return
        }
        if (forceRetry) appOpenRetryCount = 0
        _appOpenStatus.value = AdLoadStatus.LOADING
        try {
            adSdkGateway.loadAppOpen(
                onLoaded = { ad ->
                    appOpenAd = ad
                    appOpenLoadTimeMs = clockMs()
                    appOpenRetryCount = 0
                    _appOpenStatus.value = AdLoadStatus.READY
                    lastAdError.value = null
                    onAppOpenLoaded()
                },
                onFailed = { code, message ->
                    appOpenAd = null
                    appOpenLoadTimeMs = 0L
                    _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
                    lastAdError.value = "AppOpen($code): $message"
                    DeltaRunLog.w(TAG, "AppOpen failed to load: $message")
                    appOpenRetryCount++
                    scheduleRetry(KEY_APP_OPEN, appOpenRetryCount - 1) { loadAppOpenAd() }
                }
            )
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "AppOpen load error", t)
            appOpenAd = null
            appOpenLoadTimeMs = 0L
            _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    fun isInterstitialAdAvailable(): Boolean {
        if (interstitialAd == null) return false
        val valid = clockMs() - interstitialLoadTimeMs < INTERSTITIAL_EXPIRY_MS
        if (!valid) {
            interstitialAd = null
            interstitialLoadTimeMs = 0L
            _isInterstitialReady.value = false
            if (_interstitialStatus.value == AdLoadStatus.READY) {
                _interstitialStatus.value = AdLoadStatus.IDLE
            }
            return false
        }
        return true
    }

    fun loadInterstitialAd(forceRetry: Boolean = false) {
        if (!featureFlags.enablePostRunInterstitialAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
            _interstitialStatus.value == AdLoadStatus.LOADING ||
            _interstitialStatus.value == AdLoadStatus.SHOWING ||
            isInterstitialAdAvailable()
        ) {
            return
        }
        if (forceRetry) interstitialRetryCount = 0
        _interstitialStatus.value = AdLoadStatus.LOADING
        try {
            adSdkGateway.loadInterstitial(
                onLoaded = { ad ->
                    interstitialAd = ad
                    interstitialLoadTimeMs = clockMs()
                    interstitialRetryCount = 0
                    _isInterstitialReady.value = true
                    _interstitialStatus.value = AdLoadStatus.READY
                    lastAdError.value = null
                },
                onFailed = { code, message ->
                    interstitialAd = null
                    interstitialLoadTimeMs = 0L
                    _isInterstitialReady.value = false
                    _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
                    lastAdError.value = "Interstitial($code): $message"
                    DeltaRunLog.w(TAG, "Interstitial failed to load: $message")
                    interstitialRetryCount++
                    scheduleRetry(KEY_INTERSTITIAL, interstitialRetryCount - 1) { loadInterstitialAd() }
                }
            )
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Interstitial load error", t)
            interstitialAd = null
            interstitialLoadTimeMs = 0L
            _isInterstitialReady.value = false
            _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    fun isRewardedAdAvailable(): Boolean {
        if (rewardedAd == null) return false
        val valid = clockMs() - rewardedLoadTimeMs < REWARDED_EXPIRY_MS
        if (!valid) {
            rewardedAd = null
            rewardedLoadTimeMs = 0L
            _isRewardedReady.value = false
            if (_rewardedStatus.value == AdLoadStatus.READY) {
                _rewardedStatus.value = AdLoadStatus.IDLE
            }
            return false
        }
        return true
    }

    fun loadRewardedAd(forceRetry: Boolean = false) {
        if (!featureFlags.enableRewardedAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
            _rewardedStatus.value == AdLoadStatus.LOADING ||
            _rewardedStatus.value == AdLoadStatus.SHOWING ||
            isRewardedAdAvailable()
        ) {
            return
        }
        if (forceRetry) rewardedRetryCount = 0
        _rewardedStatus.value = AdLoadStatus.LOADING
        try {
            adSdkGateway.loadRewarded(
                onLoaded = { ad ->
                    rewardedAd = ad
                    rewardedLoadTimeMs = clockMs()
                    rewardedRetryCount = 0
                    _isRewardedReady.value = true
                    _rewardedStatus.value = AdLoadStatus.READY
                    lastAdError.value = null
                },
                onFailed = { code, message ->
                    rewardedAd = null
                    rewardedLoadTimeMs = 0L
                    _isRewardedReady.value = false
                    _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
                    lastAdError.value = "Rewarded($code): $message"
                    DeltaRunLog.w(TAG, "Rewarded failed to load: $message")
                    rewardedRetryCount++
                    scheduleRetry(KEY_REWARDED, rewardedRetryCount - 1) { loadRewardedAd() }
                }
            )
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Rewarded load error", t)
            rewardedAd = null
            rewardedLoadTimeMs = 0L
            _isRewardedReady.value = false
            _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    fun isRewardedInterstitialAdAvailable(): Boolean {
        if (rewardedInterstitialAd == null) return false
        val valid = clockMs() - rewardedInterstitialLoadTimeMs < REWARDED_INTERSTITIAL_EXPIRY_MS
        if (!valid) {
            rewardedInterstitialAd = null
            rewardedInterstitialLoadTimeMs = 0L
            _isRewardedInterstitialReady.value = false
            if (_rewardedInterstitialStatus.value == AdLoadStatus.READY) {
                _rewardedInterstitialStatus.value = AdLoadStatus.IDLE
            }
            return false
        }
        return true
    }

    fun loadRewardedInterstitialAd(forceRetry: Boolean = false) {
        if (!featureFlags.enableRewardedInterstitialAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
            _rewardedInterstitialStatus.value == AdLoadStatus.LOADING ||
            _rewardedInterstitialStatus.value == AdLoadStatus.SHOWING ||
            isRewardedInterstitialAdAvailable()
        ) {
            return
        }
        if (forceRetry) rewardedInterstitialRetryCount = 0
        _rewardedInterstitialStatus.value = AdLoadStatus.LOADING
        try {
            adSdkGateway.loadRewardedInterstitial(
                onLoaded = { ad ->
                    rewardedInterstitialAd = ad
                    rewardedInterstitialLoadTimeMs = clockMs()
                    rewardedInterstitialRetryCount = 0
                    _isRewardedInterstitialReady.value = true
                    _rewardedInterstitialStatus.value = AdLoadStatus.READY
                    lastAdError.value = null
                },
                onFailed = { code, message ->
                    rewardedInterstitialAd = null
                    rewardedInterstitialLoadTimeMs = 0L
                    _isRewardedInterstitialReady.value = false
                    _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
                    lastAdError.value = "RewardedInterstitial($code): $message"
                    DeltaRunLog.w(TAG, "RewardedInterstitial failed to load: $message")
                    rewardedInterstitialRetryCount++
                    scheduleRetry(KEY_REWARDED_INTERSTITIAL, rewardedInterstitialRetryCount - 1) {
                        loadRewardedInterstitialAd()
                    }
                }
            )
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "RewardedInterstitial load error", t)
            rewardedInterstitialAd = null
            rewardedInterstitialLoadTimeMs = 0L
            _isRewardedInterstitialReady.value = false
            _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    fun loadNativeAd(forceRetry: Boolean = false) {
        if (!featureFlags.enableNativeAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
            _nativeStatus.value == AdLoadStatus.LOADING
        ) {
            return
        }
        if (cachedNativeAd != null && !forceRetry) return
        if (forceRetry) nativeRetryCount = 0
        _nativeStatus.value = AdLoadStatus.LOADING
        try {
            adSdkGateway.loadNative(
                onLoaded = { ad ->
                    val old = cachedNativeAd
                    cachedNativeAd = ad
                    _nativeAd.value = ad
                    nativeRetryCount = 0
                    _nativeStatus.value = AdLoadStatus.READY
                    lastAdError.value = null
                    if (old != null && old !== ad) {
                        try {
                            old.destroy()
                        } catch (t: Throwable) {
                            DeltaRunLog.w(TAG, "Failed destroying previous native ad", t)
                        }
                    }
                },
                onFailed = { code, message ->
                    _nativeStatus.value = AdLoadStatus.UNAVAILABLE
                    lastAdError.value = "Native($code): $message"
                    DeltaRunLog.w(TAG, "Native failed to load: $message")
                    nativeRetryCount++
                    scheduleRetry(KEY_NATIVE, nativeRetryCount - 1) { loadNativeAd() }
                }
            )
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Native load error", t)
            _nativeStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    private fun scheduleRetry(formatKey: String, attempt: Int, block: () -> Unit) {
        if (!isAppInForeground()) return
        if (attempt >= MAX_LOAD_RETRIES) return
        val multiplier = 1 shl attempt.coerceIn(0, 3)
        val delayMs = (RETRY_BASE_DELAY_MS * multiplier).coerceAtMost(MAX_RETRY_DELAY_MS)
        retryJobs[formatKey]?.cancel()
        retryJobs[formatKey] = scope.launch {
            delay(delayMs)
            if (!isAppInForeground()) return@launch
            val connected = checkNetworkConnected()
            onNetworkConnectedUpdated(connected)
            if (connected) {
                block()
            }
        }
    }

    companion object {
        private const val TAG = "AdLoaderController"
        private const val KEY_APP_OPEN = "app_open"
        private const val KEY_INTERSTITIAL = "interstitial"
        private const val KEY_REWARDED = "rewarded"
        private const val KEY_REWARDED_INTERSTITIAL = "rewarded_interstitial"
        private const val KEY_NATIVE = "native"
        private const val SDK_INIT_WATCHDOG_MS = 12_000L
        internal const val APP_OPEN_EXPIRY_MS = 4L * 3_600_000L
        internal const val APP_OPEN_PROACTIVE_RELOAD_AGE_MS = 3L * 3_600_000L + 1_800_000L
        internal const val INTERSTITIAL_EXPIRY_MS = 50L * 60_000L
        internal const val REWARDED_EXPIRY_MS = 50L * 60_000L
        internal const val REWARDED_INTERSTITIAL_EXPIRY_MS = 50L * 60_000L
        internal const val RETRY_BASE_DELAY_MS = 6_000L
        private const val MAX_RETRY_DELAY_MS = 45_000L
        private const val MAX_LOAD_RETRIES = 6
    }
}
