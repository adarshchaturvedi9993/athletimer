package com.luckydev.athletimer.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import com.luckydev.athletimer.util.AthletimerLog
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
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
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
    val canRequestAds: Boolean = false,
    val isPrivacyOptionsRequired: Boolean = false,
    val isNetworkConnected: Boolean = true,
    val appOpenStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val interstitialStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val rewardedStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val rewardedInterstitialStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val nativeStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val lastAdError: String? = null,
    val isFocusModeActive: Boolean = false,
    val remainingFocusMinutes: Int = 0,
    val proInsightsUnlocked: Boolean = false,
    val shareAndExportUnlocked: Boolean = false
)

interface AdManager {
    val canRequestAdsFlow: StateFlow<Boolean>
    val isPrivacyOptionsRequired: StateFlow<Boolean>
    val isNetworkConnected: StateFlow<Boolean>
    val appOpenStatus: StateFlow<AdLoadStatus>
    val interstitialStatus: StateFlow<AdLoadStatus>
    val rewardedStatus: StateFlow<AdLoadStatus>
    val rewardedInterstitialStatus: StateFlow<AdLoadStatus>
    val nativeStatus: StateFlow<AdLoadStatus>
    val nativeAd: StateFlow<NativeAd?>
    val isRewardedReady: StateFlow<Boolean>
    val isRewardedInterstitialReady: StateFlow<Boolean>
    val isInterstitialReady: StateFlow<Boolean>
    val proInsightsUnlocked: StateFlow<Boolean>
    val shareAndExportUnlocked: StateFlow<Boolean>
    val focusModeUntilMs: StateFlow<Long>
    val isFocusModeActive: StateFlow<Boolean>
    val adsUiState: StateFlow<AdsUiState>

    fun initialize()
    fun release()
    fun requestConsentAndInitializeAds(activity: Activity)
    fun showPrivacyOptionsForm(activity: Activity, onComplete: (String?) -> Unit = {})
    fun resetSessionRewards()
    fun setUiSurfaceBlocked(blocked: Boolean)
    fun preloadAll()
    fun retryAllAds()
    fun markColdStartSplashFinished(activity: Activity)
    fun enableForegroundAppOpenOnly()
    fun isAdFreeFocusActive(): Boolean
    fun canShowAutoRunAd(runElapsedMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean
    fun remainingFocusMinutes(): Int
    fun loadAppOpenAd()
    fun showAppOpenIfAvailable(activity: Activity, onComplete: () -> Unit = {})
    fun loadInterstitialAd()
    fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit = {})
    fun loadRewardedAd(forceRetry: Boolean = false)
    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit = {}
    )
    fun showRewardedOnRunCompleted(
        activity: Activity,
        runElapsedMs: Long = 5_000L,
        onComplete: () -> Unit = {}
    )
    fun loadRewardedInterstitialAd(forceRetry: Boolean = false)
    fun showRewardedInterstitialAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit = {}
    )
    fun loadNativeAd(forceRetry: Boolean = false)
}

class AthletimerAdManager(
    private val application: Application,
    private val shouldBlockInterruptiveAd: () -> Boolean
) : AdManager, Application.ActivityLifecycleCallbacks {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentActivityRef: WeakReference<Activity>? = null
    private var startedActivityCount = 0
    private var hasCompletedColdStart = false
    private var hasShownColdStartAppOpen = false
    private var pendingColdStartShowUntilMs = 0L

    @Volatile
    private var uiSurfaceBlocked = false

    private var consentInformation: ConsentInformation? = null

    @Volatile
    private var canRequestAds = false

    @Volatile
    private var isConsentFlowInProgress = false

    @Volatile
    private var hasCompletedConsentCheck = false

    @Volatile
    private var lastConsentUpdateSucceeded = false

    private var isMobileAdsInitialized = false
    private var isMobileAdsInitializing = false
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

    private var cachedNativeAd: NativeAd? = null
    private var nativeRetryCount = 0

    private var lastAutoRunAdShownAtMs = 0L

    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private val retryJobs = mutableMapOf<String, Job>()
    private var initWatchdogJob: Job? = null
    private var isWaitingForFullScreenLoad = false

    private val _isSdkInitialized = MutableStateFlow(false)
    private val _canRequestAds = MutableStateFlow(false)
    override val canRequestAdsFlow: StateFlow<Boolean> = _canRequestAds.asStateFlow()
    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    override val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()
    private val _isNetworkConnected = MutableStateFlow(true)
    override val isNetworkConnected: StateFlow<Boolean> = _isNetworkConnected.asStateFlow()

    private val _appOpenStatus = MutableStateFlow(AdLoadStatus.IDLE)
    override val appOpenStatus: StateFlow<AdLoadStatus> = _appOpenStatus.asStateFlow()

    private val _interstitialStatus = MutableStateFlow(AdLoadStatus.IDLE)
    override val interstitialStatus: StateFlow<AdLoadStatus> = _interstitialStatus.asStateFlow()

    private val _rewardedStatus = MutableStateFlow(AdLoadStatus.IDLE)
    override val rewardedStatus: StateFlow<AdLoadStatus> = _rewardedStatus.asStateFlow()

    private val _rewardedInterstitialStatus = MutableStateFlow(AdLoadStatus.IDLE)
    override val rewardedInterstitialStatus: StateFlow<AdLoadStatus> = _rewardedInterstitialStatus.asStateFlow()

    private val _nativeStatus = MutableStateFlow(AdLoadStatus.IDLE)
    override val nativeStatus: StateFlow<AdLoadStatus> = _nativeStatus.asStateFlow()

    private val _nativeAd = MutableStateFlow<NativeAd?>(null)
    override val nativeAd: StateFlow<NativeAd?> = _nativeAd.asStateFlow()

    private val _lastAdError = MutableStateFlow<String?>(null)

    private val _isRewardedReady = MutableStateFlow(false)
    override val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isRewardedInterstitialReady = MutableStateFlow(false)
    override val isRewardedInterstitialReady: StateFlow<Boolean> = _isRewardedInterstitialReady.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    override val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private val _proInsightsUnlocked = MutableStateFlow(false)
    override val proInsightsUnlocked: StateFlow<Boolean> = _proInsightsUnlocked.asStateFlow()

    private val _shareAndExportUnlocked = MutableStateFlow(false)
    override val shareAndExportUnlocked: StateFlow<Boolean> = _shareAndExportUnlocked.asStateFlow()

    private val _focusModeUntilMs = MutableStateFlow(0L)
    override val focusModeUntilMs: StateFlow<Long> = _focusModeUntilMs.asStateFlow()

    private val _isFocusModeActive = MutableStateFlow(false)
    override val isFocusModeActive: StateFlow<Boolean> = _isFocusModeActive.asStateFlow()

    private val adStatusesFlow = combine(
        _appOpenStatus,
        _interstitialStatus,
        _rewardedStatus,
        _rewardedInterstitialStatus,
        _nativeStatus
    ) { appOpen, interstitial, rewarded, rewardedInter, native ->
        listOf(appOpen, interstitial, rewarded, rewardedInter, native)
    }

    private val flagsAndMetaFlow = combine(
        _isFocusModeActive,
        _focusModeUntilMs,
        _proInsightsUnlocked,
        _shareAndExportUnlocked,
        _lastAdError
    ) { focusActive, focusUntil, proUnlocked, shareUnlocked, lastError ->
        val remainingMins = if (focusActive) {
            val diff = focusUntil - System.currentTimeMillis()
            if (diff <= 0L) 0 else ((diff + 59_999L) / 60_000L).toInt()
        } else {
            0
        }
        AdsMetaFlags(
            isFocusModeActive = focusActive,
            remainingFocusMinutes = remainingMins,
            proInsightsUnlocked = proUnlocked,
            shareAndExportUnlocked = shareUnlocked,
            lastAdError = lastError
        )
    }

    private data class AdsMetaFlags(
        val isFocusModeActive: Boolean,
        val remainingFocusMinutes: Int,
        val proInsightsUnlocked: Boolean,
        val shareAndExportUnlocked: Boolean,
        val lastAdError: String?
    )

    private val consentAndPrivacyFlow = combine(
        _canRequestAds,
        _isPrivacyOptionsRequired
    ) { canRequest, privacyRequired ->
        canRequest to privacyRequired
    }

    override val adsUiState: StateFlow<AdsUiState> = combine(
        _isSdkInitialized,
        _isNetworkConnected,
        consentAndPrivacyFlow,
        adStatusesFlow,
        flagsAndMetaFlow
    ) { sdkReady, netConnected, consentPair, statuses, meta ->
        AdsUiState(
            isSdkInitialized = sdkReady,
            canRequestAds = consentPair.first,
            isPrivacyOptionsRequired = consentPair.second,
            isNetworkConnected = netConnected,
            appOpenStatus = statuses[0],
            interstitialStatus = statuses[1],
            rewardedStatus = statuses[2],
            rewardedInterstitialStatus = statuses[3],
            nativeStatus = statuses[4],
            lastAdError = meta.lastAdError,
            isFocusModeActive = meta.isFocusModeActive,
            remainingFocusMinutes = meta.remainingFocusMinutes,
            proInsightsUnlocked = meta.proInsightsUnlocked,
            shareAndExportUnlocked = meta.shareAndExportUnlocked
        )
    }.stateIn(scope, SharingStarted.Eagerly, AdsUiState())

    override fun initialize() {
        application.registerActivityLifecycleCallbacks(this)
        registerNetworkMonitor()
        _isNetworkConnected.value = checkNetworkConnected()
        consentInformation = try {
            UserMessagingPlatform.getConsentInformation(application)
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed to get ConsentInformation on init", t)
            null
        }
        consentInformation?.let { info ->
            try {
                _isPrivacyOptionsRequired.value =
                    info.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
            } catch (t: Throwable) {
                AthletimerLog.w("AthletimerAdManager", "Failed to read privacyOptionsRequirementStatus on init", t)
            }
        }

        // Periodically refresh focus-mode expiry state & recover consent/unloaded ads while foregrounded
        scope.launch {
            var tick = 0
            while (true) {
                val now = System.currentTimeMillis()
                val active = _focusModeUntilMs.value > now
                if (_isFocusModeActive.value != active) {
                    _isFocusModeActive.value = active
                }
                tick++
                if (tick % 9 == 0 && startedActivityCount > 0) {
                    val connected = checkNetworkConnected()
                    _isNetworkConnected.value = connected
                    if (connected) {
                        if ((!hasCompletedConsentCheck || !lastConsentUpdateSucceeded) && !isConsentFlowInProgress) {
                            currentActivityRef?.get()?.let { requestConsentAndInitializeAds(it) }
                        } else if (hasCompletedConsentCheck && canRequestAdsNow()) {
                            if (!isMobileAdsInitialized && !isMobileAdsInitializing) {
                                initializeMobileAdsSdk()
                            } else if (isMobileAdsInitialized && hasUnloadedAds()) {
                                preloadUnloadedAds()
                            }
                        }
                    }
                }
                delay(5_000L)
            }
        }
    }

    override fun requestConsentAndInitializeAds(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (isConsentFlowInProgress) return

        currentActivityRef = WeakReference(activity)
        val info = consentInformation ?: try {
            UserMessagingPlatform.getConsentInformation(application).also {
                consentInformation = it
            }
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed to get ConsentInformation before consent update", t)
            null
        }
        if (info == null) {
            hasCompletedConsentCheck = true
            canRequestAds = false
            _canRequestAds.value = false
            _isPrivacyOptionsRequired.value = false
            return
        }

        isConsentFlowInProgress = true
        try {
            val params = ConsentRequestParameters.Builder().build()
            info.requestConsentInfoUpdate(
                activity,
                params,
                {
                    lastConsentUpdateSucceeded = true
                    syncConsentStatesFromInfo(info)
                    if (activity.isFinishing || activity.isDestroyed) {
                        isConsentFlowInProgress = false
                        hasCompletedConsentCheck = true
                        if (canRequestAdsNow()) {
                            initializeMobileAdsSdk()
                        }
                        return@requestConsentInfoUpdate
                    }
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        isConsentFlowInProgress = false
                        hasCompletedConsentCheck = true
                        if (formError != null) {
                            _lastAdError.value = "Consent(${formError.errorCode}): ${formError.message}"
                        }
                        val allowed = syncConsentStatesFromInfo(info)
                        if (allowed) {
                            initializeMobileAdsSdk()
                        } else {
                            clearAdsAfterConsentRevoked()
                        }
                    }
                },
                { requestConsentError ->
                    lastConsentUpdateSucceeded = false
                    isConsentFlowInProgress = false
                    hasCompletedConsentCheck = true
                    _lastAdError.value =
                        "ConsentUpdate(${requestConsentError.errorCode}): ${requestConsentError.message}"
                    val allowed = syncConsentStatesFromInfo(info)
                    if (allowed) {
                        initializeMobileAdsSdk()
                    } else {
                        clearAdsAfterConsentRevoked()
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Consent info update threw", t)
            lastConsentUpdateSucceeded = false
            isConsentFlowInProgress = false
            hasCompletedConsentCheck = true
            _lastAdError.value = t.message
            val allowed = syncConsentStatesFromInfo(info)
            if (allowed) {
                initializeMobileAdsSdk()
            } else {
                clearAdsAfterConsentRevoked()
            }
        }
    }

    override fun showPrivacyOptionsForm(
        activity: Activity,
        onComplete: (String?) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onComplete(null)
            return
        }
        val info = consentInformation ?: try {
            UserMessagingPlatform.getConsentInformation(application).also {
                consentInformation = it
            }
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed to get ConsentInformation for privacy form", t)
            null
        }
        isConsentFlowInProgress = true
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                isConsentFlowInProgress = false
                hasCompletedConsentCheck = true
                val allowed = if (info != null) syncConsentStatesFromInfo(info) else false
                if (allowed) {
                    if (!isMobileAdsInitialized) {
                        initializeMobileAdsSdk()
                    } else {
                        preloadUnloadedAds()
                    }
                } else {
                    clearAdsAfterConsentRevoked()
                }
                onComplete(formError?.message)
            }
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "showPrivacyOptionsForm threw", t)
            isConsentFlowInProgress = false
            onComplete(t.message)
        }
    }

    override fun resetSessionRewards() {
        _proInsightsUnlocked.value = false
        _shareAndExportUnlocked.value = false
        _focusModeUntilMs.value = 0L
        _isFocusModeActive.value = false
        lastAutoRunAdShownAtMs = 0L
        lastInterstitialShownAtMs = 0L
        lastAppOpenShownAtMs = 0L
    }

    private fun syncConsentStatesFromInfo(info: ConsentInformation): Boolean {
        val allowed = try {
            info.canRequestAds()
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed reading canRequestAds()", t)
            false
        }
        val privacyRequired = try {
            info.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed reading privacyOptionsRequirementStatus", t)
            false
        }
        canRequestAds = allowed
        _canRequestAds.value = allowed
        _isPrivacyOptionsRequired.value = privacyRequired
        return allowed
    }

    private fun canRequestAdsNow(): Boolean {
        if (!hasCompletedConsentCheck || isConsentFlowInProgress) return false
        val infoAllowed = try {
            consentInformation?.canRequestAds() ?: false
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed checking consentInformation.canRequestAds()", t)
            false
        }
        if (canRequestAds != infoAllowed) {
            canRequestAds = infoAllowed
            _canRequestAds.value = infoAllowed
        }
        return infoAllowed
    }

    private fun clearAdsAfterConsentRevoked() {
        initWatchdogJob?.cancel()
        isMobileAdsInitializing = false
        isMobileAdsInitialized = false
        _isSdkInitialized.value = false
        resetRetryCounters()
        appOpenAd = null
        interstitialAd = null
        rewardedAd = null
        rewardedInterstitialAd = null
        try {
            cachedNativeAd?.destroy()
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed destroying native ad on consent revoke", t)
        }
        cachedNativeAd = null
        _nativeAd.value = null
        _isRewardedReady.value = false
        _isRewardedInterstitialReady.value = false
        _isInterstitialReady.value = false
        _appOpenStatus.value = AdLoadStatus.IDLE
        _interstitialStatus.value = AdLoadStatus.IDLE
        _rewardedStatus.value = AdLoadStatus.IDLE
        _rewardedInterstitialStatus.value = AdLoadStatus.IDLE
        _nativeStatus.value = AdLoadStatus.IDLE
    }

    private fun initializeMobileAdsSdk() {
        if (!canRequestAdsNow()) return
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
            if (!canRequestAdsNow()) {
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
                        if (canRequestAdsNow()) {
                            isMobileAdsInitialized = true
                            _isSdkInitialized.value = true
                            _lastAdError.value = null
                            preloadAll()
                        } else {
                            clearAdsAfterConsentRevoked()
                        }
                    }
                }
            } catch (t: Throwable) {
                initWatchdogJob?.cancel()
                isMobileAdsInitializing = false
                AthletimerLog.w("AthletimerAdManager", "MobileAds initialization skipped or failed", t)
                _lastAdError.value = t.message
            }
        }
    }

    override fun release() {
        initWatchdogJob?.cancel()
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
        try {
            application.unregisterActivityLifecycleCallbacks(this)
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed unregistering ActivityLifecycleCallbacks", t)
        }
        try {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            networkCallback?.let { cb -> cm?.unregisterNetworkCallback(cb) }
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed unregistering NetworkCallback", t)
        }
        networkCallback = null
        try {
            cachedNativeAd?.destroy()
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed destroying native ad on release", t)
        }
        cachedNativeAd = null
        _nativeAd.value = null
    }

    override fun setUiSurfaceBlocked(blocked: Boolean) {
        uiSurfaceBlocked = blocked
    }

    private fun isInterruptiveBlocked(): Boolean {
        return uiSurfaceBlocked || isConsentFlowInProgress || shouldBlockInterruptiveAd()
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
                        if ((!hasCompletedConsentCheck || !lastConsentUpdateSucceeded) && !isConsentFlowInProgress) {
                            currentActivityRef?.get()?.let { requestConsentAndInitializeAds(it) }
                        } else if (canRequestAdsNow()) {
                            if (!isMobileAdsInitialized) {
                                initializeMobileAdsSdk()
                            } else if (wasOffline || hasUnloadedAds()) {
                                resetRetryCounters()
                                preloadAll()
                            }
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
            AthletimerLog.w("AthletimerAdManager", "NetworkCallback registration unavailable", t)
        }
    }

    private fun checkNetworkConnected(): Boolean {
        return try {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Failed checking network connectivity", t)
            true
        }
    }

    private fun hasUnloadedAds(): Boolean {
        return appOpenAd == null ||
            interstitialAd == null ||
            rewardedAd == null ||
            rewardedInterstitialAd == null ||
            cachedNativeAd == null
    }

    private fun resetRetryCounters() {
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
        appOpenRetryCount = 0
        interstitialRetryCount = 0
        rewardedRetryCount = 0
        rewardedInterstitialRetryCount = 0
        nativeRetryCount = 0
    }

    override fun preloadAll() {
        if (!canRequestAdsNow()) return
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

    private fun preloadUnloadedAds() {
        if (!canRequestAdsNow()) return
        if (!isMobileAdsInitialized) {
            initializeMobileAdsSdk()
            return
        }
        if (appOpenAd == null && _appOpenStatus.value != AdLoadStatus.LOADING) loadAppOpenAd()
        if (interstitialAd == null && _interstitialStatus.value != AdLoadStatus.LOADING) loadInterstitialAd()
        if (rewardedAd == null && _rewardedStatus.value != AdLoadStatus.LOADING) loadRewardedAd()
        if (rewardedInterstitialAd == null && _rewardedInterstitialStatus.value != AdLoadStatus.LOADING) loadRewardedInterstitialAd()
        if (cachedNativeAd == null && _nativeStatus.value != AdLoadStatus.LOADING) loadNativeAd()
    }

    override fun retryAllAds() {
        _lastAdError.value = null
        _isNetworkConnected.value = checkNetworkConnected()
        resetRetryCounters()
        if (!hasCompletedConsentCheck || !canRequestAdsNow()) {
            currentActivityRef?.get()?.let { requestConsentAndInitializeAds(it) }
            return
        }
        if (!isMobileAdsInitialized) {
            initializeMobileAdsSdk()
        } else {
            preloadAll()
        }
    }

    override fun markColdStartSplashFinished(activity: Activity) {
        val isFirstColdStartCompletion = !hasCompletedColdStart
        hasCompletedColdStart = true
        if (!canRequestAdsNow() || !isMobileAdsInitialized) return
        if (isAppOpenAdAvailable() && !hasShownColdStartAppOpen) {
            hasShownColdStartAppOpen = true
            pendingColdStartShowUntilMs = 0L
            showAppOpenIfAvailable(activity)
        } else if (isFirstColdStartCompletion && !hasShownColdStartAppOpen) {
            // Give the initial App Open request up to 7 seconds to finish loading after splash
            pendingColdStartShowUntilMs = System.currentTimeMillis() + COLD_START_APP_OPEN_WINDOW_MS
            loadAppOpenAd()
        }
    }

    /**
     * Marks cold start complete without immediately presenting an App Open ad
     * (used on first launch when OS permission prompts are about to appear).
     */
    override fun enableForegroundAppOpenOnly() {
        hasCompletedColdStart = true
        hasShownColdStartAppOpen = true
        pendingColdStartShowUntilMs = 0L
        if (canRequestAdsNow() && isMobileAdsInitialized) {
            loadAppOpenAd()
        }
    }

    override fun isAdFreeFocusActive(): Boolean {
        val active = _focusModeUntilMs.value > System.currentTimeMillis()
        if (_isFocusModeActive.value != active) {
            _isFocusModeActive.value = active
        }
        return active
    }

    override fun canShowAutoRunAd(runElapsedMs: Long, nowMs: Long): Boolean {
        if (isAdFreeFocusActive()) return false
        if (runElapsedMs < MIN_ELAPSED_FOR_POST_RUN_AD_MS) return false
        if (lastAutoRunAdShownAtMs > 0L && nowMs - lastAutoRunAdShownAtMs < AUTO_RUN_AD_COOLDOWN_MS) {
            return false
        }
        return true
    }

    override fun remainingFocusMinutes(): Int {
        val diff = _focusModeUntilMs.value - System.currentTimeMillis()
        if (diff <= 0L) return 0
        return ((diff + 59_999L) / 60_000L).toInt()
    }

    private fun grantFocusWindow(minutes: Int = FOCUS_WINDOW_MINUTES) {
        val until = System.currentTimeMillis() + minutes * 60_000L
        _focusModeUntilMs.value = until
        _isFocusModeActive.value = true
    }

    private fun scheduleRetry(formatKey: String, attempt: Int, block: () -> Unit) {
        if (attempt >= MAX_LOAD_RETRIES) return
        val multiplier = 1 shl attempt.coerceIn(0, 3)
        val delayMs = (RETRY_BASE_DELAY_MS * multiplier).coerceAtMost(MAX_RETRY_DELAY_MS)
        retryJobs[formatKey]?.cancel()
        retryJobs[formatKey] = scope.launch {
            delay(delayMs)
            val connected = checkNetworkConnected()
            _isNetworkConnected.value = connected
            if (connected) {
                block()
            }
        }
    }

    // -------------------------------------------------------------------------
    // 1. APP OPEN AD
    // -------------------------------------------------------------------------
    override fun loadAppOpenAd() {
        if (!canRequestAdsNow() ||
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
                        _lastAdError.value = null

                        val now = System.currentTimeMillis()
                        if (!hasShownColdStartAppOpen &&
                            hasCompletedColdStart &&
                            now <= pendingColdStartShowUntilMs
                        ) {
                            pendingColdStartShowUntilMs = 0L
                            val activeActivity = currentActivityRef?.get()
                            if (activeActivity != null && !isInterruptiveBlocked() && !isAdFreeFocusActive()) {
                                hasShownColdStartAppOpen = true
                                showAppOpenIfAvailable(activeActivity)
                            }
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        appOpenAd = null
                        _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
                        _lastAdError.value = "AppOpen(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w("AthletimerAdManager", "AppOpen failed to load: ${loadAdError.message}")
                        appOpenRetryCount++
                        scheduleRetry(KEY_APP_OPEN, appOpenRetryCount - 1) { loadAppOpenAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "AppOpen load error", t)
            _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
            _lastAdError.value = t.message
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

    override fun showAppOpenIfAvailable(activity: Activity, onComplete: () -> Unit) {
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
        hasShownColdStartAppOpen = true
        pendingColdStartShowUntilMs = 0L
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
                _lastAdError.value = "AppOpen show(${adError.code}): ${adError.message}"
                loadAppOpenAd()
                onComplete()
            }

            override fun onAdShowedFullScreenContent() {
                lastAppOpenShownAtMs = System.currentTimeMillis()
            }
        }
        try {
            ad.show(activity)
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "AppOpen show error", t)
            appOpenAd = null
            isShowingFullScreenAd = false
            _appOpenStatus.value = AdLoadStatus.UNAVAILABLE
            _lastAdError.value = "AppOpen show error: ${t.message}"
            loadAppOpenAd()
            onComplete()
        }
    }

    // -------------------------------------------------------------------------
    // 2. INTERSTITIAL AD
    // -------------------------------------------------------------------------
    override fun loadInterstitialAd() {
        if (!canRequestAdsNow() ||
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
                        _lastAdError.value = null
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        interstitialAd = null
                        _isInterstitialReady.value = false
                        _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
                        _lastAdError.value = "Interstitial(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w("AthletimerAdManager", "Interstitial failed to load: ${loadAdError.message}")
                        interstitialRetryCount++
                        scheduleRetry(KEY_INTERSTITIAL, interstitialRetryCount - 1) { loadInterstitialAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Interstitial load error", t)
            _isInterstitialReady.value = false
            _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
            _lastAdError.value = t.message
        }
    }

    override fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit) {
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
        try {
            ad.show(activity)
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Interstitial show error", t)
            interstitialAd = null
            _isInterstitialReady.value = false
            _interstitialStatus.value = AdLoadStatus.UNAVAILABLE
            isShowingFullScreenAd = false
            _lastAdError.value = "Interstitial show error: ${t.message}"
            loadInterstitialAd()
            onComplete()
        }
    }

    // -------------------------------------------------------------------------
    // 3. REWARDED AD
    // -------------------------------------------------------------------------
    override fun loadRewardedAd(forceRetry: Boolean) {
        if (!canRequestAdsNow() ||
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
                        _lastAdError.value = null
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedAd = null
                        _isRewardedReady.value = false
                        _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
                        _lastAdError.value = "Rewarded(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w("AthletimerAdManager", "Rewarded failed to load: ${loadAdError.message}")
                        rewardedRetryCount++
                        scheduleRetry(KEY_REWARDED, rewardedRetryCount - 1) { loadRewardedAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Rewarded load error", t)
            _isRewardedReady.value = false
            _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
            _lastAdError.value = t.message
        }
    }

    override fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit
    ) {
        if (isShowingFullScreenAd || isWaitingForFullScreenLoad) {
            onUnavailable()
            return
        }
        val readyAd = rewardedAd
        if (readyAd != null) {
            presentRewardedAd(readyAd, activity, onRewardEarned, onUnavailable, onDismissed)
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        if (!checkNetworkConnected()) {
            _isNetworkConnected.value = false
            onUnavailable()
            return
        }
        if (!canRequestAdsNow()) {
            onUnavailable()
            return
        }
        if (!isMobileAdsInitialized) {
            initializeMobileAdsSdk()
        } else {
            loadRewardedAd(forceRetry = true)
        }
        isWaitingForFullScreenLoad = true
        scope.launch {
            try {
                var waited = 0L
                while (waited < REWARD_WAIT_TIMEOUT_MS) {
                    val loaded = rewardedAd
                    if (loaded != null && !isShowingFullScreenAd && !activity.isFinishing && !activity.isDestroyed) {
                        presentRewardedAd(loaded, activity, onRewardEarned, onUnavailable, onDismissed)
                        return@launch
                    }
                    if (waited >= 300L && _rewardedStatus.value == AdLoadStatus.UNAVAILABLE) {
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
                    _shareAndExportUnlocked.value = true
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
        try {
            ad.show(activity) {
                rewardEarned = true
                _proInsightsUnlocked.value = true
                _shareAndExportUnlocked.value = true
            }
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "Rewarded show error", t)
            rewardedAd = null
            _isRewardedReady.value = false
            _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
            isShowingFullScreenAd = false
            _lastAdError.value = "Rewarded show error: ${t.message}"
            loadRewardedAd()
            onUnavailable()
        }
    }

    /**
     * Plays a Rewarded Ad non-intrusively after a meaningful run completes,
     * respecting Focus Mode and cooldowns so short test taps or back-to-back runs stay smooth.
     */
    override fun showRewardedOnRunCompleted(
        activity: Activity,
        runElapsedMs: Long,
        onComplete: () -> Unit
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
            try {
                rAd.show(activity) {
                    _proInsightsUnlocked.value = true
                }
            } catch (t: Throwable) {
                AthletimerLog.w("AthletimerAdManager", "Rewarded run-completed show error", t)
                rewardedAd = null
                _isRewardedReady.value = false
                _rewardedStatus.value = AdLoadStatus.UNAVAILABLE
                isShowingFullScreenAd = false
                _lastAdError.value = "Rewarded show error: ${t.message}"
                loadRewardedAd()
                onComplete()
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
            try {
                riAd.show(activity) {
                    _proInsightsUnlocked.value = true
                }
            } catch (t: Throwable) {
                AthletimerLog.w("AthletimerAdManager", "RewardedInterstitial run-completed show error", t)
                rewardedInterstitialAd = null
                _isRewardedInterstitialReady.value = false
                _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
                isShowingFullScreenAd = false
                _lastAdError.value = "RewardedInt show error: ${t.message}"
                loadRewardedInterstitialAd()
                onComplete()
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
    override fun loadRewardedInterstitialAd(forceRetry: Boolean) {
        if (!canRequestAdsNow() ||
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
                        _lastAdError.value = null
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedInterstitialAd = null
                        _isRewardedInterstitialReady.value = false
                        _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
                        _lastAdError.value = "RewardedInt(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w("AthletimerAdManager", "RewardedInterstitial failed to load: ${loadAdError.message}")
                        rewardedInterstitialRetryCount++
                        scheduleRetry(KEY_REWARDED_INTERSTITIAL, rewardedInterstitialRetryCount - 1) { loadRewardedInterstitialAd() }
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "RewardedInterstitial load error", t)
            _isRewardedInterstitialReady.value = false
            _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
            _lastAdError.value = t.message
        }
    }

    override fun showRewardedInterstitialAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit
    ) {
        if (isShowingFullScreenAd || isWaitingForFullScreenLoad) {
            onUnavailable()
            return
        }
        val readyAd = rewardedInterstitialAd
        if (readyAd != null) {
            presentRewardedInterstitialAd(readyAd, activity, onRewardEarned, onUnavailable, onDismissed)
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        if (!checkNetworkConnected()) {
            _isNetworkConnected.value = false
            onUnavailable()
            return
        }
        if (!canRequestAdsNow()) {
            onUnavailable()
            return
        }
        if (!isMobileAdsInitialized) {
            initializeMobileAdsSdk()
        } else {
            loadRewardedInterstitialAd(forceRetry = true)
        }
        isWaitingForFullScreenLoad = true
        scope.launch {
            try {
                var waited = 0L
                while (waited < REWARD_WAIT_TIMEOUT_MS) {
                    val loaded = rewardedInterstitialAd
                    if (loaded != null && !isShowingFullScreenAd && !activity.isFinishing && !activity.isDestroyed) {
                        presentRewardedInterstitialAd(loaded, activity, onRewardEarned, onUnavailable, onDismissed)
                        return@launch
                    }
                    if (waited >= 300L && _rewardedInterstitialStatus.value == AdLoadStatus.UNAVAILABLE) {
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
        try {
            ad.show(activity) {
                rewardEarned = true
                grantFocusWindow(FOCUS_WINDOW_MINUTES)
            }
        } catch (t: Throwable) {
            AthletimerLog.w("AthletimerAdManager", "RewardedInterstitial show error", t)
            rewardedInterstitialAd = null
            _isRewardedInterstitialReady.value = false
            _rewardedInterstitialStatus.value = AdLoadStatus.UNAVAILABLE
            isShowingFullScreenAd = false
            _lastAdError.value = "RewardedInt show error: ${t.message}"
            loadRewardedInterstitialAd()
            onUnavailable()
        }
    }

    // -------------------------------------------------------------------------
    // 5. NATIVE AD (Preloaded & cached across tab switches and LazyColumn scroll)
    // -------------------------------------------------------------------------
    override fun loadNativeAd(forceRetry: Boolean) {
        if (!canRequestAdsNow() || !isMobileAdsInitialized || _nativeStatus.value == AdLoadStatus.LOADING) {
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
                    _lastAdError.value = null
                    if (old != null && old !== ad) {
                        try {
                            old.destroy()
                        } catch (t: Throwable) {
                            AthletimerLog.w("AthletimerAdManager", "Failed destroying previous native ad", t)
                        }
                    }
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        _nativeStatus.value = AdLoadStatus.UNAVAILABLE
                        _lastAdError.value = "Native(${loadAdError.code}): ${loadAdError.message}"
                        AthletimerLog.w("AthletimerAdManager", "Native failed to load: ${loadAdError.message}")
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
            AthletimerLog.w("AthletimerAdManager", "Native load error", t)
            _nativeStatus.value = AdLoadStatus.UNAVAILABLE
            _lastAdError.value = t.message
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
        if (!hasCompletedConsentCheck && !isConsentFlowInProgress) {
            val connected = checkNetworkConnected()
            _isNetworkConnected.value = connected
            requestConsentAndInitializeAds(activity)
            return
        }
        if (wasInBackground) {
            val connected = checkNetworkConnected()
            _isNetworkConnected.value = connected
            if (canRequestAdsNow()) {
                if (hasCompletedColdStart) {
                    showAppOpenIfAvailable(activity)
                }
                if (connected) {
                    preloadUnloadedAds()
                }
            }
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
        private const val KEY_APP_OPEN = "app_open"
        private const val KEY_INTERSTITIAL = "interstitial"
        private const val KEY_REWARDED = "rewarded"
        private const val KEY_REWARDED_INTERSTITIAL = "rewarded_interstitial"
        private const val KEY_NATIVE = "native"
        private const val INTERSTITIAL_COOLDOWN_MS = 120_000L
        private const val AUTO_RUN_AD_COOLDOWN_MS = 120_000L
        private const val APP_OPEN_COOLDOWN_MS = 180_000L
        private const val COLD_START_APP_OPEN_WINDOW_MS = 7_000L
        private const val MIN_ELAPSED_FOR_POST_RUN_AD_MS = 5_000L
        private const val SDK_INIT_WATCHDOG_MS = 12_000L
        private const val REWARD_WAIT_TIMEOUT_MS = 4_500L
        private const val RETRY_BASE_DELAY_MS = 6_000L
        private const val MAX_RETRY_DELAY_MS = 45_000L
        private const val MAX_LOAD_RETRIES = 6
        const val FOCUS_WINDOW_MINUTES = 15
    }
}
