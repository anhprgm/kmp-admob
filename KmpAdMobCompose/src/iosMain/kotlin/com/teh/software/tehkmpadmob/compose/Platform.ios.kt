package com.teh.software.tehkmpadmob.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.teh.software.tehkmpadmob.IosNativeAd
import com.teh.software.tehkmpadmob.IosNativeAdImage
import com.teh.software.tehkmpadmob.IosNativeAdOverlay
import com.teh.software.tehkmpadmob.PlatformActivity
import com.teh.software.tehkmpadmob.adView
import com.teh.software.tehkmpadmob.banner.BannerAd
import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdAsset
import com.teh.software.tehkmpadmob.nativead.NativeAdImage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image
import platform.UIKit.UIImagePNGRepresentation
import platform.posix.memcpy

@Composable
internal actual fun currentPlatformActivity(): PlatformActivity? = LocalUIViewController.current

// ---------------------------------------------------------------------------
// Banner
// ---------------------------------------------------------------------------

@Composable
internal actual fun PlatformBannerView(banner: BannerAd, modifier: Modifier) {
    UIKitView(
        factory = { banner.adView },
        modifier = modifier,
        // Cooperative: a drag that starts on the banner can still scroll the list containing it.
        properties = UIKitInteropProperties(
            interactionMode = UIKitInteropInteractionMode.Cooperative(),
            isNativeAccessibilityEnabled = true,
        ),
    )
}

// ---------------------------------------------------------------------------
// Native
// ---------------------------------------------------------------------------

// Content is drawn by Compose. A transparent background GADNativeAdView is laid over it (placedAsOverlay);
// each asset composable reports its position so the overlay can place a transparent UIView (or GADMediaView) in the right spot
// and register it as headlineView, bodyView... The SDK receives touches on those views to record clicks.

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun PlatformNativeAdView(
    nativeAd: NativeAd,
    modifier: Modifier,
    content: @Composable (NativeAdHost) -> Unit,
) {
    val iosAd = nativeAd as? IosNativeAd ?: error(
        "NativeAd is not a KmpNativeAd. Update KmpNativeAd.swift (it must conform to KIosNativeAd).",
    )
    val overlay = remember(iosAd) { iosAd.createOverlay() }
    val host = remember(overlay) { IosNativeAdHost(overlay) }
    val density = LocalDensity.current.density
    SideEffect { host.density = density }
    DisposableEffect(overlay) { onDispose { overlay.dispose() } }

    Box(modifier.onGloballyPositioned { host.onRootPositioned(it) }) {
        content(host)
        UIKitView(
            factory = { overlay.view },
            modifier = Modifier.matchParentSize(),
            properties = UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.Cooperative(),
                isNativeAccessibilityEnabled = true,
                placedAsOverlay = true,
            ),
        )
    }
}

internal class IosNativeAdHost(private val overlay: IosNativeAdOverlay) : NativeAdHost {

    /** px / point */
    var density: Float = 1f
        set(value) {
            if (field == value) return
            field = value
            pushAll()
        }

    private var root: LayoutCoordinates? = null
    private val assets = mutableMapOf<NativeAdAsset, LayoutCoordinates>()

    fun onRootPositioned(coordinates: LayoutCoordinates) {
        root = coordinates
        pushAll()
    }

    private fun onAssetPositioned(asset: NativeAdAsset, coordinates: LayoutCoordinates) {
        assets[asset] = coordinates
        push(asset, coordinates)
    }

    private fun remove(asset: NativeAdAsset) {
        assets.remove(asset)
        overlay.removeAsset(asset)
    }

    private fun pushAll() {
        assets.forEach { (asset, coordinates) -> push(asset, coordinates) }
    }

    private fun push(asset: NativeAdAsset, coordinates: LayoutCoordinates) {
        val root = root ?: return
        if (!root.isAttached || !coordinates.isAttached) return
        val bounds = root.localBoundingBoxOf(coordinates, clipBounds = false)
        overlay.updateAssetFrame(
            asset = asset,
            x = (bounds.left / density).toDouble(),
            y = (bounds.top / density).toDouble(),
            width = (bounds.width / density).toDouble(),
            height = (bounds.height / density).toDouble(),
        )
    }

    @Composable
    override fun Asset(asset: NativeAdAsset, modifier: Modifier, content: @Composable () -> Unit) {
        Box(modifier.onGloballyPositioned { onAssetPositioned(asset, it) }) { content() }
        DisposableEffect(asset) { onDispose { remove(asset) } }
    }

    @Composable
    override fun Media(modifier: Modifier) {
        // Placeholder only; the overlay GADMediaView draws on top.
        Box(modifier.onGloballyPositioned { onAssetPositioned(NativeAdAsset.MEDIA, it) })
        DisposableEffect(Unit) { onDispose { remove(NativeAdAsset.MEDIA) } }
    }
}

// ---------------------------------------------------------------------------
// Images
// ---------------------------------------------------------------------------

@OptIn(ExperimentalForeignApi::class)
actual fun NativeAdImage.toImageBitmap(): ImageBitmap? {
    val uiImage = (this as? IosNativeAdImage)?.uiImage ?: return null
    val data = UIImagePNGRepresentation(uiImage) ?: return null
    val length = data.length.toInt()
    if (length == 0) return null
    val bytes = ByteArray(length)
    bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
    return Image.makeFromEncoded(bytes).toComposeImageBitmap()
}
