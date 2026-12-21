package com.teh.software.tehkmpadmob

import android.app.Activity
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.common.PrecisionType
import com.teh.software.tehkmpadmob.fullscreen.FullScreenContentCallback
import com.teh.software.tehkmpadmob.platform.AndroidFullScreenAd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy
import kotlin.concurrent.thread
import com.google.android.libraries.ads.mobile.sdk.common.Ad as GmaAd
import com.google.android.libraries.ads.mobile.sdk.common.AdValue as GmaAdValue

/**
 * Full-screen wrapper: showing while the app is in the background fails immediately without touching the SDK, and the ad can still be shown when the user returns; SDK callbacks
 * arrive on the main thread.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FullScreenAdTest {

    /** Each test gets a new Application, while [AdMobAndroid] lives for the whole process and only takes the first Application. */
    @Before
    fun setUp() {
        AdMobAndroid::class.java.getDeclaredField("appContext").apply { isAccessible = true }.set(null, null)
        AdMobAndroid.init(RuntimeEnvironment.getApplication())
    }

    @Test
    fun showInBackground_failsWithoutUsingTheAd() {
        val ad = FakeAd()
        val errors = mutableListOf<AdErrorReason>()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdFailedToShowFullScreenContent(error: AdError) { errors += error.reason }
        }

        val first = Robolectric.buildActivity(Activity::class.java).setup()
        assertTrue(ad.canShow())

        // Open a second screen, then close it: the app stays in the foreground.
        first.pause()
        val second = Robolectric.buildActivity(Activity::class.java).setup()
        first.stop()
        assertTrue(ad.canShow())
        second.pause()
        first.restart().start().resume()
        second.stop().destroy()
        assertTrue(ad.canShow())

        // Partially covered (dialog, multi-window): paused but still visible.
        first.pause()
        assertTrue(ad.canShow())

        // HOME
        first.stop()
        assertFalse(ad.canShow())
        ad.show()
        assertEquals(listOf(AdErrorReason.APP_NOT_FOREGROUND), errors)
        assertEquals("the SDK must not be called while the app is in the background", 0, ad.shows)

        // Return
        first.restart().start().resume()
        assertTrue("the ad has not been consumed", ad.canShow())
        ad.show()
        assertEquals(1, ad.shows)
        assertEquals(1, errors.size)
        assertFalse(ad.canShow())
    }

    /** GMA Next-Gen calls back on a background thread: app code must receive on main, and app errors must not crash. */
    @Test
    fun sdkCallbacksFromBackgroundThread_arriveOnMain() {
        val ad = FakeAd()
        val received = mutableListOf<String>()
        fun record(event: String) {
            received += event
            assertTrue("$event must be on the main thread", Looper.myLooper() == Looper.getMainLooper())
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() = record("showed")
            override fun onAdImpression() {
                record("impression")
                error("app error")
            }
            override fun onAdWillDismissFullScreenContent() = record("willDismiss")
            override fun onAdDismissedFullScreenContent() = record("dismissed")
        }
        ad.onPaidEventListener = { record("paid ${it.valueMicros} ${it.currencyCode} ${it.precisionType}") }

        thread {
            with(ad.sdkCallback) {
                onAdShowedFullScreenContent()
                onAdImpression()
                onAdPaid(GmaAdValue(PrecisionType.PRECISE, 1200, "USD"))
                onAdDismissedFullScreenContent()
            }
        }.join()
        assertTrue("not run on the background thread yet", received.isEmpty())
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(listOf("showed", "impression", "paid 1200 USD PRECISE", "willDismiss", "dismissed"), received)
    }

    private class FakeAd : AndroidFullScreenAd(fakeGmaAd()) {
        var shows = 0
        val sdkCallback get() = eventCallback
        override fun applyImmersiveMode(enabled: Boolean) = Unit
        fun show() = present(null) { shows++ }
    }
}

private fun fakeGmaAd(): GmaAd =
    Proxy.newProxyInstance(GmaAd::class.java.classLoader, arrayOf(GmaAd::class.java)) { _, method, _ ->
        error("${method.name} must not be called")
    } as GmaAd
