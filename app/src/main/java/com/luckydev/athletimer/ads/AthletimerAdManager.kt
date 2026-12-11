package com.luckydev.athletimer.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.athletimer.util.AthletimerLog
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
    shouldBlockInterruptiveAd: () -> Boolean
) : AdManager, Application.ActivityLifecycleCallbacks {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentActivityRef: WeakReference<Activity>? = null
    private var startedActivityCount = 0
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val _isNetworkConnected = MutableStateFlow(true)
    override val isNetworkConnected: StateFlow<Boolean> = _isNetworkConnected.asStateFlow()

    private val _proInsightsUnlocked = MutableStateFlow(false)
    override val proInsightsUnlocked: StateFlow<Boolean> = _proInsightsUnlocked.asStateFlow()

    private val _shareAndExportUnlocked = MutableStateFlow(false)
    override val shareAndExportUnlocked: StateFlow<Boolean> = _shareAndExportUnlocked.asStateFlow()

    private val showRules = AdShowRules(shouldBlockInterruptiveAd)

    private lateinit var loader: AdLoaderController
    private lateinit var presenter: FullScreenAdPresenter

    private val consent = AdConsentController(
        application = application,
        onError = { msg -> loader.lastAdError.value = msg },
        onActivitySeen = { activity -> currentActivityRef = WeakReference(activity) },
        onConsentGranted = { shouldPreloadIfReady ->
            if (!loader.isMobileAdsInitialized) {
                loader.initializeMobileAdsSdk()
            } else if (shouldPreloadIfReady) {
                loader.preloadUnloadedAds()
            }
        },
        onConsentRevoked = { loader.clearAdsAfterConsentRevoked() }
    )

    init {
        loader = AdLoaderController(
            application = application,
            scope = scope,
            consent = consent,
            checkNetworkConnected = ::checkNetworkConnected,
            onNetworkConnectedUpdated = { connected -> _isNetworkConnected.value = connected },
            onAppOpenLoaded = { presenter.onAppOpenAdReady { currentActivityRef?.get() } }
        )
        presenter = FullScreenAdPresenter(
            scope = scope,
            consent = consent,
            loader = loader,
            rules = showRules,
            checkNetworkConnected = ::checkNetworkConnected,
            onNetworkConnectedUpdated = { connected -> _isNetworkConnected.value = connected },
            onUnlockProAndShare = {
                _proInsightsUnlocked.value = true
                _shareAndExportUnlocked.value = true
            },
            onUnlockProOnly = { _proInsightsUnlocked.value = true }
        )
    }

    override val canRequestAdsFlow: StateFlow<Boolean> = consent.canRequestAdsFlow
    override val isPrivacyOptionsRequired: StateFlow<Boolean> = consent.isPrivacyOptionsRequired
    override val appOpenStatus: StateFlow<AdLoadStatus> = loader.appOpenStatus
    override val interstitialStatus: StateFlow<AdLoadStatus> = loader.interstitialStatus
    override val rewardedStatus: StateFlow<AdLoadStatus> = loader.rewardedStatus
    override val rewardedInterstitialStatus: StateFlow<AdLoadStatus> = loader.rewardedInterstitialStatus
    override val nativeStatus: StateFlow<AdLoadStatus> = loader.nativeStatus
    override val nativeAd: StateFlow<NativeAd?> = loader.nativeAd
    override val isRewardedReady: StateFlow<Boolean> = loader.isRewardedReady
    override val isRewardedInterstitialReady: StateFlow<Boolean> = loader.isRewardedInterstitialReady
    override val isInterstitialReady: StateFlow<Boolean> = loader.isInterstitialReady
    override val focusModeUntilMs: StateFlow<Long> = showRules.focusModeUntilMs
    override val isFocusModeActive: StateFlow<Boolean> = showRules.isFocusModeActive

    private data class AdsMetaFlags(
        val isFocusModeActive: Boolean,
        val remainingFocusMinutes: Int,
        val proInsightsUnlocked: Boolean,
        val shareAndExportUnlocked: Boolean,
        val lastAdError: String?
    )

    private val adStatusesFlow = combine(
        appOpenStatus,
        interstitialStatus,
        rewardedStatus,
        rewardedInterstitialStatus,
        nativeStatus
    ) { appOpen, interstitial, rewarded, rewardedInter, native ->
        listOf(appOpen, interstitial, rewarded, rewardedInter, native)
    }

    private val flagsAndMetaFlow = combine(
        isFocusModeActive,
        focusModeUntilMs,
        _proInsightsUnlocked,
        _shareAndExportUnlocked,
        loader.lastAdError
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

    private val consentAndPrivacyFlow = combine(
        canRequestAdsFlow,
        isPrivacyOptionsRequired
    ) { canRequest, privacyRequired ->
        canRequest to privacyRequired
    }

    override val adsUiState: StateFlow<AdsUiState> = combine(
        loader.isSdkInitialized,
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
        consent.initializeConsentInfo()

        scope.launch {
            var tick = 0
            while (true) {
                showRules.isAdFreeFocusActive()
                tick++
                if (tick % 9 == 0 && startedActivityCount > 0) {
                    val connected = checkNetworkConnected()
                    _isNetworkConnected.value = connected
                    if (connected) {
                        if ((!consent.hasCompletedConsentCheck || !consent.lastConsentUpdateSucceeded) &&
                            !consent.isConsentFlowInProgress
                        ) {
                            currentActivityRef?.get()?.let { requestConsentAndInitializeAds(it) }
                        } else if (consent.hasCompletedConsentCheck && consent.canRequestAdsNow()) {
                            if (!loader.isMobileAdsInitialized && !loader.isMobileAdsInitializing) {
                                loader.initializeMobileAdsSdk()
                            } else if (loader.isMobileAdsInitialized && loader.hasUnloadedAds()) {
                                loader.preloadUnloadedAds()
                            }
                        }
                    }
                }
                delay(5_000L)
            }
        }
    }

    override fun release() {
        loader.release()
        try {
            application.unregisterActivityLifecycleCallbacks(this)
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Failed unregistering ActivityLifecycleCallbacks", t)
        }
        try {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            networkCallback?.let { cb -> cm?.unregisterNetworkCallback(cb) }
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Failed unregistering NetworkCallback", t)
        }
        networkCallback = null
    }

    override fun requestConsentAndInitializeAds(activity: Activity) =
        consent.requestConsentAndInitializeAds(activity)

    override fun showPrivacyOptionsForm(activity: Activity, onComplete: (String?) -> Unit) =
        consent.showPrivacyOptionsForm(activity, onComplete)

    override fun resetSessionRewards() {
        _proInsightsUnlocked.value = false
        _shareAndExportUnlocked.value = false
        showRules.resetCooldownsAndFocus()
    }

    override fun setUiSurfaceBlocked(blocked: Boolean) = showRules.setUiSurfaceBlocked(blocked)

    override fun preloadAll() = loader.preloadAll()

    override fun retryAllAds() {
        loader.lastAdError.value = null
        _isNetworkConnected.value = checkNetworkConnected()
        loader.resetRetryCounters()
        if (!consent.hasCompletedConsentCheck || !consent.canRequestAdsNow()) {
            currentActivityRef?.get()?.let { requestConsentAndInitializeAds(it) }
            return
        }
        if (!loader.isMobileAdsInitialized) {
            loader.initializeMobileAdsSdk()
        } else {
            loader.preloadAll()
        }
    }

    override fun markColdStartSplashFinished(activity: Activity) =
        presenter.markColdStartSplashFinished(activity)

    override fun enableForegroundAppOpenOnly() =
        presenter.enableForegroundAppOpenOnly()

    override fun isAdFreeFocusActive(): Boolean = showRules.isAdFreeFocusActive()

    override fun canShowAutoRunAd(runElapsedMs: Long, nowMs: Long): Boolean =
        showRules.canShowAutoRunAd(runElapsedMs, nowMs, consent.isConsentFlowInProgress)

    override fun remainingFocusMinutes(): Int = showRules.remainingFocusMinutes()

    override fun loadAppOpenAd() = loader.loadAppOpenAd()

    override fun showAppOpenIfAvailable(activity: Activity, onComplete: () -> Unit) =
        presenter.showAppOpenIfAvailable(activity, onComplete)

    override fun loadInterstitialAd() = loader.loadInterstitialAd()

    override fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit) =
        presenter.showInterstitialAfterRun(activity, onComplete)

    override fun loadRewardedAd(forceRetry: Boolean) = loader.loadRewardedAd(forceRetry)

    override fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit
    ) = presenter.showRewardedAd(activity, onRewardEarned, onUnavailable, onDismissed)

    override fun showRewardedOnRunCompleted(
        activity: Activity,
        runElapsedMs: Long,
        onComplete: () -> Unit
    ) = presenter.showRewardedOnRunCompleted(activity, runElapsedMs, onComplete)

    override fun loadRewardedInterstitialAd(forceRetry: Boolean) =
        loader.loadRewardedInterstitialAd(forceRetry)

    override fun showRewardedInterstitialAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onDismissed: () -> Unit
    ) = presenter.showRewardedInterstitialAd(activity, onRewardEarned, onUnavailable, onDismissed)

    override fun loadNativeAd(forceRetry: Boolean) = loader.loadNativeAd(forceRetry)

    private fun registerNetworkMonitor() {
        try {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch {
                        val wasOffline = !_isNetworkConnected.value
                        _isNetworkConnected.value = true
                        if ((!consent.hasCompletedConsentCheck || !consent.lastConsentUpdateSucceeded) &&
                            !consent.isConsentFlowInProgress
                        ) {
                            currentActivityRef?.get()?.let { requestConsentAndInitializeAds(it) }
                        } else if (consent.canRequestAdsNow()) {
                            if (!loader.isMobileAdsInitialized) {
                                loader.initializeMobileAdsSdk()
                            } else if (wasOffline || loader.hasUnloadedAds()) {
                                loader.resetRetryCounters()
                                loader.preloadAll()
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
            AthletimerLog.w(TAG, "NetworkCallback registration unavailable", t)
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
            AthletimerLog.w(TAG, "Failed checking network connectivity", t)
            true
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

    override fun onActivityStarted(activity: Activity) {
        val wasInBackground = startedActivityCount == 0
        startedActivityCount++
        if (!presenter.isShowingFullScreenAd) {
            currentActivityRef = WeakReference(activity)
        }
        if (!consent.hasCompletedConsentCheck && !consent.isConsentFlowInProgress) {
            val connected = checkNetworkConnected()
            _isNetworkConnected.value = connected
            requestConsentAndInitializeAds(activity)
            return
        }
        if (wasInBackground) {
            val connected = checkNetworkConnected()
            _isNetworkConnected.value = connected
            if (consent.canRequestAdsNow()) {
                if (presenter.hasCompletedColdStart) {
                    showAppOpenIfAvailable(activity)
                }
                if (connected) {
                    loader.preloadUnloadedAds()
                }
            }
        }
    }

    override fun onActivityResumed(activity: Activity) {
        if (!presenter.isShowingFullScreenAd) {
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
        const val FOCUS_WINDOW_MINUTES = AdShowRules.FOCUS_WINDOW_MINUTES
    }
}
