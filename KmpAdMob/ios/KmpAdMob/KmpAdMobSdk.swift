// KmpAdMob – iOS implementation of the Kotlin `AdMobSdk`, built on the Google Mobile Ads SDK.
//
// Install once at app launch, before any Kotlin code uses `AdMob`:
//
//     // SwiftUI
//     @main struct iOSApp: App {
//         init() { KmpAdMobSdk.install() }
//         ...
//     }
//
//     // UIKit: in application(_:didFinishLaunchingWithOptions:)
//     KmpAdMobSdk.install()

import GoogleMobileAds
import UIKit

final class KmpAdMobSdk: NSObject, KAdMobSdk {

    /// Creates the implementation and installs it into the Kotlin library (`AdMobIos.install`).
    static func install() {
        KAdMobIos.shared.install(sdk: KmpAdMobSdk())
    }

    // MARK: SDK

    private(set) var isInitialized = false
    private let initGate = KmpInitGate()

    var sdkVersion: String {
        let version = MobileAds.shared.versionNumber
        return "\(version.majorVersion).\(version.minorVersion).\(version.patchVersion)"
    }

    var initializationStatus: KInitializationStatus? {
        isInitialized ? MobileAds.shared.initializationStatus.toKmp() : nil
    }

    func initialize(onComplete: ((KInitializationStatus) -> Void)?) {
        MobileAds.shared.start { status in
            kmpOnMain {
                self.isInitialized = true
                self.initGate.markUp()
                onComplete?(status.toKmp())
            }
        }
        kmpOnMain { self.initGate.watch() }
    }

    func disableMediationInitialization() {
        MobileAds.shared.disableMediationInitialization()
    }

    var requestConfiguration: KRequestConfiguration {
        get { MobileAds.shared.requestConfiguration.toKmp() }
        set { newValue.apply(to: MobileAds.shared.requestConfiguration) }
    }

    func setAppMuted(muted: Bool) {
        MobileAds.shared.isApplicationMuted = muted
    }

    func setAppVolume(volume: Float) {
        MobileAds.shared.applicationVolume = volume
    }

    func openAdInspector(activity: UIViewController?, onClosed: ((KAdError?) -> Void)?) {
        MobileAds.shared.presentAdInspector(from: activity ?? kmpTopViewController()) { error in
            kmpOnMain {
                // iOS does not publish a dedicated error code for Ad Inspector.
                onClosed?((error as NSError?).map { kmpAdError($0, reason: .unknown) })
            }
        }
    }

    func openDebugMenu(adUnitId: String, activity: UIViewController?) {
        guard let viewController = activity ?? kmpTopViewController() else { return }
        viewController.present(DebugOptionsViewController(adUnitID: adUnitId), animated: true)
    }

    // MARK: Consent

    let consent: KConsentManager = KmpConsentManager()

    // MARK: Full screen

    func loadInterstitialAd(adUnitId: String, request: KAdRequest, callback: KAdLoadCallback<KInterstitialAd>) {
        let completion: (InterstitialAd?, Error?) -> Void = { ad, error in
            if let ad = ad {
                callback.onAdLoaded(ad: KmpInterstitialAd(ad))
            } else {
                callback.onAdFailedToLoad(error: kmpLoadAdError(error))
            }
        }
        if let adString = request.adString {
            InterstitialAd.load(with: adString, completionHandler: completion)
        } else {
            InterstitialAd.load(with: adUnitId, request: request.toGad(), completionHandler: completion)
        }
    }

    func loadRewardedAd(adUnitId: String, request: KAdRequest, callback: KAdLoadCallback<KRewardedAd>) {
        let completion: (RewardedAd?, Error?) -> Void = { ad, error in
            if let ad = ad {
                callback.onAdLoaded(ad: KmpRewardedAd(ad))
            } else {
                callback.onAdFailedToLoad(error: kmpLoadAdError(error))
            }
        }
        if let adString = request.adString {
            RewardedAd.load(with: adString, completionHandler: completion)
        } else {
            RewardedAd.load(with: adUnitId, request: request.toGad(), completionHandler: completion)
        }
    }

    func loadRewardedInterstitialAd(
        adUnitId: String,
        request: KAdRequest,
        callback: KAdLoadCallback<KRewardedInterstitialAd>
    ) {
        let completion: (RewardedInterstitialAd?, Error?) -> Void = { ad, error in
            if let ad = ad {
                callback.onAdLoaded(ad: KmpRewardedInterstitialAd(ad))
            } else {
                callback.onAdFailedToLoad(error: kmpLoadAdError(error))
            }
        }
        if let adString = request.adString {
            RewardedInterstitialAd.load(with: adString, completionHandler: completion)
        } else {
            RewardedInterstitialAd.load(with: adUnitId, request: request.toGad(), completionHandler: completion)
        }
    }

    func loadAppOpenAd(adUnitId: String, request: KAdRequest, callback: KAdLoadCallback<KAppOpenAd>) {
        let completion: (AppOpenAd?, Error?) -> Void = { ad, error in
            if let ad = ad {
                callback.onAdLoaded(ad: KmpAppOpenAd(ad))
            } else {
                callback.onAdFailedToLoad(error: kmpLoadAdError(error))
            }
        }
        if let adString = request.adString {
            AppOpenAd.load(with: adString, completionHandler: completion)
        } else {
            AppOpenAd.load(with: adUnitId, request: request.toGad(), completionHandler: completion)
        }
    }

    // MARK: Banner & Native

    func createBannerAd(adUnitId: String, adSize: KAdSize, activity: UIViewController?) -> KBannerAd {
        KmpBannerAd(adUnitId: adUnitId, adSize: adSize, viewController: activity)
    }

    func createNativeAdLoader(
        adUnitId: String,
        listener: KNativeAdListener,
        options: KNativeAdOptions,
        activity: UIViewController?
    ) -> KNativeAdLoader {
        KmpNativeAdLoader(adUnitId: adUnitId, listener: listener, options: options, viewController: activity)
    }

    // MARK: Preload (Google's preloader, see KmpAdPreloader.swift)

    private lazy var interstitialPreloaderImpl: KAdPreloader = KAdMobIos.shared.createInterstitialPreloader(
        preloader: KmpAdPreloader(engine: .interstitial, gate: initGate)
    )
    private lazy var rewardedPreloaderImpl: KAdPreloader = KAdMobIos.shared.createRewardedPreloader(
        preloader: KmpAdPreloader(engine: .rewarded, gate: initGate)
    )
    private lazy var appOpenPreloaderImpl: KAdPreloader = KAdMobIos.shared.createAppOpenPreloader(
        preloader: KmpAdPreloader(engine: .appOpen, gate: initGate)
    )

    var interstitialPreloader: KAdPreloader { interstitialPreloaderImpl }
    var rewardedPreloader: KAdPreloader { rewardedPreloaderImpl }
    var appOpenPreloader: KAdPreloader { appOpenPreloaderImpl }
}
