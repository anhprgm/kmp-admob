package com.teh.software.tehkmpadmob.fullscreen

import com.teh.software.tehkmpadmob.PlatformActivity

/** Reward. Android: `RewardItem` | iOS: `GADAdReward` */
data class RewardItem(
    /** Android: `getAmount()` | iOS: `amount` */
    val amount: Int,
    /** Android: `getType()` | iOS: `type` */
    val type: String,
)

/** Callback when the user becomes eligible for the reward. Android: `OnUserEarnedRewardListener` | iOS: `userDidEarnRewardHandler` */
typealias OnUserEarnedRewardListener = (RewardItem) -> Unit

/**
 * Server-Side Verification (SSV) parameters sent to your server with the reward callback.
 *
 * Android: `ServerSideVerificationOptions` | iOS: `GADServerSideVerificationOptions`
 */
data class ServerSideVerificationOptions(
    /** Android: the `userId` parameter | iOS: `userIdentifier` */
    val userId: String? = null,
    /** Android: the `customData` parameter | iOS: `customRewardString` */
    val customData: String? = null,
)

/** Shared parts of [RewardedAd] and [RewardedInterstitialAd]. */
interface RewardedFullScreenAd : FullScreenAd {
    /** Reward configured in AdMob. Android: `getRewardItem()` | iOS: `adReward` */
    val rewardItem: RewardItem

    /** Android: `setServerSideVerificationOptions()` | iOS: `serverSideVerificationOptions` */
    var serverSideVerificationOptions: ServerSideVerificationOptions?

    /** Metadata from the ad network. Android: `getAdMetadata()` | iOS: `adMetadata` */
    val adMetadata: Map<String, Any?>

    /** Android: `setOnAdMetadataChangedListener()` | iOS: `adMetadataDelegate` */
    var onAdMetadataChanged: (() -> Unit)?

    /**
     * Android: `show(activity, onUserEarnedRewardListener)`
     * | iOS: `present(from:userDidEarnRewardHandler:)`
     */
    fun show(activity: PlatformActivity? = null, onUserEarnedReward: OnUserEarnedRewardListener)
}

/**
 * Rewarded ad.
 *
 * Load: [com.teh.software.tehkmpadmob.AdMobSdk.loadRewardedAd]
 * Android: `RewardedAd` | iOS: `GADRewardedAd`
 */
interface RewardedAd : RewardedFullScreenAd

/**
 * Rewarded interstitial ad (shown at natural transition points, no user opt-in required).
 *
 * Load: [com.teh.software.tehkmpadmob.AdMobSdk.loadRewardedInterstitialAd]
 * Android: `RewardedInterstitialAd` | iOS: `GADRewardedInterstitialAd`
 */
interface RewardedInterstitialAd : RewardedFullScreenAd
