package com.luckydev.deltarun.ads

import android.app.Activity
import android.app.Application
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.luckydev.deltarun.util.DeltaRunLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class ConsentStatusSnapshot(
    val canRequestAds: Boolean,
    val isPrivacyOptionsRequired: Boolean
)

internal interface ConsentGateway {
    fun getSnapshot(): ConsentStatusSnapshot?
    fun requestConsentInfoAndForm(
        activity: Activity,
        onUpdateSucceeded: (ConsentStatusSnapshot?) -> Unit,
        onCompleted: (
            updateSucceeded: Boolean,
            errorMessage: String?,
            snapshot: ConsentStatusSnapshot?
        ) -> Unit
    )
    fun showPrivacyOptionsForm(
        activity: Activity,
        onDismissed: (errorMessage: String?, snapshot: ConsentStatusSnapshot?) -> Unit
    )
}

internal class GoogleUmpConsentGateway(
    private val application: Application
) : ConsentGateway {

    private var consentInformation: ConsentInformation? = null

    private fun ensureConsentInfo(): ConsentInformation? {
        return consentInformation ?: try {
            UserMessagingPlatform.getConsentInformation(application).also {
                consentInformation = it
            }
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Failed to get ConsentInformation", t)
            null
        }
    }

    override fun getSnapshot(): ConsentStatusSnapshot? {
        val info = ensureConsentInfo() ?: return null
        return readSnapshot(info)
    }

    override fun requestConsentInfoAndForm(
        activity: Activity,
        onUpdateSucceeded: (ConsentStatusSnapshot?) -> Unit,
        onCompleted: (Boolean, String?, ConsentStatusSnapshot?) -> Unit
    ) {
        val info = ensureConsentInfo()
        if (info == null) {
            onCompleted(false, null, null)
            return
        }
        try {
            val params = ConsentRequestParameters.Builder().build()
            info.requestConsentInfoUpdate(
                activity,
                params,
                {
                    onUpdateSucceeded(readSnapshot(info))
                    if (activity.isFinishing || activity.isDestroyed) {
                        onCompleted(true, null, readSnapshot(info))
                        return@requestConsentInfoUpdate
                    }
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        val msg = formError?.let { "Consent(${it.errorCode}): ${it.message}" }
                        onCompleted(true, msg, readSnapshot(info))
                    }
                },
                { requestConsentError ->
                    val msg = "ConsentUpdate(${requestConsentError.errorCode}): ${requestConsentError.message}"
                    onCompleted(false, msg, readSnapshot(info))
                }
            )
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Consent info update threw", t)
            onCompleted(false, t.message, readSnapshot(info))
        }
    }

    override fun showPrivacyOptionsForm(
        activity: Activity,
        onDismissed: (String?, ConsentStatusSnapshot?) -> Unit
    ) {
        val info = ensureConsentInfo()
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                onDismissed(formError?.message, info?.let(::readSnapshot))
            }
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "showPrivacyOptionsForm threw", t)
            onDismissed(t.message, info?.let(::readSnapshot))
        }
    }

    private fun readSnapshot(info: ConsentInformation): ConsentStatusSnapshot {
        val allowed = try {
            info.canRequestAds()
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Failed reading canRequestAds()", t)
            false
        }
        val privacyRequired = try {
            info.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        } catch (t: Throwable) {
            DeltaRunLog.w(TAG, "Failed reading privacyOptionsRequirementStatus", t)
            false
        }
        return ConsentStatusSnapshot(
            canRequestAds = allowed,
            isPrivacyOptionsRequired = privacyRequired
        )
    }

    companion object {
        private const val TAG = "GoogleUmpConsentGateway"
    }
}

/**
 * Handles Google User Messaging Platform (UMP) consent updates, consent forms,
 * and EEA/UK privacy options form state.
 */
internal class AdConsentController(
    application: Application,
    private val onError: (String?) -> Unit,
    private val onActivitySeen: (Activity) -> Unit,
    private val onConsentGranted: (shouldPreloadIfReady: Boolean) -> Unit,
    private val onConsentRevoked: () -> Unit,
    private val consentGateway: ConsentGateway = GoogleUmpConsentGateway(application)
) {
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

    private val _isConsentFlowInProgressFlow = MutableStateFlow(false)
    val isConsentFlowInProgressFlow: StateFlow<Boolean> = _isConsentFlowInProgressFlow.asStateFlow()

    private val _canRequestAdsFlow = MutableStateFlow(false)
    val canRequestAdsFlow: StateFlow<Boolean> = _canRequestAdsFlow.asStateFlow()

    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()

    private fun setConsentFlowInProgress(inProgress: Boolean) {
        isConsentFlowInProgress = inProgress
        _isConsentFlowInProgressFlow.value = inProgress
    }

    fun initializeConsentInfo() {
        consentGateway.getSnapshot()?.let { snapshot ->
            _isPrivacyOptionsRequired.value = snapshot.isPrivacyOptionsRequired
        }
    }

    fun requestConsentAndInitializeAds(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (isConsentFlowInProgress) return

        onActivitySeen(activity)
        val initialSnapshot = consentGateway.getSnapshot()
        if (initialSnapshot == null) {
            hasCompletedConsentCheck = true
            canRequestAds = false
            _canRequestAdsFlow.value = false
            _isPrivacyOptionsRequired.value = false
            return
        }

        setConsentFlowInProgress(true)
        consentGateway.requestConsentInfoAndForm(
            activity = activity,
            onUpdateSucceeded = { snapshot ->
                lastConsentUpdateSucceeded = true
                syncConsentStatesFromSnapshot(snapshot)
            },
            onCompleted = { updateSucceeded, errorMessage, snapshot ->
                lastConsentUpdateSucceeded = updateSucceeded
                setConsentFlowInProgress(false)
                hasCompletedConsentCheck = true
                if (errorMessage != null) {
                    onError(errorMessage)
                }
                val allowed = syncConsentStatesFromSnapshot(snapshot)
                if (allowed) {
                    onConsentGranted(false)
                } else {
                    onConsentRevoked()
                }
            }
        )
    }

    fun showPrivacyOptionsForm(
        activity: Activity,
        onComplete: (String?) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onComplete(null)
            return
        }
        consentGateway.getSnapshot()
        setConsentFlowInProgress(true)
        consentGateway.showPrivacyOptionsForm(activity) { errorMessage, snapshot ->
            setConsentFlowInProgress(false)
            hasCompletedConsentCheck = true
            val allowed = syncConsentStatesFromSnapshot(snapshot)
            if (allowed) {
                onConsentGranted(true)
            } else {
                onConsentRevoked()
            }
            onComplete(errorMessage)
        }
    }

    fun canRequestAdsNow(): Boolean {
        if (!hasCompletedConsentCheck || isConsentFlowInProgress) return false
        val infoAllowed = consentGateway.getSnapshot()?.canRequestAds ?: false
        if (canRequestAds != infoAllowed) {
            canRequestAds = infoAllowed
            _canRequestAdsFlow.value = infoAllowed
        }
        return infoAllowed
    }

    private fun syncConsentStatesFromSnapshot(snapshot: ConsentStatusSnapshot?): Boolean {
        val allowed = snapshot?.canRequestAds ?: false
        val privacyRequired = snapshot?.isPrivacyOptionsRequired ?: false
        canRequestAds = allowed
        _canRequestAdsFlow.value = allowed
        _isPrivacyOptionsRequired.value = privacyRequired
        return allowed
    }
}
