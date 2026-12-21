package com.teh.software.tehkmpadmob.nativead

import com.teh.software.tehkmpadmob.AdListener
import com.teh.software.tehkmpadmob.AdRequest

/**
 * Listener for [NativeAdLoader]: receives the loaded ad plus click/impression/etc. events.
 *
 * Android: `NativeAdLoaderCallback` + `NativeAdEventCallback`
 * | iOS: `GADNativeAdLoaderDelegate` + `GADNativeAdDelegate` (the platform layer routes each ad's events here)
 */
abstract class NativeAdListener : AdListener() {
    /** Called once for each loaded ad. Android: `onNativeAdLoaded()` | iOS: `adLoader(_:didReceive:)` */
    abstract fun onNativeAdLoaded(nativeAd: NativeAd)

    /** The whole request has finished (including multi-ad loadAds). Android: `onAdLoadingCompleted()` for multi-ad loads; for a single-ad load, right after the result | iOS: `adLoaderDidFinishLoading` */
    open fun onLoadingFinished() {}
}

/**
 * Loader used to request native ads; reusable.
 *
 * Created with [com.teh.software.tehkmpadmob.AdMobSdk.createNativeAdLoader].
 * Android: `NativeAdLoader` | iOS: `GADAdLoader`
 */
interface NativeAdLoader {
    val adUnitId: String

    val options: NativeAdOptions

    /** Android: tracked internally | iOS: `isLoading` */
    val isLoading: Boolean

    /** Loads one ad (mediation supported). Android: `NativeAdLoader.load(request, callback)` | iOS: `load(request)` */
    fun loadAd(request: AdRequest = AdRequest())

    /**
     * Loads multiple ads in one request (up to 5, AdMob source only, no mediation).
     * Android: `NativeAdLoader.load(request, maxNumberOfAds, callback)` | iOS: `GADMultipleAdsAdLoaderOptions.numberOfAds`
     */
    fun loadAds(request: AdRequest = AdRequest(), maxNumberOfAds: Int)
}
