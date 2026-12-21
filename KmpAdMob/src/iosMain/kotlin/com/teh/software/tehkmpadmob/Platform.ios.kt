package com.teh.software.tehkmpadmob

import com.teh.software.tehkmpadmob.banner.AdSize
import com.teh.software.tehkmpadmob.banner.BannerAd
import com.teh.software.tehkmpadmob.consent.ConsentManager
import com.teh.software.tehkmpadmob.fullscreen.AppOpenAd
import com.teh.software.tehkmpadmob.fullscreen.FullScreenAd
import com.teh.software.tehkmpadmob.fullscreen.InterstitialAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedInterstitialAd
import com.teh.software.tehkmpadmob.nativead.NativeAdListener
import com.teh.software.tehkmpadmob.nativead.NativeAdLoader
import com.teh.software.tehkmpadmob.nativead.NativeAdOptions
import com.teh.software.tehkmpadmob.preload.AdPreloader
import com.teh.software.tehkmpadmob.preload.PreloadCallback
import com.teh.software.tehkmpadmob.preload.PreloadConfiguration
import platform.UIKit.UIView
import platform.UIKit.UIViewController

actual typealias PlatformActivity = UIViewController

internal actual fun createPlatformAdMobSdk(): AdMobSdk = IosAdMobSdkProxy

/**
 * On iOS, the [AdMobSdk] implementation is written in Swift (folder `ios/KmpAdMob`)
 * and installed into the library at app launch:
 *
 * ```swift
 * // AppDelegate.application(_:didFinishLaunchingWithOptions:) or the SwiftUI App init()
 * AdMobIos.shared.install(sdk: KmpAdMobSdk())
 * ```
 *
 * After that, common code uses [AdMob] as usual.
 */
object AdMobIos {

    private var installed: AdMobSdk? = null

    /** `true` once [install] has been called. */
    val isInstalled: Boolean get() = installed != null

    /** Installs the iOS (Swift) implementation. Call once, on the main thread, before using [AdMob]. */
    fun install(sdk: AdMobSdk) {
        require(sdk !== IosAdMobSdkProxy) { "Cannot install AdMob itself" }
        installed = sdk
    }

    internal val sdk: AdMobSdk
        get() = installed ?: error(
            "AdMob iOS is not installed. Call AdMobIos.shared.install(sdk: KmpAdMobSdk()) at app launch.",
        )

    // Swift implements IosAdPreloader (non-generic), then uses the functions below to get an AdPreloader<T> for AdMobSdk.

    @ExperimentalAdMobApi
    fun createInterstitialPreloader(preloader: IosAdPreloader): AdPreloader<InterstitialAd> = TypedAdPreloader(preloader)

    @ExperimentalAdMobApi
    fun createRewardedPreloader(preloader: IosAdPreloader): AdPreloader<RewardedAd> = TypedAdPreloader(preloader)

    @ExperimentalAdMobApi
    fun createAppOpenPreloader(preloader: IosAdPreloader): AdPreloader<AppOpenAd> = TypedAdPreloader(preloader)
}

/**
 * iOS preloader for one format. `KmpAdPreloader` (Swift) implements this interface.
 *
 * Like [AdPreloader] but non-generic: Kotlin generic interfaces lose their type parameters when exported to Swift.
 */
@ExperimentalAdMobApi
interface IosAdPreloader {
    fun start(preloadId: String, configuration: PreloadConfiguration, callback: PreloadCallback?): Boolean
    fun isAdAvailable(preloadId: String): Boolean
    fun getNumAdsAvailable(preloadId: String): Int
    fun pollAd(preloadId: String): FullScreenAd?
    fun getConfiguration(preloadId: String): PreloadConfiguration?
    fun destroy(preloadId: String): Boolean
    fun destroyAll()
}

@OptIn(ExperimentalAdMobApi::class)
private class TypedAdPreloader<T : FullScreenAd>(private val preloader: IosAdPreloader) : AdPreloader<T> {
    override fun start(preloadId: String, configuration: PreloadConfiguration, callback: PreloadCallback?): Boolean =
        preloader.start(preloadId, configuration, callback)
    override fun isAdAvailable(preloadId: String): Boolean = preloader.isAdAvailable(preloadId)
    override fun getNumAdsAvailable(preloadId: String): Int = preloader.getNumAdsAvailable(preloadId)

    /** Each Swift preloader produces exactly one kind of ad. */
    @Suppress("UNCHECKED_CAST")
    override fun pollAd(preloadId: String): T? = preloader.pollAd(preloadId) as T?
    override fun getConfiguration(preloadId: String): PreloadConfiguration? = preloader.getConfiguration(preloadId)
    override fun destroy(preloadId: String): Boolean = preloader.destroy(preloadId)
    override fun destroyAll() = preloader.destroyAll()
}

/**
 * iOS banner: Swift implements this interface so Kotlin code (e.g. Compose Multiplatform `UIKitView`)
 * can get the native view.
 */
interface IosBannerAd : BannerAd {
    /** `GADBannerView` (Swift: `BannerView`). */
    val adView: UIView
}

/** Native view of the banner on iOS. */
val BannerAd.adView: UIView get() = (this as IosBannerAd).adView

/** Forwards every call to the Swift implementation installed via [AdMobIos.install]. */
private object IosAdMobSdkProxy : AdMobSdk {
    private val sdk: AdMobSdk get() = AdMobIos.sdk

    override val sdkVersion: String get() = sdk.sdkVersion
    override val isInitialized: Boolean get() = sdk.isInitialized
    override val initializationStatus: InitializationStatus? get() = sdk.initializationStatus

    override fun initialize(onComplete: ((InitializationStatus) -> Unit)?) = sdk.initialize(onComplete)
    override fun disableMediationInitialization() = sdk.disableMediationInitialization()

    override var requestConfiguration: RequestConfiguration
        get() = sdk.requestConfiguration
        set(value) {
            sdk.requestConfiguration = value
        }

    override fun setAppMuted(muted: Boolean) = sdk.setAppMuted(muted)
    override fun setAppVolume(volume: Float) = sdk.setAppVolume(volume)
    override fun openAdInspector(activity: PlatformActivity?, onClosed: ((AdError?) -> Unit)?) =
        sdk.openAdInspector(activity, onClosed)
    override fun openDebugMenu(adUnitId: String, activity: PlatformActivity?) = sdk.openDebugMenu(adUnitId, activity)

    override val consent: ConsentManager get() = sdk.consent

    override fun loadInterstitialAd(adUnitId: String, request: AdRequest, callback: AdLoadCallback<InterstitialAd>) =
        sdk.loadInterstitialAd(adUnitId, request, callback)

    override fun loadRewardedAd(adUnitId: String, request: AdRequest, callback: AdLoadCallback<RewardedAd>) =
        sdk.loadRewardedAd(adUnitId, request, callback)

    override fun loadRewardedInterstitialAd(
        adUnitId: String,
        request: AdRequest,
        callback: AdLoadCallback<RewardedInterstitialAd>,
    ) = sdk.loadRewardedInterstitialAd(adUnitId, request, callback)

    override fun loadAppOpenAd(adUnitId: String, request: AdRequest, callback: AdLoadCallback<AppOpenAd>) =
        sdk.loadAppOpenAd(adUnitId, request, callback)

    override fun createBannerAd(adUnitId: String, adSize: AdSize, activity: PlatformActivity?): BannerAd =
        sdk.createBannerAd(adUnitId, adSize, activity)

    override fun createNativeAdLoader(
        adUnitId: String,
        listener: NativeAdListener,
        options: NativeAdOptions,
        activity: PlatformActivity?,
    ): NativeAdLoader = sdk.createNativeAdLoader(adUnitId, listener, options, activity)

    override val interstitialPreloader: AdPreloader<InterstitialAd> get() = sdk.interstitialPreloader
    override val rewardedPreloader: AdPreloader<RewardedAd> get() = sdk.rewardedPreloader
    override val appOpenPreloader: AdPreloader<AppOpenAd> get() = sdk.appOpenPreloader
}
