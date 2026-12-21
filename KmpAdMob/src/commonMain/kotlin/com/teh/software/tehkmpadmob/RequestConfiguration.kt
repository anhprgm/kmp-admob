package com.teh.software.tehkmpadmob

/**
 * Global configuration applied to every request.
 *
 * Android: `com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration` | iOS: `GADRequestConfiguration`
 */
data class RequestConfiguration(
    /**
     * List of test device ids.
     * Android: `setTestDeviceIds()` | iOS: `testDeviceIdentifiers` (the simulator is always a test device).
     */
    val testDeviceIds: List<String> = emptyList(),

    /**
     * How to treat users under the age of consent (replaces the two tags below). `null` = unspecified.
     * Android: `setAgeRestrictedTreatment()` | iOS: `ageRestrictedTreatment`
     */
    val ageRestrictedTreatment: AgeRestrictedTreatment? = null,

    /**
     * COPPA. `null` = unspecified. Deprecated on iOS; use [ageRestrictedTreatment].
     * Android: `setTagForChildDirectedTreatment()` | iOS: `tagForChildDirectedTreatment`
     */
    val tagForChildDirectedTreatment: Boolean? = null,

    /**
     * GDPR – users under the age of consent. `null` = unspecified. Deprecated on iOS; use [ageRestrictedTreatment].
     * Android: `setTagForUnderAgeOfConsent()` | iOS: `tagForUnderAgeOfConsent`
     */
    val tagForUnderAgeOfConsent: Boolean? = null,

    /** `null` = unspecified. Android: `setMaxAdContentRating()` | iOS: `maxAdContentRating` */
    val maxAdContentRating: MaxAdContentRating? = null,

    /** `null` = default. Android: `setPublisherPrivacyPersonalizationState()` | iOS: `publisherPrivacyPersonalizationState` */
    val publisherPrivacyPersonalizationState: PublisherPrivacyPersonalizationState? = null,
)

/** Android: `AgeRestrictedTreatment` | iOS: `GADAgeRestrictedTreatment` */
enum class AgeRestrictedTreatment { CHILD, TEEN }

/** Android: `MAX_AD_CONTENT_RATING_*` | iOS: `GADMaxAdContentRating*` */
enum class MaxAdContentRating { G, PG, T, MA }

/** Android: `RequestConfiguration.PublisherPrivacyPersonalizationState` | iOS: `GADPublisherPrivacyPersonalizationState` */
enum class PublisherPrivacyPersonalizationState { ENABLED, DISABLED }
