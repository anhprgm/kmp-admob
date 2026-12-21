package com.teh.software.tehkmpadmob

/**
 * Entry point for use in shared code:
 *
 * ```
 * AdMob.consent.gatherConsent()
 * if (AdMob.consent.canRequestAds) AdMob.awaitInitialization()
 * val result = AdMob.loadInterstitialAd("ca-app-pub-xxx/yyy")
 * ```
 *
 * Implemented per platform and provided through [createPlatformAdMobSdk].
 */
object AdMob : AdMobSdk by createPlatformAdMobSdk()

/** Android: `AndroidAdMobSdk` | iOS: `IosAdMobSdk` */
internal expect fun createPlatformAdMobSdk(): AdMobSdk
