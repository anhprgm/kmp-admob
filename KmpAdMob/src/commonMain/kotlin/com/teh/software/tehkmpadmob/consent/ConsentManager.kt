package com.teh.software.tehkmpadmob.consent

import com.teh.software.tehkmpadmob.PlatformActivity

/**
 * Google User Messaging Platform (UMP): consent GDPR / US state privacy.
 *
 * Recommended flow (already bundled in `gatherConsent()`):
 * 1. [requestConsentInfoUpdate] on every app launch
 * 2. [loadAndShowConsentFormIfRequired]
 * 3. If [canRequestAds] → `AdMob.initialize()`, then load ads
 * 4. If [privacyOptionsRequirementStatus] = REQUIRED → show a "Privacy settings" button that calls [showPrivacyOptionsForm]
 *
 * Android: `ConsentInformation` + `UserMessagingPlatform` | iOS: `UMPConsentInformation` + `UMPConsentForm`
 */
interface ConsentManager {
    /** Android: `getConsentStatus()` | iOS: `consentStatus` */
    val consentStatus: ConsentStatus

    /** Whether ads may be requested. Android: `canRequestAds()` | iOS: `canRequestAds` */
    val canRequestAds: Boolean

    /** Android: `isConsentFormAvailable()` | iOS: `formStatus == .available` */
    val isConsentFormAvailable: Boolean

    /** Android: `getPrivacyOptionsRequirementStatus()` | iOS: `privacyOptionsRequirementStatus` */
    val privacyOptionsRequirementStatus: PrivacyOptionsRequirementStatus

    /**
     * Updates the consent state. Call on every app launch.
     * Android: `requestConsentInfoUpdate(activity, params, onSuccess, onFailure)`
     * | iOS: `requestConsentInfoUpdate(with:completionHandler:)`
     */
    fun requestConsentInfoUpdate(
        parameters: ConsentRequestParameters = ConsentRequestParameters(),
        activity: PlatformActivity? = null,
        onSuccess: () -> Unit,
        onFailure: (FormError) -> Unit,
    )

    /**
     * Loads and shows the consent form if required. `onDismissed(null)` = success, or no form needed.
     * Android: `UserMessagingPlatform.loadAndShowConsentFormIfRequired()`
     * | iOS: `UMPConsentForm.loadAndPresentIfRequired(from:completionHandler:)`
     */
    fun loadAndShowConsentFormIfRequired(
        activity: PlatformActivity? = null,
        onDismissed: (FormError?) -> Unit,
    )

    /**
     * Opens the "Privacy options" form so the user can change their choice.
     * Android: `UserMessagingPlatform.showPrivacyOptionsForm()`
     * | iOS: `UMPConsentForm.presentPrivacyOptionsForm(from:completionHandler:)`
     */
    fun showPrivacyOptionsForm(
        activity: PlatformActivity? = null,
        onDismissed: (FormError?) -> Unit,
    )

    /**
     * Loads a form to show later (when not using [loadAndShowConsentFormIfRequired]).
     * Android: `UserMessagingPlatform.loadConsentForm()` | iOS: `UMPConsentForm.load(completionHandler:)`
     */
    fun loadConsentForm(
        onLoaded: (ConsentForm) -> Unit,
        onFailure: (FormError) -> Unit,
    )

    /** Clears the consent state (testing only). Android: `reset()` | iOS: `reset()` */
    fun reset()
}

/** Android: `ConsentForm` | iOS: `UMPConsentForm` */
interface ConsentForm {
    /** Android: `show(activity, listener)` | iOS: `present(from:completionHandler:)` */
    fun show(activity: PlatformActivity? = null, onDismissed: (FormError?) -> Unit)
}
