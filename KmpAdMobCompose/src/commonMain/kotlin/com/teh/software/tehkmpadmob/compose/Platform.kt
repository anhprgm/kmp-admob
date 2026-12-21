package com.teh.software.tehkmpadmob.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import com.teh.software.tehkmpadmob.PlatformActivity
import com.teh.software.tehkmpadmob.banner.BannerAd
import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdAsset
import com.teh.software.tehkmpadmob.nativead.NativeAdImage

/** Android: the `LocalContext` Activity | iOS: `LocalUIViewController` */
@Composable
internal expect fun currentPlatformActivity(): PlatformActivity?

/** Android: `AndroidView(AdView)` | iOS: `UIKitView(GADBannerView)` */
@Composable
internal expect fun PlatformBannerView(banner: BannerAd, modifier: Modifier)

/**
 * The per-platform native ad container.
 *
 * Android: a `NativeAdView` hosting `ComposeView`s; each asset is a `ComposeView` registered with the `NativeAdView`.
 * iOS: Compose content plus a transparent `GADNativeAdView` overlay (see `IosNativeAdOverlay`).
 */
@Composable
internal expect fun PlatformNativeAdView(
    nativeAd: NativeAd,
    modifier: Modifier,
    content: @Composable (NativeAdHost) -> Unit,
)

/** Where the asset composables register their views. */
internal interface NativeAdHost {
    @Composable
    fun Asset(asset: NativeAdAsset, modifier: Modifier, content: @Composable () -> Unit)

    @Composable
    fun Media(modifier: Modifier)
}

/**
 * Converts a native ad image to an [ImageBitmap].
 *
 * `null` if the SDK does not download the image (`NativeAdOptions.returnUrlsForImageAssets` is enabled): then
 * download it yourself from [NativeAdImage.uri].
 * Android: `Drawable` → `Bitmap` | iOS: `UIImage` → PNG → Skia.
 */
expect fun NativeAdImage.toImageBitmap(): ImageBitmap?
