package com.luckydev.athletimer.ads

import android.app.Application
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.luckydev.athletimer.config.FeatureFlags
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Google Mobile Ads SDK initialization, conditional ad preloading (respecting FeatureFlags),
 * exponential-backoff retries, and cached ad inventory state.
 */
internal class AdLoaderController(
    private val application: Application,
    private val scope: CoroutineScope,
    private val consent: AdConsentController,
    private val checkNetworkConnected: () -> Boolean,
    private val onNetworkConnectedUpdated: (Boolean) -> Unit,
    private val onAppOpenLoaded: () -> Unit
) {
    var isMobileAdsInitialized = false
        private set
    var isMobileAdsInitializing = false
        private set

    var appOpenAd: AppOpenAd? = null
    private var appOpenLoadTimeMs = 0L
    private var appOpenRetryCount = 0

    var interstitialAd: InterstitialAd? = null
    private var interstitialRetryCount = 0

    var rewardedAd: RewardedAd? = null
    private var rewardedRetryCount = 0

    var rewardedInterstitialAd: RewardedInterstitialAd? = null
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
        _isInterstitialReady.value = ready
        _interstitialStatus.value = status
    }
    fun setRewardedState(ad: RewardedAd?, ready: Boolean, status: AdLoadStatus) {
        rewardedAd = ad
        _isRewardedReady.value = ready
        _rewardedStatus.value = status
    }
    fun setRewardedInterstitialState(ad: RewardedInterstitialAd?, ready: Boolean, status: AdLoadStatus) {
        rewardedInterstitialAd = ad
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
                // Google Mobile Ads SDK MUST be initialized on the Main thread after UMP consent
                MobileAds.initialize(application) {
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
                AthletimerLog.w(TAG, "MobileAds initialization skipped or failed", t)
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
        interstitialAd = null
        rewardedAd = null
        rewardedInterstitialAd = null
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
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
        destroyNativeAd()
    }

    private fun destroyNativeAd() {
        try {
            cachedNativeAd?.destroy()
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Failed destroying native ad", t)
        }
        cachedNativeAd = null
        _nativeAd.value = null
    }

    fun hasUnloadedAds(): Boolean {
        return (FeatureFlags.enableAppOpenAds && appOpenAd == null) ||
            (FeatureFlags.enablePostRunInterstitialAds && interstitialAd == null) ||
            (FeatureFlags.enableRewardedAds && rewardedAd == null) ||
            (FeatureFlags.enableRewardedInterstitialAds && rewardedInterstitialAd == null) ||
            (FeatureFlags.enableNativeAds && cachedNativeAd == null)
    }

    fun resetRetryCounters() {
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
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
        if (FeatureFlags.enableAppOpenAds && appOpenAd == null && _appOpenStatus.value != AdLoadStatus.LOADING) {
            loadAppOpenAd()
        }
        if (FeatureFlags.enablePostRunInterstitialAds && interstitialAd == null && _interstitialStatus.value != AdLoadStatus.LOADING) {
            loadInterstitialAd()
        }
        if (FeatureFlags.enableRewardedAds && rewardedAd == null && _rewardedStatus.value != AdLoadStatus.LOADING) {
            loadRewardedAd()
        }
        if (FeatureFlags.enableRewardedInterstitialAds && rewardedInterstitialAd == null && _rewardedInterstitialStatus.value != AdLoadStatus.LOADING) {
            loadRewardedInterstitialAd()
        }
        if (FeatureFlags.enableNativeAds && cachedNativeAd == null && _nativeStatus.value != AdLoadStatus.LOADING) {
            loadNativeAd()
        }
    }

    fun isAppOpenAdAvailable(): Boolean {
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

    fun loadAppOpenAd() {
        if (!FeatureFlags.enableAppOpenAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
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
                        lastAdError.value = null
                        onAppOpenLoaded()
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        appOpenAd = null
                        _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
                        lastAdError.value = "AppOpen(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w(TAG, "AppOpen failed to load: ${loadAdError.message}")
                        appOpenRetryCount++
                        scheduleRetry(KEY_APP_OPEN, appOpenRetryCount - 1) { loadAppOpenAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "AppOpen load error", t)
            _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    fun loadInterstitialAd() {
        if (!FeatureFlags.enablePostRunInterstitialAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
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
                        lastAdError.value = null
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        interstitialAd = null
                        _isInterstitialReady.value = false
                        _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
                        lastAdError.value = "Interstitial(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w(TAG, "Interstitial failed to load: ${loadAdError.message}")
                        interstitialRetryCount++
                        scheduleRetry(KEY_INTERSTITIAL, interstitialRetryCount - 1) { loadInterstitialAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Interstitial load error", t)
            _isInterstitialReady.value = false
            _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    fun loadRewardedAd(forceRetry: Boolean = false) {
        if (!FeatureFlags.enableRewardedAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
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
                        lastAdError.value = null
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedAd = null
                        _isRewardedReady.value = false
                        _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
                        lastAdError.value = "Rewarded(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w(TAG, "Rewarded failed to load: ${loadAdError.message}")
                        rewardedRetryCount++
                        scheduleRetry(KEY_REWARDED, rewardedRetryCount - 1) { loadRewardedAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Rewarded load error", t)
            _isRewardedReady.value = false
            _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    fun loadRewardedInterstitialAd(forceRetry: Boolean = false) {
        if (!FeatureFlags.enableRewardedInterstitialAds ||
            !consent.canRequestAdsNow() ||
            !isMobileAdsInitialized ||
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
                        lastAdError.value = null
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedInterstitialAd = null
                        _isRewardedInterstitialReady.value = false
                        _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
                        lastAdError.value = "RewardedInt(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w(TAG, "RewardedInterstitial failed to load: ${loadAdError.message}")
                        rewardedInterstitialRetryCount++
                        scheduleRetry(KEY_REWARDED_INTERSTITIAL, rewardedInterstitialRetryCount - 1) { loadRewardedInterstitialAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "RewardedInterstitial load error", t)
            _isRewardedInterstitialReady.value = false
            _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    fun loadNativeAd(forceRetry: Boolean = false) {
        if (!FeatureFlags.enableNativeAds ||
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
            val loader = AdLoader.Builder(application, AdUnitIds.NATIVE)
                .forNativeAd { ad ->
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
                            AthletimerLog.w(TAG, "Failed destroying previous native ad", t)
                        }
                    }
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        _nativeStatus.value = AdLoadStatus.UNAVAILABLE
                        lastAdError.value = "Native(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w(TAG, "Native failed to load: ${loadAdError.message}")
                        nativeRetryCount++
                        scheduleRetry(KEY_NATIVE, nativeRetryCount - 1) { loadNativeAd() }
                    }
                })
                .withNativeAdOptions(
                    NativeAdOptions.Builder()
                        .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                        .build()
                )
                .build()
            loader.loadAd(AdRequest.Builder().build())
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Native load error", t)
            _nativeStatus.value = AdLoadStatus.UNAVAILABLE
            lastAdError.value = t.message
        }
    }

    private fun scheduleRetry(formatKey: String, attempt: Int, block: () -> Unit) {
        if (attempt >= MAX_LOAD_RETRIES) return
        val multiplier = 1 shl attempt.coerceIn(0, 3)
        val delayMs = (RETRY_BASE_DELAY_MS * multiplier).coerceAtMost(MAX_RETRY_DELAY_MS)
        retryJobs[formatKey]?.cancel()
        retryJobs[formatKey] = scope.launch {
            delay(delayMs)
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
        private const val RETRY_BASE_DELAY_MS = 6_000L
        private const val MAX_RETRY_DELAY_MS = 45_000L
        private const val MAX_LOAD_RETRIES = 6
    }
}
