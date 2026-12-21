package com.teh.software.tehkmpadmob.sample.examples

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.teh.software.tehkmpadmob.sample.AppOpenAdManager
import com.teh.software.tehkmpadmob.sample.ui.ButtonRow
import com.teh.software.tehkmpadmob.sample.ui.Caption
import com.teh.software.tehkmpadmob.sample.ui.Card
import com.teh.software.tehkmpadmob.sample.ui.InfoLine
import com.teh.software.tehkmpadmob.sample.ui.SampleButton
import com.teh.software.tehkmpadmob.sample.ui.SampleCheckbox
import com.teh.software.tehkmpadmob.sample.ui.SampleScaffold
import com.teh.software.tehkmpadmob.sample.ui.SampleText
import kotlinx.coroutines.delay

/** Like `AppOpenFragment` + `MyApplication` (Android) / AppOpenExample (iOS). */
@Composable
internal fun AppOpenScreen(onBack: () -> Unit) {
    DisposableEffect(Unit) {
        AppOpenAdManager.isAppOpenScreenVisible = true
        onDispose { AppOpenAdManager.isAppOpenScreenVisible = false }
    }
    val available by produceState(false) {
        while (true) {
            value = AppOpenAdManager.isAdAvailable()
            delay(500)
        }
    }

    SampleScaffold("App open", onBack) {
        ScrollContent {
            Card {
                SampleText("Send the app to the background and reopen it to see the app open ad.")
                Caption(
                    "On this screen the app open ad always shows when you return to the app. Turn on the option below to show it on every return " +
                        "and also on the splash at launch (the option is saved).",
                )
                SampleCheckbox("Show app open on every app start", AppOpenAdManager.showOnAllStarts) {
                    AppOpenAdManager.updateShowOnAllStarts(it)
                }
            }
            Card {
                InfoLine("Ad loaded (valid for 4 hours)", if (available) "yes" else "no")
                ButtonRow {
                    SampleButton("Load") { AppOpenAdManager.loadAd() }
                    SampleButton("Show ngay", enabled = available) { AppOpenAdManager.showAdIfAvailable() }
                }
            }
        }
    }
}
