package com.teh.software.tehkmpadmob.sample

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.teh.software.tehkmpadmob.AdError
import com.teh.software.tehkmpadmob.AdErrorReason
import com.teh.software.tehkmpadmob.AdLoadCallback
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.LoadAdError
import com.teh.software.tehkmpadmob.fullscreen.AppOpenAd
import com.teh.software.tehkmpadmob.fullscreen.FullScreenContentCallback
import kotlin.time.Duration.Companion.hours
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Like `AppOpenAdManager` in the Google examples: loads one app open ad and shows it when the app returns to the foreground. */
internal object AppOpenAdManager {
    private const val KEY_SHOW_APP_OPEN_AD_ON_ALL_STARTS = "show_app_open_ad_on_all_starts"

    private var appOpenAd: AppOpenAd? = null
    private var loadTime: TimeMark? = null
    private var isLoadingAd = false
    private var foregroundObserverRegistered = false

    var isShowingAd = false
        private set

    /** The App open screen is open: show on return to the app (like `isAppOpenFragment` in `MyApplication`). */
    var isAppOpenScreenVisible = false

    /** The "show app open ad on all starts" switch of the Google example, persisted between app launches. */
    var showOnAllStarts by mutableStateOf(prefGetBoolean(KEY_SHOW_APP_OPEN_AD_ON_ALL_STARTS, false))
        private set

    fun updateShowOnAllStarts(value: Boolean) {
        showOnAllStarts = value
        prefPutBoolean(KEY_SHOW_APP_OPEN_AD_ON_ALL_STARTS, value)
    }

    fun registerForegroundObserver() {
        if (foregroundObserverRegistered) return
        foregroundObserverRegistered = true
        observeAppForeground {
            if (showOnAllStarts || isAppOpenScreenVisible) showAdIfAvailable()
        }
    }

    fun loadAd() {
        if (isLoadingAd || isAdAvailable()) {
            logDebug("App open: loading or an ad is already available.")
            return
        }
        isLoadingAd = true
        AdMob.loadAppOpenAd(
            testAdUnits.appOpen,
            AdRequest(),
            object : AdLoadCallback<AppOpenAd>() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    loadTime = TimeSource.Monotonic.markNow()
                    isLoadingAd = false
                    Toaster.show("App open ad loaded.")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingAd = false
                    Toaster.show("App open ad failed to load: ${error.reason}")
                    logDebug(error.toString())
                }
            },
        )
    }

    /** An app open ad expires after 4 hours. */
    fun isAdAvailable(): Boolean {
        val loadedAt = loadTime ?: return false
        return appOpenAd != null && loadedAt.elapsedNow() < 4.hours
    }

    fun showAdIfAvailable(onShowAdComplete: (() -> Unit)? = null) {
        if (isShowingAd) {
            logDebug("App open ad is showing.")
            onShowAdComplete?.invoke()
            return
        }
        val ad = appOpenAd
        if (ad == null || !isAdAvailable()) {
            logDebug("App open ad is not ready.")
            onShowAdComplete?.invoke()
            loadAd()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() = Toaster.show("App open ad shown.")
            override fun onAdImpression() = logDebug("App open ad: impression")
            override fun onAdClicked() = logDebug("App open ad: click")

            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingAd = false
                Toaster.show("App open ad dismissed.")
                onShowAdComplete?.invoke()
                loadAd()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                isShowingAd = false
                // App in the background: the library has not touched the ad, keep it to show next time.
                if (error.reason != AdErrorReason.APP_NOT_FOREGROUND) appOpenAd = null
                Toaster.show("App open ad failed to show: ${error.reason}")
                onShowAdComplete?.invoke()
                loadAd()
            }
        }
        ad.onPaidEventListener = { value -> logDebug("App open ad: paid ${value.valueMicros} ${value.currencyCode}") }
        isShowingAd = true
        ad.show()
    }
}
