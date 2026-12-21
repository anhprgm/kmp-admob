package com.teh.software.tehkmpadmob.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teh.software.tehkmpadmob.nativead.NativeAd
import kotlin.math.roundToInt

/** Prebuilt template styles. */
enum class NativeAdTemplateType {
    /** A single row: icon, headline, body/rating and CTA button. No media. Suited to lists. */
    SMALL,

    /** Header (icon, headline, rating), body, media, full-width CTA button. */
    MEDIUM,
}

/** Colors for [NativeAdTemplate]. */
@Immutable
data class NativeAdTemplateColors(
    val background: Color = Color.White,
    val headline: Color = Color(0xFF202124),
    val body: Color = Color(0xFF5F6368),
    val badgeBackground: Color = Color(0xFFF9AB00),
    val badgeText: Color = Color.White,
    val starRating: Color = Color(0xFFF9AB00),
    val callToActionBackground: Color = Color(0xFF1A73E8),
    val callToActionText: Color = Color.White,
)

/**
 * Prebuilt native ad that uses only foundation (no Material dependency).
 *
 * Includes the ad label ([adBadgeText]) required by AdMob policy. Use [AdMobNativeAd] if you need a different layout.
 *
 * @param adBadgeText the ad label, e.g. `"Ad"`.
 */
@Composable
fun NativeAdTemplate(
    nativeAd: NativeAd,
    modifier: Modifier = Modifier,
    type: NativeAdTemplateType = NativeAdTemplateType.MEDIUM,
    colors: NativeAdTemplateColors = NativeAdTemplateColors(),
    adBadgeText: String = "Ad",
    cornerRadius: Dp = 8.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    AdMobNativeAd(
        nativeAd = nativeAd,
        modifier = modifier.clip(shape).background(colors.background, shape),
    ) {
        when (type) {
            NativeAdTemplateType.SMALL -> SmallTemplate(colors, adBadgeText)
            NativeAdTemplateType.MEDIUM -> MediumTemplate(colors, adBadgeText)
        }
    }
}

@Composable
private fun NativeAdScope.SmallTemplate(colors: NativeAdTemplateColors, adBadgeText: String) {
    Row(
        // Leave the top-right corner free for AdChoices.
        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(size = 48.dp)
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            BadgeAndAdvertiser(colors, adBadgeText)
            Headline(colors, maxLines = 1)
            val rating = nativeAd.starRating
            if (rating != null && rating > 0.0) {
                StarRating(rating, colors)
            } else {
                Body(colors, maxLines = 1)
            }
        }
        CallToAction(colors, fillWidth = false)
    }
}

@Composable
private fun NativeAdScope.MediumTemplate(colors: NativeAdTemplateColors, adBadgeText: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            // Leave the top-right corner free for AdChoices.
            modifier = Modifier.fillMaxWidth().padding(end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(size = 40.dp)
            Column(Modifier.weight(1f)) {
                BadgeAndAdvertiser(colors, adBadgeText)
                Headline(colors, maxLines = 2)
                nativeAd.starRating?.takeIf { it > 0.0 }?.let { StarRating(it, colors) }
            }
        }
        Body(colors, maxLines = 3)
        if (nativeAd.mediaContent != null) {
            NativeAdMediaView(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)))
        }
        CallToAction(colors, fillWidth = true)
    }
}

@Composable
private fun NativeAdScope.Icon(size: Dp) {
    val bitmap = rememberNativeAdImageBitmap(nativeAd.icon) ?: return
    NativeAdIconView(Modifier.padding(end = 8.dp)) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(4.dp)),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun NativeAdScope.BadgeAndAdvertiser(colors: NativeAdTemplateColors, adBadgeText: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .background(colors.badgeBackground, RoundedCornerShape(3.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp),
        ) {
            BasicText(
                adBadgeText,
                style = TextStyle(color = colors.badgeText, fontSize = 10.sp, fontWeight = FontWeight.Bold),
            )
        }
        val advertiser = nativeAd.advertiser
        if (!advertiser.isNullOrBlank()) {
            Spacer(Modifier.width(6.dp))
            NativeAdAdvertiserView {
                BasicText(
                    advertiser,
                    style = TextStyle(color = colors.body, fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NativeAdScope.Headline(colors: NativeAdTemplateColors, maxLines: Int) {
    val headline = nativeAd.headline ?: return
    NativeAdHeadlineView {
        BasicText(
            headline,
            style = TextStyle(color = colors.headline, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NativeAdScope.Body(colors: NativeAdTemplateColors, maxLines: Int) {
    val body = nativeAd.body
    if (body.isNullOrBlank()) return
    NativeAdBodyView {
        BasicText(
            body,
            style = TextStyle(color = colors.body, fontSize = 13.sp),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NativeAdScope.StarRating(rating: Double, colors: NativeAdTemplateColors) {
    val full = rating.roundToInt().coerceIn(0, 5)
    NativeAdStarRatingView {
        BasicText(
            "★".repeat(full) + "☆".repeat(5 - full),
            style = TextStyle(color = colors.starRating, fontSize = 13.sp),
        )
    }
}

@Composable
private fun NativeAdScope.CallToAction(colors: NativeAdTemplateColors, fillWidth: Boolean) {
    val callToAction = nativeAd.callToAction
    if (callToAction.isNullOrBlank()) return
    val width = if (fillWidth) Modifier.fillMaxWidth() else Modifier
    NativeAdCallToActionView(width) {
        // Not a Button: it would swallow the ad click.
        Box(
            width
                .background(colors.callToActionBackground, RoundedCornerShape(6.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                callToAction,
                style = TextStyle(
                    color = colors.callToActionText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
        }
    }
}
