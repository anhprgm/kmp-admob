package com.teh.software.tehkmpadmob.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.sample.examples.AppOpenScreen
import com.teh.software.tehkmpadmob.sample.examples.BannerScreen
import com.teh.software.tehkmpadmob.sample.examples.BannerSizesScreen
import com.teh.software.tehkmpadmob.sample.examples.CollapsibleBannerScreen
import com.teh.software.tehkmpadmob.sample.examples.ConsentScreen
import com.teh.software.tehkmpadmob.sample.examples.InlineBannerScreen
import com.teh.software.tehkmpadmob.sample.examples.InterstitialScreen
import com.teh.software.tehkmpadmob.sample.examples.InterstitialSingleLoadScreen
import com.teh.software.tehkmpadmob.sample.examples.NativeScreen
import com.teh.software.tehkmpadmob.sample.examples.NativeTemplateScreen
import com.teh.software.tehkmpadmob.sample.examples.PreloadingScreen
import com.teh.software.tehkmpadmob.sample.examples.RewardedInterstitialScreen
import com.teh.software.tehkmpadmob.sample.examples.RewardedInterstitialSingleLoadScreen
import com.teh.software.tehkmpadmob.sample.examples.RewardedScreen
import com.teh.software.tehkmpadmob.sample.examples.RewardedSingleLoadScreen
import com.teh.software.tehkmpadmob.sample.examples.SdkToolsScreen
import com.teh.software.tehkmpadmob.sample.ui.Caption
import com.teh.software.tehkmpadmob.sample.ui.SampleColors
import com.teh.software.tehkmpadmob.sample.ui.SampleScaffold
import com.teh.software.tehkmpadmob.sample.ui.SampleText
import com.teh.software.tehkmpadmob.sample.ui.TopBarAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

/** List of examples, following the NextGenExample (Android) and SwiftUIDemo / APIDemo (iOS) menus. */
internal enum class Example(val title: String, val subtitle: String, val needsAds: Boolean = true) {
    APP_OPEN("App open", "Shown when returning to the app, AppOpenAdManager"),
    BANNER("Banner", "Large anchored adaptive, anchored to the bottom"),
    COLLAPSIBLE_BANNER("Collapsible banner", "Anchored adaptive + extras collapsible"),
    INLINE_BANNER("Inline adaptive banner", "Banner inside a scrolling list"),
    BANNER_SIZES("Banner sizes", "Fixed 320x50 / 320x100 / 300x250, inline with max height"),
    INTERSTITIAL("Interstitial", "Game + SDK preloader"),
    INTERSTITIAL_SINGLE_LOAD("Interstitial (single load)", "Game + load one ad at a time, showAndAwait"),
    NATIVE("Native", "Custom layout built with AdMobNativeAd, image / video"),
    NATIVE_TEMPLATE("Native template", "NativeAdTemplate SMALL / MEDIUM from the library"),
    PRELOADING("Preloading", "App open, interstitial, rewarded, rewarded interstitial"),
    REWARDED("Rewarded", "Game + coins, SDK preloader"),
    REWARDED_SINGLE_LOAD("Rewarded (single load)", "Load one ad at a time, showAndAwait returns the reward"),
    REWARDED_INTERSTITIAL("Rewarded interstitial", "Countdown dialog, BufferedAdPreloader"),
    REWARDED_INTERSTITIAL_SINGLE_LOAD("Rewarded interstitial (single load)", "Countdown dialog, load one ad at a time"),
    CONSENT("Consent (UMP)", "Status, debug geography, form, reset", needsAds = false),
    SDK_TOOLS("SDK & debug", "Version, init, request configuration, volume, Ad Inspector", needsAds = false),
}

/** Process-scoped state (the splash does not run again if the Activity is recreated). */
private object SampleState {
    var splashDone by mutableStateOf(false)
}

/** Root screen of the sample app, shared by Android / iOS. */
@Composable
fun App() {
    LaunchedEffect(Unit) { AppOpenAdManager.registerForegroundObserver() }
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    val example = current?.let { Example.valueOf(it) }

    Box(Modifier.fillMaxSize()) {
        when {
            !SampleState.splashDone -> SplashScreen(onDone = { SampleState.splashDone = true })
            example == null -> MenuScreen(onOpen = { current = it.name })
            else -> {
                PlatformBackHandler(enabled = true) { current = null }
                ExampleScreen(example, onBack = { current = null })
            }
        }
        Toaster.Host(
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 80.dp),
        )
    }
}

/**
 * Like `SplashActivity` (Android) / `MenuView.onAppear` (iOS): consent → initialize the SDK → load app open.
 * With "app open on every start" enabled, waits up to 5 seconds to show the app open ad right on the splash.
 */
@Composable
private fun SplashScreen(onDone: () -> Unit) {
    var status by remember { mutableStateOf("Getting consent…") }
    LaunchedEffect(Unit) {
        val consent = GoogleMobileAdsConsentManager
        // Use the consent from the previous launch to initialize early, as the Google examples do.
        if (consent.canRequestAds) consent.startGoogleMobileAdsSdk()
        consent.gatherConsent()
        consent.startGoogleMobileAdsSdk()

        if (AppOpenAdManager.showOnAllStarts && consent.canRequestAds) {
            status = "Waiting for app open ad…"
            withTimeoutOrNull(5.seconds) {
                while (!AppOpenAdManager.isAdAvailable()) delay(200)
            }
            suspendCancellableCoroutine { cont ->
                AppOpenAdManager.showAdIfAvailable { if (cont.isActive) cont.resume(Unit) }
            }
        }
        onDone()
    }
    Box(Modifier.fillMaxSize().background(SampleColors.primary), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SampleText("KMP AdMob", color = SampleColors.onPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            SampleText(status, color = SampleColors.onPrimary)
        }
    }
}

@Composable
private fun MenuScreen(onOpen: (Example) -> Unit) {
    val version = GoogleMobileAdsConsentManager.version
    val canRequestAds = remember(version) { GoogleMobileAdsConsentManager.canRequestAds }
    val privacyRequired = remember(version) { GoogleMobileAdsConsentManager.isPrivacyOptionsRequired }
    val initialized = GoogleMobileAdsConsentManager.isMobileAdsInitialized
    val scope = rememberCoroutineScope()

    SampleScaffold(
        title = "KMP AdMob",
        actions = {
            TopBarAction("Privacy", enabled = privacyRequired) {
                scope.launch {
                    GoogleMobileAdsConsentManager.showPrivacyOptionsForm()?.let { Toaster.show(it.message) }
                }
            }
            TopBarAction("Inspector") {
                AdMob.openAdInspector { error -> error?.let { Toaster.show("Ad Inspector: ${it.reason} ${it.message}") } }
            }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Caption("$platformName · GMA ${AdMob.sdkVersion}")
                    Caption(
                        "SDK: " + (if (initialized) "initialized" else "not initialized") +
                            " · Consent: " + (if (canRequestAds) "can request ads" else "cannot request ads"),
                    )
                    Caption("Google test ad units only.")
                }
            }
            items(Example.entries) { item ->
                val enabled = canRequestAds || !item.needsAds
                Column(
                    Modifier.fillMaxWidth()
                        .clickable(enabled = enabled) { onOpen(item) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    SampleText(
                        item.title,
                        color = if (enabled) SampleColors.text else SampleColors.disabled,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Caption(item.subtitle)
                }
            }
        }
    }
}

@Composable
private fun ExampleScreen(example: Example, onBack: () -> Unit) {
    when (example) {
        Example.APP_OPEN -> AppOpenScreen(onBack)
        Example.BANNER -> BannerScreen(onBack)
        Example.COLLAPSIBLE_BANNER -> CollapsibleBannerScreen(onBack)
        Example.INLINE_BANNER -> InlineBannerScreen(onBack)
        Example.BANNER_SIZES -> BannerSizesScreen(onBack)
        Example.INTERSTITIAL -> InterstitialScreen(onBack)
        Example.INTERSTITIAL_SINGLE_LOAD -> InterstitialSingleLoadScreen(onBack)
        Example.NATIVE -> NativeScreen(onBack)
        Example.NATIVE_TEMPLATE -> NativeTemplateScreen(onBack)
        Example.PRELOADING -> PreloadingScreen(onBack)
        Example.REWARDED -> RewardedScreen(onBack)
        Example.REWARDED_SINGLE_LOAD -> RewardedSingleLoadScreen(onBack)
        Example.REWARDED_INTERSTITIAL -> RewardedInterstitialScreen(onBack)
        Example.REWARDED_INTERSTITIAL_SINGLE_LOAD -> RewardedInterstitialSingleLoadScreen(onBack)
        Example.CONSENT -> ConsentScreen(onBack)
        Example.SDK_TOOLS -> SdkToolsScreen(onBack)
    }
}
