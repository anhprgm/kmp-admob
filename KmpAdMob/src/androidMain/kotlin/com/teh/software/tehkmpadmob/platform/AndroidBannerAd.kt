package com.teh.software.tehkmpadmob.platform

import android.app.Activity
import android.content.Context
import android.os.Build
import android.view.ViewGroup
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRefreshCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.teh.software.tehkmpadmob.AdListener
import com.teh.software.tehkmpadmob.AdMobAndroid
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.LoadAdError
import com.teh.software.tehkmpadmob.OnPaidEventListener
import com.teh.software.tehkmpadmob.ResponseInfo
import com.teh.software.tehkmpadmob.banner.AdSize
import com.teh.software.tehkmpadmob.banner.BannerAd
import com.teh.software.tehkmpadmob.banner.CollapsiblePlacement
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize as GmaAdSize
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd as GmaBannerAd
import com.google.android.libraries.ads.mobile.sdk.common.AdValue as GmaAdValue
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError as GmaLoadAdError

/**
 * Banner on Android. Attach [adView] to a layout (or `AndroidView` in Compose) to display it.
 *
 * On Next-Gen, `AdView` is only a container: ad unit and size live in the request, while events and ad info live on the
 * `BannerAd` returned after the load.
 */
class AndroidBannerAd internal constructor(
    context: Context,
    override val adUnitId: String,
    override val adSize: AdSize,
) : BannerAd {

    /** Google's native view, attached to the UI. */
    val adView: AdView = AdView(context)

    override var adListener: AdListener? = null
    override var onPaidEventListener: OnPaidEventListener? = null

    private val requestedSize: GmaAdSize = adSize.toNative(context)
    private var loadedAd: GmaBannerAd? = null

    /**
     * The load awaiting a result. On reload or `destroy()` the SDK still reports "cancelled" for the old load, even one that already finished:
     * ignore any callback not belonging to this load.
     */
    private var currentLoad: Any? = null

    /** Before load: the size that will be requested (anchored adaptive already has a height). */
    override val loadedSize: AdSize.Fixed?
        get() = (loadedAd?.getAdSize() ?: requestedSize)
            .takeUnless { it.isFluid() }
            ?.let { AdSize.Fixed(it.width, it.height) }

    override val isLoading: Boolean get() = currentLoad != null
    override val isCollapsible: Boolean get() = loadedAd?.isCollapsible() ?: false
    override val responseInfo: ResponseInfo? get() = loadedAd?.getResponseInfo()?.toCommon()

    override var placementId: Long = 0
        get() = loadedAd?.placementId ?: field
        set(value) {
            field = value
            loadedAd?.placementId = value
        }

    override fun loadAd(request: AdRequest, collapsible: CollapsiblePlacement?) = AdMobAndroid.runOnMain {
        val load = Any()
        currentLoad = load
        AdMobInitGate.afterInit(onError = { onFailed(load, it.toAdError()) }) {
            if (currentLoad !== load) return@afterInit
            val callback = object : AdLoadCallback<GmaBannerAd> {
                override fun onAdLoaded(ad: GmaBannerAd) {
                    // Attach right on the SDK thread: AdView is usually already on screen, and waiting for main to attach could miss the impression.
                    listenTo(ad)
                    AdMobAndroid.callbackOnMain { onLoaded(load, ad) }
                }

                override fun onAdFailedToLoad(adError: GmaLoadAdError) =
                    AdMobAndroid.callbackOnMain { onFailed(load, adError.toCommon()) }
            }
            val adString = request.adString
            if (adString != null) {
                adView.loadFromAdResponse(adString, callback)
            } else {
                val placement = request.placementId ?: placementId.takeIf { it != 0L }
                adView.loadAd(
                    request.copy(placementId = placement).toNativeBanner(adUnitId, requestedSize, collapsible),
                    callback,
                )
            }
        }
    }

    private fun onLoaded(load: Any, ad: GmaBannerAd) {
        if (currentLoad !== load) {
            ad.destroy()
            return
        }
        currentLoad = null
        // AdView only removes the old ad from the screen on reload, it does not destroy it.
        val replaced = loadedAd
        loadedAd = ad
        replaced?.destroy()
        adListener?.onAdLoaded()
    }

    private fun onFailed(load: Any, error: LoadAdError) {
        if (currentLoad !== load) return
        currentLoad = null
        adListener?.onAdFailedToLoad(error)
    }

    private fun listenTo(ad: GmaBannerAd) {
        // A single object for all events: adEventCallback is a property, a second assignment replaces the first.
        ad.adEventCallback = object : BannerAdEventCallback {
            override fun onAdImpression() = AdMobAndroid.callbackOnMain { adListener?.onAdImpression() }
            override fun onAdClicked() = AdMobAndroid.callbackOnMain { adListener?.onAdClicked() }
            override fun onAdShowedFullScreenContent() = AdMobAndroid.callbackOnMain { adListener?.onAdOpened() }
            override fun onAdDismissedFullScreenContent() = AdMobAndroid.callbackOnMain { adListener?.onAdClosed() }
            override fun onAdPaid(value: GmaAdValue) =
                AdMobAndroid.callbackOnMain { onPaidEventListener?.invoke(value.toCommon()) }
        }
        // Auto refresh (configured in AdMob): the old SDK and iOS both report it as a load.
        ad.bannerAdRefreshCallback = object : BannerAdRefreshCallback {
            override fun onAdRefreshed() =
                AdMobAndroid.callbackOnMain { if (loadedAd === ad) adListener?.onAdLoaded() }

            // Reloading or destroying the ad also makes the SDK report "refresh failed" for the old ad: not an error, ignore it.
            override fun onAdFailedToRefresh(adError: GmaLoadAdError) = AdMobAndroid.callbackOnMain {
                if (loadedAd === ad && !isLoading) adListener?.onAdFailedToLoad(adError.toCommon())
            }
        }
    }

    /** Next-Gen tracks the screen lifecycle itself, there is no `AdView.pause()` / `resume()` anymore. */
    override fun pause() = Unit

    override fun resume() = Unit

    override fun destroy() {
        currentLoad = null
        loadedAd = null
        (adView.parent as? ViewGroup)?.removeView(adView)
        adView.destroy()
    }
}

/** Native view of the banner on Android. */
val BannerAd.adView: AdView get() = (this as AndroidBannerAd).adView

// The "non-large" anchored functions are deprecated but kept so AdSize.AnchoredAdaptive(large = false) works.
@Suppress("DEPRECATION")
internal fun AdSize.toNative(context: Context): GmaAdSize = when (this) {
    is AdSize.Fixed -> GmaAdSize(width, height)
    AdSize.Fluid -> GmaAdSize.FLUID
    is AdSize.AnchoredAdaptive -> {
        val w = resolveWidthDp(width, context)
        when (orientation) {
            AdSize.Orientation.CURRENT ->
                if (large) GmaAdSize.getLargeAnchoredAdaptiveBannerAdSize(context, w)
                else GmaAdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, w)
            AdSize.Orientation.PORTRAIT ->
                if (large) GmaAdSize.getLargePortraitAnchoredAdaptiveBannerAdSize(context, w)
                else GmaAdSize.getPortraitAnchoredAdaptiveBannerAdSize(context, w)
            AdSize.Orientation.LANDSCAPE ->
                if (large) GmaAdSize.getLargeLandscapeAnchoredAdaptiveBannerAdSize(context, w)
                else GmaAdSize.getLandscapeAnchoredAdaptiveBannerAdSize(context, w)
        }
    }
    is AdSize.InlineAdaptive -> {
        val w = resolveWidthDp(width, context)
        when (orientation) {
            AdSize.Orientation.CURRENT -> GmaAdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context, w)
            AdSize.Orientation.PORTRAIT -> GmaAdSize.getPortraitInlineAdaptiveBannerAdSize(context, w)
            AdSize.Orientation.LANDSCAPE -> GmaAdSize.getLandscapeInlineAdaptiveBannerAdSize(context, w)
        }
    }
    is AdSize.InlineAdaptiveWithMaxHeight ->
        GmaAdSize.getInlineAdaptiveBannerAdSize(resolveWidthDp(width, context), maxHeight)
}

/** `width > 0` is kept as is, otherwise use the window width (dp). */
private fun resolveWidthDp(width: Int, context: Context): Int {
    if (width > 0) return width
    val density = context.resources.displayMetrics.density
    val widthPx = if (context is Activity && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.windowManager.currentWindowMetrics.bounds.width()
    } else {
        context.resources.displayMetrics.widthPixels
    }
    return (widthPx / density).toInt()
}
