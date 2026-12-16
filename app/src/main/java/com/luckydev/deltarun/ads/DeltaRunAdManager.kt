package com.luckydev.deltarun.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import com.luckydev.deltarun.util.DeltaRunLog
import kotlinx.coroutines.CoroutineDispatcher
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

class DeltaRunAdManager internal constructor(
    private val application: Application,
    shouldBlockInterruptiveAd: () -> Boolean,
    private val processLifecycleOwner: LifecycleOwner,
    consentGateway: ConsentGateway,
    adSdkGateway: AdSdkGateway,
    private val networkChecker: () -> Boolean,
    private val clockMs: () -> Long,
    mainDispatcher: CoroutineDispatcher,
    private val featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider
) : AdManager, Application.ActivityLifecycleCallbacks {

    constructor(
        application: Application,
        shouldBlockInterruptiveAd: () -> Boolean
    ) : this(
        application = application,
        featureFlags = DefaultFeatureFlagsProvider,
        shouldBlockInterruptiveAd = shouldBlockInterruptiveAd
    )

    constructor(
        application: Application,
        featureFlags: FeatureFlagsProvider,
        shouldBlockInterruptiveAd: () -> Boolean
    ) : this(
        application = application,
        shouldBlockInterruptiveAd = shouldBlockInterruptiveAd,
        processLifecycleOwner = ProcessLifecycleOwner.get(),
        consentGateway = GoogleUmpConsentGateway(application),
        adSdkGateway = MobileAdsSdkGateway(application),
        networkChecker = { isDefaultNetworkConnected(application) },
        clockMs = { System.currentTimeMillis() },
        mainDispatcher = Dispatchers.Main.immediate,
        featureFlags = featureFlags
    )

    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)

    private var currentActivityRef: WeakReference<Activity>? = null
    private var startedActivityCount = 0
    private var returningFromConfigChange = false
    private var lastBackgroundedAtMs = 0L

    @Volatile
    private var isAppInForeground = false
    private var focusExpirationJob: Job? = null

    internal var registeredNetworkCallback: ConnectivityManager.NetworkCallback? = null
        private set

    private val _isNetworkConnected = MutableStateFlow(true)
    override val isNetworkConnected: StateFlow<Boolean> = _isNetworkConnected.asStateFlow()

    private val _proInsightsUnlocked = MutableStateFlow(false)
    override val proInsightsUnlocked: StateFlow<Boolean> = _proInsightsUnlocked.asStateFlow()

    private val _shareAndExportUnlocked = MutableStateFlow(false)
    override val shareAndExportUnlocked: StateFlow<Boolean> = _shareAndExportUnlocked.asStateFlow()

    private val showRules = AdShowRules(
        shouldBlockInterruptiveAd = shouldBlockInterruptiveAd,
        clockMs = clockMs,
        onFocusWindowUpdated = ::scheduleFocusExpiration,
        featureFlags = featureFlags
    )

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
        onConsentRevoked = { loader.clearAdsAfterConsentRevoked() },
        consentGateway = consentGateway
    )

    private val loader: AdLoaderController = AdLoaderController(
        application = application,
        scope = scope,
        consent = consent,
        checkNetworkConnected = ::checkNetworkConnected,
        onNetworkConnectedUpdated = { connected -> _isNetworkConnected.value = connected },
        onAppOpenLoaded = { presenter.onAppOpenAdReady { currentActivityRef?.get() } },
        isAppInForeground = { isAppInForeground },
        clockMs = clockMs,
        adSdkGateway = adSdkGateway,
        featureFlags = featureFlags
    )

    private val presenter: FullScreenAdPresenter = FullScreenAdPresenter(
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
        onUnlockProOnly = { _proInsightsUnlocked.value = true },
        clockMs = clockMs,
        featureFlags = featureFlags
    )

    private val processLifecycleObserver = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            isAppInForeground = true
            showRules.isAdFreeFocusActive(clockMs())
            val connected = checkNetworkConnected()
            _isNetworkConnected.value = connected
            if (connected) {
                onForegroundOrNetworkEvent(resetRetriesIfOffline = false)
            }
        }

        override fun onStop(owner: LifecycleOwner) {
            isAppInForeground = false
            loader.cancelPendingRetries()
        }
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
            val diff = focusUntil - clockMs()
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
        _isNetworkConnected.value = checkNetworkConnected()
        consent.initializeConsentInfo()
        registerNetworkMonitor()
        isAppInForeground = processLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        processLifecycleOwner.lifecycle.addObserver(processLifecycleObserver)
    }

    override fun release() {
        focusExpirationJob?.cancel()
        focusExpirationJob = null
        loader.release()
        try {
            processLifecycleOwner.lifecycle.removeObserver(processLifecycleObserver)
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Failed removing ProcessLifecycleOwner observer", t)
        }
        try {
            application.unregisterActivityLifecycleCallbacks(this)
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Failed unregistering ActivityLifecycleCallbacks", t)
        }
        try {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            registeredNetworkCallback?.let { cb -> cm?.unregisterNetworkCallback(cb) }
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Failed unregistering NetworkCallback", t)
        }
        registeredNetworkCallback = null
    }

    private fun scheduleFocusExpiration(untilMs: Long) {
        focusExpirationJob?.cancel()
        focusExpirationJob = null
        if (untilMs <= 0L) {
            showRules.isAdFreeFocusActive(clockMs())
            return
        }
        val remainingMs = untilMs - clockMs()
        if (remainingMs <= 0L) {
            showRules.isAdFreeFocusActive(clockMs())
            return
        }
        focusExpirationJob = scope.launch {
            delay(remainingMs)
            showRules.isAdFreeFocusActive(clockMs())
        }
    }

    private fun onForegroundOrNetworkEvent(resetRetriesIfOffline: Boolean) {
        if (!isAppInForeground) return
        if (!_isNetworkConnected.value) return

        if ((!consent.hasCompletedConsentCheck || !consent.lastConsentUpdateSucceeded) &&
            !consent.isConsentFlowInProgress
        ) {
            currentActivityRef?.get()?.let { requestConsentAndInitializeAds(it) }
        } else if (consent.hasCompletedConsentCheck && consent.canRequestAdsNow()) {
            if (!loader.isMobileAdsInitialized) {
                if (!loader.isMobileAdsInitializing) {
                    loader.initializeMobileAdsSdk()
                }
            } else if (loader.hasUnloadedAds()) {
                if (resetRetriesIfOffline) {
                    loader.resetRetryCounters()
                }
                loader.preloadUnloadedAds()
            }
        }
    }

    internal fun hasPendingRetries(): Boolean = loader.hasPendingRetries()

    internal fun grantAdFreeFocusWindow(minutes: Int = FOCUS_WINDOW_MINUTES) {
        showRules.grantFocusWindow(minutes = minutes, nowMs = clockMs())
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

    override fun setUiSurfaceBlocked(blocked: Boolean) {
        showRules.setUiSurfaceBlocked(blocked)
        if (!blocked) {
            presenter.onUiSurfaceUnblocked { currentActivityRef?.get() }
        }
    }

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

    override fun isAdFreeFocusActive(): Boolean = showRules.isAdFreeFocusActive(clockMs())

    override fun canShowAutoRunAd(runElapsedMs: Long, nowMs: Long): Boolean =
        showRules.canShowAutoRunAd(runElapsedMs, nowMs, consent.isConsentFlowInProgress)

    override fun remainingFocusMinutes(): Int = showRules.remainingFocusMinutes(clockMs())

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
                        onForegroundOrNetworkEvent(resetRetriesIfOffline = wasOffline)
                    }
                }

                override fun onLost(network: Network) {
                    scope.launch {
                        _isNetworkConnected.value = checkNetworkConnected()
                    }
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            registeredNetworkCallback = callback
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "NetworkCallback registration unavailable", t)
        }
    }

    private fun checkNetworkConnected(): Boolean = networkChecker()

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (!presenter.isShowingFullScreenAd) {
            currentActivityRef = WeakReference(activity)
        }
    }

    override fun onActivityStarted(activity: Activity) {
        val wasInBackground = startedActivityCount == 0
        val isRealBackgroundReturn = wasInBackground && !returningFromConfigChange
        val backgroundDurationMs = if (wasInBackground && lastBackgroundedAtMs > 0L) {
            (clockMs() - lastBackgroundedAtMs).coerceAtLeast(0L)
        } else {
            0L
        }
        if (wasInBackground) {
            lastBackgroundedAtMs = 0L
        }
        returningFromConfigChange = false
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
                if (isRealBackgroundReturn &&
                    presenter.hasCompletedColdStart &&
                    backgroundDurationMs >= AdShowRules.MIN_BACKGROUND_MS_FOR_APP_OPEN
                ) {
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
        val atBackground = startedActivityCount == 0
        returningFromConfigChange = atBackground && activity.isChangingConfigurations
        lastBackgroundedAtMs = if (atBackground && !returningFromConfigChange && !presenter.isShowingFullScreenAd) {
            clockMs()
        } else {
            0L
        }
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivityRef?.get() === activity) {
            currentActivityRef = null
        }
    }

    companion object {
        private const val TAG = "DeltaRunAdManager"
        const val FOCUS_WINDOW_MINUTES = AdShowRules.FOCUS_WINDOW_MINUTES

        private fun isDefaultNetworkConnected(application: Application): Boolean {
            return try {
                val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return true
                val active = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(active) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } catch (t: Throwable) {
                DeltaRunLog.w(TAG, "Failed checking network connectivity", t)
                true
            }
        }
    }
}
