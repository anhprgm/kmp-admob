package com.teh.software.tehkmpadmob.compose

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.teh.software.tehkmpadmob.AdListener
import com.teh.software.tehkmpadmob.AdLoadResult
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.LoadAdError
import com.teh.software.tehkmpadmob.getOrNull
import com.teh.software.tehkmpadmob.loadNativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdAsset
import com.teh.software.tehkmpadmob.nativead.NativeAdImage
import com.teh.software.tehkmpadmob.nativead.NativeAdOptions

/** Scope of [AdMobNativeAd]: the asset composables (`NativeAdHeadlineView`...) can only be called inside it. */
@Stable
interface NativeAdScope {
    val nativeAd: NativeAd
}

private class NativeAdScopeImpl(
    override val nativeAd: NativeAd,
    val host: NativeAdHost,
) : NativeAdScope

private val NativeAdScope.host: NativeAdHost get() = (this as NativeAdScopeImpl).host

/**
 * Native ad container whose layout is built with Compose.
 *
 * Each asset must be wrapped in its matching composable ([NativeAdHeadlineView], [NativeAdCallToActionView],
 * [NativeAdMediaView]...) so the SDK can record clicks. The SDK places AdChoices in one corner (configure it with
 * `NativeAdOptions.adChoicesPlacement`), so leave room for it.
 *
 * ```
 * AdMobNativeAd(ad, Modifier.fillMaxWidth().padding(12.dp)) {
 *     Column {
 *         NativeAdHeadlineView { BasicText(nativeAd.headline.orEmpty()) }
 *         NativeAdMediaView(Modifier.fillMaxWidth())
 *         NativeAdCallToActionView { CtaLabel(nativeAd.callToAction.orEmpty()) }
 *     }
 * }
 * ```
 *
 * Notes:
 * - Do not put click-handling composables (`Button`, `Modifier.clickable`...) inside an asset: they swallow the ad click.
 *   Draw the CTA button with `Box` + `background`.
 * - Register each asset only once per [AdMobNativeAd].
 * - iOS: each asset is registered through a transparent `UIView` laid over its exact position, and the media is a real
 *   `GADMediaView` above the Compose layer. The SDK handles touches in the asset area; the Compose content
 *   underneath gets no clicks.
 * - Do not destroy [nativeAd] while it is displayed. [rememberNativeAd] handles that.
 */
@Composable
fun AdMobNativeAd(
    nativeAd: NativeAd,
    modifier: Modifier = Modifier,
    content: @Composable NativeAdScope.() -> Unit,
) {
    // New ad: rebuild the whole container (native view, overlay, asset views) instead of patching the old one.
    key(nativeAd) {
        PlatformNativeAdView(nativeAd, modifier) { host ->
            val scope = remember(host) { NativeAdScopeImpl(nativeAd, host) }
            scope.content()
        }
    }
}

// ---------------------------------------------------------------------------
// Asset
// ---------------------------------------------------------------------------

/**
 * Registers [content] as the [asset] asset of the native ad.
 * Android: `NativeAdView.setXxxView(ComposeView)` | iOS: `GADNativeAdView.xxxView` (transparent overlay view).
 *
 * Use [NativeAdMediaView] for [NativeAdAsset.MEDIA].
 */
@Composable
fun NativeAdScope.NativeAdAssetView(
    asset: NativeAdAsset,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    require(asset != NativeAdAsset.MEDIA) { "The MEDIA asset must use NativeAdMediaView()" }
    host.Asset(asset, modifier, content)
}

/** The [NativeAd.headline] asset (must be displayed). */
@Composable
fun NativeAdScope.NativeAdHeadlineView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.HEADLINE, modifier, content)

/** Asset [NativeAd.body]. */
@Composable
fun NativeAdScope.NativeAdBodyView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.BODY, modifier, content)

/** The [NativeAd.callToAction] asset. Do not use `Button` inside. */
@Composable
fun NativeAdScope.NativeAdCallToActionView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.CALL_TO_ACTION, modifier, content)

/** The [NativeAd.icon] asset. Get the image with [rememberNativeAdImageBitmap]. */
@Composable
fun NativeAdScope.NativeAdIconView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.ICON, modifier, content)

/** Asset [NativeAd.advertiser]. */
@Composable
fun NativeAdScope.NativeAdAdvertiserView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.ADVERTISER, modifier, content)

/** Asset [NativeAd.store]. */
@Composable
fun NativeAdScope.NativeAdStoreView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.STORE, modifier, content)

/** Asset [NativeAd.price]. */
@Composable
fun NativeAdScope.NativeAdPriceView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.PRICE, modifier, content)

/** Asset [NativeAd.starRating]. */
@Composable
fun NativeAdScope.NativeAdStarRatingView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.STAR_RATING, modifier, content)

/**
 * Large image asset ([NativeAd.images]) for when [NativeAdMediaView] is not used.
 *
 * Android: GMA Next-Gen does not accept this asset, so touching the image does not count as a click. Prefer [NativeAdMediaView].
 */
@Composable
fun NativeAdScope.NativeAdImageView(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NativeAdAssetView(NativeAdAsset.IMAGE, modifier, content)

/**
 * The ad media (image or video), rendered with the SDK view.
 * Android: `MediaView` | iOS: `GADMediaView`
 *
 * By default keeps the [com.teh.software.tehkmpadmob.nativead.MediaContent.aspectRatio] for the given width
 * (e.g. `Modifier.fillMaxWidth()`). Google requires media to be at least 120x120 dp.
 */
@Composable
fun NativeAdScope.NativeAdMediaView(modifier: Modifier = Modifier) {
    val ratio = nativeAd.mediaContent?.aspectRatio ?: 0f
    val sized = if (ratio > 0f) modifier.aspectRatio(ratio) else modifier.heightIn(min = 120.dp)
    host.Media(sized)
}

// ---------------------------------------------------------------------------
// Load
// ---------------------------------------------------------------------------

/**
 * Loads a native ad tied to the composable lifecycle.
 *
 * Returns `null` while loading, then [AdLoadResult.Success] / [AdLoadResult.Failure] when done.
 * Reloads when [adUnitId], [request] or [options] change. The ad is `destroy()`ed when it leaves the composition or is reloaded.
 *
 * ```
 * when (val result = rememberNativeAd(adUnitId)) {
 *     null -> Placeholder()
 *     is AdLoadResult.Success -> NativeAdTemplate(result.ad)
 *     is AdLoadResult.Failure -> Unit
 * }
 * ```
 */
@Composable
fun rememberNativeAd(
    adUnitId: String,
    request: AdRequest = AdRequest(),
    options: NativeAdOptions = NativeAdOptions(),
    adListener: AdListener? = null,
): AdLoadResult<NativeAd>? {
    val activity = currentPlatformActivity()
    val currentListener by rememberUpdatedState(adListener)
    val forwardingListener = remember {
        object : AdListener() {
            override fun onAdLoaded() { currentListener?.onAdLoaded() }
            override fun onAdFailedToLoad(error: LoadAdError) { currentListener?.onAdFailedToLoad(error) }
            override fun onAdImpression() { currentListener?.onAdImpression() }
            override fun onAdClicked() { currentListener?.onAdClicked() }
            override fun onAdOpened() { currentListener?.onAdOpened() }
            override fun onAdClosed() { currentListener?.onAdClosed() }
            override fun onAdSwipeGestureClicked() { currentListener?.onAdSwipeGestureClicked() }
        }
    }

    val result by produceState<AdLoadResult<NativeAd>?>(null, adUnitId, request, options) {
        value = null
        val loaded = AdMob.loadNativeAd(adUnitId, request, options, forwardingListener, activity)
        if (loaded is AdLoadResult.Success) forwardingListener.onAdLoaded()
        value = loaded
        awaitDispose {
            // Remove from the UI first, then destroy.
            value = null
            loaded.getOrNull()?.destroy()
        }
    }
    return result
}

/** [toImageBitmap] remembered per image. A native ad image has a stable identity, so it is safe to use as a key. */
@Composable
fun rememberNativeAdImageBitmap(image: NativeAdImage?): ImageBitmap? =
    remember(image) { image?.toImageBitmap() }
