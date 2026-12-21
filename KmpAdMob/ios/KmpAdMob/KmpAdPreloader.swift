// KmpAdMob – Preload: Google's preloader (beta).
//
// Google refills automatically when an ad is taken out, retries on failure, and replaces ads that are about to expire.
// At most 6 ads are preloaded for the whole app, counted across all formats and all preloadIds.

import Foundation
import GoogleMobileAds
import GoogleMobileAds_Private // the preload API is still beta: Swift only sees it through this module

// MARK: - Gate waiting for the SDK

/// Holds back preloader start calls until SDK initialization has finished.
///
/// Measured on Android: a preloader started before the SDK is up never yields an ad and never reports an error. Google does
/// not say whether iOS behaves the same, so just wait. Plain `load` calls can be made early and do not go through here.
///
/// Main thread only.
final class KmpInitGate {

    private static let pollInterval: TimeInterval = 0.1
    private static let maxPolls = 600 // 60s, after that wait for initialize() or the next start call

    private var isUp = false
    private var watching = false
    private var held: [() -> Void] = []

    /// Runs `block` right away if the SDK is up; otherwise holds it and runs it, in order, once the SDK is up.
    func afterInit(_ block: @escaping () -> Void) {
        if isUp {
            block()
        } else {
            held.append(block)
            watch()
        }
    }

    /// Polls for the SDK coming up so held calls can be released.
    ///
    /// Does not rely only on the completion of `MobileAds.start`: it waits for EVERY mediation adapter (one hung network means a long wait),
    /// and the app may call `MobileAds.start` itself without going through `AdMob.initialize()`.
    func watch() {
        guard !isUp, !watching, !held.isEmpty else { return }
        watching = true
        poll(remaining: Self.maxPolls)
    }

    func markUp() {
        guard !isUp else { return }
        isUp = true
        let blocks = held
        held = []
        blocks.forEach { $0() }
    }

    private func poll(remaining: Int) {
        let google = MobileAds.shared.initializationStatus.adapterStatusesByClassName["GADMobileAds"]
        if google?.state == .ready { markUp() }
        guard !isUp, remaining > 0 else {
            watching = false
            if !isUp { NSLog("[KmpAdMob] SDK still not initialized, holding \(held.count) preload calls. Did you call AdMob.initialize()?") }
            return
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + Self.pollInterval) { [weak self] in
            self?.poll(remaining: remaining - 1)
        }
    }
}

// MARK: - Per-format preloaders

/// Google's preloaders expose the same functions but share no common type: this gathers the ones we need.
struct KmpPreloadEngine {
    let preload: (String, PreloadConfigurationV2, PreloadDelegate) -> Bool
    let count: (String) -> Int32
    let take: (String) -> KFullScreenAd?
    let stop: (String) -> Void

    static let interstitial = KmpPreloadEngine(
        preload: { InterstitialAdPreloader.shared.preload(for: $0, configuration: $1, delegate: $2) },
        count: { Int32(clamping: InterstitialAdPreloader.shared.numberOfAdsAvailable(with: $0)) },
        take: { InterstitialAdPreloader.shared.ad(with: $0).map { KmpInterstitialAd($0) } },
        stop: { InterstitialAdPreloader.shared.stopPreloadingAndRemoveAds(for: $0) }
    )

    static let rewarded = KmpPreloadEngine(
        preload: { RewardedAdPreloader.shared.preload(for: $0, configuration: $1, delegate: $2) },
        count: { Int32(clamping: RewardedAdPreloader.shared.numberOfAdsAvailable(with: $0)) },
        take: { RewardedAdPreloader.shared.ad(with: $0).map { KmpRewardedAd($0) } },
        stop: { RewardedAdPreloader.shared.stopPreloadingAndRemoveAds(for: $0) }
    )

    static let appOpen = KmpPreloadEngine(
        preload: { AppOpenAdPreloader.shared.preload(for: $0, configuration: $1, delegate: $2) },
        count: { Int32(clamping: AppOpenAdPreloader.shared.numberOfAdsAvailable(with: $0)) },
        take: { AppOpenAdPreloader.shared.ad(with: $0).map { KmpAppOpenAd($0) } },
        stop: { AppOpenAdPreloader.shared.stopPreloadingAndRemoveAds(for: $0) }
    )
}

final class KmpAdPreloader: NSObject, KIosAdPreloader, PreloadDelegate {

    private final class Entry {
        let configuration: KPreloadConfiguration
        let callback: KPreloadCallback?
        /// `false` while waiting for SDK init: Google does not know this preloadId yet.
        var started = false

        init(configuration: KPreloadConfiguration, callback: KPreloadCallback?) {
            self.configuration = configuration
            self.callback = callback
        }
    }

    private let engine: KmpPreloadEngine
    private let gate: KmpInitGate
    private var entries: [String: Entry] = [:]

    init(engine: KmpPreloadEngine, gate: KmpInitGate) {
        self.engine = engine
        self.gate = gate
        super.init()
    }

    // MARK: KIosAdPreloader

    func start(preloadId: String, configuration: KPreloadConfiguration, callback: KPreloadCallback?) -> Bool {
        guard entries[preloadId] == nil else { return false }
        let entry = Entry(configuration: configuration, callback: callback)
        entries[preloadId] = entry
        gate.afterInit { [weak self] in self?.startNow(preloadId, entry) }
        return entries[preloadId] === entry
    }

    private func startNow(_ preloadId: String, _ entry: Entry) {
        // destroy() already cancelled this run while waiting for init.
        guard entries[preloadId] === entry else { return }
        let configuration = PreloadConfigurationV2(
            adUnitID: entry.configuration.adUnitId,
            request: entry.configuration.request.toGad()
        )
        if let bufferSize = entry.configuration.bufferSize {
            configuration.bufferSize = UInt(max(1, bufferSize.intValue))
        }
        entry.started = true
        if !engine.preload(preloadId, configuration, self) {
            entries[preloadId] = nil
            entry.callback?.onAdFailedToPreload(preloadId: preloadId, error: kmpPreloadRejectedError())
        }
    }

    func isAdAvailable(preloadId: String) -> Bool {
        getNumAdsAvailable(preloadId: preloadId) > 0
    }

    func getNumAdsAvailable(preloadId: String) -> Int32 {
        isStarted(preloadId) ? engine.count(preloadId) : 0
    }

    func pollAd(preloadId: String) -> KFullScreenAd? {
        isStarted(preloadId) ? engine.take(preloadId) : nil
    }

    func getConfiguration(preloadId: String) -> KPreloadConfiguration? {
        entries[preloadId]?.configuration
    }

    func destroy(preloadId: String) -> Bool {
        guard let entry = entries.removeValue(forKey: preloadId) else { return false }
        if entry.started { engine.stop(preloadId) }
        return true
    }

    /// Only stops the preloadIds started by this library: Google's preloader is shared by the whole app.
    func destroyAll() {
        entries.keys.forEach { _ = destroy(preloadId: $0) }
    }

    private func isStarted(_ preloadId: String) -> Bool {
        entries[preloadId]?.started == true
    }

    // MARK: PreloadDelegate

    func adAvailable(forPreloadID preloadID: String, responseInfo: ResponseInfo) {
        notify(preloadID) { $0.onAdPreloaded(preloadId: preloadID, responseInfo: responseInfo.toKmp()) }
    }

    func adsExhausted(forPreloadID preloadID: String) {
        notify(preloadID) { $0.onAdsExhausted(preloadId: preloadID) }
    }

    func adFailedToPreload(forPreloadID preloadID: String, error: Error) {
        notify(preloadID) { $0.onAdFailedToPreload(preloadId: preloadID, error: kmpLoadAdError(error)) }
    }

    /// Always defer to the next main-loop turn instead of calling in place: Google forbids calling `preload` / `ad(with:)` inside a delegate.
    private func notify(_ preloadId: String, _ event: @escaping (KPreloadCallback) -> Void) {
        DispatchQueue.main.async { [weak self] in
            guard let callback = self?.entries[preloadId]?.callback else { return }
            event(callback)
        }
    }
}
