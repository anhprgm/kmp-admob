package com.teh.software.tehkmpadmob.platform

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.teh.software.tehkmpadmob.AdError
import com.teh.software.tehkmpadmob.AdLoadCallback
import com.teh.software.tehkmpadmob.AdMobAndroid
import com.teh.software.tehkmpadmob.AdMobSdk
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.InitializationStatus
import com.teh.software.tehkmpadmob.PlatformActivity
import com.teh.software.tehkmpadmob.RequestConfiguration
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
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd as GmaAppOpenAd
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback as GmaAdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest as GmaAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError as GmaLoadAdError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd as GmaInterstitialAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd as GmaRewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAd as GmaRewardedInterstitialAd

/**
 * Implements [AdMobSdk] with GMA Next-Gen (`ads-mobile-sdk`) + `user-messaging-platform`.
 * SDK calls follow the GMA Next-Gen documentation.
 */
internal class AndroidAdMobSdk : AdMobSdk {

    private val context: Context get() = AdMobAndroid.requireContext()

    // ---------------- SDK ----------------

    override val sdkVersion: String
        get() = MobileAds.getVersion().let { "${it.majorVersion}.${it.minorVersion}.${it.microVersion}" }

    override var isInitialized: Boolean = false
        private set

    override var initializationStatus: InitializationStatus? = null
        private set

    private var initializeCalled = false
    private var mediationInitializationDisabled = false

    override fun initialize(onComplete: ((InitializationStatus) -> Unit)?) {
        initializeCalled = true
        val appContext = context
        val config = InitializationConfig.Builder(applicationId(appContext))
            // Merge into the config instead of calling setRequestConfiguration() later: the first request already has the test devices.
            .setRequestConfiguration(requestConfiguration.toNative())
            .setNativeValidatorDisabled()
            .apply { if (mediationInitializationDisabled) disableMediationAdapterInitialization() }
            .build()
        // Google recommends initializing on a background thread to avoid ANRs.
        Thread {
            MobileAds.initialize(appContext, config) { status ->
                val mapped = status.toCommon()
                AdMobAndroid.callbackOnMain {
                    initializationStatus = mapped
                    isInitialized = true
                    onComplete?.invoke(mapped)
                }
            }
        }.start()
        AdMobAndroid.runOnMain { AdMobInitGate.watch() }
    }

    /** Next-Gen takes the App ID through code. Still read it from the manifest like the old SDK: UMP also takes the App ID from there. */
    private fun applicationId(context: Context): String =
        context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
            .metaData?.getString(APPLICATION_ID_KEY)
            ?: error("Missing <meta-data android:name=\"$APPLICATION_ID_KEY\"> in the app AndroidManifest.xml")

    override fun disableMediationInitialization() {
        mediationInitializationDisabled = true
    }

    override var requestConfiguration: RequestConfiguration = RequestConfiguration()
        set(value) {
            field = value
            // Not initialized yet: configuration goes with InitializationConfig.
            if (initializeCalled) AdMobInitGate.afterInit { MobileAds.setRequestConfiguration(value.toNative()) }
        }

    override fun setAppMuted(muted: Boolean) = AdMobInitGate.afterInit { MobileAds.setUserMutedApp(muted) }

    override fun setAppVolume(volume: Float) =
        AdMobInitGate.afterInit { MobileAds.setUserControlledAppVolume(volume) }

    // Next-Gen finds the visible Activity itself. Not behind the init gate: tapping a debug button before init should fail right away.
    override fun openAdInspector(activity: PlatformActivity?, onClosed: ((AdError?) -> Unit)?) =
        AdMobAndroid.runOnMain {
            try {
                MobileAds.openAdInspector { error ->
                    AdMobAndroid.callbackOnMain { onClosed?.invoke(error?.toCommon()) }
                }
            } catch (t: Throwable) {
                onClosed?.invoke(t.toAdError())
            }
        }

    override fun openDebugMenu(adUnitId: String, activity: PlatformActivity?) = AdMobAndroid.runOnMain {
        val target = AdMobAndroid.resolveActivity(activity) ?: return@runOnMain
        try {
            MobileAds.openDebugMenu(target, adUnitId)
        } catch (t: Throwable) {
            Log.e("KmpAdMob", "Could not open the debug menu", t)
        }
    }

    // ---------------- Consent ----------------

    override val consent: ConsentManager by lazy { AndroidConsentManager() }

    // ---------------- Full screen ----------------

    override fun loadInterstitialAd(adUnitId: String, request: AdRequest, callback: AdLoadCallback<InterstitialAd>) =
        load(
            adUnitId, request, callback,
            loadAd = GmaInterstitialAd::load,
            loadAdResponse = GmaInterstitialAd::loadFromAdResponse,
            wrap = ::AndroidInterstitialAd,
        )

    override fun loadRewardedAd(adUnitId: String, request: AdRequest, callback: AdLoadCallback<RewardedAd>) =
        load(
            adUnitId, request, callback,
            loadAd = GmaRewardedAd::load,
            loadAdResponse = GmaRewardedAd::loadFromAdResponse,
            wrap = ::AndroidRewardedAd,
        )

    override fun loadRewardedInterstitialAd(
        adUnitId: String,
        request: AdRequest,
        callback: AdLoadCallback<RewardedInterstitialAd>,
    ) = load(
        adUnitId, request, callback,
        loadAd = GmaRewardedInterstitialAd::load,
        loadAdResponse = GmaRewardedInterstitialAd::loadFromAdResponse,
        wrap = ::AndroidRewardedInterstitialAd,
    )

    override fun loadAppOpenAd(adUnitId: String, request: AdRequest, callback: AdLoadCallback<AppOpenAd>) =
        load(
            adUnitId, request, callback,
            loadAd = GmaAppOpenAd::load,
            loadAdResponse = GmaAppOpenAd::loadFromAdResponse,
            wrap = ::AndroidAppOpenAd,
        )

    /** The four Next-Gen full-screen formats load the same way. */
    private fun <N : Any, T> load(
        adUnitId: String,
        request: AdRequest,
        callback: AdLoadCallback<T>,
        loadAd: (GmaAdRequest, GmaAdLoadCallback<N>) -> Unit,
        loadAdResponse: (String, GmaAdLoadCallback<N>) -> Unit,
        wrap: (N) -> T,
    ) = AdMobInitGate.afterInit(onError = { callback.onAdFailedToLoad(it.toAdError()) }) {
        val gmaCallback = object : GmaAdLoadCallback<N> {
            override fun onAdLoaded(ad: N) = AdMobAndroid.callbackOnMain { callback.onAdLoaded(wrap(ad)) }

            override fun onAdFailedToLoad(adError: GmaLoadAdError) =
                AdMobAndroid.callbackOnMain { callback.onAdFailedToLoad(adError.toCommon()) }
        }
        val adString = request.adString
        if (adString != null) loadAdResponse(adString, gmaCallback)
        else loadAd(request.toNative(adUnitId), gmaCallback)
    }

    // ---------------- Banner & Native ----------------

    override fun createBannerAd(adUnitId: String, adSize: AdSize, activity: PlatformActivity?): BannerAd =
        AndroidBannerAd(AdMobAndroid.resolveActivity(activity) ?: context, adUnitId, adSize)

    override fun createNativeAdLoader(
        adUnitId: String,
        listener: NativeAdListener,
        options: NativeAdOptions,
        activity: PlatformActivity?,
    ): NativeAdLoader = AndroidNativeAdLoader(adUnitId, listener, options)

    // ---------------- Preload ----------------

    override val interstitialPreloader: AdPreloader<InterstitialAd> by lazy { createInterstitialPreloader() }
    override val rewardedPreloader: AdPreloader<RewardedAd> by lazy { createRewardedPreloader() }
    override val appOpenPreloader: AdPreloader<AppOpenAd> by lazy { createAppOpenPreloader() }

    private companion object {
        const val APPLICATION_ID_KEY = "com.google.android.gms.ads.APPLICATION_ID"
    }
}
