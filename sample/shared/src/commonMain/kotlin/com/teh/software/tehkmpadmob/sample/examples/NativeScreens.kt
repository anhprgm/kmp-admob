package com.teh.software.tehkmpadmob.sample.examples

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teh.software.tehkmpadmob.AdLoadResult
import com.teh.software.tehkmpadmob.VideoLifecycleCallbacks
import com.teh.software.tehkmpadmob.compose.AdMobNativeAd
import com.teh.software.tehkmpadmob.compose.NativeAdAdvertiserView
import com.teh.software.tehkmpadmob.compose.NativeAdBodyView
import com.teh.software.tehkmpadmob.compose.NativeAdCallToActionView
import com.teh.software.tehkmpadmob.compose.NativeAdHeadlineView
import com.teh.software.tehkmpadmob.compose.NativeAdIconView
import com.teh.software.tehkmpadmob.compose.NativeAdMediaView
import com.teh.software.tehkmpadmob.compose.NativeAdPriceView
import com.teh.software.tehkmpadmob.compose.NativeAdStarRatingView
import com.teh.software.tehkmpadmob.compose.NativeAdStoreView
import com.teh.software.tehkmpadmob.compose.NativeAdTemplate
import com.teh.software.tehkmpadmob.compose.NativeAdTemplateType
import com.teh.software.tehkmpadmob.compose.rememberNativeAd
import com.teh.software.tehkmpadmob.compose.rememberNativeAdImageBitmap
import com.teh.software.tehkmpadmob.nativead.AdChoicesPlacement
import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdOptions
import com.teh.software.tehkmpadmob.nativead.VideoOptions
import com.teh.software.tehkmpadmob.sample.Toaster
import com.teh.software.tehkmpadmob.sample.testAdUnits
import com.teh.software.tehkmpadmob.sample.ui.ButtonRow
import com.teh.software.tehkmpadmob.sample.ui.Caption
import com.teh.software.tehkmpadmob.sample.ui.Card
import com.teh.software.tehkmpadmob.sample.ui.ChoiceChips
import com.teh.software.tehkmpadmob.sample.ui.InfoLine
import com.teh.software.tehkmpadmob.sample.ui.SampleButton
import com.teh.software.tehkmpadmob.sample.ui.SampleCheckbox
import com.teh.software.tehkmpadmob.sample.ui.SampleColors
import com.teh.software.tehkmpadmob.sample.ui.SampleScaffold
import com.teh.software.tehkmpadmob.sample.ui.SampleText
import com.teh.software.tehkmpadmob.sample.ui.SectionTitle

/** Configuration of one load: only applied when you tap "Refresh ad", as in the Google examples. */
private data class NativeRequest(
    val requestVideo: Boolean = false,
    val startMuted: Boolean = true,
    val adChoices: AdChoicesPlacement = AdChoicesPlacement.TOP_RIGHT,
    val round: Int = 0,
)

/** Like `NativeComposeFragment` / `NativeFragment` (Android) and NativeAdvancedExample (iOS). */
@Composable
internal fun NativeScreen(onBack: () -> Unit) {
    var requestVideo by remember { mutableStateOf(false) }
    var startMuted by remember { mutableStateOf(true) }
    var adChoices by remember { mutableStateOf(AdChoicesPlacement.TOP_RIGHT) }
    var applied by remember { mutableStateOf(NativeRequest()) }

    SampleScaffold("Native", onBack) {
        ScrollContent {
            key(applied) {
                val result = rememberNativeAd(
                    adUnitId = if (applied.requestVideo) testAdUnits.nativeVideo else testAdUnits.native,
                    options = NativeAdOptions(
                        adChoicesPlacement = applied.adChoices,
                        videoOptions = VideoOptions(startMuted = applied.startMuted),
                    ),
                    adListener = loggingAdListener("Native"),
                )
                when (result) {
                    null -> Caption("Loading native ad…")
                    is AdLoadResult.Success -> {
                        LaunchedEffect(result.ad) {
                            result.ad.onPaidEventListener = loggingPaidListener("Native")
                            Toaster.show("Native ad loaded.")
                        }
                        DisplayNativeAdView(result.ad)
                        VideoStatus(result.ad)
                    }
                    is AdLoadResult.Failure -> {
                        LaunchedEffect(result) { Toaster.show("Ad failed to load: ${result.error.reason}") }
                        Caption("Error: ${result.error.reason} ${result.error.message}")
                    }
                }
            }
            Card {
                SampleCheckbox("Request video", requestVideo) { requestVideo = it }
                SampleCheckbox("Start muted", startMuted) { startMuted = it }
                Caption("AdChoices placement")
                ChoiceChips(AdChoicesPlacement.entries, adChoices, { it.name }) { adChoices = it }
                ButtonRow {
                    SampleButton("Refresh ad") {
                        applied = NativeRequest(requestVideo, startMuted, adChoices, applied.round + 1)
                    }
                }
            }
        }
    }
}

/** Custom layout modeled on `DisplayNativeAdView` of the Google Compose example, using the composable assets of :KmpAdMobCompose. */
@Composable
private fun DisplayNativeAdView(ad: NativeAd) {
    AdMobNativeAd(ad, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SampleColors.surface)) {
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            // Leave the top-right corner for AdChoices, which the SDK places.
            Row(Modifier.fillMaxWidth().padding(end = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                rememberNativeAdImageBitmap(nativeAd.icon)?.let { icon ->
                    NativeAdIconView(Modifier.padding(5.dp)) { Image(icon, "Icon", Modifier.size(48.dp)) }
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AdBadge()
                        nativeAd.advertiser?.let { advertiser ->
                            Spacer(Modifier.width(6.dp))
                            NativeAdAdvertiserView { SampleText(advertiser, fontSize = 12.sp, color = SampleColors.secondaryText) }
                        }
                    }
                    nativeAd.headline?.let { NativeAdHeadlineView { SampleText(it, fontWeight = FontWeight.Bold) } }
                    nativeAd.starRating?.let { NativeAdStarRatingView { SampleText("Rated $it ★", fontSize = 13.sp) } }
                }
            }
            NativeAdMediaView(Modifier.fillMaxWidth().padding(vertical = 5.dp))
            nativeAd.body?.let { NativeAdBodyView(Modifier.padding(5.dp)) { SampleText(it, fontSize = 14.sp) } }
            Row(Modifier.align(Alignment.End).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                nativeAd.price?.let { NativeAdPriceView(Modifier.padding(5.dp)) { SampleText(it) } }
                nativeAd.store?.let { NativeAdStoreView(Modifier.padding(5.dp)) { SampleText(it) } }
                nativeAd.callToAction?.let { cta ->
                    // Do not use Button / clickable inside assets: it would swallow the ad click.
                    NativeAdCallToActionView(Modifier.padding(5.dp)) {
                        Box(
                            Modifier.clip(RoundedCornerShape(18.dp)).background(SampleColors.primary)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            SampleText(cta, color = Color.White, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdBadge() {
    SampleText(
        "Ad",
        Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFFF9AB00)).padding(horizontal = 5.dp, vertical = 1.dp),
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
    )
}

/** Like `getVideoCallbacks()` / `VideoControllerDelegate` of the Google examples. */
@Composable
private fun VideoStatus(ad: NativeAd) {
    val hasVideo = ad.mediaContent?.hasVideoContent == true
    var status by remember(ad) { mutableStateOf(if (hasVideo) "Ad has video" else "Ad has no video") }
    DisposableEffect(ad) {
        val controller = ad.mediaContent?.takeIf { it.hasVideoContent }?.videoController
        controller?.videoLifecycleCallbacks = object : VideoLifecycleCallbacks() {
            override fun onVideoStart() { status = "Video started" }
            override fun onVideoPlay() { status = "Video playing" }
            override fun onVideoPause() { status = "Video paused" }
            override fun onVideoEnd() { status = "Video finished" }
            override fun onVideoMute(isMuted: Boolean) { status = if (isMuted) "Video muted" else "Video unmuted" }
        }
        onDispose { controller?.videoLifecycleCallbacks = null }
    }
    Card {
        InfoLine("Video", status)
        InfoLine("Media aspect ratio", ad.mediaContent?.aspectRatio?.toString() ?: "?")
    }
}

/** Ready-made NativeAdTemplate of :KmpAdMobCompose (not in the Google examples). */
@Composable
internal fun NativeTemplateScreen(onBack: () -> Unit) {
    var type by remember { mutableStateOf(NativeAdTemplateType.MEDIUM) }
    var round by remember { mutableIntStateOf(0) }
    SampleScaffold("Native template", onBack) {
        ScrollContent {
            Card {
                ChoiceChips(NativeAdTemplateType.entries, type, { it.name }) { type = it }
                ButtonRow { SampleButton("Reload") { round++ } }
            }
            key(round) { TemplateAd(type, "Native template") }
            SectionTitle("In a list (SMALL)")
            repeat(2) { index ->
                key(round, index) { TemplateAd(NativeAdTemplateType.SMALL, "Native template list #${index + 1}") }
            }
        }
    }
}

@Composable
private fun TemplateAd(type: NativeAdTemplateType, name: String) {
    when (val result = rememberNativeAd(testAdUnits.native, adListener = loggingAdListener(name))) {
        null -> Caption("Loading…")
        is AdLoadResult.Success -> NativeAdTemplate(result.ad, Modifier.fillMaxWidth(), type = type, adBadgeText = "Ad")
        is AdLoadResult.Failure -> Caption("Error: ${result.error.reason}")
    }
}
