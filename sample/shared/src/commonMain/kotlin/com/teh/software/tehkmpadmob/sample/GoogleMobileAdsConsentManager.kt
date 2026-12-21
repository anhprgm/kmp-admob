package com.teh.software.tehkmpadmob.sample

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.RequestConfiguration
import com.teh.software.tehkmpadmob.consent.ConsentDebugSettings
import com.teh.software.tehkmpadmob.consent.ConsentRequestParameters
import com.teh.software.tehkmpadmob.consent.DebugGeography
import com.teh.software.tehkmpadmob.consent.FormError
import com.teh.software.tehkmpadmob.consent.PrivacyOptionsRequirementStatus
import com.teh.software.tehkmpadmob.gatherConsent
import com.teh.software.tehkmpadmob.showPrivacyOptionsForm

/**
 * Like `GoogleMobileAdsConsentManager` in the Google examples (Android + iOS), written with the library common API:
 * consent (UMP) → initialize the SDK once → load app open.
 */
internal object GoogleMobileAdsConsentManager {

    /** Incremented whenever the consent / init state changes, so the UI re-reads it. */
    var version by mutableIntStateOf(0)
        private set

    /** Test only. The Google example keeps a commented-out `setDebugGeography(EEA)` line. */
    var debugGeography by mutableStateOf(DebugGeography.DISABLED)

    var isMobileAdsInitialized by mutableStateOf(false)
        private set

    private var isMobileAdsInitializeCalled = false

    val canRequestAds: Boolean get() = AdMob.consent.canRequestAds

    val isPrivacyOptionsRequired: Boolean
        get() = AdMob.consent.privacyOptionsRequirementStatus == PrivacyOptionsRequirementStatus.REQUIRED

    fun requestParameters(): ConsentRequestParameters {
        val debug = if (debugGeography == DebugGeography.DISABLED && SampleConfig.TEST_DEVICE_HASHED_IDS.isEmpty()) {
            null
        } else {
            ConsentDebugSettings(debugGeography, SampleConfig.TEST_DEVICE_HASHED_IDS)
        }
        return ConsentRequestParameters(debugSettings = debug)
    }

    /** `requestConsentInfoUpdate` then `loadAndShowConsentFormIfRequired`. Returns the first error, `null` if none. */
    suspend fun gatherConsent(): FormError? {
        val error = AdMob.consent.gatherConsent(requestParameters())
        if (error != null) logDebug("Consent error ${error.errorCode} (${error.reason}): ${error.message}")
        notifyChanged()
        return error
    }

    suspend fun showPrivacyOptionsForm(): FormError? =
        AdMob.consent.showPrivacyOptionsForm().also { notifyChanged() }

    /** Initializes the SDK once, only when consent allows it (like `initializeMobileAdsSdk()` / `startGoogleMobileAdsSDK()`). */
    fun startGoogleMobileAdsSdk() {
        if (!canRequestAds || isMobileAdsInitializeCalled) return
        isMobileAdsInitializeCalled = true

        // Call before initialize(): the library puts it into InitializationConfig.
        AdMob.requestConfiguration = RequestConfiguration(testDeviceIds = SampleConfig.TEST_DEVICE_HASHED_IDS)
        AdMob.initialize { status ->
            isMobileAdsInitialized = true
            logDebug("SDK ${AdMob.sdkVersion} initialized, ${status.adapterStatusMap.size} adapters")
            notifyChanged()
        }
        // Loads requested before init finishes are kept by the library and run automatically once the SDK is up.
        AppOpenAdManager.loadAd()
    }

    fun notifyChanged() {
        version++
    }
}
