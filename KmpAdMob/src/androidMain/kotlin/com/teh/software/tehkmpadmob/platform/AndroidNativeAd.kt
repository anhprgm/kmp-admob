package com.teh.software.tehkmpadmob.platform

import android.graphics.drawable.Drawable
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.teh.software.tehkmpadmob.AdListener
import com.teh.software.tehkmpadmob.AdMobAndroid
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.OnPaidEventListener
import com.teh.software.tehkmpadmob.ResponseInfo
import com.teh.software.tehkmpadmob.VideoController
import com.teh.software.tehkmpadmob.VideoLifecycleCallbacks
import com.teh.software.tehkmpadmob.nativead.AdChoicesInfo
import com.teh.software.tehkmpadmob.nativead.AdChoicesPlacement
import com.teh.software.tehkmpadmob.nativead.MediaAspectRatio
import com.teh.software.tehkmpadmob.nativead.MediaContent
import com.teh.software.tehkmpadmob.nativead.MuteThisAdReason
import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdImage
import com.teh.software.tehkmpadmob.nativead.NativeAdListener
import com.teh.software.tehkmpadmob.nativead.NativeAdLoader
import com.teh.software.tehkmpadmob.nativead.NativeAdOptions
import com.teh.software.tehkmpadmob.nativead.SwipeDirection
import com.google.android.libraries.ads.mobile.sdk.common.AdChoicesPlacement as GmaAdChoicesPlacement
import com.google.android.libraries.ads.mobile.sdk.common.AdValue as GmaAdValue
import com.google.android.libraries.ads.mobile.sdk.common.Image as GmaImage
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError as GmaLoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.VideoController as GmaVideoController
import com.google.android.libraries.ads.mobile.sdk.common.VideoOptions as GmaVideoOptions
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaContent as GmaMediaContent
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd as GmaNativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader as GmaNativeAdLoader

/**
 * Native ad on Android. Use [nativeAd] with `NativeAdView.registerNativeAd()` to render.
 *
 * @param listener loader listener: on Next-Gen, click / impression... are reported per ad, not on the loader.
 */
class AndroidNativeAd internal constructor(
    val nativeAd: GmaNativeAd,
    private val listener: AdListener? = null,
) : NativeAd {
    override var onPaidEventListener: OnPaidEventListener? = null
    override var onAdMuted: (() -> Unit)? = null

    init {
        // A single object for all events: adEventCallback is a property, a second assignment replaces the first.
        nativeAd.adEventCallback = object : NativeAdEventCallback {
            override fun onAdImpression() = AdMobAndroid.callbackOnMain { listener?.onAdImpression() }
            override fun onAdClicked() = AdMobAndroid.callbackOnMain { listener?.onAdClicked() }
            override fun onAdShowedFullScreenContent() = AdMobAndroid.callbackOnMain { listener?.onAdOpened() }
            override fun onAdDismissedFullScreenContent() = AdMobAndroid.callbackOnMain { listener?.onAdClosed() }
            override fun onAdSwipeGestureClicked() =
                AdMobAndroid.callbackOnMain { listener?.onAdSwipeGestureClicked() }
            override fun onCustomMuteThisAdReported() = AdMobAndroid.callbackOnMain { onAdMuted?.invoke() }
            override fun onAdPaid(value: GmaAdValue) =
                AdMobAndroid.callbackOnMain { onPaidEventListener?.invoke(value.toCommon()) }
        }
    }

    override val headline: String? get() = nativeAd.headline
    override val body: String? get() = nativeAd.body
    override val callToAction: String? get() = nativeAd.callToAction
    override val advertiser: String? get() = nativeAd.advertiser
    override val store: String? get() = nativeAd.store
    override val price: String? get() = nativeAd.price
    override val starRating: Double? get() = nativeAd.starRating
    // Ad content does not change after load: create the wrapper once so identity is stable (usable as a key).
    override val icon: NativeAdImage? by lazy { nativeAd.icon?.let(::AndroidNativeAdImage) }
    /** Next-Gen returns only one image. */
    override val images: List<NativeAdImage> by lazy { listOfNotNull(nativeAd.image?.let(::AndroidNativeAdImage)) }
    override val mediaContent: MediaContent? by lazy { AndroidMediaContent(nativeAd.mediaContent) }
    override val adChoicesInfo: AdChoicesInfo?
        get() = nativeAd.adChoicesInfo?.let { info ->
            AdChoicesInfo(info.text, info.images.map(::AndroidNativeAdImage))
        }
    override val extras: Map<String, Any?> get() = nativeAd.extras.toAnyMap()
    override val responseInfo: ResponseInfo? get() = nativeAd.getResponseInfo().toCommon()

    override var placementId: Long
        get() = nativeAd.placementId
        set(value) { nativeAd.placementId = value }

    // Next-Gen has no custom mute API for apps.
    override val isCustomMuteThisAdEnabled: Boolean get() = false
    override val muteThisAdReasons: List<MuteThisAdReason> get() = emptyList()
    override fun muteThisAd(reason: MuteThisAdReason) = Unit

    override val isCustomClickGestureEnabled: Boolean get() = nativeAd.isCustomClickGestureEnabled()
    override fun enableCustomClickGesture() = nativeAd.enableCustomClickGesture()
    override fun recordCustomClickGesture() = nativeAd.recordCustomClickGesture()
    override fun destroy() = nativeAd.destroy()
}

/** Google's native ad on Android (to attach to a `NativeAdView`). */
val NativeAd.androidNativeAd: GmaNativeAd get() = (this as AndroidNativeAd).nativeAd

class AndroidNativeAdImage internal constructor(val image: GmaImage) : NativeAdImage {
    override val uri: String? get() = image.uri.toString()
    override val scale: Double get() = image.scale

    /** `null` if [NativeAdOptions.returnUrlsForImageAssets] is enabled. */
    val drawable: Drawable? get() = image.drawable
}

/** Native image drawable on Android. */
val NativeAdImage.drawable: Drawable? get() = (this as AndroidNativeAdImage).drawable

class AndroidMediaContent internal constructor(val mediaContent: GmaMediaContent) : MediaContent {
    override val aspectRatio: Float get() = mediaContent.aspectRatio
    override val hasVideoContent: Boolean get() = mediaContent.hasVideoContent
    override val duration: Float get() = mediaContent.duration
    override val currentTime: Float get() = mediaContent.currentTime
    override val videoController: VideoController by lazy { AndroidVideoController(mediaContent) }
}

internal class AndroidVideoController(private val mediaContent: GmaMediaContent) : VideoController {
    private val controller: GmaVideoController? get() = mediaContent.videoController

    override val hasVideoContent: Boolean get() = mediaContent.hasVideoContent
    override val isMuted: Boolean get() = controller?.isMuted ?: false
    override val isCustomControlsEnabled: Boolean get() = controller?.isCustomControlsEnabled ?: false

    /** Not readable on Next-Gen. */
    override val isClickToExpandEnabled: Boolean get() = false

    override var videoLifecycleCallbacks: VideoLifecycleCallbacks? = null
        set(value) {
            field = value
            controller?.videoLifecycleCallbacks = value?.let { callbacks ->
                object : GmaVideoController.VideoLifecycleCallbacks {
                    override fun onVideoStart() = AdMobAndroid.callbackOnMain { callbacks.onVideoStart() }
                    override fun onVideoPlay() = AdMobAndroid.callbackOnMain { callbacks.onVideoPlay() }
                    override fun onVideoPause() = AdMobAndroid.callbackOnMain { callbacks.onVideoPause() }
                    override fun onVideoEnd() = AdMobAndroid.callbackOnMain { callbacks.onVideoEnd() }
                    override fun onVideoMute(isMuted: Boolean) =
                        AdMobAndroid.callbackOnMain { callbacks.onVideoMute(isMuted) }
                }
            }
        }

    override fun play() { controller?.play() }
    override fun pause() { controller?.pause() }
    override fun stop() { controller?.stop() }
    override fun mute(mute: Boolean) { controller?.mute(mute) }
}

internal class AndroidNativeAdLoader(
    override val adUnitId: String,
    private val listener: NativeAdListener,
    override val options: NativeAdOptions,
) : NativeAdLoader {

    private var activeLoads = 0

    override val isLoading: Boolean get() = activeLoads > 0

    override fun loadAd(request: AdRequest) = load(request, maxNumberOfAds = null)

    override fun loadAds(request: AdRequest, maxNumberOfAds: Int) = load(request, maxNumberOfAds)

    private fun load(request: AdRequest, maxNumberOfAds: Int?) = AdMobAndroid.runOnMain {
        activeLoads++
        var finished = false
        fun finish() = AdMobAndroid.callbackOnMain {
            if (finished) return@callbackOnMain
            finished = true
            activeLoads--
            if (!isLoading) listener.onLoadingFinished()
        }

        AdMobInitGate.afterInit(
            onError = {
                listener.onAdFailedToLoad(it.toAdError())
                finish()
            },
        ) {
            val callback = object : NativeAdLoaderCallback {
                override fun onNativeAdLoaded(nativeAd: GmaNativeAd) {
                    AdMobAndroid.callbackOnMain { listener.onNativeAdLoaded(AndroidNativeAd(nativeAd, listener)) }
                    if (maxNumberOfAds == null) finish()
                }

                override fun onAdFailedToLoad(adError: GmaLoadAdError) {
                    AdMobAndroid.callbackOnMain { listener.onAdFailedToLoad(adError.toCommon()) }
                    if (maxNumberOfAds == null) finish()
                }

                override fun onAdLoadingCompleted() = finish()
            }
            val adString = request.adString
            when {
                adString != null -> GmaNativeAdLoader.loadFromAdResponse(adString, callback)
                maxNumberOfAds == null -> GmaNativeAdLoader.load(request.toNativeAdRequest(adUnitId, options), callback)
                else -> GmaNativeAdLoader.load(request.toNativeAdRequest(adUnitId, options), maxNumberOfAds, callback)
            }
        }
    }
}

/** Next-Gen no longer has `NativeAdOptions`: all options live in the request. */
private fun AdRequest.toNativeAdRequest(adUnitId: String, options: NativeAdOptions): NativeAdRequest {
    val builder = NativeAdRequest.Builder(adUnitId, listOf(GmaNativeAd.NativeAdType.NATIVE))
        .applyCommon(this)
        .setMediaAspectRatio(
            when (options.mediaAspectRatio) {
                MediaAspectRatio.UNKNOWN -> GmaNativeAd.NativeMediaAspectRatio.UNKNOWN
                MediaAspectRatio.ANY -> GmaNativeAd.NativeMediaAspectRatio.ANY
                MediaAspectRatio.LANDSCAPE -> GmaNativeAd.NativeMediaAspectRatio.LANDSCAPE
                MediaAspectRatio.PORTRAIT -> GmaNativeAd.NativeMediaAspectRatio.PORTRAIT
                MediaAspectRatio.SQUARE -> GmaNativeAd.NativeMediaAspectRatio.SQUARE
            },
        )
        .setAdChoicesPlacement(
            when (options.adChoicesPlacement) {
                AdChoicesPlacement.TOP_LEFT -> GmaAdChoicesPlacement.TOP_LEFT
                AdChoicesPlacement.TOP_RIGHT -> GmaAdChoicesPlacement.TOP_RIGHT
                AdChoicesPlacement.BOTTOM_RIGHT -> GmaAdChoicesPlacement.BOTTOM_RIGHT
                AdChoicesPlacement.BOTTOM_LEFT -> GmaAdChoicesPlacement.BOTTOM_LEFT
            },
        )
        .setVideoOptions(
            GmaVideoOptions.Builder()
                .setStartMuted(options.videoOptions.startMuted)
                .setCustomControlsRequested(options.videoOptions.customControlsRequested)
                .setClickToExpandRequested(options.videoOptions.clickToExpandRequested)
                .build(),
        )
    if (options.returnUrlsForImageAssets) builder.disableImageDownloading()
    options.customClickGesture?.let { gesture ->
        builder.enableCustomClickGestureDirection(
            when (gesture.direction) {
                SwipeDirection.RIGHT -> GmaNativeAd.SwipeGestureDirection.RIGHT
                SwipeDirection.LEFT -> GmaNativeAd.SwipeGestureDirection.LEFT
                SwipeDirection.UP -> GmaNativeAd.SwipeGestureDirection.UP
                SwipeDirection.DOWN -> GmaNativeAd.SwipeGestureDirection.DOWN
            },
            gesture.tapsAllowed,
        )
    }
    return builder.build()
}
