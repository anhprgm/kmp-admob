package com.teh.software.tehkmpadmob.platform

import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.teh.software.tehkmpadmob.AdMobAndroid

/**
 * Gate that holds calls until the SDK has initialized.
 *
 * GMA Next-Gen throws `IllegalStateException` if called before `MobileAds` finishes init (the old SDK did not). Early calls are
 * held and run as soon as the SDK is up, in order.
 *
 * The SDK does not signal when `MobileAds.isInitialized` flips, only when EVERY mediation adapter has finished init (which can take very long),
 * so the gate has to poll.
 *
 * Touches state on the main thread only.
 */
internal object AdMobInitGate {
    private const val TAG = "KmpAdMob"
    private const val POLL_MILLIS = 100L
    private const val MAX_POLLS = 600 // 60s, then wait for initialize() or the next call

    private class Held(val onError: (Throwable) -> Unit, val block: () -> Unit)

    private val held = ArrayDeque<Held>()
    private var watching = false

    /** Test seam: the real `MobileAds` cannot initialize on the JVM. */
    internal var isSdkReady: () -> Boolean = { MobileAds.isInitialized }

    /** Runs [block] once the SDK is up. If [block] throws, calls [onError] so the error does not escape to the app. */
    fun afterInit(onError: (Throwable) -> Unit = {}, block: () -> Unit) = AdMobAndroid.runOnMain {
        held += Held(onError, block)
        if (isSdkReady()) {
            release()
        } else {
            if (held.size == 1) Log.d(TAG, "SDK not initialized: holding calls until AdMob.initialize() completes")
            watch()
        }
    }

    /** Polls for the SDK to come up, then releases the held calls. */
    fun watch() {
        if (watching || held.isEmpty()) return
        watching = true
        poll(MAX_POLLS)
    }

    private fun poll(remaining: Int) {
        when {
            isSdkReady() -> {
                watching = false
                release()
            }
            remaining == 0 -> {
                watching = false
                Log.w(TAG, "SDK still not initialized, holding ${held.size} calls. Did you call AdMob.initialize()?")
            }
            else -> AdMobAndroid.postOnMain(POLL_MILLIS) { poll(remaining - 1) }
        }
    }

    private fun release() {
        while (true) {
            val next = held.removeFirstOrNull() ?: return
            try {
                next.block()
            } catch (t: Throwable) {
                Log.e(TAG, "SDK call failed", t)
                next.onError(t)
            }
        }
    }
}
