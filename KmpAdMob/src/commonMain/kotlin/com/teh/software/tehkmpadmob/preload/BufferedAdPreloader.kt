package com.teh.software.tehkmpadmob.preload

import com.teh.software.tehkmpadmob.AdLoadCallback
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.ExperimentalAdMobApi
import com.teh.software.tehkmpadmob.LoadAdError
import com.teh.software.tehkmpadmob.fullscreen.FullScreenAd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Self-implemented preloader that works on every platform. [com.teh.software.tehkmpadmob.AdMobSdk] does not use it: it is left for apps to build
 * when the SDK has no preloader for that format (e.g. rewarded interstitial) or when you prefer not to use the beta API.
 * - Keeps up to `bufferSize` ads ready (default [DEFAULT_BUFFER_SIZE]) per `preloadId`.
 * - Reloads automatically when an ad is taken with [pollAd].
 * - Discards ads loaded more than [maxAdAgeMillis] ago (interstitial/rewarded: 1 hour, app open: 4 hours).
 * - On load failure, retries with increasing backoff (5s → 10s → … up to 5 minutes).
 *
 * Every function must be called on the main thread.
 *
 * @param loadAd function that loads one ad, e.g. `{ id, request, cb -> AdMob.loadRewardedInterstitialAd(id, request, cb) }`.
 */
@ExperimentalAdMobApi
class BufferedAdPreloader<T : FullScreenAd>(
    private val loadAd: (adUnitId: String, request: AdRequest, callback: AdLoadCallback<T>) -> Unit,
    private val maxAdAgeMillis: Long = DEFAULT_MAX_AD_AGE_MILLIS,
    private val scope: CoroutineScope = MainScope(),
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : AdPreloader<T> {

    private class BufferedAd<T>(val ad: T, val loadedAt: TimeMark)

    private inner class Entry(val configuration: PreloadConfiguration, val callback: PreloadCallback?) {
        val bufferSize: Int = (configuration.bufferSize ?: DEFAULT_BUFFER_SIZE).coerceAtLeast(1)
        val ads = ArrayDeque<BufferedAd<T>>()
        var loading = 0
        /** Number of consecutive retries (reset on a successful load) → backoff 5s, 10s, 20s… */
        var retryAttempts = 0
        var retryJob: Job? = null
        var destroyed = false
    }

    private val entries = mutableMapOf<String, Entry>()

    override fun start(preloadId: String, configuration: PreloadConfiguration, callback: PreloadCallback?): Boolean {
        if (preloadId in entries) return false
        val entry = Entry(configuration, callback)
        entries[preloadId] = entry
        fill(preloadId, entry)
        return true
    }

    override fun isAdAvailable(preloadId: String): Boolean = getNumAdsAvailable(preloadId) > 0

    override fun getNumAdsAvailable(preloadId: String): Int {
        val entry = entries[preloadId] ?: return 0
        dropExpired(preloadId, entry)
        return entry.ads.size
    }

    override fun pollAd(preloadId: String): T? {
        val entry = entries[preloadId] ?: return null
        dropExpired(preloadId, entry)
        val ad = entry.ads.removeFirstOrNull()?.ad ?: return null
        if (entry.ads.isEmpty()) entry.callback?.onAdsExhausted(preloadId)
        fill(preloadId, entry)
        return ad
    }

    override fun getConfiguration(preloadId: String): PreloadConfiguration? = entries[preloadId]?.configuration

    override fun destroy(preloadId: String): Boolean {
        val entry = entries.remove(preloadId) ?: return false
        entry.destroyed = true
        entry.retryJob?.cancel()
        entry.ads.clear()
        return true
    }

    override fun destroyAll() {
        entries.keys.toList().forEach(::destroy)
    }

    private fun fill(preloadId: String, entry: Entry) {
        if (entry.destroyed || entry.retryJob?.isActive == true) return
        repeat(entry.bufferSize - entry.ads.size - entry.loading) { loadOne(preloadId, entry) }
    }

    private fun loadOne(preloadId: String, entry: Entry) {
        entry.loading++
        loadAd(entry.configuration.adUnitId, entry.configuration.request, object : AdLoadCallback<T>() {
            override fun onAdLoaded(ad: T) {
                entry.loading--
                if (entry.destroyed) return
                entry.retryAttempts = 0
                entry.ads.addLast(BufferedAd(ad, timeSource.markNow()))
                entry.callback?.onAdPreloaded(preloadId, ad.responseInfo)
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                entry.loading--
                if (entry.destroyed) return
                entry.callback?.onAdFailedToPreload(preloadId, error)
                scheduleRetry(preloadId, entry)
            }
        })
    }

    private fun scheduleRetry(preloadId: String, entry: Entry) {
        if (entry.retryJob?.isActive == true) return
        val backoff = min(MAX_RETRY_DELAY_MILLIS, BASE_RETRY_DELAY_MILLIS shl entry.retryAttempts.coerceAtMost(10))
        entry.retryAttempts++
        entry.retryJob = scope.launch {
            delay(backoff)
            entry.retryJob = null
            fill(preloadId, entry)
        }
    }

    private fun dropExpired(preloadId: String, entry: Entry) {
        var dropped = false
        while (entry.ads.firstOrNull()?.let { it.loadedAt.elapsedNow().inWholeMilliseconds > maxAdAgeMillis } == true) {
            entry.ads.removeFirst()
            dropped = true
        }
        if (dropped) fill(preloadId, entry)
    }

    companion object {
        const val DEFAULT_BUFFER_SIZE: Int = 2

        /** Interstitial / rewarded ads expire after 1 hour. */
        const val DEFAULT_MAX_AD_AGE_MILLIS: Long = 60 * 60 * 1000L

        /** App open ads expire after 4 hours. */
        const val APP_OPEN_MAX_AD_AGE_MILLIS: Long = 4 * 60 * 60 * 1000L

        private const val BASE_RETRY_DELAY_MILLIS: Long = 5_000L
        private const val MAX_RETRY_DELAY_MILLIS: Long = 5 * 60 * 1000L
    }
}
