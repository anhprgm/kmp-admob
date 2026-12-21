package com.teh.software.tehkmpadmob.platform

import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdPreloader
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdPreloader
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdPreloader
import com.teh.software.tehkmpadmob.AdError
import com.teh.software.tehkmpadmob.AdMobAndroid
import com.teh.software.tehkmpadmob.fullscreen.AppOpenAd
import com.teh.software.tehkmpadmob.fullscreen.FullScreenAd
import com.teh.software.tehkmpadmob.fullscreen.InterstitialAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedAd
import com.teh.software.tehkmpadmob.preload.AdPreloader
import com.teh.software.tehkmpadmob.preload.PreloadCallback
import com.teh.software.tehkmpadmob.preload.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.AdPreloader as GmaAdPreloader
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError as GmaLoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback as GmaPreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration as GmaPreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo as GmaResponseInfo

/**
 * Wraps the SDK preloaders (InterstitialAdPreloader, RewardedAdPreloader, AppOpenAdPreloader).
 *
 * A preloader started before the SDK is initialized never gets an ad and reports no error (measured), so start
 * goes through [AdMobInitGate]. Buffer queries return "none" while the SDK is not initialized.
 */
internal class AndroidAdPreloader<T : FullScreenAd, N : Any>(
    private val preloader: GmaAdPreloader<N>,
    private val wrap: (N) -> T,
) : AdPreloader<T> {

    private val configurations = mutableMapOf<String, PreloadConfiguration>()

    override fun start(preloadId: String, configuration: PreloadConfiguration, callback: PreloadCallback?): Boolean {
        if (preloadId in configurations) return false
        configurations[preloadId] = configuration

        fun fail(error: AdError) {
            configurations.remove(preloadId)
            callback?.onAdFailedToPreload(preloadId, error)
        }
        AdMobInitGate.afterInit(onError = { fail(it.toAdError()) }) {
            // destroy() dropped this request while waiting for init.
            if (configurations[preloadId] !== configuration) return@afterInit
            val request = configuration.request.toNative(configuration.adUnitId)
            val gmaConfiguration = configuration.bufferSize
                ?.let { GmaPreloadConfiguration(request, it) }
                ?: GmaPreloadConfiguration(request)
            if (!preloader.start(preloadId, gmaConfiguration, callback.toNative())) fail(preloadRejectedError())
        }
        return preloadId in configurations
    }

    override fun isAdAvailable(preloadId: String): Boolean =
        MobileAds.isInitialized && preloader.isAdAvailable(preloadId)

    override fun getNumAdsAvailable(preloadId: String): Int =
        if (MobileAds.isInitialized) preloader.getNumAdsAvailable(preloadId) else 0

    override fun pollAd(preloadId: String): T? =
        if (MobileAds.isInitialized) preloader.pollAd(preloadId)?.let(wrap) else null

    override fun getConfiguration(preloadId: String): PreloadConfiguration? = configurations[preloadId]

    override fun destroy(preloadId: String): Boolean {
        val known = configurations.remove(preloadId) != null
        return if (MobileAds.isInitialized) preloader.destroy(preloadId) else known
    }

    override fun destroyAll() {
        configurations.clear()
        if (MobileAds.isInitialized) preloader.destroyAll()
    }
}

// Always post rather than run inline: Google forbids calling start() / pollAd() inside the SDK PreloadCallback.
private fun PreloadCallback?.toNative() = object : GmaPreloadCallback {
    override fun onAdPreloaded(preloadId: String, responseInfo: GmaResponseInfo) =
        AdMobAndroid.postCallbackOnMain { this@toNative?.onAdPreloaded(preloadId, responseInfo.toCommon()) }

    override fun onAdsExhausted(preloadId: String) =
        AdMobAndroid.postCallbackOnMain { this@toNative?.onAdsExhausted(preloadId) }

    override fun onAdFailedToPreload(preloadId: String, adError: GmaLoadAdError) =
        AdMobAndroid.postCallbackOnMain { this@toNative?.onAdFailedToPreload(preloadId, adError.toCommon()) }
}

internal fun createInterstitialPreloader(): AdPreloader<InterstitialAd> =
    AndroidAdPreloader(InterstitialAdPreloader, ::AndroidInterstitialAd)

internal fun createRewardedPreloader(): AdPreloader<RewardedAd> =
    AndroidAdPreloader(RewardedAdPreloader, ::AndroidRewardedAd)

internal fun createAppOpenPreloader(): AdPreloader<AppOpenAd> =
    AndroidAdPreloader(AppOpenAdPreloader, ::AndroidAppOpenAd)
