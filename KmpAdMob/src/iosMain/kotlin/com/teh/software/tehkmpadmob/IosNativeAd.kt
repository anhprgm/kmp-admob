package com.teh.software.tehkmpadmob

import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdAsset
import com.teh.software.tehkmpadmob.nativead.NativeAdImage
import platform.UIKit.UIImage
import platform.UIKit.UIView

// Native ad part that Swift (KmpNativeAd.swift) additionally implements so the Compose module can render on iOS.

/** iOS native ad. `KmpNativeAd` (Swift) implements this interface. */
interface IosNativeAd : NativeAd {
    /**
     * Creates a transparent `GADNativeAdView` overlay for this ad.
     * Each call creates a new overlay; call [IosNativeAdOverlay.dispose] when done with it.
     */
    fun createOverlay(): IosNativeAdOverlay
}

/**
 * UIKit overlay placed over the Compose content of a native ad.
 *
 * [view] is a transparent-background `GADNativeAdView`. Each asset is a transparent `UIView` placed exactly at the position
 * of the matching composable and registered as `headlineView`, `bodyView`... so the SDK records clicks.
 * [NativeAdAsset.MEDIA] is the exception: it is a real `GADMediaView` (shows image / video).
 * AdChoices is placed by the SDK in a corner of [view].
 */
interface IosNativeAdOverlay {
    /** The overlay's `GADNativeAdView`. */
    val view: UIView

    /** Sets / updates the frame (points, from the top-left corner of [view]) of an asset. */
    fun updateAssetFrame(asset: NativeAdAsset, x: Double, y: Double, width: Double, height: Double)

    /** Removes an asset from the overlay. */
    fun removeAsset(asset: NativeAdAsset)

    /** Detaches the native ad from the view and removes the asset views. */
    fun dispose()
}

/** iOS native image. `KmpNativeAdImage` (Swift) implements this interface. */
interface IosNativeAdImage : NativeAdImage {
    /** `null` if `NativeAdOptions.returnUrlsForImageAssets` is enabled. iOS: `GADNativeAdImage.image` */
    val uiImage: UIImage?
}
