package com.teh.software.tehkmpadmob.platform

import android.app.Activity
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAdEventCallback
import com.teh.software.tehkmpadmob.AdMobAndroid
import com.teh.software.tehkmpadmob.OnPaidEventListener
import com.teh.software.tehkmpadmob.PlatformActivity
import com.teh.software.tehkmpadmob.ResponseInfo
import com.teh.software.tehkmpadmob.fullscreen.AppOpenAd
import com.teh.software.tehkmpadmob.fullscreen.FullScreenAd
import com.teh.software.tehkmpadmob.fullscreen.FullScreenContentCallback
import com.teh.software.tehkmpadmob.fullscreen.InterstitialAd
import com.teh.software.tehkmpadmob.fullscreen.OnUserEarnedRewardListener
import com.teh.software.tehkmpadmob.fullscreen.RewardItem
import com.teh.software.tehkmpadmob.fullscreen.RewardedAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedInterstitialAd
import com.teh.software.tehkmpadmob.fullscreen.ServerSideVerificationOptions
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd as GmaAppOpenAd
import com.google.android.libraries.ads.mobile.sdk.common.Ad as GmaAd
import com.google.android.libraries.ads.mobile.sdk.common.AdValue as GmaAdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError as GmaFullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd as GmaInterstitialAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd as GmaRewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAd as GmaRewardedInterstitialAd

/** Shared part of the full-screen wrappers: maps native callbacks to the common callbacks and tracks the shown state. */
internal abstract class AndroidFullScreenAd(private val ad: GmaAd) : FullScreenAd {
    final override var fullScreenContentCallback: FullScreenContentCallback? = null
    final override var onPaidEventListener: OnPaidEventListener? = null
    final override var immersiveMode: Boolean = false
        set(value) {
            field = value
            applyImmersiveMode(value)
        }

    final override val adUnitId: String get() = ad.adUnitId
    final override val responseInfo: ResponseInfo get() = ad.getResponseInfo().toCommon()
    final override var placementId: Long
        get() = ad.placementId
        set(value) { ad.placementId = value }

    private var shown = false

    protected abstract fun applyImmersiveMode(enabled: Boolean)

    protected open fun onMetadataChanged() = Unit

    /**
     * Next-Gen `adEventCallback` is ONE property (a second assignment replaces the first) and carries both display events and revenue,
     * so each ad assigns exactly this one object, once. The SDK calls from outside the main thread.
     */
    protected val eventCallback = EventCallback()

    inner class EventCallback :
        InterstitialAdEventCallback,
        AppOpenAdEventCallback,
        RewardedAdEventCallback,
        RewardedInterstitialAdEventCallback {

        override fun onAdShowedFullScreenContent() = AdMobAndroid.callbackOnMain {
            fullScreenContentCallback?.onAdShowedFullScreenContent()
        }

        override fun onAdFailedToShowFullScreenContent(fullScreenContentError: GmaFullScreenContentError) =
            AdMobAndroid.callbackOnMain {
                fullScreenContentCallback?.onAdFailedToShowFullScreenContent(fullScreenContentError.toCommon())
            }

        override fun onAdImpression() = AdMobAndroid.callbackOnMain {
            fullScreenContentCallback?.onAdImpression()
        }

        override fun onAdClicked() = AdMobAndroid.callbackOnMain {
            fullScreenContentCallback?.onAdClicked()
        }

        override fun onAdDismissedFullScreenContent() = AdMobAndroid.callbackOnMain {
            val callback = fullScreenContentCallback
            callback?.onAdWillDismissFullScreenContent()
            callback?.onAdDismissedFullScreenContent()
        }

        override fun onAdPaid(value: GmaAdValue) = AdMobAndroid.callbackOnMain {
            onPaidEventListener?.invoke(value.toCommon())
        }

        override fun onAdMetadataChanged() = AdMobAndroid.callbackOnMain { onMetadataChanged() }
    }

    override fun canShow(activity: PlatformActivity?): Boolean =
        !shown && AdMobAndroid.isAppInForeground && AdMobAndroid.resolveActivity(activity) != null

    /**
     * Finds the Activity, then shows. Reports an error through the callback without calling the SDK, and the ad stays reusable, if:
     * - The app is in the background ([com.teh.software.tehkmpadmob.AdErrorReason.APP_NOT_FOREGROUND]).
     * - There is no Activity ([com.teh.software.tehkmpadmob.AdErrorReason.NO_ACTIVITY]).
     */
    protected fun present(activity: PlatformActivity?, show: (Activity) -> Unit) {
        AdMobAndroid.runOnMain {
            if (!AdMobAndroid.isAppInForeground) {
                fullScreenContentCallback?.onAdFailedToShowFullScreenContent(appNotForegroundError())
                return@runOnMain
            }
            val target = AdMobAndroid.resolveActivity(activity)
            if (target == null) {
                fullScreenContentCallback?.onAdFailedToShowFullScreenContent(noActivityError())
                return@runOnMain
            }
            shown = true
            try {
                show(target)
            } catch (t: Throwable) {
                fullScreenContentCallback?.onAdFailedToShowFullScreenContent(t.toAdError())
            }
        }
    }
}

internal class AndroidInterstitialAd(val nativeAd: GmaInterstitialAd) : AndroidFullScreenAd(nativeAd), InterstitialAd {
    init {
        nativeAd.adEventCallback = eventCallback
    }

    override fun applyImmersiveMode(enabled: Boolean) = nativeAd.setImmersiveMode(enabled)

    override fun show(activity: PlatformActivity?) = present(activity) { nativeAd.show(it) }
}

internal class AndroidAppOpenAd(val nativeAd: GmaAppOpenAd) : AndroidFullScreenAd(nativeAd), AppOpenAd {
    init {
        nativeAd.adEventCallback = eventCallback
    }

    override fun applyImmersiveMode(enabled: Boolean) = nativeAd.setImmersiveMode(enabled)

    override fun show(activity: PlatformActivity?) = present(activity) { nativeAd.show(it) }
}

internal class AndroidRewardedAd(val nativeAd: GmaRewardedAd) : AndroidFullScreenAd(nativeAd), RewardedAd {
    override var onAdMetadataChanged: (() -> Unit)? = null

    override var serverSideVerificationOptions: ServerSideVerificationOptions? = null
        set(value) {
            field = value
            if (value != null) nativeAd.setServerSideVerificationOptions(value.toNative())
        }

    init {
        nativeAd.adEventCallback = eventCallback
    }

    override val rewardItem: RewardItem get() = nativeAd.getRewardItem().toCommon()
    override val adMetadata: Map<String, Any?> get() = nativeAd.getAdMetadata().toAnyMap()

    override fun onMetadataChanged() { onAdMetadataChanged?.invoke() }

    override fun applyImmersiveMode(enabled: Boolean) = nativeAd.setImmersiveMode(enabled)

    override fun show(activity: PlatformActivity?, onUserEarnedReward: OnUserEarnedRewardListener) =
        present(activity) { target ->
            nativeAd.show(target) { item ->
                val reward = item.toCommon()
                AdMobAndroid.callbackOnMain { onUserEarnedReward(reward) }
            }
        }
}

internal class AndroidRewardedInterstitialAd(
    val nativeAd: GmaRewardedInterstitialAd,
) : AndroidFullScreenAd(nativeAd), RewardedInterstitialAd {
    override var onAdMetadataChanged: (() -> Unit)? = null

    override var serverSideVerificationOptions: ServerSideVerificationOptions? = null
        set(value) {
            field = value
            if (value != null) nativeAd.setServerSideVerificationOptions(value.toNative())
        }

    init {
        nativeAd.adEventCallback = eventCallback
    }

    override val rewardItem: RewardItem get() = nativeAd.getRewardItem().toCommon()
    override val adMetadata: Map<String, Any?> get() = nativeAd.getAdMetadata().toAnyMap()

    override fun onMetadataChanged() { onAdMetadataChanged?.invoke() }

    override fun applyImmersiveMode(enabled: Boolean) = nativeAd.setImmersiveMode(enabled)

    override fun show(activity: PlatformActivity?, onUserEarnedReward: OnUserEarnedRewardListener) =
        present(activity) { target ->
            nativeAd.show(target) { item ->
                val reward = item.toCommon()
                AdMobAndroid.callbackOnMain { onUserEarnedReward(reward) }
            }
        }
}
