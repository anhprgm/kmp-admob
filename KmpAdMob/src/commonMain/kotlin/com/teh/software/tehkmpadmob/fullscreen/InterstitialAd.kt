package com.teh.software.tehkmpadmob.fullscreen

import com.teh.software.tehkmpadmob.PlatformActivity

/**
 * Interstitial ad.
 *
 * Load: [com.teh.software.tehkmpadmob.AdMobSdk.loadInterstitialAd]
 * Android: `InterstitialAd` | iOS: `GADInterstitialAd`
 */
interface InterstitialAd : FullScreenAd {
    /** Android: `show(activity)` | iOS: `present(from:)` */
    fun show(activity: PlatformActivity? = null)
}
