package com.teh.software.tehkmpadmob.sample.examples

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.fullscreen.FullScreenAd
import com.teh.software.tehkmpadmob.preload.AdPreloader
import com.teh.software.tehkmpadmob.sample.Preloads
import com.teh.software.tehkmpadmob.sample.Toaster
import com.teh.software.tehkmpadmob.sample.attachLogging
import com.teh.software.tehkmpadmob.sample.testAdUnits
import com.teh.software.tehkmpadmob.sample.ui.ButtonRow
import com.teh.software.tehkmpadmob.sample.ui.Caption
import com.teh.software.tehkmpadmob.sample.ui.Card
import com.teh.software.tehkmpadmob.sample.ui.InfoLine
import com.teh.software.tehkmpadmob.sample.ui.SampleButton
import com.teh.software.tehkmpadmob.sample.ui.SampleScaffold
import com.teh.software.tehkmpadmob.sample.ui.SampleText
import kotlinx.coroutines.delay

/** Like `PreloadMainFragment` (Android) / `AdMobAdPreloadingViewController` (iOS). */
@Composable
internal fun PreloadingScreen(onBack: () -> Unit) {
    LaunchedEffect(Unit) {
        Preloads.startAppOpen()
        Preloads.startInterstitial()
        Preloads.startRewarded()
        Preloads.startRewardedInterstitial()
    }
    val version = Preloads.version
    // The preloader refills itself and drops expired ads: re-read every second.
    val tick by produceState(0) {
        while (true) {
            delay(1_000)
            value++
        }
    }

    SampleScaffold("Preloading", onBack) {
        ScrollContent {
            Caption("preloadId = ad unit id. Taking an ad out makes the preloader load a replacement. Preload is a beta API (@ExperimentalAdMobApi).")
            PreloadCard("App open", AdMob.appOpenPreloader, testAdUnits.appOpen, version, tick, Preloads::startAppOpen) { it.show() }
            PreloadCard("Interstitial", AdMob.interstitialPreloader, testAdUnits.interstitial, version, tick, Preloads::startInterstitial) {
                it.show()
            }
            PreloadCard("Rewarded", AdMob.rewardedPreloader, testAdUnits.rewarded, version, tick, Preloads::startRewarded) { ad ->
                ad.show { reward -> Toaster.show("Reward earned: ${reward.amount} ${reward.type}") }
            }
            PreloadCard(
                "Rewarded interstitial (BufferedAdPreloader)",
                Preloads.rewardedInterstitial,
                testAdUnits.rewardedInterstitial,
                version,
                tick,
                Preloads::startRewardedInterstitial,
            ) { ad -> ad.show { reward -> Toaster.show("Reward earned: ${reward.amount} ${reward.type}") } }
        }
    }
}

@Composable
private fun <T : FullScreenAd> PreloadCard(
    title: String,
    preloader: AdPreloader<T>,
    preloadId: String,
    version: Int,
    tick: Int,
    start: () -> Boolean,
    show: (T) -> Unit,
) {
    val count = remember(version, tick) { preloader.getNumAdsAvailable(preloadId) }
    val started = remember(version, tick) { preloader.getConfiguration(preloadId) != null }
    Card {
        SampleText(title, fontWeight = FontWeight.Bold)
        InfoLine("Status", if (!started) "Stopped" else if (count > 0) "Available ($count)" else "Exhausted")
        ButtonRow {
            SampleButton("Show", enabled = count > 0) {
                preloader.pollAd(preloadId)?.let { ad ->
                    ad.attachLogging(title)
                    show(ad)
                }
                Preloads.changed()
            }
            if (started) {
                SampleButton("Stop preload") {
                    preloader.destroy(preloadId)
                    Preloads.changed()
                }
            } else {
                SampleButton("Start") {
                    start()
                    Preloads.changed()
                }
            }
        }
    }
}
