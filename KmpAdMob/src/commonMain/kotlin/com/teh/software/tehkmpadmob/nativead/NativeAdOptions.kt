package com.teh.software.tehkmpadmob.nativead

/**
 * Options for loading a native ad.
 *
 * Android: the `NativeAdRequest.Builder` functions | iOS: the matching `GADAdLoaderOptions`
 */
data class NativeAdOptions(
    /** Android: `setMediaAspectRatio()` | iOS: `GADNativeAdMediaAdLoaderOptions.mediaAspectRatio` */
    val mediaAspectRatio: MediaAspectRatio = MediaAspectRatio.UNKNOWN,

    /** Android: `setAdChoicesPlacement()` | iOS: `GADNativeAdViewAdOptions.preferredAdChoicesPosition` */
    val adChoicesPlacement: AdChoicesPlacement = AdChoicesPlacement.TOP_RIGHT,

    /**
     * `true` = the SDK does not download images, it only returns URLs.
     * Android: `disableImageDownloading()` | iOS: `GADNativeAdImageAdLoaderOptions.disableImageLoading`
     */
    val returnUrlsForImageAssets: Boolean = false,

    /** Android: not supported (ignored) | iOS: `GADNativeAdImageAdLoaderOptions.shouldRequestMultipleImages` */
    val requestMultipleImages: Boolean = false,

    /** Android: `setVideoOptions()` | iOS: `GADVideoOptions` */
    val videoOptions: VideoOptions = VideoOptions(),

    /** Android: not supported (ignored) | iOS: `GADNativeMuteThisAdLoaderOptions.customMuteThisAdRequested` */
    val requestCustomMuteThisAd: Boolean = false,

    /**
     * `null` = off.
     * Android: `enableCustomClickGestureDirection(direction, tapsAllowed)`
     * | iOS: `GADNativeAdCustomClickGestureOptions(swipeGestureDirection:tapsAllowed:)`
     */
    val customClickGesture: CustomClickGesture? = null,
)

/** Android: `VideoOptions` | iOS: `GADVideoOptions` */
data class VideoOptions(
    /** Android: `setStartMuted()` | iOS: `startMuted` */
    val startMuted: Boolean = true,
    /** Android: `setCustomControlsRequested()` | iOS: `customControlsRequested` */
    val customControlsRequested: Boolean = false,
    /** Android: `setClickToExpandRequested()` | iOS: `clickToExpandRequested` */
    val clickToExpandRequested: Boolean = false,
)

/** Android: `NativeAd.NativeMediaAspectRatio` | iOS: `GADMediaAspectRatio` */
enum class MediaAspectRatio { UNKNOWN, ANY, LANDSCAPE, PORTRAIT, SQUARE }

/** Android: `AdChoicesPlacement` | iOS: `GADAdChoicesPosition` */
enum class AdChoicesPlacement { TOP_LEFT, TOP_RIGHT, BOTTOM_RIGHT, BOTTOM_LEFT }

data class CustomClickGesture(
    val direction: SwipeDirection,
    /** Lets a tap count as a click too. */
    val tapsAllowed: Boolean = false,
)

/** Android: `NativeAd.SwipeGestureDirection` | iOS: `UISwipeGestureRecognizerDirection` */
enum class SwipeDirection { LEFT, RIGHT, UP, DOWN }
