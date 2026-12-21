// KmpAdMob – Interstitial, Rewarded, Rewarded interstitial, App open.

import GoogleMobileAds
import UIKit

// MARK: - Shared

/// Shared part of the full-screen ads: bridges `FullScreenContentDelegate` to Kotlin's
/// `FullScreenContentCallback`.
class KmpFullScreenAd: NSObject, FullScreenContentDelegate {

    @objc var fullScreenContentCallback: KFullScreenContentCallback?
    @objc var onPaidEventListener: ((KAdValue) -> Void)?

    /// iOS has no immersive mode: the value is only stored.
    @objc var immersiveMode: Bool = false

    /// Retains itself while presenting so callbacks still arrive after Kotlin drops its reference
    /// (the SDK's `fullScreenContentDelegate` is weak).
    private var retainedWhilePresenting: KmpFullScreenAd?

    /// Assigned to the ad's `paidEventHandler`. The `ad(_:didRecordPaidEventWith:)` delegate is not used: it exists only since SDK 13.12.0, on
    /// older versions it is never called and reports no error. Do not use both, or revenue will be counted twice.
    func paidEventHandler() -> (AdValue) -> Void {
        { [weak self] value in self?.onPaidEventListener?(value.toKmp()) }
    }

    /// App is in the background: reports the error immediately and returns `false`; the SDK is not called, so the ad can be reused (same as Android).
    func beginPresenting() -> Bool {
        guard kmpIsAppInForeground() else {
            fullScreenContentCallback?.onAdFailedToShowFullScreenContent(error: kmpAppNotForegroundError())
            return false
        }
        retainedWhilePresenting = self
        return true
    }

    func adWillPresentFullScreenContent(_ ad: FullScreenPresentingAd) {
        fullScreenContentCallback?.onAdShowedFullScreenContent()
    }

    func ad(_ ad: FullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) {
        retainedWhilePresenting = nil
        fullScreenContentCallback?.onAdFailedToShowFullScreenContent(error: kmpShowAdError(error))
    }

    func adDidRecordImpression(_ ad: FullScreenPresentingAd) {
        fullScreenContentCallback?.onAdImpression()
    }

    func adDidRecordClick(_ ad: FullScreenPresentingAd) {
        fullScreenContentCallback?.onAdClicked()
    }

    func adDidDismissFullScreenContent(_ ad: FullScreenPresentingAd) {
        retainedWhilePresenting = nil
        // adWillDismissFullScreenContent is deprecated: both events are reported here (same as Android).
        fullScreenContentCallback?.onAdWillDismissFullScreenContent()
        fullScreenContentCallback?.onAdDismissedFullScreenContent()
    }
}

/// Shared part of rewarded and rewarded interstitial.
class KmpRewardedFullScreenAd: KmpFullScreenAd, AdMetadataDelegate {

    @objc var onAdMetadataChanged: (() -> Void)?

    func adMetadataDidChange(_ ad: AdMetadataProvider) {
        onAdMetadataChanged?()
    }
}

private func kmpAdMetadata(_ provider: AdMetadataProvider) -> [String: Any] {
    var result: [String: Any] = [:]
    provider.adMetadata?.forEach { result[$0.key.rawValue] = $0.value }
    return result
}

extension AdReward {
    func toKmp() -> KRewardItem {
        KRewardItem(amount: amount.int32Value, type: type)
    }
}

extension KServerSideVerificationOptions {
    func toGad() -> ServerSideVerificationOptions {
        let options = ServerSideVerificationOptions()
        options.userIdentifier = userId
        options.customRewardText = customData
        return options
    }
}

extension ServerSideVerificationOptions {
    func toKmp() -> KServerSideVerificationOptions {
        KServerSideVerificationOptions(userId: userIdentifier, customData: customRewardText)
    }
}

// MARK: - Interstitial

final class KmpInterstitialAd: KmpFullScreenAd, KInterstitialAd {

    /// Google's underlying ad.
    let interstitialAd: InterstitialAd

    init(_ ad: InterstitialAd) {
        interstitialAd = ad
        super.init()
        ad.fullScreenContentDelegate = self
        ad.paidEventHandler = paidEventHandler()
    }

    var adUnitId: String { interstitialAd.adUnitID }
    var responseInfo: KResponseInfo { interstitialAd.responseInfo.toKmp() }

    var placementId: Int64 {
        get { interstitialAd.placementID }
        set { interstitialAd.placementID = newValue }
    }

    func canShow(activity: UIViewController?) -> Bool {
        kmpIsAppInForeground() && (try? interstitialAd.canPresent(from: activity ?? kmpTopViewController())) != nil
    }

    func show(activity: UIViewController?) {
        guard beginPresenting() else { return }
        interstitialAd.present(from: activity ?? kmpTopViewController())
    }
}

// MARK: - App open

final class KmpAppOpenAd: KmpFullScreenAd, KAppOpenAd {

    let appOpenAd: AppOpenAd

    init(_ ad: AppOpenAd) {
        appOpenAd = ad
        super.init()
        ad.fullScreenContentDelegate = self
        ad.paidEventHandler = paidEventHandler()
    }

    var adUnitId: String { appOpenAd.adUnitID }
    var responseInfo: KResponseInfo { appOpenAd.responseInfo.toKmp() }

    var placementId: Int64 {
        get { appOpenAd.placementID }
        set { appOpenAd.placementID = newValue }
    }

    func canShow(activity: UIViewController?) -> Bool {
        kmpIsAppInForeground() && (try? appOpenAd.canPresent(from: activity ?? kmpTopViewController())) != nil
    }

    func show(activity: UIViewController?) {
        guard beginPresenting() else { return }
        appOpenAd.present(from: activity ?? kmpTopViewController())
    }
}

// MARK: - Rewarded

final class KmpRewardedAd: KmpRewardedFullScreenAd, KRewardedAd {

    let rewardedAd: RewardedAd

    init(_ ad: RewardedAd) {
        rewardedAd = ad
        super.init()
        ad.fullScreenContentDelegate = self
        ad.paidEventHandler = paidEventHandler()
        ad.adMetadataDelegate = self
    }

    var adUnitId: String { rewardedAd.adUnitID }
    var responseInfo: KResponseInfo { rewardedAd.responseInfo.toKmp() }
    var rewardItem: KRewardItem { rewardedAd.adReward.toKmp() }
    var adMetadata: [String: Any] { kmpAdMetadata(rewardedAd) }

    var placementId: Int64 {
        get { rewardedAd.placementID }
        set { rewardedAd.placementID = newValue }
    }

    var serverSideVerificationOptions: KServerSideVerificationOptions? {
        get { rewardedAd.serverSideVerificationOptions?.toKmp() }
        set { rewardedAd.serverSideVerificationOptions = newValue?.toGad() }
    }

    func canShow(activity: UIViewController?) -> Bool {
        kmpIsAppInForeground() && (try? rewardedAd.canPresent(from: activity ?? kmpTopViewController())) != nil
    }

    func show(activity: UIViewController?, onUserEarnedReward: @escaping (KRewardItem) -> Void) {
        guard beginPresenting() else { return }
        let ad = rewardedAd
        ad.present(from: activity ?? kmpTopViewController()) {
            onUserEarnedReward(ad.adReward.toKmp())
        }
    }
}

// MARK: - Rewarded interstitial

final class KmpRewardedInterstitialAd: KmpRewardedFullScreenAd, KRewardedInterstitialAd {

    let rewardedInterstitialAd: RewardedInterstitialAd

    init(_ ad: RewardedInterstitialAd) {
        rewardedInterstitialAd = ad
        super.init()
        ad.fullScreenContentDelegate = self
        ad.paidEventHandler = paidEventHandler()
        ad.adMetadataDelegate = self
    }

    var adUnitId: String { rewardedInterstitialAd.adUnitID }
    var responseInfo: KResponseInfo { rewardedInterstitialAd.responseInfo.toKmp() }
    var rewardItem: KRewardItem { rewardedInterstitialAd.adReward.toKmp() }
    var adMetadata: [String: Any] { kmpAdMetadata(rewardedInterstitialAd) }

    var placementId: Int64 {
        get { rewardedInterstitialAd.placementID }
        set { rewardedInterstitialAd.placementID = newValue }
    }

    var serverSideVerificationOptions: KServerSideVerificationOptions? {
        get { rewardedInterstitialAd.serverSideVerificationOptions?.toKmp() }
        set { rewardedInterstitialAd.serverSideVerificationOptions = newValue?.toGad() }
    }

    func canShow(activity: UIViewController?) -> Bool {
        kmpIsAppInForeground() && (try? rewardedInterstitialAd.canPresent(from: activity ?? kmpTopViewController())) != nil
    }

    func show(activity: UIViewController?, onUserEarnedReward: @escaping (KRewardItem) -> Void) {
        guard beginPresenting() else { return }
        let ad = rewardedInterstitialAd
        ad.present(from: activity ?? kmpTopViewController()) {
            onUserEarnedReward(ad.adReward.toKmp())
        }
    }
}
