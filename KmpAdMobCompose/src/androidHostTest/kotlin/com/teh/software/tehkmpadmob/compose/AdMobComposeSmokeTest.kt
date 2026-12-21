package com.teh.software.tehkmpadmob.compose

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.teh.software.tehkmpadmob.AdListener
import com.teh.software.tehkmpadmob.AdMobAndroid
import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.platform.AndroidNativeAd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy
import kotlin.math.roundToInt
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize as GmaAdSize
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaContent as GmaMediaContent
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd as GmaNativeAd

/**
 * Smoke test for the Android part of the Compose module (Robolectric, no network / no real ad loading):
 * view structure, asset registration with the NativeAdView, banner size.
 */
@RunWith(RobolectricTestRunner::class)
// A typical phone screen (Robolectric defaults to only 320dp, and the SDK clamps the banner width to the screen).
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AdMobComposeSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        AdMobAndroid.init(rule.activity)
    }

    @Test
    fun nativeAd_assetsAreRegisteredOnNativeAdView() {
        val ad = wrap(fakeGmaNativeAd())
        var showBody by mutableStateOf(true)

        rule.setContent {
            AdMobNativeAd(ad, Modifier.width(320.dp)) {
                Column {
                    NativeAdHeadlineView { BasicText(nativeAd.headline.orEmpty()) }
                    if (showBody) NativeAdBodyView { BasicText(nativeAd.body.orEmpty()) }
                    NativeAdMediaView(Modifier.fillMaxWidth())
                    NativeAdCallToActionView { BasicText(nativeAd.callToAction.orEmpty()) }
                }
            }
        }
        idle()

        // Text inside nested ComposeViews is still rendered.
        rule.onNodeWithText("Fake headline").assertExists()
        rule.onNodeWithText("Install").assertExists()

        val adView = rule.activity.window.decorView.findFirst<NativeAdView>()
        assertNotNull("NativeAdView is not in the view tree", adView)
        adView!!
        listOf(adView.headlineView, adView.bodyView, adView.callToActionView).forEach { view ->
            assertTrue("asset must be a ComposeView", view is ComposeView)
            assertTrue("asset must be inside the NativeAdView", view!!.isDescendantOf(adView))
            assertTrue("asset must have a size", view.width > 0 && view.height > 0)
        }
        assertNull(adView.iconView)

        // NativeAdView only knows the MediaView through registerNativeAd() → non-null means the ad was attached, with the right media.
        val mediaView = adView.mediaView
        assertNotNull("registerNativeAd was not called", mediaView)
        assertSame(adView.findFirst<MediaView>(), mediaView)
        val density = rule.activity.resources.displayMetrics.density
        assertTrue("media must be at least 120dp", mediaView!!.height >= (120 * density).toInt())
        assertEquals((320 * density).toInt(), mediaView.width)

        // Asset leaves the composition → removed from the NativeAdView.
        showBody = false
        idle()
        assertNull(adView.bodyView)
        assertTrue(adView.headlineView is ComposeView)
    }

    @Test
    fun nativeTemplate_rendersAndRegistersAssets() {
        val ad = wrap(fakeGmaNativeAd())
        rule.setContent { NativeAdTemplate(ad, Modifier.width(360.dp), type = NativeAdTemplateType.SMALL) }
        idle()

        rule.onNodeWithText("Ad").assertExists()
        rule.onNodeWithText("Fake headline").assertExists()
        val adView = rule.activity.window.decorView.findFirst<NativeAdView>()!!
        assertNotNull(adView.headlineView)
        assertNotNull(adView.advertiserView)
        assertNotNull(adView.starRatingView)
        assertNotNull(adView.callToActionView)
    }

    @Test
    fun banner_anchoredAdaptiveUsesContainerWidthAndReservesHeight() {
        var show by mutableStateOf(true)
        rule.setContent {
            Box(Modifier.width(360.dp)) {
                if (show) {
                    AdMobBanner(
                        adUnitId = "ca-app-pub-3940256099942544/9214589741",
                        modifier = Modifier.fillMaxWidth().testTag("banner"),
                    )
                }
            }
        }
        idle()

        val adView = rule.activity.window.decorView.findFirst<AdView>()
        assertNotNull("AdView is not in the view tree", adView)
        val expected = GmaAdSize.getLargeAnchoredAdaptiveBannerAdSize(rule.activity, 360)
        assertTrue("anchored adaptive must have a height before loading", expected.height > 0)
        rule.onNodeWithTag("banner").assertWidthIsEqualTo(360.dp)
        rule.onNodeWithTag("banner").assertHeightIsEqualTo(expected.height.dp)

        // Leaving the composition → the AdView is removed from the view tree.
        show = false
        idle()
        assertNull(adView!!.parent)
    }

    /** Width change (rotation, foldable) or ad unit change → a new AdView must be attached to the view tree. */
    @Test
    fun banner_newSizeOrAdUnitShowsTheNewAdView() {
        var width by mutableStateOf(360)
        var adUnitId by mutableStateOf("unit-a")
        rule.setContent { Box(Modifier.width(width.dp)) { AdMobBanner(adUnitId, Modifier.fillMaxWidth()) } }
        idle()
        val first = rule.activity.window.decorView.findFirst<AdView>()!!
        assertEquals(360, first.widthDp())

        width = 300
        idle()
        val resized = rule.activity.window.decorView.findFirst<AdView>()
        assertNotNull("width change: the new AdView is not in the view tree", resized)
        assertEquals(300, resized!!.widthDp())
        assertNull("the old AdView must be removed", first.parent)

        adUnitId = "unit-b"
        idle()
        val other = rule.activity.window.decorView.findFirst<AdView>()
        assertNotNull("ad unit change: the new AdView is not in the view tree", other)
        assertNotSame(resized, other)
        assertNull("the old AdView must be removed", resized.parent)
    }

    @Test
    fun withContainerWidth_onlyReplacesFullWidth() {
        val anchored = com.teh.software.tehkmpadmob.banner.AdSize.AnchoredAdaptive()
        assertEquals(400, (anchored.withContainerWidth(400) as com.teh.software.tehkmpadmob.banner.AdSize.AnchoredAdaptive).width)
        val fixedWidth = com.teh.software.tehkmpadmob.banner.AdSize.InlineAdaptive(width = 300)
        assertSame(fixedWidth, fixedWidth.withContainerWidth(400))
        assertSame(anchored, anchored.withContainerWidth(com.teh.software.tehkmpadmob.banner.AdSize.FULL_WIDTH))
    }

    private fun idle() {
        rule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
    }
}

/** The AndroidNativeAd constructor is internal in the :KmpAdMob module (still public on the JVM). */
private fun wrap(ad: GmaNativeAd): NativeAd =
    AndroidNativeAd::class.java.getDeclaredConstructor(GmaNativeAd::class.java, AdListener::class.java)
        .newInstance(ad, null)

private fun View.widthDp(): Int = (width / resources.displayMetrics.density).roundToInt()

private inline fun <reified T : View> View.findFirst(): T? = findFirst(T::class.java)

private fun <T : View> View.findFirst(type: Class<T>): T? {
    if (type.isInstance(this)) return type.cast(this)
    if (this is ViewGroup) {
        for (i in 0 until childCount) getChildAt(i).findFirst(type)?.let { return it }
    }
    return null
}

private fun View.isDescendantOf(ancestor: View): Boolean {
    var p = parent
    while (p != null) {
        if (p === ancestor) return true
        p = p.parent
    }
    return false
}

private fun fakeGmaNativeAd(): GmaNativeAd = fake(
    "getHeadline" to "Fake headline",
    "getBody" to "Fake body",
    "getCallToAction" to "Install",
    "getAdvertiser" to "Fake advertiser",
    "getStarRating" to 4.0,
    "getMediaContent" to fake<GmaMediaContent>("getAspectRatio" to 0f, "getHasVideoContent" to false),
)

/** The SDK interface has many unrelated methods: only answers those listed in [answers], returning `null` for the rest. */
private inline fun <reified T : Any> fake(vararg answers: Pair<String, Any>): T {
    val byName = answers.toMap()
    return Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { proxy, method, args ->
        when (method.name) {
            "equals" -> proxy === args[0]
            "hashCode" -> System.identityHashCode(proxy)
            else -> byName[method.name]
        }
    } as T
}
