package com.teh.software.tehkmpadmob.sample

import com.teh.software.tehkmpadmob.AdError
import com.teh.software.tehkmpadmob.fullscreen.FullScreenAd
import com.teh.software.tehkmpadmob.fullscreen.FullScreenContentCallback

/** Attaches logging callbacks to a full-screen ad, like `adEventCallback` in the Google examples. */
internal fun FullScreenAd.attachLogging(name: String, onDismissed: () -> Unit = {}) {
    logDebug("$name: response ${responseInfo.responseId} (${responseInfo.mediationAdapterClassName})")
    fullScreenContentCallback = object : FullScreenContentCallback() {
        override fun onAdShowedFullScreenContent() = Toaster.show("$name ad shown.")
        override fun onAdImpression() = logDebug("$name ad: impression")
        override fun onAdClicked() = logDebug("$name ad: click")

        override fun onAdDismissedFullScreenContent() {
            Toaster.show("$name ad dismissed.")
            onDismissed()
        }

        override fun onAdFailedToShowFullScreenContent(error: AdError) {
            Toaster.show("$name ad failed to show: ${error.reason}")
            logDebug(error.toString())
        }
    }
    onPaidEventListener = { value ->
        logDebug("$name ad: paid ${value.valueMicros} ${value.currencyCode} (${value.precisionType})")
    }
}
