package com.teh.software.tehkmpadmob

import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.teh.software.tehkmpadmob.fullscreen.InterstitialAd
import com.teh.software.tehkmpadmob.platform.AdMobInitGate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/** GMA Next-Gen throws if called before init: early calls must be held then run, without crashing or being lost. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdMobInitGateTest {

    private var ready = false
    private val events = mutableListOf<String>()

    @Before
    fun setUp() {
        AdMobAndroid.init(RuntimeEnvironment.getApplication())
        AdMobInitGate.isSdkReady = { ready }
    }

    /** The gate is a process-wide object: release everything before the next test. */
    @After
    fun tearDown() {
        ready = true
        advance(200)
        AdMobInitGate.isSdkReady = { MobileAds.isInitialized }
    }

    @Test
    fun callsBeforeInit_runInOrderOnceTheSdkIsUp() {
        AdMobInitGate.afterInit { events += "a" }
        AdMobInitGate.afterInit { events += "b" }
        advance(5_000)
        assertTrue(events.isEmpty())

        // Nobody needs to call anything else: the gate notices the SDK is up on its own.
        ready = true
        advance(200)
        assertEquals(listOf("a", "b"), events)

        AdMobInitGate.afterInit { events += "c" }
        assertEquals("runs immediately once the SDK is up", listOf("a", "b", "c"), events)
    }

    @Test
    fun aCallThatThrows_reportsAndDoesNotBlockTheOnesBehindIt() {
        AdMobInitGate.afterInit(onError = { events += "error: ${it.message}" }) { error("broken") }
        AdMobInitGate.afterInit { events += "b" }
        ready = true
        advance(200)
        assertEquals(listOf("error: broken", "b"), events)
    }

    /** Consent can hold initialize() longer than the polling window: calling initialize() must resume polling. */
    @Test
    fun initializeAfterTheWatchExpired_stillReleases() {
        AdMobInitGate.afterInit { events += "a" }
        advance(120_000)
        ready = true
        advance(1_000)
        assertTrue("stopped polling", events.isEmpty())

        AdMobInitGate.watch()
        advance(200)
        assertEquals(listOf("a"), events)
    }

    /** The real SDK throws IllegalStateException before init: it must go to onAdFailedToLoad rather than escape to the app. */
    @Test
    fun realSdkThrowing_becomesALoadFailure() {
        ready = true
        AdMob.loadInterstitialAd("unit", AdRequest(), object : AdLoadCallback<InterstitialAd>() {
            override fun onAdLoaded(ad: InterstitialAd) { events += "loaded" }
            override fun onAdFailedToLoad(error: LoadAdError) { events += error.reason.name }
        })
        advance(0)
        assertEquals(listOf("INTERNAL_ERROR"), events)
    }

    private fun advance(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(millis, TimeUnit.MILLISECONDS)
}
