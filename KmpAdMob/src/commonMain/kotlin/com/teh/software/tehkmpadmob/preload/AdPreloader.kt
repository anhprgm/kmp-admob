package com.teh.software.tehkmpadmob.preload

import com.teh.software.tehkmpadmob.AdError
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.ExperimentalAdMobApi
import com.teh.software.tehkmpadmob.ResponseInfo
import com.teh.software.tehkmpadmob.fullscreen.FullScreenAd

/**
 * Preload configuration for an ad unit.
 *
 * Android: `PreloadConfiguration` | iOS: `GADPreloadConfigurationV2`
 */
data class PreloadConfiguration(
    val adUnitId: String,
    val request: AdRequest = AdRequest(),
    /** Number of ads kept ready in the buffer. `null` = SDK default. */
    val bufferSize: Int? = null,
)

/** Android: `PreloadCallback` | iOS: `GADPreloadDelegate` */
abstract class PreloadCallback {
    /** Another ad is ready. Android: `onAdPreloaded()` | iOS: `adAvailable(forPreloadID:responseInfo:)` */
    open fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo?) {}

    /** The buffer has run out of ads. Android: `onAdsExhausted()` | iOS: `adsExhausted(forPreloadID:)` */
    open fun onAdsExhausted(preloadId: String) {}

    /** Android: `onAdFailedToPreload()` | iOS: `adFailedToPreload(forPreloadID:error:)` */
    open fun onAdFailedToPreload(preloadId: String, error: AdError) {}
}

/**
 * Google's (beta) Preload API: the SDK loads and keeps ads ready, and refills automatically when an ad is taken.
 *
 * Android: `InterstitialAdPreloader` / `RewardedAdPreloader` / `AppOpenAdPreloader`
 * | iOS: `GADInterstitialAdPreloader` / `GADRewardedAdPreloader` / `GADAppOpenAdPreloader`
 */
@ExperimentalAdMobApi
interface AdPreloader<out T : FullScreenAd> {
    /** Starts preloading. Returns `false` if the preloadId already exists. Android: `start()` | iOS: `preload(forPreloadID:configuration:delegate:)` */
    fun start(preloadId: String, configuration: PreloadConfiguration, callback: PreloadCallback? = null): Boolean

    /** Android: `isAdAvailable()` | iOS: `isAdAvailable(withPreloadID:)` */
    fun isAdAvailable(preloadId: String): Boolean

    /** Android: `getNumAdsAvailable()` | iOS: `numberOfAdsAvailable(withPreloadID:)` */
    fun getNumAdsAvailable(preloadId: String): Int

    /** Takes one ad out of the buffer (`null` if empty). Android: `pollAd()` | iOS: `ad(withPreloadID:)` */
    fun pollAd(preloadId: String): T?

    /** Both platforms: stored by the library */
    fun getConfiguration(preloadId: String): PreloadConfiguration?

    /** Android: `destroy()` | iOS: `stopPreloadingAndRemoveAds(forPreloadID:)` */
    fun destroy(preloadId: String): Boolean

    /** Android: `destroyAll()` | iOS: `stopPreloadingAndRemoveAds(forPreloadID:)` for each preloadId started here */
    fun destroyAll()
}
