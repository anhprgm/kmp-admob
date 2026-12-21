package com.teh.software.tehkmpadmob

/**
 * Load callback for full-screen ads (interstitial, rewarded, app open, etc.).
 *
 * Android: `AdLoadCallback<T>` | iOS: `completionHandler(ad, error)`
 */
abstract class AdLoadCallback<in T> {
    abstract fun onAdLoaded(ad: T)
    abstract fun onAdFailedToLoad(error: LoadAdError)
}

/**
 * Lifecycle events for banner and native ads.
 *
 * Android: `BannerAdEventCallback` + `BannerAdRefreshCallback` / `NativeAdEventCallback`
 * | iOS: `GADBannerViewDelegate` / `GADAdLoaderDelegate` + `GADNativeAdDelegate`
 */
abstract class AdListener {
    /** Android: `AdLoadCallback.onAdLoaded()`, `onAdRefreshed()` | iOS: `bannerViewDidReceiveAd(_:)` */
    open fun onAdLoaded() {}

    /** Android: `AdLoadCallback.onAdFailedToLoad()`, `onAdFailedToRefresh()` | iOS: `bannerView(_:didFailToReceiveAdWithError:)`, `adLoader(_:didFailToReceiveAdWithError:)` */
    open fun onAdFailedToLoad(error: LoadAdError) {}

    /** Android: `onAdImpression()` | iOS: `bannerViewDidRecordImpression`, `nativeAdDidRecordImpression` */
    open fun onAdImpression() {}

    /** Android: `onAdClicked()` | iOS: `bannerViewDidRecordClick`, `nativeAdDidRecordClick` */
    open fun onAdClicked() {}

    /** The ad opened an overlay/screen inside the app (not called when the click opens another app directly). Android: `onAdShowedFullScreenContent()` | iOS: `bannerViewWillPresentScreen`, `nativeAdWillPresentScreen` */
    open fun onAdOpened() {}

    /** Overlay closed. Android: `onAdDismissedFullScreenContent()` | iOS: `bannerViewDidDismissScreen`, `nativeAdDidDismissScreen` */
    open fun onAdClosed() {}

    /** Click by swipe gesture (native custom click gesture). Android: `onAdSwipeGestureClicked()` | iOS: `nativeAdDidRecordSwipeGestureClick` */
    open fun onAdSwipeGestureClicked() {}
}
