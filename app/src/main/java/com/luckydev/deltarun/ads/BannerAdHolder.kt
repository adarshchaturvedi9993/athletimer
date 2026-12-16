package com.luckydev.deltarun.ads

import android.app.Application
import android.content.Context
import android.view.View
import android.view.ViewGroup
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import com.luckydev.deltarun.util.DeltaRunLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class BannerLoadState {
    IDLE,
    LOADING,
    LOADED,
    FAILED
}

data class BannerAdHolderState(
    val loadState: BannerLoadState = BannerLoadState.IDLE,
    val adWidthDp: Int = 0,
    val bannerHeightDp: Int = 0,
    val isVisible: Boolean = false,
    val isPaused: Boolean = false,
    val retryAttempts: Int = 0
) {
    val shouldShowBannerUi: Boolean
        get() = isVisible && loadState == BannerLoadState.LOADED && bannerHeightDp > 0

    val reservedHeightDp: Int
        get() = if (shouldShowBannerUi) bannerHeightDp else 0

    val showDivider: Boolean
        get() = shouldShowBannerUi
}

internal interface BannerAdViewHandle {
    val widthDp: Int
    val heightDp: Int
    fun loadAd()
    fun pause()
    fun resume()
    fun destroy()
    fun asAndroidView(): View? = null
}

internal interface BannerAdViewFactory {
    fun create(
        widthDp: Int,
        onAdLoaded: (BannerAdViewHandle) -> Unit,
        onAdFailedToLoad: (BannerAdViewHandle, code: Int, message: String) -> Unit
    ): BannerAdViewHandle
}

private class AdMobBannerAdViewHandle(
    private val adView: AdView,
    override val widthDp: Int,
    override val heightDp: Int
) : BannerAdViewHandle {
    override fun loadAd() {
        adView.loadAd(AdRequest.Builder().build())
    }

    override fun pause() {
        try {
            adView.pause()
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Banner pause failed", t)
        }
    }

    override fun resume() {
        try {
            adView.resume()
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Banner resume failed", t)
        }
    }

    override fun destroy() {
        try {
            (adView.parent as? ViewGroup)?.removeView(adView)
            adView.destroy()
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Banner destroy failed", t)
        }
    }

    override fun asAndroidView(): View = adView

    companion object {
        private const val TAG = "AdMobBannerAdViewHandle"
    }
}

private class AdMobBannerAdViewFactory(
    private val context: Context
) : BannerAdViewFactory {
    override fun create(
        widthDp: Int,
        onAdLoaded: (BannerAdViewHandle) -> Unit,
        onAdFailedToLoad: (BannerAdViewHandle, code: Int, message: String) -> Unit
    ): BannerAdViewHandle {
        val safeWidthDp = widthDp.coerceAtLeast(1)
        val adaptiveSize = try {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, safeWidthDp)
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Adaptive banner size lookup failed; falling back to BANNER", t)
            AdSize.BANNER
        }
        val heightDp = adaptiveSize.getHeight().coerceAtLeast(50)
        val adView = AdView(context).apply {
            adUnitId = AdUnitIds.BANNER
            setAdSize(adaptiveSize)
        }
        val handle = AdMobBannerAdViewHandle(adView, safeWidthDp, heightDp)
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                onAdLoaded(handle)
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                onAdFailedToLoad(handle, error.code, error.message)
            }
        }
        return handle
    }

    companion object {
        private const val TAG = "AdMobBannerAdViewFactory"
    }
}

/**
 * Holds a single session AdView across Compose recompositions, route navigation, dialogs,
 * timers, Focus Mode, and SDK/network transitions. Destroys the AdView only when its width
 * actually changes (rotation/window-size change) or when [destroy] / [release] is invoked.
 */
class BannerAdHolder internal constructor(
    private val viewFactory: BannerAdViewFactory,
    private val scope: CoroutineScope,
    private val ownsScope: Boolean,
    private val featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider,
    private val initialLoadDelayMs: Long = DEFAULT_INITIAL_LOAD_DELAY_MS,
    private val baseRetryDelayMs: Long = DEFAULT_BASE_RETRY_DELAY_MS,
    private val maxRetryDelayMs: Long = DEFAULT_MAX_RETRY_DELAY_MS,
    private val exhaustedRetryDelayMs: Long = DEFAULT_EXHAUSTED_RETRY_DELAY_MS
) {
    constructor(
        application: Application,
        featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider
    ) : this(
        viewFactory = AdMobBannerAdViewFactory(application),
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        ownsScope = true,
        featureFlags = featureFlags
    )

    private val _state = MutableStateFlow(BannerAdHolderState())
    val state: StateFlow<BannerAdHolderState> = _state.asStateFlow()

    private var activeHandle: BannerAdViewHandle? = null
    private var loadOrRetryJob: Job? = null
    private var isSdkInitialized: Boolean = false
    private var isNetworkConnected: Boolean = false
    private var isHostResumed: Boolean = true
    private var requestedWidthDp: Int = 0
    private var isReleased: Boolean = false

    internal fun currentViewHandle(): BannerAdViewHandle? = activeHandle

    fun currentAdView(): View? = activeHandle?.asAndroidView()

    fun updateHostState(
        isVisible: Boolean,
        isSdkInitialized: Boolean,
        isNetworkConnected: Boolean,
        availableWidthDp: Int
    ) {
        if (isReleased) return
        if (!featureFlags.enableBannerAds) {
            this.isSdkInitialized = isSdkInitialized
            this.isNetworkConnected = isNetworkConnected
            val current = _state.value
            if (current.isVisible || !current.isPaused) {
                activeHandle?.pause()
                _state.value = current.copy(isVisible = false, isPaused = activeHandle != null)
            }
            return
        }

        val wasNetworkConnected = this.isNetworkConnected
        this.isSdkInitialized = isSdkInitialized
        this.isNetworkConnected = isNetworkConnected

        if (availableWidthDp > 0 && availableWidthDp != requestedWidthDp) {
            loadOrRetryJob?.cancel()
            loadOrRetryJob = null
            activeHandle?.destroy()
            requestedWidthDp = availableWidthDp
            val created = viewFactory.create(
                widthDp = availableWidthDp,
                onAdLoaded = ::onHandleAdLoaded,
                onAdFailedToLoad = ::onHandleAdFailed
            )
            activeHandle = created
            _state.value = BannerAdHolderState(
                loadState = BannerLoadState.IDLE,
                adWidthDp = created.widthDp,
                bannerHeightDp = 0,
                isVisible = isVisible,
                isPaused = false,
                retryAttempts = 0
            )
        }

        val handle = activeHandle
        val shouldBeActive = isVisible && isHostResumed
        if (handle != null) {
            if (!shouldBeActive && !_state.value.isPaused) {
                handle.pause()
                _state.value = _state.value.copy(isVisible = isVisible, isPaused = true)
            } else if (shouldBeActive && _state.value.isPaused) {
                handle.resume()
                _state.value = _state.value.copy(isVisible = isVisible, isPaused = false)
            } else if (_state.value.isVisible != isVisible) {
                _state.value = _state.value.copy(isVisible = isVisible)
            }
        } else if (_state.value.isVisible != isVisible) {
            _state.value = _state.value.copy(isVisible = isVisible)
        }

        if (handle != null && isSdkInitialized && isNetworkConnected) {
            val currentLoadState = _state.value.loadState
            if (currentLoadState == BannerLoadState.IDLE && loadOrRetryJob?.isActive != true) {
                scheduleInitialLoad(handle)
            } else if (currentLoadState == BannerLoadState.FAILED &&
                (!wasNetworkConnected || loadOrRetryJob?.isActive != true)
            ) {
                if (!wasNetworkConnected) {
                    _state.value = _state.value.copy(retryAttempts = 0)
                }
                scheduleRetryLoad(handle, immediate = !wasNetworkConnected)
            }
        }
    }

    fun onHostResume() {
        if (isReleased) return
        isHostResumed = true
        val handle = activeHandle ?: return
        if (_state.value.isVisible && _state.value.isPaused) {
            handle.resume()
            _state.value = _state.value.copy(isPaused = false)
        }
        // Rely on AdMob automatic refresh when already LOADED; only start loading if IDLE
        if (_state.value.loadState == BannerLoadState.IDLE &&
            isSdkInitialized &&
            isNetworkConnected &&
            loadOrRetryJob?.isActive != true
        ) {
            scheduleInitialLoad(handle)
        }
    }

    fun onHostPause() {
        if (isReleased) return
        isHostResumed = false
        val handle = activeHandle ?: return
        if (!_state.value.isPaused) {
            handle.pause()
            _state.value = _state.value.copy(isPaused = true)
        }
    }

    fun destroy() {
        loadOrRetryJob?.cancel()
        loadOrRetryJob = null
        activeHandle?.destroy()
        activeHandle = null
        requestedWidthDp = 0
        _state.value = BannerAdHolderState()
    }

    fun release() {
        isReleased = true
        destroy()
        if (ownsScope) {
            scope.cancel()
        }
    }

    private fun scheduleInitialLoad(handle: BannerAdViewHandle) {
        loadOrRetryJob?.cancel()
        loadOrRetryJob = scope.launch {
            if (initialLoadDelayMs > 0L) {
                delay(initialLoadDelayMs)
            }
            triggerLoadIfEligible(handle)
        }
    }

    private fun scheduleRetryLoad(handle: BannerAdViewHandle, immediate: Boolean = false) {
        loadOrRetryJob?.cancel()
        val attempts = _state.value.retryAttempts
        val delayMs = when {
            immediate -> initialLoadDelayMs
            attempts < MAX_EXPONENTIAL_RETRIES ->
                (baseRetryDelayMs * (1 shl attempts.coerceIn(0, 3))).coerceAtMost(maxRetryDelayMs)
            else -> exhaustedRetryDelayMs
        }
        loadOrRetryJob = scope.launch {
            if (delayMs > 0L) {
                delay(delayMs)
            }
            if (handle !== activeHandle || isReleased) return@launch
            if (!isSdkInitialized || !isNetworkConnected) return@launch
            if (_state.value.loadState == BannerLoadState.LOADED || _state.value.loadState == BannerLoadState.LOADING) {
                return@launch
            }
            if (!immediate) {
                _state.value = _state.value.copy(retryAttempts = attempts + 1)
            }
            triggerLoadIfEligible(handle)
        }
    }

    private fun triggerLoadIfEligible(handle: BannerAdViewHandle) {
        if (handle !== activeHandle || isReleased || !featureFlags.enableBannerAds) return
        if (!isSdkInitialized || !isNetworkConnected) return
        val currentState = _state.value.loadState
        if (currentState == BannerLoadState.LOADED || currentState == BannerLoadState.LOADING) return
        _state.value = _state.value.copy(loadState = BannerLoadState.LOADING)
        try {
            handle.loadAd()
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Banner loadAd failed", t)
            onHandleAdFailed(handle, -1, t.message ?: "loadAd threw")
        }
    }

    private fun onHandleAdLoaded(handle: BannerAdViewHandle) {
        if (handle !== activeHandle || isReleased) return
        loadOrRetryJob?.cancel()
        loadOrRetryJob = null
        _state.value = _state.value.copy(
            loadState = BannerLoadState.LOADED,
            adWidthDp = handle.widthDp,
            bannerHeightDp = handle.heightDp,
            retryAttempts = 0
        )
    }

    private fun onHandleAdFailed(handle: BannerAdViewHandle, @Suppress("UNUSED_PARAMETER") code: Int, message: String) {
        if (handle !== activeHandle || isReleased) return
        DeltaRunLog.w(TAG, "Banner failed to load: $message")
        _state.value = _state.value.copy(
            loadState = BannerLoadState.FAILED,
            bannerHeightDp = 0
        )
        if (isSdkInitialized && isNetworkConnected) {
            scheduleRetryLoad(handle, immediate = false)
        }
    }

    companion object {
        private const val TAG = "BannerAdHolder"
        internal const val DEFAULT_INITIAL_LOAD_DELAY_MS = 60L
        internal const val DEFAULT_BASE_RETRY_DELAY_MS = 4_000L
        internal const val DEFAULT_MAX_RETRY_DELAY_MS = 32_000L
        internal const val DEFAULT_EXHAUSTED_RETRY_DELAY_MS = 60_000L
        private const val MAX_EXPONENTIAL_RETRIES = 6
    }
}
