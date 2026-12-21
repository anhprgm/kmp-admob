package com.teh.software.tehkmpadmob.compose

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.teh.software.tehkmpadmob.PlatformActivity
import com.teh.software.tehkmpadmob.banner.BannerAd
import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdAsset
import com.teh.software.tehkmpadmob.nativead.NativeAdImage
import com.teh.software.tehkmpadmob.platform.adView
import com.teh.software.tehkmpadmob.platform.androidNativeAd
import com.teh.software.tehkmpadmob.platform.drawable
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd as GmaNativeAd

@Composable
internal actual fun currentPlatformActivity(): PlatformActivity? = LocalContext.current.findActivity()

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// ---------------------------------------------------------------------------
// Banner
// ---------------------------------------------------------------------------

@Composable
internal actual fun PlatformBannerView(banner: BannerAd, modifier: Modifier) {
    AndroidView(
        factory = { banner.adView.also { (it.parent as? ViewGroup)?.removeView(it) } },
        modifier = modifier,
    )
}

// ---------------------------------------------------------------------------
// Native
// ---------------------------------------------------------------------------

// The approach Google recommends for Compose: a NativeAdView hosting a ComposeView, where each asset is a ComposeView
// (AndroidView) registered with the NativeAdView. The NativeAdView attaches clicks to those asset views.

@Composable
internal actual fun PlatformNativeAdView(
    nativeAd: NativeAd,
    modifier: Modifier,
    content: @Composable (NativeAdHost) -> Unit,
) {
    val context = LocalContext.current
    val currentContent by rememberUpdatedState(content)
    val host = remember(context) { AndroidNativeAdHost(context) { host -> currentContent(host) } }
    DisposableEffect(host) { onDispose { host.release() } }

    AndroidView(
        factory = { host.adView.also { (it.parent as? ViewGroup)?.removeView(it) } },
        modifier = modifier,
        update = { host.bind(nativeAd.androidNativeAd) },
    )
}

internal class AndroidNativeAdHost(
    context: Context,
    content: @Composable (NativeAdHost) -> Unit,
) : NativeAdHost {

    val adView = NativeAdView(context)

    private var nativeAd: GmaNativeAd? = null
    private var mediaView: MediaView? = null
    private var bindScheduled = false

    // registerNativeAd after the assets are registered; several registrations within one frame are merged into a single bind.
    private val bindRunnable = Runnable {
        bindScheduled = false
        nativeAd?.let { adView.registerNativeAd(it, mediaView) }
    }

    init {
        val composeView = ComposeView(context).apply { setContent { content(this@AndroidNativeAdHost) } }
        adView.addView(
            composeView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
    }

    fun bind(ad: GmaNativeAd) {
        if (nativeAd === ad) return
        nativeAd = ad
        scheduleBind()
    }

    fun release() {
        adView.removeCallbacks(bindRunnable)
        bindScheduled = false
        nativeAd = null
        adView.destroy()
    }

    private fun scheduleBind() {
        if (bindScheduled) return
        bindScheduled = true
        adView.post(bindRunnable)
    }

    private fun register(asset: NativeAdAsset, view: View) {
        adView.setAssetView(asset, view)
        scheduleBind()
    }

    private fun unregister(asset: NativeAdAsset, view: View) {
        if (adView.assetView(asset) === view) adView.setAssetView(asset, null)
    }

    private fun setMediaView(view: MediaView?) {
        mediaView = view
        if (view != null) scheduleBind()
    }

    @Composable
    override fun Asset(asset: NativeAdAsset, modifier: Modifier, content: @Composable () -> Unit) {
        val currentContent by rememberUpdatedState(content)
        AndroidView(
            factory = { ctx ->
                ComposeView(ctx).apply { setContent { currentContent() } }.also { register(asset, it) }
            },
            modifier = modifier,
            onRelease = { unregister(asset, it) },
        )
    }

    @Composable
    override fun Media(modifier: Modifier) {
        AndroidView(
            factory = { ctx -> MediaView(ctx).also { setMediaView(it) } },
            modifier = modifier,
            onRelease = { if (mediaView === it) setMediaView(null) },
        )
    }
}

private fun NativeAdView.assetView(asset: NativeAdAsset): View? = when (asset) {
    NativeAdAsset.HEADLINE -> headlineView
    NativeAdAsset.BODY -> bodyView
    NativeAdAsset.CALL_TO_ACTION -> callToActionView
    NativeAdAsset.ICON -> iconView
    NativeAdAsset.ADVERTISER -> advertiserView
    NativeAdAsset.STORE -> storeView
    NativeAdAsset.PRICE -> priceView
    NativeAdAsset.STAR_RATING -> starRatingView
    NativeAdAsset.IMAGE, NativeAdAsset.MEDIA -> null
}

private fun NativeAdView.setAssetView(asset: NativeAdAsset, view: View?) {
    when (asset) {
        NativeAdAsset.HEADLINE -> headlineView = view
        NativeAdAsset.BODY -> bodyView = view
        NativeAdAsset.CALL_TO_ACTION -> callToActionView = view
        NativeAdAsset.ICON -> iconView = view
        NativeAdAsset.ADVERTISER -> advertiserView = view
        NativeAdAsset.STORE -> storeView = view
        NativeAdAsset.PRICE -> priceView = view
        NativeAdAsset.STAR_RATING -> starRatingView = view
        // Next-Gen has no imageView: the image still shows but touching it does not count as a click. Prefer MEDIA.
        NativeAdAsset.IMAGE -> Unit
        // The MediaView is passed straight to registerNativeAd().
        NativeAdAsset.MEDIA -> Unit
    }
}

// ---------------------------------------------------------------------------
// Images
// ---------------------------------------------------------------------------

actual fun NativeAdImage.toImageBitmap(): ImageBitmap? {
    val drawable = drawable ?: return null
    if (drawable is BitmapDrawable) drawable.bitmap?.let { return it.asImageBitmap() }

    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: return null
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: return null
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val oldBounds = drawable.copyBounds()
    drawable.setBounds(0, 0, width, height)
    drawable.draw(Canvas(bitmap))
    drawable.bounds = oldBounds
    return bitmap.asImageBitmap()
}
