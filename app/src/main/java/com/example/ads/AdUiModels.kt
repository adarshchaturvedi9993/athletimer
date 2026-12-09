package com.example.ads

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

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
    val nativeStatus: AdLoadStatus = AdLoadStatus.IDLE,
    val lastAdError: String? = null,
    val isFocusModeActive: Boolean = false,
    val remainingFocusMinutes: Int = 0,
    val proInsightsUnlocked: Boolean = false,
    val shareAndExportUnlocked: Boolean = false,
    val canRequestAds: Boolean = false,
    val isPrivacyOptionsRequired: Boolean = false
)

private data class AdsMetaFlags(
    val isFocusModeActive: Boolean,
    val remainingFocusMinutes: Int,
    val proInsightsUnlocked: Boolean,
    val shareAndExportUnlocked: Boolean,
    val lastAdError: String?
)

internal fun buildAdsUiStateFlow(
    scope: CoroutineScope,
    isSdkInitialized: StateFlow<Boolean>,
    isNetworkConnected: StateFlow<Boolean>,
    appOpenStatus: StateFlow<AdLoadStatus>,
    interstitialStatus: StateFlow<AdLoadStatus>,
    rewardedStatus: StateFlow<AdLoadStatus>,
    rewardedInterstitialStatus: StateFlow<AdLoadStatus>,
    nativeStatus: StateFlow<AdLoadStatus>,
    isFocusModeActive: StateFlow<Boolean>,
    focusModeUntilMs: StateFlow<Long>,
    proInsightsUnlocked: StateFlow<Boolean>,
    shareAndExportUnlocked: StateFlow<Boolean>,
    lastAdError: StateFlow<String?>,
    canRequestAds: StateFlow<Boolean>,
    isPrivacyOptionsRequired: StateFlow<Boolean>
): StateFlow<AdsUiState> {
    val adStatusesFlow = combine(
        appOpenStatus,
        interstitialStatus,
        rewardedStatus,
        rewardedInterstitialStatus,
        nativeStatus
    ) { appOpen, interstitial, rewarded, rewardedInter, native ->
        listOf(appOpen, interstitial, rewarded, rewardedInter, native)
    }

    val flagsAndMetaFlow = combine(
        isFocusModeActive,
        focusModeUntilMs,
        proInsightsUnlocked,
        shareAndExportUnlocked,
        lastAdError
    ) { focusActive, focusUntil, proUnlocked, shareUnlocked, lastError ->
        val remainingMins = if (focusActive) {
            val diff = focusUntil - System.currentTimeMillis()
            if (diff <= 0L) 0 else ((diff + 59_999L) / 60_000L).toInt()
        } else {
            0
        }
        AdsMetaFlags(focusActive, remainingMins, proUnlocked, shareUnlocked, lastError)
    }

    val consentFlow = combine(canRequestAds, isPrivacyOptionsRequired) { canRequest, privacyRequired ->
        canRequest to privacyRequired
    }

    return combine(
        isSdkInitialized,
        isNetworkConnected,
        adStatusesFlow,
        flagsAndMetaFlow,
        consentFlow
    ) { sdkReady, netConnected, statuses, meta, consentPair ->
        AdsUiState(
            isSdkInitialized = sdkReady,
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
            shareAndExportUnlocked = meta.shareAndExportUnlocked,
            canRequestAds = consentPair.first,
            isPrivacyOptionsRequired = consentPair.second
        )
    }.stateIn(scope, SharingStarted.Eagerly, AdsUiState())
}
