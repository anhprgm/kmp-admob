package com.teh.software.tehkmpadmob.sample.examples

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.MaxAdContentRating
import com.teh.software.tehkmpadmob.sample.GoogleMobileAdsConsentManager
import com.teh.software.tehkmpadmob.sample.SampleConfig
import com.teh.software.tehkmpadmob.sample.Toaster
import com.teh.software.tehkmpadmob.sample.platformName
import com.teh.software.tehkmpadmob.sample.testAdUnits
import com.teh.software.tehkmpadmob.sample.ui.ButtonRow
import com.teh.software.tehkmpadmob.sample.ui.Caption
import com.teh.software.tehkmpadmob.sample.ui.Card
import com.teh.software.tehkmpadmob.sample.ui.ChoiceChips
import com.teh.software.tehkmpadmob.sample.ui.InfoLine
import com.teh.software.tehkmpadmob.sample.ui.SampleButton
import com.teh.software.tehkmpadmob.sample.ui.SampleCheckbox
import com.teh.software.tehkmpadmob.sample.ui.SampleScaffold
import com.teh.software.tehkmpadmob.sample.ui.SectionTitle

/** The SDK part of `AdMobSdk`: version, init, request configuration, volume, debug tools (Google snippets). */
@Composable
internal fun SdkToolsScreen(onBack: () -> Unit) {
    val manager = GoogleMobileAdsConsentManager
    val version = manager.version
    val initialized = manager.isMobileAdsInitialized
    val adapters = remember(version, initialized) { AdMob.initializationStatus?.adapterStatusMap.orEmpty() }
    var rating by remember { mutableStateOf(AdMob.requestConfiguration.maxAdContentRating) }
    var muted by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(1f) }

    SampleScaffold("SDK & debug", onBack) {
        ScrollContent {
            Card {
                InfoLine("Platform", platformName)
                InfoLine("sdkVersion", AdMob.sdkVersion)
                InfoLine("isInitialized", AdMob.isInitialized.toString())
                InfoLine("Declared test device ids", SampleConfig.TEST_DEVICE_HASHED_IDS.size.toString())
                adapters.forEach { (name, status) ->
                    InfoLine(name.substringAfterLast('.'), "${status.state} ${status.latencyMillis}ms")
                }
                if (!initialized) {
                    ButtonRow {
                        SampleButton("Initialize SDK (if consent allows)") { manager.startGoogleMobileAdsSdk() }
                    }
                }
                Caption("disableMediationInitialization() must be called before initialize(); the sample initializes on the splash, so there is no button.")
            }
            Card {
                SectionTitle("Request configuration")
                Caption("maxAdContentRating")
                ChoiceChips(listOf<MaxAdContentRating?>(null) + MaxAdContentRating.entries, rating, { it?.name ?: "Default" }) {
                    rating = it
                    AdMob.requestConfiguration = AdMob.requestConfiguration.copy(maxAdContentRating = it)
                    Toaster.show("maxAdContentRating = ${it?.name ?: "default"}")
                }
            }
            Card {
                SectionTitle("Video ad audio")
                SampleCheckbox("setAppMuted", muted) {
                    muted = it
                    AdMob.setAppMuted(it)
                }
                ChoiceChips(listOf(0f, 0.5f, 1f), volume, { "Volume $it" }) {
                    volume = it
                    AdMob.setAppVolume(it)
                }
            }
            Card {
                SectionTitle("Debug tools")
                Caption("Works right away on an emulator. A real device must be a test device: declare its hashed id in SampleConfig.")
                ButtonRow {
                    SampleButton("Ad Inspector") {
                        AdMob.openAdInspector { error ->
                            Toaster.show(if (error == null) "Ad Inspector closed." else "Ad Inspector: ${error.reason}")
                        }
                    }
                    SampleButton("Debug menu (interstitial)") { AdMob.openDebugMenu(testAdUnits.interstitial) }
                }
            }
        }
    }
}
