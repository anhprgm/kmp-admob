package com.teh.software.tehkmpadmob.platform

import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.UserMessagingPlatform
import com.teh.software.tehkmpadmob.AdMobAndroid
import com.teh.software.tehkmpadmob.PlatformActivity
import com.teh.software.tehkmpadmob.consent.ConsentDebugSettings
import com.teh.software.tehkmpadmob.consent.ConsentForm
import com.teh.software.tehkmpadmob.consent.ConsentManager
import com.teh.software.tehkmpadmob.consent.ConsentRequestParameters
import com.teh.software.tehkmpadmob.consent.ConsentStatus
import com.teh.software.tehkmpadmob.consent.DebugGeography
import com.teh.software.tehkmpadmob.consent.FormError
import com.teh.software.tehkmpadmob.consent.FormErrorReason
import com.teh.software.tehkmpadmob.consent.PrivacyOptionsRequirementStatus
import com.google.android.ump.ConsentDebugSettings as UmpConsentDebugSettings
import com.google.android.ump.ConsentForm as UmpConsentForm
import com.google.android.ump.ConsentRequestParameters as UmpConsentRequestParameters
import com.google.android.ump.FormError as UmpFormError

internal class AndroidConsentManager : ConsentManager {

    private val consentInformation: ConsentInformation
        get() = UserMessagingPlatform.getConsentInformation(AdMobAndroid.requireContext())

    override val consentStatus: ConsentStatus
        get() = when (consentInformation.consentStatus) {
            ConsentInformation.ConsentStatus.NOT_REQUIRED -> ConsentStatus.NOT_REQUIRED
            ConsentInformation.ConsentStatus.REQUIRED -> ConsentStatus.REQUIRED
            ConsentInformation.ConsentStatus.OBTAINED -> ConsentStatus.OBTAINED
            else -> ConsentStatus.UNKNOWN
        }

    override val canRequestAds: Boolean get() = consentInformation.canRequestAds()

    override val isConsentFormAvailable: Boolean get() = consentInformation.isConsentFormAvailable

    override val privacyOptionsRequirementStatus: PrivacyOptionsRequirementStatus
        get() = when (consentInformation.privacyOptionsRequirementStatus) {
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED -> PrivacyOptionsRequirementStatus.REQUIRED
            ConsentInformation.PrivacyOptionsRequirementStatus.NOT_REQUIRED -> PrivacyOptionsRequirementStatus.NOT_REQUIRED
            else -> PrivacyOptionsRequirementStatus.UNKNOWN
        }

    override fun requestConsentInfoUpdate(
        parameters: ConsentRequestParameters,
        activity: PlatformActivity?,
        onSuccess: () -> Unit,
        onFailure: (FormError) -> Unit,
    ) = AdMobAndroid.runOnMain {
        val target = AdMobAndroid.resolveActivity(activity) ?: return@runOnMain onFailure(noActivityFormError())
        consentInformation.requestConsentInfoUpdate(
            target,
            parameters.toNative(target),
            { onSuccess() },
            { error -> onFailure(error.toCommon()) },
        )
    }

    override fun loadAndShowConsentFormIfRequired(activity: PlatformActivity?, onDismissed: (FormError?) -> Unit) =
        AdMobAndroid.runOnMain {
            val target = AdMobAndroid.resolveActivity(activity) ?: return@runOnMain onDismissed(noActivityFormError())
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(target) { error -> onDismissed(error?.toCommon()) }
        }

    override fun showPrivacyOptionsForm(activity: PlatformActivity?, onDismissed: (FormError?) -> Unit) =
        AdMobAndroid.runOnMain {
            val target = AdMobAndroid.resolveActivity(activity) ?: return@runOnMain onDismissed(noActivityFormError())
            UserMessagingPlatform.showPrivacyOptionsForm(target) { error -> onDismissed(error?.toCommon()) }
        }

    override fun loadConsentForm(onLoaded: (ConsentForm) -> Unit, onFailure: (FormError) -> Unit) =
        AdMobAndroid.runOnMain {
            UserMessagingPlatform.loadConsentForm(
                AdMobAndroid.requireContext(),
                { form -> onLoaded(AndroidConsentForm(form)) },
                { error -> onFailure(error.toCommon()) },
            )
        }

    override fun reset() = consentInformation.reset()
}

private class AndroidConsentForm(private val form: UmpConsentForm) : ConsentForm {
    override fun show(activity: PlatformActivity?, onDismissed: (FormError?) -> Unit) = AdMobAndroid.runOnMain {
        val target = AdMobAndroid.resolveActivity(activity) ?: return@runOnMain onDismissed(noActivityFormError())
        form.show(target) { error -> onDismissed(error?.toCommon()) }
    }
}

private fun ConsentRequestParameters.toNative(context: Context): UmpConsentRequestParameters =
    UmpConsentRequestParameters.Builder()
        .setTagForUnderAgeOfConsent(tagForUnderAgeOfConsent)
        .apply {
            consentSyncId?.let { setConsentSyncId(it) }
            debugSettings?.let { setConsentDebugSettings(it.toNative(context)) }
        }
        .build()

@Suppress("DEPRECATION")
private fun ConsentDebugSettings.toNative(context: Context): UmpConsentDebugSettings =
    UmpConsentDebugSettings.Builder(context)
        .setDebugGeography(
            when (debugGeography) {
                DebugGeography.DISABLED -> UmpConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_DISABLED
                DebugGeography.EEA -> UmpConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA
                DebugGeography.REGULATED_US_STATE -> UmpConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_REGULATED_US_STATE
                DebugGeography.OTHER -> UmpConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_OTHER
                DebugGeography.NOT_EEA -> UmpConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_NOT_EEA
            },
        )
        .apply { testDeviceHashedIds.forEach { addTestDeviceHashedId(it) } }
        .build()

private fun UmpFormError.toCommon(): FormError = FormError(
    errorCode = errorCode,
    message = message.orEmpty(),
    reason = when (errorCode) {
        UmpFormError.ErrorCode.INTERNAL_ERROR -> FormErrorReason.INTERNAL_ERROR
        UmpFormError.ErrorCode.INTERNET_ERROR -> FormErrorReason.NETWORK_ERROR
        UmpFormError.ErrorCode.INVALID_OPERATION -> FormErrorReason.INVALID_OPERATION
        UmpFormError.ErrorCode.TIME_OUT -> FormErrorReason.TIMEOUT
        else -> FormErrorReason.UNKNOWN
    },
)

private fun noActivityFormError() = FormError(
    errorCode = -1,
    message = "No Activity found to show the consent form",
    reason = FormErrorReason.NO_ACTIVITY,
)
