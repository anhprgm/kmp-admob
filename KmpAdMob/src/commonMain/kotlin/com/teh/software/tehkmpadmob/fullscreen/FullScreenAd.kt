package com.teh.software.tehkmpadmob.fullscreen

import com.teh.software.tehkmpadmob.AdError
import com.teh.software.tehkmpadmob.OnPaidEventListener
import com.teh.software.tehkmpadmob.PlatformActivity
import com.teh.software.tehkmpadmob.ResponseInfo

/**
 * Shared parts of every full-screen ad. Each instance can be shown only ONCE.
 *
 * Android: `InterstitialAd` / `RewardedAd` / `RewardedInterstitialAd` / `AppOpenAd`
 * | iOS: `GADInterstitialAd` / `GADRewardedAd` / `GADRewardedInterstitialAd` / `GADAppOpenAd`
 */
interface FullScreenAd {
    /** Android: `getAdUnitId()` | iOS: `adUnitID` */
    val adUnitId: String

    /** Android: `getResponseInfo()` | iOS: `responseInfo` */
    val responseInfo: ResponseInfo

    /** Android: `adEventCallback` | iOS: `fullScreenContentDelegate` */
    var fullScreenContentCallback: FullScreenContentCallback?

    /** Android: `adEventCallback.onAdPaid()` | iOS: `paidEventHandler` */
    var onPaidEventListener: OnPaidEventListener?

    /** Placement id for placement reporting. Android: `setPlacementId()` | iOS: `placementID` */
    var placementId: Long

    /** Android: `setImmersiveMode()` | iOS: not supported (ignored) */
    var immersiveMode: Boolean

    /**
     * Checks whether the ad can be shown right now (unused, still valid, app in the foreground).
     * Android: checks internal state | iOS: `canPresent(fromRootViewController:)`
     */
    fun canShow(activity: PlatformActivity? = null): Boolean
}

/**
 * Events while a full-screen ad is shown.
 *
 * Android: `AdEventCallback` | iOS: `GADFullScreenContentDelegate`
 */
abstract class FullScreenContentCallback {
    /** Android: `onAdShowedFullScreenContent()` | iOS: `adWillPresentFullScreenContent(_:)` */
    open fun onAdShowedFullScreenContent() {}

    /** Android: `onAdFailedToShowFullScreenContent()` | iOS: `ad(_:didFailToPresentFullScreenContentWithError:)` */
    open fun onAdFailedToShowFullScreenContent(error: AdError) {}

    /** Android: `onAdImpression()` | iOS: `adDidRecordImpression(_:)` */
    open fun onAdImpression() {}

    /** Android: `onAdClicked()` | iOS: `adDidRecordClick(_:)` */
    open fun onAdClicked() {}

    /** Android: — (called right before [onAdDismissedFullScreenContent]) | iOS: `adWillDismissFullScreenContent(_:)` */
    open fun onAdWillDismissFullScreenContent() {}

    /** Android: `onAdDismissedFullScreenContent()` | iOS: `adDidDismissFullScreenContent(_:)` */
    open fun onAdDismissedFullScreenContent() {}
}
