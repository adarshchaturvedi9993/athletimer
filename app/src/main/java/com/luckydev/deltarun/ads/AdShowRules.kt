package com.luckydev.deltarun.ads

import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface AppOpenTimestampStorage {
    suspend fun getLastAppOpenShownAtMs(): Long
    suspend fun setLastAppOpenShownAtMs(timestampMs: Long)
    suspend fun clear() {
        setLastAppOpenShownAtMs(0L)
    }
}

internal class InMemoryAppOpenTimestampStorage(
    initialTimestampMs: Long = 0L
) : AppOpenTimestampStorage {
    @Volatile
    private var storedMs: Long = initialTimestampMs.coerceAtLeast(0L)

    override suspend fun getLastAppOpenShownAtMs(): Long = storedMs

    override suspend fun setLastAppOpenShownAtMs(timestampMs: Long) {
        storedMs = timestampMs.coerceAtLeast(0L)
    }
}

/**
 * Pure ad-eligibility, cooldown, Focus Mode, feature-flag, and no-ads-during-a-run show rules.
 */
internal class AdShowRules(
    private val shouldBlockInterruptiveAd: () -> Boolean,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val onFocusWindowUpdated: (Long) -> Unit = {},
    private val onAppOpenShown: (Long) -> Unit = {},
    private val featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider
) {
    @Volatile
    private var uiSurfaceBlocked = false

    @Volatile
    private var hasRecordedAppOpenThisSession = false

    @Volatile
    private var appOpenSuppressedUntilMs = 0L

    private val _focusModeUntilMs = MutableStateFlow(0L)
    val focusModeUntilMs: StateFlow<Long> = _focusModeUntilMs.asStateFlow()

    private val _isFocusModeActive = MutableStateFlow(false)
    val isFocusModeActive: StateFlow<Boolean> = _isFocusModeActive.asStateFlow()

    var lastAppOpenShownAtMs = 0L
        private set
    var lastInterstitialShownAtMs = 0L
        private set
    var lastAutoRunAdShownAtMs = 0L
        private set
    var lastFullScreenAdShownAtMs = 0L
        private set

    fun setUiSurfaceBlocked(blocked: Boolean) {
        uiSurfaceBlocked = blocked
    }

    fun restoreLastAppOpenShownAt(savedMs: Long, nowMs: Long = clockMs()) {
        if (hasRecordedAppOpenThisSession) return
        if (savedMs <= 0L || savedMs > nowMs) {
            lastAppOpenShownAtMs = 0L
            return
        }
        lastAppOpenShownAtMs = savedMs
    }

    fun suppressNextAppOpen(nowMs: Long = clockMs()) {
        appOpenSuppressedUntilMs = nowMs + APP_OPEN_SUPPRESS_TTL_MS
    }

    fun isAppOpenSuppressed(nowMs: Long = clockMs()): Boolean {
        return appOpenSuppressedUntilMs > 0L && nowMs < appOpenSuppressedUntilMs
    }

    fun consumeAppOpenSuppression(nowMs: Long = clockMs()): Boolean {
        val active = appOpenSuppressedUntilMs > 0L && nowMs < appOpenSuppressedUntilMs
        appOpenSuppressedUntilMs = 0L
        return active
    }

    fun isInterruptiveBlocked(isConsentFlowInProgress: Boolean): Boolean {
        return uiSurfaceBlocked || isConsentFlowInProgress || shouldBlockInterruptiveAd()
    }

    fun isAdFreeFocusActive(nowMs: Long = clockMs()): Boolean {
        val active = _focusModeUntilMs.value > nowMs
        if (_isFocusModeActive.value != active) {
            _isFocusModeActive.value = active
        }
        return active
    }

    fun remainingFocusMinutes(nowMs: Long = clockMs()): Int {
        val diff = _focusModeUntilMs.value - nowMs
        if (diff <= 0L) return 0
        return ((diff + 59_999L) / 60_000L).toInt()
    }

    fun grantFocusWindow(
        minutes: Int = FOCUS_WINDOW_MINUTES,
        nowMs: Long = clockMs()
    ) {
        val untilMs = nowMs + minutes * 60_000L
        _focusModeUntilMs.value = untilMs
        _isFocusModeActive.value = true
        onFocusWindowUpdated(untilMs)
    }

    fun resetCooldownsAndFocus() {
        _focusModeUntilMs.value = 0L
        _isFocusModeActive.value = false
        onFocusWindowUpdated(0L)
        lastAutoRunAdShownAtMs = 0L
        lastInterstitialShownAtMs = 0L
        lastAppOpenShownAtMs = 0L
        lastFullScreenAdShownAtMs = 0L
        hasRecordedAppOpenThisSession = false
        appOpenSuppressedUntilMs = 0L
    }

    fun canShowAppOpen(
        nowMs: Long = clockMs(),
        isShowingFullScreenAd: Boolean,
        isConsentFlowInProgress: Boolean
    ): Boolean {
        if (!featureFlags.enableAppOpenAds) return false
        if (isShowingFullScreenAd || isAdFreeFocusActive(nowMs) || isInterruptiveBlocked(isConsentFlowInProgress)) {
            return false
        }
        if (lastAppOpenShownAtMs > 0L && nowMs - lastAppOpenShownAtMs < APP_OPEN_COOLDOWN_MS) {
            return false
        }
        if (lastFullScreenAdShownAtMs > 0L && nowMs - lastFullScreenAdShownAtMs < APP_OPEN_POST_FULLSCREEN_GAP_MS) {
            return false
        }
        return true
    }

    fun canShowInterstitialAfterRun(
        nowMs: Long = clockMs(),
        isShowingFullScreenAd: Boolean,
        isConsentFlowInProgress: Boolean
    ): Boolean {
        if (!featureFlags.enablePostRunInterstitialAds) return false
        if (isShowingFullScreenAd || isAdFreeFocusActive(nowMs) || isInterruptiveBlocked(isConsentFlowInProgress)) {
            return false
        }
        if (lastInterstitialShownAtMs > 0L && nowMs - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) {
            return false
        }
        return true
    }

    fun canShowAutoRunAd(
        runElapsedMs: Long,
        nowMs: Long = clockMs(),
        isConsentFlowInProgress: Boolean = false
    ): Boolean {
        val anyPostRunFormatEnabled =
            featureFlags.enablePostRunInterstitialAds ||
                (featureFlags.preferRewardedOnRunCompleted &&
                    (featureFlags.enableRewardedAds || featureFlags.enableRewardedInterstitialAds))
        if (!anyPostRunFormatEnabled) return false
        if (isAdFreeFocusActive(nowMs) || isInterruptiveBlocked(isConsentFlowInProgress)) return false
        if (runElapsedMs < MIN_ELAPSED_FOR_POST_RUN_AD_MS) return false
        if (lastAutoRunAdShownAtMs > 0L && nowMs - lastAutoRunAdShownAtMs < AUTO_RUN_AD_COOLDOWN_MS) {
            return false
        }
        return true
    }

    fun canShowRewardedForUnlock(
        isShowingFullScreenAd: Boolean,
        isWaitingForFullScreenLoad: Boolean
    ): Boolean {
        return featureFlags.enableRewardedAds && !isShowingFullScreenAd && !isWaitingForFullScreenLoad
    }

    fun canShowRewardedInterstitialBackup(
        isShowingFullScreenAd: Boolean,
        isWaitingForFullScreenLoad: Boolean
    ): Boolean {
        return featureFlags.enableRewardedInterstitialAds &&
            !isShowingFullScreenAd &&
            !isWaitingForFullScreenLoad
    }

    fun recordAppOpenShown(nowMs: Long = clockMs()) {
        hasRecordedAppOpenThisSession = true
        lastAppOpenShownAtMs = nowMs
        lastFullScreenAdShownAtMs = nowMs
        onAppOpenShown(nowMs)
    }

    fun recordInterstitialShown(nowMs: Long = clockMs()) {
        lastInterstitialShownAtMs = nowMs
        lastAutoRunAdShownAtMs = nowMs
        lastFullScreenAdShownAtMs = nowMs
    }

    fun recordAutoRunAdShown(nowMs: Long = clockMs()) {
        lastAutoRunAdShownAtMs = nowMs
        lastFullScreenAdShownAtMs = nowMs
    }

    fun recordRewardedShown(nowMs: Long = clockMs()) {
        lastFullScreenAdShownAtMs = nowMs
    }

    fun recordRewardedInterstitialShown(nowMs: Long = clockMs()) {
        lastFullScreenAdShownAtMs = nowMs
    }

    companion object {
        const val INTERSTITIAL_COOLDOWN_MS = 120_000L
        const val AUTO_RUN_AD_COOLDOWN_MS = 120_000L
        const val APP_OPEN_COOLDOWN_MS = 10_800_000L
        const val APP_OPEN_POST_FULLSCREEN_GAP_MS = 180_000L
        const val APP_OPEN_SUPPRESS_TTL_MS = 300_000L
        const val MIN_BACKGROUND_MS_FOR_APP_OPEN = 30_000L
        const val COLD_START_APP_OPEN_WINDOW_MS = 7_000L
        const val MIN_ELAPSED_FOR_POST_RUN_AD_MS = 1_000L
        const val FOCUS_WINDOW_MINUTES = 15
    }
}
