package com.teh.software.tehkmpadmob.sample

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.teh.software.tehkmpadmob.AdError
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.ResponseInfo
import com.teh.software.tehkmpadmob.fullscreen.RewardedInterstitialAd
import com.teh.software.tehkmpadmob.preload.BufferedAdPreloader
import com.teh.software.tehkmpadmob.preload.PreloadCallback
import com.teh.software.tehkmpadmob.preload.PreloadConfiguration

/**
 * Shared preloads for the Interstitial / Rewarded / Rewarded interstitial / Preloading screens,
 * preloadId = the ad unit id, as in the Google examples.
 *
 * App open, interstitial, rewarded: the SDK preloader (`AdMob.*Preloader`, beta).
 * Rewarded interstitial: the library does not wrap an SDK preloader for this format, so it uses [BufferedAdPreloader].
 */
internal object Preloads {

    /** Incremented whenever the number of available ads may have changed, so the UI re-reads it. */
    var version by mutableIntStateOf(0)
        private set

    val rewardedInterstitial = BufferedAdPreloader<RewardedInterstitialAd>(
        loadAd = { adUnitId, request, callback -> AdMob.loadRewardedInterstitialAd(adUnitId, request, callback) },
    )

    fun startAppOpen() =
        AdMob.appOpenPreloader.start(testAdUnits.appOpen, PreloadConfiguration(testAdUnits.appOpen), callback("App open"))

    fun startInterstitial() =
        AdMob.interstitialPreloader.start(testAdUnits.interstitial, PreloadConfiguration(testAdUnits.interstitial), callback("Interstitial"))

    fun startRewarded() =
        AdMob.rewardedPreloader.start(testAdUnits.rewarded, PreloadConfiguration(testAdUnits.rewarded), callback("Rewarded"))

    fun startRewardedInterstitial() =
        rewardedInterstitial.start(
            testAdUnits.rewardedInterstitial,
            PreloadConfiguration(testAdUnits.rewardedInterstitial),
            callback("Rewarded interstitial"),
        )

    fun changed() {
        version++
    }

    private fun callback(name: String) = object : PreloadCallback() {
        override fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo?) {
            Toaster.show("$name ad preloaded.")
            changed()
        }

        override fun onAdsExhausted(preloadId: String) {
            Toaster.show("$name ads exhausted.")
            changed()
        }

        override fun onAdFailedToPreload(preloadId: String, error: AdError) {
            logDebug("$name preload error: $error")
            changed()
        }
    }
}
