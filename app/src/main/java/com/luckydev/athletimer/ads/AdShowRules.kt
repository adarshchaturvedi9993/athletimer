package com.luckydev.athletimer.ads

import com.luckydev.athletimer.config.FeatureFlags
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure ad-eligibility, cooldown, Focus Mode, feature-flag, and no-ads-during-a-run show rules.
 */
internal class AdShowRules(
    private val shouldBlockInterruptiveAd: () -> Boolean
) {
    @Volatile
    private var uiSurfaceBlocked = false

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

    fun setUiSurfaceBlocked(blocked: Boolean) {
        uiSurfaceBlocked = blocked
    }

    fun isInterruptiveBlocked(isConsentFlowInProgress: Boolean): Boolean {
        return uiSurfaceBlocked || isConsentFlowInProgress || shouldBlockInterruptiveAd()
    }

    fun isAdFreeFocusActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        val active = _focusModeUntilMs.value > nowMs
        if (_isFocusModeActive.value != active) {
            _isFocusModeActive.value = active
        }
        return active
    }

    fun remainingFocusMinutes(nowMs: Long = System.currentTimeMillis()): Int {
        val diff = _focusModeUntilMs.value - nowMs
        if (diff <= 0L) return 0
        return ((diff + 59_999L) / 60_000L).toInt()
    }

    fun grantFocusWindow(
        minutes: Int = FOCUS_WINDOW_MINUTES,
        nowMs: Long = System.currentTimeMillis()
    ) {
        _focusModeUntilMs.value = nowMs + minutes * 60_000L
        _isFocusModeActive.value = true
    }

    fun resetCooldownsAndFocus() {
        _focusModeUntilMs.value = 0L
        _isFocusModeActive.value = false
        lastAutoRunAdShownAtMs = 0L
        lastInterstitialShownAtMs = 0L
        lastAppOpenShownAtMs = 0L
    }

    fun canShowAppOpen(
        nowMs: Long = System.currentTimeMillis(),
        isShowingFullScreenAd: Boolean,
        isConsentFlowInProgress: Boolean
    ): Boolean {
        if (!FeatureFlags.enableAppOpenAds) return false
        if (isShowingFullScreenAd || isAdFreeFocusActive(nowMs) || isInterruptiveBlocked(isConsentFlowInProgress)) {
            return false
        }
        if (lastAppOpenShownAtMs > 0L && nowMs - lastAppOpenShownAtMs < APP_OPEN_COOLDOWN_MS) {
            return false
        }
        return true
    }

    fun canShowInterstitialAfterRun(
        nowMs: Long = System.currentTimeMillis(),
        isShowingFullScreenAd: Boolean,
        isConsentFlowInProgress: Boolean
    ): Boolean {
        if (!FeatureFlags.enablePostRunInterstitialAds) return false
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
        nowMs: Long = System.currentTimeMillis(),
        isConsentFlowInProgress: Boolean = false
    ): Boolean {
        val anyPostRunFormatEnabled =
            FeatureFlags.enablePostRunInterstitialAds ||
                (FeatureFlags.preferRewardedOnRunCompleted &&
                    (FeatureFlags.enableRewardedAds || FeatureFlags.enableRewardedInterstitialAds))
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
        return FeatureFlags.enableRewardedAds && !isShowingFullScreenAd && !isWaitingForFullScreenLoad
    }

    fun canShowRewardedInterstitial(
        isShowingFullScreenAd: Boolean,
        isWaitingForFullScreenLoad: Boolean
    ): Boolean {
        return FeatureFlags.enableRewardedInterstitialAds &&
            !isShowingFullScreenAd &&
            !isWaitingForFullScreenLoad
    }

    fun recordAppOpenShown(nowMs: Long = System.currentTimeMillis()) {
        lastAppOpenShownAtMs = nowMs
    }

    fun recordInterstitialShown(nowMs: Long = System.currentTimeMillis()) {
        lastInterstitialShownAtMs = nowMs
        lastAutoRunAdShownAtMs = nowMs
    }

    fun recordAutoRunAdShown(nowMs: Long = System.currentTimeMillis()) {
        lastAutoRunAdShownAtMs = nowMs
    }

    companion object {
        const val INTERSTITIAL_COOLDOWN_MS = 120_000L
        const val AUTO_RUN_AD_COOLDOWN_MS = 120_000L
        const val APP_OPEN_COOLDOWN_MS = 180_000L
        const val COLD_START_APP_OPEN_WINDOW_MS = 7_000L
        const val MIN_ELAPSED_FOR_POST_RUN_AD_MS = 5_000L
        const val FOCUS_WINDOW_MINUTES = 15
    }
}
