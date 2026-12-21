package com.teh.software.tehkmpadmob.nativead

/**
 * The asset views that can be registered with the native ad view so the SDK records clicks.
 *
 * Android: `NativeAdView.setXxxView()` | iOS: `GADNativeAdView.xxxView`
 */
enum class NativeAdAsset {
    /** Android: `headlineView` | iOS: `headlineView` */
    HEADLINE,

    /** Android: `bodyView` | iOS: `bodyView` */
    BODY,

    /** Android: `callToActionView` | iOS: `callToActionView` */
    CALL_TO_ACTION,

    /** Android: `iconView` | iOS: `iconView` */
    ICON,

    /** Android: `advertiserView` | iOS: `advertiserView` */
    ADVERTISER,

    /** Android: `storeView` | iOS: `storeView` */
    STORE,

    /** Android: `priceView` | iOS: `priceView` */
    PRICE,

    /** Android: `starRatingView` | iOS: `starRatingView` */
    STAR_RATING,

    /** Android: cannot be registered, clicks on the image are not counted (use [MEDIA]) | iOS: `imageView` */
    IMAGE,

    /** Android: `mediaView` (`MediaView`) | iOS: `mediaView` (`GADMediaView`) */
    MEDIA,
}
