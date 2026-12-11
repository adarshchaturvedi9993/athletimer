package com.luckydev.athletimer.ads

import android.app.Activity
import android.app.Application
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Handles Google User Messaging Platform (UMP) consent updates, consent forms,
 * and EEA/UK privacy options form state.
 */
internal class AdConsentController(
    private val application: Application,
    private val onError: (String?) -> Unit,
    private val onActivitySeen: (Activity) -> Unit,
    private val onConsentGranted: (shouldPreloadIfReady: Boolean) -> Unit,
    private val onConsentRevoked: () -> Unit
) {
    private var consentInformation: ConsentInformation? = null

    @Volatile
    private var canRequestAds = false

    @Volatile
    var isConsentFlowInProgress: Boolean = false
        private set

    @Volatile
    var hasCompletedConsentCheck: Boolean = false
        private set

    @Volatile
    var lastConsentUpdateSucceeded: Boolean = false
        private set

    private val _canRequestAdsFlow = MutableStateFlow(false)
    val canRequestAdsFlow: StateFlow<Boolean> = _canRequestAdsFlow.asStateFlow()

    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()

    fun initializeConsentInfo() {
        consentInformation = try {
            UserMessagingPlatform.getConsentInformation(application)
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Failed to get ConsentInformation on init", t)
            null
        }
        consentInformation?.let { info ->
            try {
                _isPrivacyOptionsRequired.value =
                    info.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
            } catch (t: Throwable) {
                AthletimerLog.w(TAG, "Failed to read privacyOptionsRequirementStatus on init", t)
            }
        }
    }

    fun requestConsentAndInitializeAds(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (isConsentFlowInProgress) return

        onActivitySeen(activity)
        val info = consentInformation ?: try {
            UserMessagingPlatform.getConsentInformation(application).also {
                consentInformation = it
            }
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Failed to get ConsentInformation before consent update", t)
            null
        }
        if (info == null) {
            hasCompletedConsentCheck = true
            canRequestAds = false
            _canRequestAdsFlow.value = false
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
                            onConsentGranted(false)
                        }
                        return@requestConsentInfoUpdate
                    }
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        isConsentFlowInProgress = false
                        hasCompletedConsentCheck = true
                        if (formError != null) {
                            onError("Consent(${formError.errorCode}): ${formError.message}")
                        }
                        val allowed = syncConsentStatesFromInfo(info)
                        if (allowed) {
                            onConsentGranted(false)
                        } else {
                            onConsentRevoked()
                        }
                    }
                },
                { requestConsentError ->
                    lastConsentUpdateSucceeded = false
                    isConsentFlowInProgress = false
                    hasCompletedConsentCheck = true
                    onError("ConsentUpdate(${requestConsentError.errorCode}): ${requestConsentError.message}")
                    val allowed = syncConsentStatesFromInfo(info)
                    if (allowed) {
                        onConsentGranted(false)
                    } else {
                        onConsentRevoked()
                    }
                }
            )
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Consent info update threw", t)
            lastConsentUpdateSucceeded = false
            isConsentFlowInProgress = false
            hasCompletedConsentCheck = true
            onError(t.message)
            val allowed = syncConsentStatesFromInfo(info)
            if (allowed) {
                onConsentGranted(false)
            } else {
                onConsentRevoked()
            }
        }
    }

    fun showPrivacyOptionsForm(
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
            AthletimerLog.w(TAG, "Failed to get ConsentInformation for privacy form", t)
            null
        }
        isConsentFlowInProgress = true
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                isConsentFlowInProgress = false
                hasCompletedConsentCheck = true
                val allowed = if (info != null) syncConsentStatesFromInfo(info) else false
                if (allowed) {
                    onConsentGranted(true)
                } else {
                    onConsentRevoked()
                }
                onComplete(formError?.message)
            }
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "showPrivacyOptionsForm threw", t)
            isConsentFlowInProgress = false
            onComplete(t.message)
        }
    }

    fun canRequestAdsNow(): Boolean {
        if (!hasCompletedConsentCheck || isConsentFlowInProgress) return false
        val infoAllowed = try {
            consentInformation?.canRequestAds() ?: false
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Failed checking consentInformation.canRequestAds()", t)
            false
        }
        if (canRequestAds != infoAllowed) {
            canRequestAds = infoAllowed
            _canRequestAdsFlow.value = infoAllowed
        }
        return infoAllowed
    }

    private fun syncConsentStatesFromInfo(info: ConsentInformation): Boolean {
        val allowed = try {
            info.canRequestAds()
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Failed reading canRequestAds()", t)
            false
        }
        val privacyRequired = try {
            info.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        } catch (t: Throwable) {
            AthletimerLog.w(TAG, "Failed reading privacyOptionsRequirementStatus", t)
            false
        }
        canRequestAds = allowed
        _canRequestAdsFlow.value = allowed
        _isPrivacyOptionsRequired.value = privacyRequired
        return allowed
    }

    companion object {
        private const val TAG = "AdConsentController"
    }
}
