# KmpAdMob

A Kotlin Multiplatform library that wraps the Google Mobile Ads SDK (AdMob) and the User Messaging Platform (UMP,
consent) for Android and iOS.

> **Maven Central:** `io.github.anhprgm:kmp-admob:0.1.0` (core) and `io.github.anhprgm:kmp-admob-compose:0.1.0`
> (composables, depends on the core). Setup: [Android](#android-setup), [iOS](#ios-setup). The sample app in
> [`sample/`](../sample) uses the modules directly through `project(...)`.

| Module | Contents |
|---|---|
| `:KmpAdMob` | Common API for every AdMob / UMP feature (no UI framework dependency) |
| `:KmpAdMobCompose` | Shared composables (Compose Multiplatform 1.11.1): `AdMobBanner`, `AdMobNativeAd`, `NativeAdTemplate` |

| | Android | iOS |
|---|---|---|
| SDK | `ads-mobile-sdk` 1.7.0 (Next-Gen), `user-messaging-platform` 4.0.0 | Google Mobile Ads SDK 13.11.0 (includes UserMessagingPlatform 3.1.0) |
| Implementation | Kotlin, inside the library (`androidMain`) | Swift, inside the app (`ios/KmpAdMob`), installed into the library at startup |

## Structure

| Directory / package | Contents |
|---|---|
| `commonMain` `com.teh.software.tehkmpadmob` | `AdMob` (entry point), `AdMobSdk`, `PlatformActivity`, `AdRequest`, `RequestConfiguration`, `InitializationStatus`, `AdError` / `LoadAdError` / `AdErrorReason`, `ResponseInfo`, `AdValue`, `AdListener`, `AdLoadCallback`, `VideoController`, `suspend` helpers |
| `commonMain` `.fullscreen` | `InterstitialAd`, `RewardedAd`, `RewardedInterstitialAd`, `AppOpenAd`, `FullScreenContentCallback`, `RewardItem`, `ServerSideVerificationOptions` |
| `commonMain` `.banner` | `BannerAd`, `AdSize` (fixed / anchored adaptive / inline adaptive / fluid), `CollapsiblePlacement` |
| `commonMain` `.nativead` | `NativeAd`, `NativeAdLoader`, `NativeAdListener`, `NativeAdOptions`, `MediaContent`, `VideoOptions`, `NativeAdAsset` |
| `commonMain` `.consent` | `ConsentManager` (UMP), `ConsentForm`, `ConsentStatus`, `ConsentRequestParameters`, `ConsentDebugSettings`, `FormError` |
| `commonMain` `.preload` | `AdPreloader` (beta, requires `@OptIn(ExperimentalAdMobApi::class)`), `BufferedAdPreloader` |
| `androidMain` | `AdMobAndroid` (initializes itself through androidx.startup), `com.teh.software.tehkmpadmob.platform.*`: the Android implementation |
| `iosMain` | `AdMobIos` (where the Swift implementation is installed), `IosBannerAd`, the `BannerAd.adView` extension, `IosNativeAd` / `IosNativeAdOverlay` / `IosNativeAdImage` (for the Compose module) |
| `ios/KmpAdMob/*.swift` | The iOS implementation in Swift: copy it into the iOS app |
| `KmpAdMobCompose` `com.teh.software.tehkmpadmob.compose` | `AdMobBanner`, `AdMobNativeAd` + `NativeAdScope` (`NativeAdHeadlineView`, `NativeAdMediaView`...), `rememberNativeAd`, `NativeAdTemplate`, `rememberNativeAdImageBitmap` / `NativeAdImage.toImageBitmap()` |

Every function and property has KDoc naming the corresponding native API in the form `Android: … | iOS: …`.

## Conventions

- Call the API on the main thread. Callbacks are delivered on the main thread as well.
- `activity: PlatformActivity? = null` (Android `Activity`, iOS `UIViewController`): pass `null` and the library uses the screen currently on display.
- Android needs no `Context`: the library picks up the application context when the app starts.
- Showing a full-screen ad while the app is in the background fails immediately with `reason = APP_NOT_FOREGROUND`
  without calling the SDK. The ad is not consumed: show it again once the user is back. `canShow()` also returns
  `false` in the meantime.
- Calls made before `initialize()` completes: Android queues both loads and preloads (Next-Gen throws when called too
  early); iOS queues only preloads (early loads are accepted by the SDK). Queued calls run once the SDK is up. If
  `initialize()` is never called, they never complete.
- Errors carry the platform's original `code` / `domain` plus a normalized `reason`. Common code should use `reason`.

## Usage (common code)

```kotlin
// 1. Consent + initialize
AdMob.consent.gatherConsent()
if (AdMob.consent.canRequestAds) {
    AdMob.requestConfiguration = RequestConfiguration(testDeviceIds = listOf("..."))
    AdMob.awaitInitialization()
}

// 2. Interstitial
when (val r = AdMob.loadInterstitialAd("ca-app-pub-xxx/yyy")) {
    is AdLoadResult.Success -> {
        r.ad.onPaidEventListener = { value -> logRevenue(value.valueMicros, value.currencyCode) }
        r.ad.showAndAwait()          // suspends until the user dismisses the ad
    }
    is AdLoadResult.Failure -> println(r.error.reason)
}

// 3. Rewarded
val reward = (AdMob.loadRewardedAd("...").getOrNull()?.showAndAwait() as? AdShowResult.Dismissed)?.reward

// 4. Collapsible banner
val banner = AdMob.createBannerAd("...", AdSize.AnchoredAdaptive())
banner.loadAd(collapsible = CollapsiblePlacement.BOTTOM)

// 5. Native
val native = AdMob.loadNativeAd("...", options = NativeAdOptions(mediaAspectRatio = MediaAspectRatio.LANDSCAPE))

// 6. "Privacy settings" button
if (AdMob.consent.privacyOptionsRequirementStatus == PrivacyOptionsRequirementStatus.REQUIRED) {
    AdMob.consent.showPrivacyOptionsForm()
}

// 7. Preload (beta)
@OptIn(ExperimentalAdMobApi::class)
fun preload() {
    AdMob.interstitialPreloader.start("main", PreloadConfiguration("ca-app-pub-xxx/yyy"))
    // ... later
    AdMob.interstitialPreloader.pollAd("main")?.show()
}
```

Preloading uses Google's preloaders on both platforms: they refill, retry and replace ads that are about to expire on
their own. According to Google's iOS documentation, an app holds at most 6 preloaded ads in total, across all formats
and all `preloadId`s.

Callback-based APIs (`loadInterstitialAd(id, request, callback)`...) remain available for platform code and Swift.

### Displaying banner / native ads

With Compose Multiplatform, see [Compose](#compose-multiplatform-module-kmpadmobcompose). Without Compose:

| | Android | iOS |
|---|---|---|
| Banner | Add `banner.adView` (`import com.teh.software.tehkmpadmob.platform.adView`) to your layout | Swift: add `(banner as! KmpBannerAd).bannerView` to the view hierarchy |
| Native | Build a `NativeAdView` (package `ads.mobile.sdk.nativead`), then call `registerNativeAd(ad.androidNativeAd, mediaView)` | Swift: `nativeAdView.nativeAd = (ad as! KmpNativeAd).nativeAd` |
| Native image (platform type) | `image.drawable` | Swift: `(image as! KmpNativeAdImage).uiImage` |

Keep a reference to the `BannerAd` until you call `destroy()`.

## Compose Multiplatform (module `:KmpAdMobCompose`)

```kotlin
// Banner: created, loaded, paused/resumed with the lifecycle, destroyed when it leaves the composition.
AdMobBanner(
    adUnitId = "ca-app-pub-3940256099942544/9214589741",
    modifier = Modifier.fillMaxWidth(),
    adSize = AdSize.AnchoredAdaptive(),              // default; width = container width
    collapsible = CollapsiblePlacement.BOTTOM,       // optional
    onAdFailedToLoad = { error -> println(error.reason) },
)

// Native: loaded with the composable's lifecycle + a ready-made template (foundation only, no Material needed).
when (val result = rememberNativeAd("ca-app-pub-3940256099942544/2247696110")) {
    null -> Unit                                     // loading
    is AdLoadResult.Success -> NativeAdTemplate(result.ad, Modifier.fillMaxWidth())
    is AdLoadResult.Failure -> Unit
}

// Native: custom layout. Wrap each asset in its *View so the SDK registers clicks.
AdMobNativeAd(ad, Modifier.fillMaxWidth().padding(12.dp)) {
    Column {
        Row {
            rememberNativeAdImageBitmap(nativeAd.icon)?.let { icon ->
                NativeAdIconView { Image(icon, null, Modifier.size(40.dp)) }
            }
            NativeAdHeadlineView { Text(nativeAd.headline.orEmpty()) }
        }
        NativeAdMediaView(Modifier.fillMaxWidth())   // image / video, keeps the media aspect ratio
        NativeAdCallToActionView {
            Box(Modifier.background(Color.Blue).padding(12.dp)) { Text(nativeAd.callToAction.orEmpty()) }
        }
    }
}
```

| Composable | Notes |
|---|---|
| `AdMobBanner` | Creates a new banner when `adUnitId` / `adSize` changes; reloads when `request` / `collapsible` changes. Fixed and anchored adaptive sizes reserve the correct height from the start; inline adaptive has zero height until it loads. |
| `rememberNativeAd` | `null` while loading. The ad is `destroy()`ed when it leaves the composition or is reloaded. |
| `AdMobNativeAd` | Assets: `NativeAdHeadlineView`, `NativeAdBodyView`, `NativeAdCallToActionView`, `NativeAdIconView`, `NativeAdAdvertiserView`, `NativeAdStoreView`, `NativeAdPriceView`, `NativeAdStarRatingView`, `NativeAdImageView`, `NativeAdMediaView`. The SDK places AdChoices in a corner (`NativeAdOptions.adChoicesPlacement`): leave room for it. |
| `NativeAdTemplate` | `SMALL` (one row, no media) / `MEDIUM` (with media). Shows an ad badge (`adBadgeText`); colors are set with `NativeAdTemplateColors`. |

Notes:
- **Do not put a `Button` / `Modifier.clickable` inside an asset**: it swallows the ad's clicks. Draw the CTA button with
  `Box` + `background`.
- Use each asset at most once per `AdMobNativeAd`.
- Rendering:
  - Android: Google's recommended approach for Compose. A `NativeAdView` hosts a `ComposeView`; each asset is a `ComposeView` registered with the `NativeAdView`; media is a `MediaView`.
  - iOS: Compose draws the content and a transparent `GADNativeAdView` sits on top (`UIKitView`, `placedAsOverlay`). Each asset reports its position so the overlay can place a transparent `UIView` at the same spot and register it as `headlineView`, etc.; media is a real `GADMediaView`.
  - As a result, on iOS taps inside the native ad area are handled by the SDK and composables underneath receive no clicks. Dragging to scroll a list still works (`Cooperative` interop).
  - On iOS, media and AdChoices are not clipped by a Compose rounded-corner `clip`.
- Dependency: `implementation("io.github.anhprgm:kmp-admob-compose:0.1.0")` in `commonMain` (pulls in
  `kmp-admob`); inside this repo, `implementation(project(":KmpAdMobCompose"))`. The Android app needs `compileSdk` ≥ 37.
- iOS: the framework only needs to export the core library, as in [iOS setup](#ios-setup) below (Swift does not use
  the Compose module).

## Android setup

1. Add the dependency to `commonMain` (repositories: `mavenCentral()` and `google()`):
   ```kotlin
   commonMain.dependencies { implementation("io.github.anhprgm:kmp-admob:0.1.0") }
   ```
   Inside this repo the sample uses `project(":KmpAdMob")` instead.
2. Declare the App ID in the app's `AndroidManifest.xml`:
   ```xml
   <meta-data
       android:name="com.google.android.gms.ads.APPLICATION_ID"
       android:value="ca-app-pub-xxxxxxxx~yyyyyyyy" />
   ```
3. The library initializes itself through `androidx.startup` (it picks up the application context and tracks the
   current Activity). If your app disables `InitializationProvider`, call `AdMobAndroid.init(this)` in
   `Application.onCreate()`.
4. The app needs `minSdk` ≥ 24 (required by `ads-mobile-sdk`).
5. With mediation adapters, exclude the legacy SDK that the adapters pull in, otherwise you get duplicate classes:
   ```kotlin
   configurations.configureEach {
       exclude(group = "com.google.android.gms", module = "play-services-ads")
       exclude(group = "com.google.android.gms", module = "play-services-ads-lite")
   }
   ```
6. R8 / minify: no extra rules needed. The library ships `KmpAdMob/consumer-rules.pro` for the WorkManager that
   `ads-mobile-sdk` pulls in (without it, every `OneTimeWorkRequest` in a release build made with AGP 9 fails).

## iOS setup

1. **SDK:** in Xcode, add the Swift Package `https://github.com/googleads/swift-package-manager-google-mobile-ads`
   version 13.11.0 (includes UserMessagingPlatform). The library is pinned to this version because from 13.12.0
   `paidEventHandler` is deprecated (it still works; Xcode only shows a warning).
2. **Info.plist:** add `GADApplicationIdentifier` (the iOS App ID) and `SKAdNetworkItems` as described in Google's guide.
3. **The app's KMP framework** must export the library so that Swift can see its interfaces:
   ```kotlin
   kotlin {
       listOf(iosArm64(), iosSimulatorArm64()).forEach {
           it.binaries.framework {
               baseName = "Shared"
               export("io.github.anhprgm:kmp-admob:0.1.0")
           }
       }
       sourceSets.commonMain.dependencies { api("io.github.anhprgm:kmp-admob:0.1.0") }
   }
   ```
   Inside this repo the sample uses `export(project(":KmpAdMob"))` and `api(project(":KmpAdMob"))`.
4. **Copy** all of `ios/KmpAdMob/*.swift` into the iOS app target. In `KmpAdMobTypes.swift`, change
   `import Shared` to your framework's `baseName`.
   - Only this file imports the KMP framework, because many Kotlin types share names with GoogleMobileAds / UMP types
     (`InterstitialAd`, `AdSize`, `ConsentForm`...). The other files use `K*` aliases.
5. **Install the implementation** when the app starts, before any Kotlin code uses `AdMob`:
   ```swift
   @main
   struct iOSApp: App {
       init() { KmpAdMobSdk.install() }
       var body: some Scene { WindowGroup { ContentView() } }
   }
   ```
6. **Swift Language Version = Swift 5** for the app target. Under Swift 6 (strict concurrency), GoogleMobileAds'
   `@MainActor` delegates produce isolation errors.

## Platform differences

| API | Android | iOS |
|---|---|---|
| `AdMobSdk.*Preloader` | The SDK's preloader | The SDK's preloader, still in beta (`import GoogleMobileAds_Private`) |
| `AdPreloader.destroyAll()` | Stops every preloader of that format in the app | Stops only the `preloadId`s started through the library |
| `FullScreenAd.immersiveMode` | `setImmersiveMode` | Not available (the value is only stored) |
| `AdListener.onAdOpened` / `onAdClosed` | Only when the ad opens a screen inside the app. Not called when a click goes straight to the browser / Google Play; expanding a collapsible banner also calls `onAdOpened` | Follows the SDK delegate |
| `BannerAd.pause()` / `resume()` | No-op (Next-Gen handles this itself) | No-op |
| `NativeAd.images`, `requestMultipleImages` | At most 1 image | Supported |
| `NativeAdImageView` (`IMAGE` asset) | Renders, but taps do not count as clicks: use `NativeAdMediaView` | Supported |
| Custom mute (`muteThisAd`, `requestCustomMuteThisAd`) | Not available in Next-Gen | Supported |
| `VideoController.isClickToExpandEnabled` | Always `false` (cannot be read) | Supported |
| `NativeAd.adChoicesInfo` | Supported | Always `null` (use the `NativeAdView`'s `adChoicesView`) |
| `NativeAd.destroy()` | `destroy()` | Only removes the delegate / listeners |
| `AdRequest.httpTimeoutMillis` | Ignored | Ignored |
| `AdRequest.adString` for native | Loads (`loadFromAdResponse`), but `NativeAdOptions` are not applied | Loads, but `NativeAdOptions` are not applied |
| Ad Inspector errors | Detailed `reason` | `reason = UNKNOWN` (iOS does not publish specific error codes) |
| `ConsentManager.requestConsentInfoUpdate(activity)` | Uses the Activity | Not needed |
| `AdSize.AnchoredAdaptive(large = false)` | Legacy function (deprecated) | Legacy function (deprecated) |
| `AdMobBanner` with `AdSize.Fluid` | Container width, height grows to fit | Not supported yet (zero height) |
| Clicks on composables inside `AdMobNativeAd` | Normal (except composables inside assets) | No clicks (the SDK overlay is on top) |

## Not yet in the common API

- `MobileAds.registerWebView` / `MobileAds.shared.registerWebView`.

## Build & test status

- Kotlin 2.4.10, AGP 9.2.1 (plugin `com.android.kotlin.multiplatform.library`), Gradle 9.7.1: declared in the root `build.gradle.kts`.
- Compose Multiplatform 1.11.1, `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose` 2.10.0.
  Compose Multiplatform 1.13.0 requires `compileSdk` ≥ 37.1, higher than the 37 used here.
- Targets: Android (minSdk 24, compileSdk 37), `iosArm64`, `iosSimulatorArm64`.
- `assemble` / `build` of these two modules also compiles the iOS targets: the first run downloads the Kotlin/Native
  toolchain (several hundred MB).

| Area | Tested |
|---|---|
| Android | A release build (R8) was run on an emulator with Google's test ad units: all 4 full-screen formats (load, show, dismiss, reward), showing while the app is in the background, app open on returning to the app, preloaders, banners (anchored, inline, fixed, collapsible, screen rotation, reload, destroy while loading), native (loading several ads, impression, click), loads called before `initialize()`, Ad Inspector. The sample app in `sample/` (debug build, API 37 emulator) additionally exercised the UMP form with EEA debug geography, the privacy options form, native video and the debug menu. **Not run on a physical device; mediation not tested.** |
| Android tests (`:KmpAdMob`) | `./gradlew :KmpAdMob:testAndroidHostTest`: calls made before init are queued and run in order, and an SDK exception ends in `onAdFailedToLoad`; callbacks from background threads are delivered on the main thread, and exceptions thrown by app code do not crash; showing while in the background does not call the SDK and the ad stays usable; cancelling `loadNativeAd` destroys the ad. |
| Compose Android | `./gradlew :KmpAdMobCompose:testAndroidHostTest` (Robolectric, no real ads): text inside nested `ComposeView`s renders, asset views are registered with the `NativeAdView` and have a size, `registerNativeAd` is called with the right `MediaView`, assets leaving the composition are unregistered, `NativeAdTemplate` registers all its assets, the anchored banner takes the container width and reserves the right height, the `AdView` is removed when it leaves the composition, and a new `AdView` is attached when the width / ad unit changes. |
| Kotlin iOS | Both modules compile to `iosArm64` / `iosSimulatorArm64` klibs (cross-compiled on Linux). The framework and ObjC headers can only be produced on macOS. **The iOS composables (overlay, taps, asset positions) have not been run.** |
| Swift (`ios/KmpAdMob`) | Type-checked with Swift 6.4.3 (Swift 5 mode) on Linux against hand-written stub modules for GMA / UMP / UIKit and Kotlin/Native's export rules. Run against a fake SDK: preloaders (queued until the SDK is up, callbacks from a background thread, destroy, rejection), revenue, collapsible banner extras. APIs missing from 13.11.0 were checked against Google's release notes, not against the 13.11.0 headers. **Not built with Xcode; no real ads loaded on iOS.** |
| Common logic | Run on the JVM against a fake SDK (this test suite is not in the repository): `suspend` helpers, consent, full-screen ads, banner, native, `BufferedAdPreloader` (refill, expiry, retry backoff, destroy). |

If Xcode cannot find a nested type (e.g. `AdSize.Fixed`), change the matching alias in `KmpAdMobTypes.swift` to the
flattened name (`AdSizeFixed`).
