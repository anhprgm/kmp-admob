package com.teh.software.tehkmpadmob.banner

import com.teh.software.tehkmpadmob.AdListener
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.OnPaidEventListener
import com.teh.software.tehkmpadmob.ResponseInfo

/** Anchor position of a collapsible banner. Sent through the `collapsible` extra = `top` / `bottom`. */
enum class CollapsiblePlacement(val value: String) {
    TOP("top"),
    BOTTOM("bottom"),
}

/**
 * Controller for a single banner.
 *
 * Created with [com.teh.software.tehkmpadmob.AdMobSdk.createBannerAd]. The native view (Android `AdView`, iOS `GADBannerView`)
 * is attached to the UI by the platform / Compose layer.
 *
 * Android: `AdView` + `BannerAd` | iOS: `GADBannerView`
 */
interface BannerAd {
    /** Android: stored by the library | iOS: `adUnitID` */
    val adUnitId: String

    /** The requested size. */
    val adSize: AdSize

    /**
     * Actual size (dp/pt) after resolving the adaptive size or after loading.
     * Android: `BannerAd.getAdSize()` | iOS: `adSize.size`
     */
    val loadedSize: AdSize.Fixed?

    /** Both platforms: tracked internally */
    val isLoading: Boolean

    /** Whether the ad currently shown is collapsible. Android: `isCollapsible()` | iOS: `isCollapsible` */
    val isCollapsible: Boolean

    /** Android: `getResponseInfo()` | iOS: `responseInfo` */
    val responseInfo: ResponseInfo?

    /** Android: `adEventCallback` + `bannerAdRefreshCallback` | iOS: `delegate` */
    var adListener: AdListener?

    /** Android: `adEventCallback.onAdPaid()` | iOS: `paidEventHandler` */
    var onPaidEventListener: OnPaidEventListener?

    /** Android: `setPlacementId()` | iOS: `placementID` */
    var placementId: Long

    /**
     * Loads (or manually refreshes) the banner.
     * Each call reports exactly one result; if called again before the previous load finishes, only the last call reports.
     * Android: `AdView.loadAd(request, callback)` | iOS: `load(request)`
     *
     * @param collapsible non-`null` → requests a collapsible banner (requires [AdSize.AnchoredAdaptive]).
     */
    fun loadAd(request: AdRequest = AdRequest(), collapsible: CollapsiblePlacement? = null)

    /** Not needed on either platform: GMA Next-Gen (Android) and iOS track banner visibility themselves → no-op. */
    fun pause()

    /** No-op, like [pause]. */
    fun resume()

    /** Releases the banner; it cannot be reused. Android: `destroy()` | iOS: `removeFromSuperview()` + nil delegate */
    fun destroy()
}
