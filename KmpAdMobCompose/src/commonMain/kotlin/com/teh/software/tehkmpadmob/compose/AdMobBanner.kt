package com.teh.software.tehkmpadmob.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.teh.software.tehkmpadmob.AdListener
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.LoadAdError
import com.teh.software.tehkmpadmob.OnPaidEventListener
import com.teh.software.tehkmpadmob.banner.AdSize
import com.teh.software.tehkmpadmob.banner.BannerAd
import com.teh.software.tehkmpadmob.banner.CollapsiblePlacement

/**
 * AdMob banner shared by Android and iOS.
 *
 * ```
 * AdMobBanner(
 *     adUnitId = "ca-app-pub-3940256099942544/9214589741",
 *     modifier = Modifier.fillMaxWidth(),
 * )
 * ```
 *
 * - Creates the [BannerAd] on entering the composition, loads it immediately, and calls `destroy()` on leaving.
 * - Creates a new banner when [adUnitId] or [adSize] (after the width is resolved) changes; reloads when [request]
 *   or [collapsible] changes.
 * - Calls `pause()` / `resume()` following the screen lifecycle (currently no platform needs it, see [BannerAd.pause]).
 * - `width = AdSize.FULL_WIDTH` in adaptive sizes is replaced with the maximum width the parent layout allows
 *   (usually the container width, as Google recommends), not the screen width.
 * - The composable size equals the banner size. [AdSize.Fixed] / [AdSize.AnchoredAdaptive] have a height from the start
 *   (space is reserved, so the layout does not jump). Inline adaptive has height 0 until loaded.
 * - [AdSize.Fluid] (Ad Manager): Android sizes itself to the content; iOS is not supported in this composable yet.
 *
 * @param collapsible if non-`null`, shows a collapsible banner (use with [AdSize.AnchoredAdaptive]).
 * @param onAdLoaded called every time the banner receives an ad (including automatic refreshes).
 * @param adListener receives all events (impression, click, open, close...). Called after [onAdLoaded] /
 *   [onAdFailedToLoad].
 */
@Composable
fun AdMobBanner(
    adUnitId: String,
    modifier: Modifier = Modifier,
    adSize: AdSize = AdSize.AnchoredAdaptive(),
    request: AdRequest = AdRequest(),
    collapsible: CollapsiblePlacement? = null,
    onAdLoaded: (BannerAd) -> Unit = {},
    onAdFailedToLoad: (LoadAdError) -> Unit = {},
    adListener: AdListener? = null,
    onPaidEvent: OnPaidEventListener? = null,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val containerWidth = if (constraints.hasBoundedWidth) maxWidth.value.toInt() else AdSize.FULL_WIDTH
        val resolvedSize = remember(adSize, containerWidth) { adSize.withContainerWidth(containerWidth) }

        if (LocalInspectionMode.current) {
            BannerPreviewPlaceholder(resolvedSize)
            return@BoxWithConstraints
        }

        BannerContent(
            adUnitId = adUnitId,
            adSize = resolvedSize,
            request = request,
            collapsible = collapsible,
            onAdLoaded = onAdLoaded,
            onAdFailedToLoad = onAdFailedToLoad,
            adListener = adListener,
            onPaidEvent = onPaidEvent,
        )
    }
}

@Composable
private fun BannerContent(
    adUnitId: String,
    adSize: AdSize,
    request: AdRequest,
    collapsible: CollapsiblePlacement?,
    onAdLoaded: (BannerAd) -> Unit,
    onAdFailedToLoad: (LoadAdError) -> Unit,
    adListener: AdListener?,
    onPaidEvent: OnPaidEventListener?,
) {
    val activity = currentPlatformActivity()
    val banner = remember(adUnitId, adSize) { AdMob.createBannerAd(adUnitId, adSize, activity) }
    var loadedSize by remember(banner) { mutableStateOf<AdSize.Fixed?>(null) }

    val currentOnAdLoaded by rememberUpdatedState(onAdLoaded)
    val currentOnAdFailedToLoad by rememberUpdatedState(onAdFailedToLoad)
    val currentAdListener by rememberUpdatedState(adListener)
    val currentOnPaidEvent by rememberUpdatedState(onPaidEvent)

    // Declared before LifecycleResumeEffect so that on dispose pause() runs before destroy().
    DisposableEffect(banner) {
        banner.adListener = object : AdListener() {
            override fun onAdLoaded() {
                loadedSize = banner.loadedSize
                currentOnAdLoaded(banner)
                currentAdListener?.onAdLoaded()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                currentOnAdFailedToLoad(error)
                currentAdListener?.onAdFailedToLoad(error)
            }

            override fun onAdImpression() { currentAdListener?.onAdImpression() }
            override fun onAdClicked() { currentAdListener?.onAdClicked() }
            override fun onAdOpened() { currentAdListener?.onAdOpened() }
            override fun onAdClosed() { currentAdListener?.onAdClosed() }
            override fun onAdSwipeGestureClicked() { currentAdListener?.onAdSwipeGestureClicked() }
        }
        banner.onPaidEventListener = { value -> currentOnPaidEvent?.invoke(value) }
        onDispose { banner.destroy() }
    }

    LifecycleResumeEffect(banner) {
        banner.resume()
        onPauseOrDispose { banner.pause() }
    }

    LaunchedEffect(banner, request, collapsible) {
        banner.loadAd(request, collapsible)
    }

    val size = loadedSize ?: remember(banner) { banner.sizeBeforeLoad() }
    val sizeModifier = when {
        size != null -> Modifier.size(size.width.dp, size.height.dp)
        adSize.requestedWidth > 0 -> Modifier.width(adSize.requestedWidth.dp)
        // Fluid: as wide as the container, height sized by the AdView itself (Android). iOS is not supported in Compose yet.
        else -> Modifier.fillMaxWidth()
    }
    // AndroidView / UIKitView call the factory only once: without a key, a new banner (size / ad unit change)
    // would not be attached to the UI.
    key(banner) { PlatformBannerView(banner, sizeModifier) }
}

/** Replaces [AdSize.FULL_WIDTH] with the container width (dp). */
internal fun AdSize.withContainerWidth(containerWidth: Int): AdSize {
    if (containerWidth <= 0) return this
    return when (this) {
        is AdSize.AnchoredAdaptive -> if (width == AdSize.FULL_WIDTH) copy(width = containerWidth) else this
        is AdSize.InlineAdaptive -> if (width == AdSize.FULL_WIDTH) copy(width = containerWidth) else this
        is AdSize.InlineAdaptiveWithMaxHeight -> if (width == AdSize.FULL_WIDTH) copy(width = containerWidth) else this
        is AdSize.Fixed, AdSize.Fluid -> this
    }
}

private val AdSize.requestedWidth: Int
    get() = when (this) {
        is AdSize.Fixed -> width
        is AdSize.AnchoredAdaptive -> width
        is AdSize.InlineAdaptive -> width
        is AdSize.InlineAdaptiveWithMaxHeight -> width
        AdSize.Fluid -> AdSize.FULL_WIDTH
    }

/** Size known before loading: reliable only for fixed / anchored (inline adaptive knows its height only after loading). */
private fun BannerAd.sizeBeforeLoad(): AdSize.Fixed? = when (val size = adSize) {
    is AdSize.Fixed -> size
    is AdSize.AnchoredAdaptive -> loadedSize
    else -> null
}

@Composable
private fun BannerPreviewPlaceholder(adSize: AdSize) {
    val modifier = when (adSize) {
        is AdSize.Fixed -> Modifier.size(adSize.width.dp, adSize.height.dp)
        else -> Modifier.fillMaxWidth().height(if (adSize is AdSize.AnchoredAdaptive) 60.dp else 100.dp)
    }
    Box(modifier.background(Color(0xFFE0E0E0)), contentAlignment = Alignment.Center) {
        BasicText("AdMob banner")
    }
}
