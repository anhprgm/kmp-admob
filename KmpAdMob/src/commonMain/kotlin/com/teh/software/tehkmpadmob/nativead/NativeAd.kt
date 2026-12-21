package com.teh.software.tehkmpadmob.nativead

import com.teh.software.tehkmpadmob.OnPaidEventListener
import com.teh.software.tehkmpadmob.ResponseInfo
import com.teh.software.tehkmpadmob.VideoController

/**
 * A loaded native ad. Rendering (Android `NativeAdView`, iOS `GADNativeAdView`) is handled by the platform / Compose layer.
 *
 * Android: `com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd` | iOS: `GADNativeAd`
 */
interface NativeAd {
    /** Android: `getHeadline()` | iOS: `headline` */
    val headline: String?

    /** Android: `getBody()` | iOS: `body` */
    val body: String?

    /** Android: `getCallToAction()` | iOS: `callToAction` */
    val callToAction: String?

    /** Android: `getAdvertiser()` | iOS: `advertiser` */
    val advertiser: String?

    /** Android: `getStore()` | iOS: `store` */
    val store: String?

    /** Android: `getPrice()` | iOS: `price` */
    val price: String?

    /** 0..5. Android: `getStarRating()` | iOS: `starRating` */
    val starRating: Double?

    /** Android: `getIcon()` | iOS: `icon` */
    val icon: NativeAdImage?

    /** Android: `getImage()`, at most one image | iOS: `images` */
    val images: List<NativeAdImage>

    /** Android: `getMediaContent()` | iOS: `mediaContent` */
    val mediaContent: MediaContent?

    /** Android: `getAdChoicesInfo()` | iOS: not available → `null` */
    val adChoicesInfo: AdChoicesInfo?

    /** Extra assets from mediation. Android: `getExtras()` | iOS: `extraAssets` */
    val extras: Map<String, Any?>

    /** Android: `getResponseInfo()` | iOS: `responseInfo` */
    val responseInfo: ResponseInfo?

    /** Android: `adEventCallback.onAdPaid()` | iOS: `paidEventHandler` */
    var onPaidEventListener: OnPaidEventListener?

    /** Android: `setPlacementId()` | iOS: `placementID` */
    var placementId: Long

    // ---------- Mute this ad ----------

    /** Requires [NativeAdOptions.requestCustomMuteThisAd]. Android: not supported → `false` | iOS: `isCustomMuteThisAdAvailable` */
    val isCustomMuteThisAdEnabled: Boolean

    /** Android: not supported → empty | iOS: `muteThisAdReasons` */
    val muteThisAdReasons: List<MuteThisAdReason>

    /** Android: not supported (ignored) | iOS: `muteThisAd(with:)` */
    fun muteThisAd(reason: MuteThisAdReason)

    /** Called when the ad has been muted. Android: `onCustomMuteThisAdReported()` | iOS: `GADNativeAdDelegate.nativeAdIsMuted` */
    var onAdMuted: (() -> Unit)?

    // ---------- Custom click gesture ----------

    /** Requires [NativeAdOptions.customClickGesture]. Android: `isCustomClickGestureEnabled()` | iOS: `isCustomClickGestureEnabled` */
    val isCustomClickGestureEnabled: Boolean

    /** Android: `enableCustomClickGesture()` | iOS: `enableCustomClickGestures()` */
    fun enableCustomClickGesture()

    /** Records a click from a self-handled gesture. Android: `recordCustomClickGesture()` | iOS: `recordCustomClickGesture()` */
    fun recordCustomClickGesture()

    /** Must be called when no longer needed. Android: `destroy()` | iOS: drops the delegate/view references */
    fun destroy()
}

/**
 * Image in a native ad. The platform layer additionally holds the native image (Android `Drawable`, iOS `UIImage`).
 *
 * Android: `common.Image` | iOS: `GADNativeAdImage`
 */
interface NativeAdImage {
    /** Android: `getUri()` | iOS: `imageURL` */
    val uri: String?

    /** Android: `getScale()` | iOS: `scale` */
    val scale: Double
}

/** Android: `MediaContent` | iOS: `GADMediaContent` */
interface MediaContent {
    /** width / height. Android: `getAspectRatio()` | iOS: `aspectRatio` */
    val aspectRatio: Float

    /** Android: `getHasVideoContent()` | iOS: `hasVideoContent` */
    val hasVideoContent: Boolean

    /** Seconds. Android: `getDuration()` | iOS: `duration` */
    val duration: Float

    /** Seconds. Android: `getCurrentTime()` | iOS: `currentTime` */
    val currentTime: Float

    /** Android: `getVideoController()` | iOS: `videoController` */
    val videoController: VideoController
}

/** Android: `NativeAd.AdChoicesInfo` | iOS: — */
data class AdChoicesInfo(
    val text: String?,
    val images: List<NativeAdImage>,
)

/** Mute reason. Android: — | iOS: `GADMuteThisAdReason` */
interface MuteThisAdReason {
    /** Android: — | iOS: `reason` */
    val descriptionText: String
}
