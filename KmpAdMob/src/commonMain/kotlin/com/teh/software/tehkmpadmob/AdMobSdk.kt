package com.teh.software.tehkmpadmob

import com.teh.software.tehkmpadmob.banner.AdSize
import com.teh.software.tehkmpadmob.banner.BannerAd
import com.teh.software.tehkmpadmob.consent.ConsentManager
import com.teh.software.tehkmpadmob.fullscreen.AppOpenAd
import com.teh.software.tehkmpadmob.fullscreen.InterstitialAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedInterstitialAd
import com.teh.software.tehkmpadmob.nativead.NativeAdListener
import com.teh.software.tehkmpadmob.nativead.NativeAdLoader
import com.teh.software.tehkmpadmob.nativead.NativeAdOptions
import com.teh.software.tehkmpadmob.preload.AdPreloader

/**
 * Common interface for the entire Google Mobile Ads SDK (AdMob) on Android and iOS.
 * Shared code uses it through the [AdMob] object.
 *
 * Conventions:
 * - Call every function on the main thread; every callback is also delivered on the main thread.
 * - `activity: PlatformActivity? = null`: when `null`, the platform layer picks the visible Activity (Android) /
 *   top-most ViewController (iOS).
 * - Android needs a Context: the platform layer obtains the application context at app startup.
 * - Each function documents its native mapping as `Android: … | iOS: …`.
 */
interface AdMobSdk {

    // =====================================================================
    // SDK
    // =====================================================================

    /**
     * Native SDK version.
     * Android: `MobileAds.getVersion()` | iOS: `GADGetStringFromVersionNumber(GADMobileAds.sharedInstance.versionNumber)`
     */
    val sdkVersion: String

    /** `true` once [initialize] has completed. */
    val isInitialized: Boolean

    /** `null` before initialize. Android: stored from the [initialize] call | iOS: `initializationStatus` */
    val initializationStatus: InitializationStatus?

    /**
     * Initializes the SDK and mediation adapters. Call once, after [ConsentManager.canRequestAds] = true.
     * Android: `MobileAds.initialize(context, InitializationConfig, listener)` on a background thread, App ID read from the manifest | iOS: `GADMobileAds.sharedInstance.start(completionHandler:)`
     */
    fun initialize(onComplete: ((InitializationStatus) -> Unit)? = null)

    /**
     * Does not initialize mediation adapters; must be called BEFORE [initialize].
     * Android: `InitializationConfig.Builder.disableMediationAdapterInitialization()` | iOS: `disableMediationInitialization()`
     */
    fun disableMediationInitialization()

    /**
     * Global configuration (test devices, COPPA, content rating, etc.).
     * Android: `InitializationConfig.Builder.setRequestConfiguration()`, after init: `MobileAds.setRequestConfiguration()` | iOS: `GADMobileAds.sharedInstance.requestConfiguration`
     */
    var requestConfiguration: RequestConfiguration

    /** Android: `MobileAds.setUserMutedApp()` | iOS: `applicationMuted` */
    fun setAppMuted(muted: Boolean)

    /** 0f..1f. Android: `MobileAds.setUserControlledAppVolume()` | iOS: `applicationVolume` */
    fun setAppVolume(volume: Float)

    /**
     * Opens Ad Inspector (only works on a test device). `onClosed(null)` = closed normally.
     * Android: `MobileAds.openAdInspector(listener)` | iOS: `presentAdInspector(from:completionHandler:)`
     */
    fun openAdInspector(activity: PlatformActivity? = null, onClosed: ((AdError?) -> Unit)? = null)

    /**
     * Opens the debug menu for an ad unit.
     * Android: `MobileAds.openDebugMenu(activity, adUnitId)` | iOS: `GADDebugOptionsViewController(adUnitID:)`
     */
    fun openDebugMenu(adUnitId: String, activity: PlatformActivity? = null)

    // =====================================================================
    // Consent (UMP)
    // =====================================================================

    /** Android: `UserMessagingPlatform` | iOS: `UMPConsentInformation` */
    val consent: ConsentManager

    // =====================================================================
    // Full screen
    // =====================================================================

    /** Android: `InterstitialAd.load()` | iOS: `GADInterstitialAd.load(withAdUnitID:request:completionHandler:)` */
    fun loadInterstitialAd(
        adUnitId: String,
        request: AdRequest = AdRequest(),
        callback: AdLoadCallback<InterstitialAd>,
    )

    /** Android: `RewardedAd.load()` | iOS: `GADRewardedAd.load(withAdUnitID:request:completionHandler:)` */
    fun loadRewardedAd(
        adUnitId: String,
        request: AdRequest = AdRequest(),
        callback: AdLoadCallback<RewardedAd>,
    )

    /** Android: `RewardedInterstitialAd.load()` | iOS: `GADRewardedInterstitialAd.load(withAdUnitID:request:completionHandler:)` */
    fun loadRewardedInterstitialAd(
        adUnitId: String,
        request: AdRequest = AdRequest(),
        callback: AdLoadCallback<RewardedInterstitialAd>,
    )

    /** Android: `AppOpenAd.load()` | iOS: `GADAppOpenAd.load(withAdUnitID:request:completionHandler:)` */
    fun loadAppOpenAd(
        adUnitId: String,
        request: AdRequest = AdRequest(),
        callback: AdLoadCallback<AppOpenAd>,
    )

    // =====================================================================
    // Banner & Native
    // =====================================================================

    /**
     * Creates a banner (not loaded yet). Call [BannerAd.loadAd] to load it.
     * Android: `AdView(activity)` + `BannerAdRequest.Builder(adUnitId, adSize)` | iOS: `GADBannerView(adSize:)` + `rootViewController`
     */
    fun createBannerAd(
        adUnitId: String,
        adSize: AdSize,
        activity: PlatformActivity? = null,
    ): BannerAd

    /**
     * Creates a loader for native ads.
     * Android: `NativeAdLoader` + `NativeAdRequest.Builder(adUnitId, listOf(NATIVE))`
     * | iOS: `GADAdLoader(adUnitID:rootViewController:adTypes:[.native], options:)`
     */
    fun createNativeAdLoader(
        adUnitId: String,
        listener: NativeAdListener,
        options: NativeAdOptions = NativeAdOptions(),
        activity: PlatformActivity? = null,
    ): NativeAdLoader

    // =====================================================================
    // Preload (beta)
    // Both platforms use the SDK's preloader. There is no preloader for rewarded interstitial: build one with
    // [com.teh.software.tehkmpadmob.preload.BufferedAdPreloader].
    // =====================================================================

    /** Android: `InterstitialAdPreloader` | iOS: `GADInterstitialAdPreloader` */
    @ExperimentalAdMobApi
    val interstitialPreloader: AdPreloader<InterstitialAd>

    /** Android: `RewardedAdPreloader` | iOS: `GADRewardedAdPreloader` */
    @ExperimentalAdMobApi
    val rewardedPreloader: AdPreloader<RewardedAd>

    /** Android: `AppOpenAdPreloader` | iOS: `GADAppOpenAdPreloader` */
    @ExperimentalAdMobApi
    val appOpenPreloader: AdPreloader<AppOpenAd>
}
