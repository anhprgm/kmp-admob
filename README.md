# kmp-admob

A Kotlin Multiplatform library that wraps the Google Mobile Ads SDK (AdMob) and the User Messaging Platform (UMP,
consent) for Android and iOS, plus a Compose Multiplatform sample app that exercises every ad format.

Library guide: [`KmpAdMob/README.md`](KmpAdMob/README.md).

## Installation

Add the repositories (usually in `settings.gradle.kts`):

```kotlin
repositories {
    mavenCentral()
    google()
}
```

Then add the dependencies to your shared module:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.anhprgm:kmp-admob:0.1.0")
            // Optional: Compose Multiplatform composables (pulls in kmp-admob)
            implementation("io.github.anhprgm:kmp-admob-compose:0.1.0")
        }
    }
}
```

| Artifact | Contents |
|---|---|
| `io.github.anhprgm:kmp-admob` | Core API for AdMob and UMP |
| `io.github.anhprgm:kmp-admob-compose` | Composables (`AdMobBanner`, `AdMobNativeAd`, `NativeAdTemplate`); depends on `kmp-admob` |

Android needs an App ID in `AndroidManifest.xml`. iOS needs the Swift files from
[`KmpAdMob/ios/KmpAdMob/`](KmpAdMob/ios/KmpAdMob) copied into the Xcode app target and the library exported from the
app's framework. See [Android setup](KmpAdMob/README.md#android-setup) and [iOS setup](KmpAdMob/README.md#ios-setup).

## Modules

| Module | Contents |
|---|---|
| `:KmpAdMob` | Common API for AdMob / UMP. Android is implemented in Kotlin (`androidMain`); iOS is implemented in Swift in `KmpAdMob/ios/KmpAdMob` and installed into the library when the app starts |
| `:KmpAdMobCompose` | Shared composables: `AdMobBanner`, `AdMobNativeAd` + asset views, `NativeAdTemplate` |
| `:sample:shared` | All UI and logic of the sample app (commonMain). On iOS this is the `Shared` framework |
| `:sample:androidApp` | Android app; only a `MainActivity` that calls `App()` |
| `sample/iosApp` | Swift code and `Info.plist` for the iOS app. **There is no Xcode project yet**, see [`sample/iosApp/README.md`](sample/iosApp/README.md) |

## Versions

| | |
|---|---|
| Kotlin | 2.4.10 |
| Android Gradle Plugin | 9.2.1 (`com.android.kotlin.multiplatform.library`) |
| Gradle | 9.7.1 (wrapper), JetBrains JDK 21 (`gradle/gradle-daemon-jvm.properties`) |
| Compose Multiplatform | 1.11.1 (`foundation` only, no Material3) |
| Android SDK | compileSdk 37, minSdk 24 |
| GMA Android | `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk` 1.7.0 (Next-Gen), UMP 4.0.0 |
| GMA iOS | Google Mobile Ads SDK 13.11.0 (Swift Package) |

## Build

Requires the Android SDK. Create `local.properties` (it is not committed):

```properties
sdk.dir=/path/to/Android/Sdk
```

```bash
./gradlew :KmpAdMob:testAndroidHostTest :KmpAdMobCompose:testAndroidHostTest
```

```bash
./gradlew :sample:androidApp:installDebug
```

```bash
./gradlew :sample:shared:compileKotlinIosSimulatorArm64
```

The last command only compiles the iOS klibs and also works on Linux. Building the framework and running the iOS app
requires macOS and Xcode.

## Sample app

Structured after Google's two official example sets:
[gma-next-gen-sdk-android-examples](https://github.com/googleads/gma-next-gen-sdk-android-examples) (`NextGenExample`) and
[googleads-mobile-ios-examples](https://github.com/googleads/googleads-mobile-ios-examples) (`SwiftUIDemo`, `APIDemo`, `AppOpenExample`).

- **Splash** (`SplashActivity`): gathers consent with UMP, initializes the SDK, loads an app open ad, then opens the
  menu. With "show on all starts" enabled it waits up to 5 seconds for the app open ad.
- **Menu** (`MenuFragment` / `MenuView`): the top bar has a Privacy button (enabled only when UMP requires it) and an
  Ad Inspector button. Entries that need ads stay locked until ads may be requested.
- **Countdown game** ("The Impossible Game") for interstitial, rewarded and rewarded interstitial, as in Google's examples.
- `GoogleMobileAdsConsentManager` and `AppOpenAdManager` (tracks the app returning to the foreground with
  `ProcessLifecycleOwner`) are rewritten in common code.

| Screen | Android example | iOS example | Library API used |
|---|---|---|---|
| App open | `AppOpenFragment`, `AppOpenAdManager` | `AppOpenExample` | `AdMob.loadAppOpenAd`, `FullScreenContentCallback` |
| Banner | `BannerFragment`, `ComposeBannerFragment` | `BannerContentView` | `AdMobBanner` + `AdSize.AnchoredAdaptive` |
| Collapsible banner | `CollapsibleBannerFragment` | `CollapsibleBannerViewController` | `AdMobBanner(collapsible = …)` |
| Inline adaptive banner | `InlineBannerFragment` | `InlineAdaptiveBannerContentView` | `AdSize.InlineAdaptive()` in a `LazyColumn` |
| Banner sizes | | | `AdSize.BANNER / LARGE_BANNER / MEDIUM_RECTANGLE`, inline with a max height |
| Interstitial | `InterstitialFragment` | `InterstitialViewModel` | `AdMob.interstitialPreloader` |
| Interstitial (single load) | `InterstitialSingleLoadFragment` | | `loadInterstitialAd` (suspend), `showAndAwait` |
| Native | `NativeFragment`, `NativeComposeFragment` | `NativeAdViewModel` | `rememberNativeAd`, `AdMobNativeAd` + asset views, video |
| Native template | | | `NativeAdTemplate` SMALL / MEDIUM |
| Preloading | `PreloadMainFragment`, `AppOpenPreloadFragment` | `AdMobAdPreloadingViewController` | The SDK's 3 preloaders + `BufferedAdPreloader` |
| Rewarded | `RewardedFragment` | `RewardedViewModel` | `AdMob.rewardedPreloader` |
| Rewarded (single load) | | | `loadRewardedAd`, `showAndAwait` returns the reward |
| Rewarded interstitial | `RewardedInterstitialFragment`, `AdDialogFragment` | `RewardedInterstitialViewModel` | `BufferedAdPreloader`, 5-second countdown dialog |
| Rewarded interstitial (single load) | | | `loadRewardedInterstitialAd` |
| Consent (UMP) | `GoogleMobileAdsConsentManager` | `GoogleMobileAdsConsentManager` | `ConsentManager`: debug geography, form, privacy options, reset |
| SDK & debug | | | SDK version, adapter status, `RequestConfiguration`, volume, Ad Inspector, debug menu |

### Google test ids only

The sample app contains only Google's public test ids (publisher `3940256099942544`). Android ids live in
`sample/shared/src/androidMain/.../Platform.android.kt`, iOS ids in `sample/shared/src/iosMain/.../Platform.ios.kt`, and
the App IDs in `AndroidManifest.xml` and `Info.plist`. **Do not commit real ids to this repo:** real ids serve real
impressions even on an emulator.

To run on a physical device, add its hashed device id to `TEST_DEVICE_HASHED_IDS` in `SampleConfig.kt`. UMP treats
emulators and simulators as test devices, so debug geography works out of the box.

## Status

| Area | Result |
|---|---|
| Library tests | `testAndroidHostTest` of both modules: 14/14 pass (Robolectric) |
| Android app | Debug build on an Android 17 (API 37) emulator: every screen in the table above shows Google test ads (load, impression, paid event, show, dismiss, reward). The UMP form appears with EEA debug geography. The privacy options form, Ad Inspector and debug menu all open. The release build (R8) also runs: the SDK initializes, app open / banner / native ads load, no crashes |
| iOS | The Kotlin code of both libraries and `sample:shared` compiles to `iosSimulatorArm64` / `iosArm64` klibs on Linux. **Not yet built in Xcode; the iOS app has never been run** |
| Not tested | Physical devices, mediation. The AdChoices view did not appear on the native test ad (the SDK adds it; not confirmed on a test ad) |

## License

Licensed under the Apache License 2.0. See [`LICENSE`](LICENSE).

The sample app's structure follows Google's Apache-2.0 licensed examples
([gma-next-gen-sdk-android-examples](https://github.com/googleads/gma-next-gen-sdk-android-examples) and
[googleads-mobile-ios-examples](https://github.com/googleads/googleads-mobile-ios-examples)).
