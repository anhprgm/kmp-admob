package com.teh.software.tehkmpadmob

/**
 * Parameters for a single ad request.
 *
 * Android: `com.google.android.libraries.ads.mobile.sdk.common.AdRequest` (banner: `BannerAdRequest`, native: `NativeAdRequest`) | iOS: `GADRequest`
 */
data class AdRequest(
    /** Android: `addKeyword()` | iOS: `keywords` */
    val keywords: Set<String> = emptySet(),

    /** Android: `setContentUrl()` | iOS: `contentURL` */
    val contentUrl: String? = null,

    /** Android: `setNeighboringContentUrls()` | iOS: `neighboringContentURLStrings` */
    val neighboringContentUrls: List<String> = emptyList(),

    /** Android: `setRequestAgent()` | iOS: `requestAgent` */
    val requestAgent: String? = null,

    /**
     * Extras sent to the AdMob adapter, e.g.: `"npa" to "1"`.
     * Android: `setGoogleExtrasBundle(bundle)` | iOS: `GADExtras.additionalParameters`
     *
     * For collapsible banners, prefer the `collapsible` parameter of [com.teh.software.tehkmpadmob.banner.BannerAd.loadAd].
     */
    val extras: Map<String, String> = emptyMap(),

    /** Ad string for bidding. Android: `loadFromAdResponse()`, other request parameters do not apply | iOS: `load(with: adResponseString)` */
    val adString: String? = null,

    /** Placement id for reporting. Android: `setPlacementId()` | iOS: `placementID` */
    val placementId: Long? = null,

    /** No longer supported on either platform: GMA Next-Gen (Android) and iOS both ignore it. */
    val httpTimeoutMillis: Int? = null,
)
