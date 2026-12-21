package com.teh.software.tehkmpadmob

import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdListener
import com.teh.software.tehkmpadmob.nativead.NativeAdLoader
import com.teh.software.tehkmpadmob.nativead.NativeAdOptions
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.lang.reflect.Proxy
import kotlin.coroutines.CoroutineContext

/** `loadNativeAd()` must not drop the ad: either hand it to the caller, or `destroy()` it. */
class LoadNativeAdCancellationTest {

    private val dispatcher = QueueDispatcher()
    private val sdk = FakeSdk()
    private var destroyed = 0
    private val ad = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(NativeAd::class.java)) { _, method, _ ->
        if (method.name == "destroy") destroyed++
        null
    } as NativeAd

    private var received: NativeAd? = null
    private val job by lazy {
        CoroutineScope(dispatcher).launch { received = sdk.loadNativeAd("unit").getOrNull() }
    }

    @Test
    fun adIsDelivered() {
        job.start()
        dispatcher.runAll()
        sdk.listener.onNativeAdLoaded(ad)
        dispatcher.runAll()
        assertSame(ad, received)
        assertEquals(0, destroyed)
    }

    @Test
    fun cancelledBeforeAdArrives_adIsDestroyed() {
        job.start()
        dispatcher.runAll()
        job.cancel()
        sdk.listener.onNativeAdLoaded(ad)
        dispatcher.runAll()
        assertNull(received)
        assertEquals(1, destroyed)
    }

    /** The ad has arrived but the coroutine is cancelled before it resumes (e.g. the screen closes just as the ad arrives). */
    @Test
    fun cancelledRightAfterAdArrives_adIsDestroyed() {
        job.start()
        dispatcher.runAll()
        sdk.listener.onNativeAdLoaded(ad)
        job.cancel()
        dispatcher.runAll()
        assertNull(received)
        assertEquals(1, destroyed)
    }
}

/** Runs only when the test calls [runAll] → builds exactly the moment between `resume` and the coroutine continuing. */
private class QueueDispatcher : CoroutineDispatcher() {
    private val queue = ArrayDeque<Runnable>()
    override fun dispatch(context: CoroutineContext, block: Runnable) { queue.addLast(block) }
    fun runAll() { while (queue.isNotEmpty()) queue.removeFirst().run() }
}

private class FakeSdk : AdMobSdk by AdMob {
    lateinit var listener: NativeAdListener

    override fun createNativeAdLoader(
        adUnitId: String,
        listener: NativeAdListener,
        options: NativeAdOptions,
        activity: PlatformActivity?,
    ): NativeAdLoader {
        this.listener = listener
        return object : NativeAdLoader {
            override val adUnitId = adUnitId
            override val options = options
            override val isLoading = false
            override fun loadAd(request: AdRequest) = Unit
            override fun loadAds(request: AdRequest, maxNumberOfAds: Int) = Unit
        }
    }
}
