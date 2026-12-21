package com.teh.software.tehkmpadmob.sample.examples

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.consent.DebugGeography
import com.teh.software.tehkmpadmob.consent.FormError
import com.teh.software.tehkmpadmob.loadAndShowConsentFormIfRequired
import com.teh.software.tehkmpadmob.requestConsentInfoUpdate
import com.teh.software.tehkmpadmob.sample.GoogleMobileAdsConsentManager
import com.teh.software.tehkmpadmob.sample.Toaster
import com.teh.software.tehkmpadmob.sample.ui.ButtonRow
import com.teh.software.tehkmpadmob.sample.ui.Caption
import com.teh.software.tehkmpadmob.sample.ui.Card
import com.teh.software.tehkmpadmob.sample.ui.ChoiceChips
import com.teh.software.tehkmpadmob.sample.ui.InfoLine
import com.teh.software.tehkmpadmob.sample.ui.SampleButton
import com.teh.software.tehkmpadmob.sample.ui.SampleScaffold
import com.teh.software.tehkmpadmob.sample.ui.SectionTitle
import com.teh.software.tehkmpadmob.show
import kotlinx.coroutines.launch

private fun report(action: String, error: FormError?) {
    Toaster.show(if (error == null) "$action: done" else "$action error ${error.reason}: ${error.message}")
}

/** The UMP functions of `ConsentManager` (the Google examples wrap them in `GoogleMobileAdsConsentManager` + UMP snippets). */
@Composable
internal fun ConsentScreen(onBack: () -> Unit) {
    val manager = GoogleMobileAdsConsentManager
    val version = manager.version
    val consent = AdMob.consent
    val consentStatus = remember(version) { consent.consentStatus }
    val canRequestAds = remember(version) { consent.canRequestAds }
    val formAvailable = remember(version) { consent.isConsentFormAvailable }
    val privacyStatus = remember(version) { consent.privacyOptionsRequirementStatus }
    val scope = rememberCoroutineScope()

    SampleScaffold("Consent (UMP)", onBack) {
        ScrollContent {
            Card {
                InfoLine("consentStatus", consentStatus.name)
                InfoLine("canRequestAds", canRequestAds.toString())
                InfoLine("isConsentFormAvailable", formAvailable.toString())
                InfoLine("privacyOptionsRequirementStatus", privacyStatus.name)
            }
            Card {
                SectionTitle("Debug geography")
                ChoiceChips(
                    listOf(DebugGeography.DISABLED, DebugGeography.EEA, DebugGeography.REGULATED_US_STATE, DebugGeography.OTHER),
                    manager.debugGeography,
                    { it.name },
                ) { manager.debugGeography = it }
                Caption(
                    "Only works on UMP test devices (Android emulator, iOS simulator, or a device whose hashed id is in " +
                        "SampleConfig). To try the form: pick EEA → Reset → Gather consent.",
                )
            }
            Card {
                ButtonRow {
                    SampleButton("Gather consent") {
                        scope.launch {
                            report("Gather consent", manager.gatherConsent())
                            manager.startGoogleMobileAdsSdk()
                        }
                    }
                    SampleButton("Request consent info") {
                        scope.launch {
                            report("Request consent info", consent.requestConsentInfoUpdate(manager.requestParameters()))
                            manager.notifyChanged()
                        }
                    }
                    SampleButton("Load & show form if required") {
                        scope.launch {
                            report("Load & show form", consent.loadAndShowConsentFormIfRequired())
                            manager.notifyChanged()
                        }
                    }
                    SampleButton("Load form, then show") {
                        consent.loadConsentForm(
                            onLoaded = { form ->
                                scope.launch {
                                    report("Consent form", form.show())
                                    manager.notifyChanged()
                                }
                            },
                            onFailure = { error -> report("Load consent form", error) },
                        )
                    }
                    SampleButton("Privacy options form") {
                        scope.launch { report("Privacy options form", manager.showPrivacyOptionsForm()) }
                    }
                    SampleButton("Reset") {
                        consent.reset()
                        manager.notifyChanged()
                        Toaster.show("Consent reset.")
                    }
                }
            }
        }
    }
}
