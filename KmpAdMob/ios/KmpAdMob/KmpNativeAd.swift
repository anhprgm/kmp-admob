// KmpAdMob – Native ad.
//
// Display:
// - Compose (KmpAdMobCompose module): `AdMobNativeAd` / `NativeAdTemplate`, using `KmpNativeAdOverlay` below.
// - UIKit / SwiftUI: create a `NativeAdView` (GoogleMobileAds), assign the asset views, then
//   `nativeAdView.nativeAd = (ad as! KmpNativeAd).nativeAd`.

import GoogleMobileAds
import UIKit

// MARK: - Loader

final class KmpNativeAdLoader: NSObject, KNativeAdLoader, NativeAdLoaderDelegate {

    let adUnitId: String
    let options: KNativeAdOptions
    private let listener: KNativeAdListener
    private weak var viewController: UIViewController?

    private var adLoader: AdLoader?
    private var finishedNotified = true
    /// The AdLoader must be kept until loading finishes: it retains itself while loading.
    private var retainedWhileLoading: KmpNativeAdLoader?

    init(
        adUnitId: String,
        listener: KNativeAdListener,
        options: KNativeAdOptions,
        viewController: UIViewController?
    ) {
        self.adUnitId = adUnitId
        self.listener = listener
        self.options = options
        self.viewController = viewController
        super.init()
    }

    var isLoading: Bool { adLoader?.isLoading ?? false }

    func loadAd(request: KAdRequest) {
        load(request: request, numberOfAds: 1)
    }

    func loadAds(request: KAdRequest, maxNumberOfAds: Int32) {
        load(request: request, numberOfAds: Int(maxNumberOfAds))
    }

    private func load(request: KAdRequest, numberOfAds: Int) {
        let rootViewController = viewController ?? kmpTopViewController()
        let loader: AdLoader
        if let adString = request.adString {
            loader = AdLoader(rootViewController: rootViewController)
            loader.delegate = self
            begin(loader)
            loader.load(with: adString)
            return
        }

        var gadOptions = options.toGad()
        if numberOfAds > 1 {
            let multiple = MultipleAdsAdLoaderOptions()
            multiple.numberOfAds = numberOfAds
            gadOptions.append(multiple)
        }
        loader = AdLoader(
            adUnitID: adUnitId,
            rootViewController: rootViewController,
            adTypes: [.native],
            options: gadOptions
        )
        loader.delegate = self
        begin(loader)
        loader.load(request.toGad())
    }

    private func begin(_ loader: AdLoader) {
        adLoader = loader
        finishedNotified = false
        retainedWhileLoading = self
    }

    private func finish() {
        guard !finishedNotified else { return }
        finishedNotified = true
        listener.onLoadingFinished()
        retainedWhileLoading = nil
    }

    /// In some cases the SDK does not call adLoaderDidFinishLoading: re-check after the callback.
    private func finishIfIdle(_ loader: AdLoader) {
        DispatchQueue.main.async { [self] in
            if !loader.isLoading { finish() }
        }
    }

    // MARK: NativeAdLoaderDelegate

    func adLoader(_ adLoader: AdLoader, didReceive nativeAd: NativeAd) {
        nativeAd.rootViewController = viewController ?? kmpTopViewController()
        listener.onNativeAdLoaded(nativeAd: KmpNativeAd(nativeAd, listener: listener))
        finishIfIdle(adLoader)
    }

    func adLoader(_ adLoader: AdLoader, didFailToReceiveAdWithError error: Error) {
        listener.onAdFailedToLoad(error: kmpLoadAdError(error))
        finishIfIdle(adLoader)
    }

    func adLoaderDidFinishLoading(_ adLoader: AdLoader) {
        finish()
    }
}

// MARK: - Native ad

final class KmpNativeAd: NSObject, KIosNativeAd, NativeAdDelegate {

    /// Google's underlying native ad: assign it to `NativeAdView.nativeAd` to display it.
    let nativeAd: NativeAd

    private var listener: KAdListener?
    var onPaidEventListener: ((KAdValue) -> Void)?
    var onAdMuted: (() -> Void)?
    // The ad content does not change after load: create the wrapper once so identity is stable (Compose uses it as a key).
    private lazy var media = KmpMediaContent(nativeAd.mediaContent)
    private lazy var iconImage: KNativeAdImage? = nativeAd.icon.map { KmpNativeAdImage($0) }
    private lazy var allImages: [KNativeAdImage] = (nativeAd.images ?? []).map { KmpNativeAdImage($0) }

    init(_ nativeAd: NativeAd, listener: KAdListener?) {
        self.nativeAd = nativeAd
        self.listener = listener
        super.init()
        nativeAd.delegate = self
        // Xem KmpFullScreenAd.paidEventHandler().
        nativeAd.paidEventHandler = { [weak self] value in self?.onPaidEventListener?(value.toKmp()) }
    }

    var headline: String? { nativeAd.headline }
    var body: String? { nativeAd.body }
    var callToAction: String? { nativeAd.callToAction }
    var advertiser: String? { nativeAd.advertiser }
    var store: String? { nativeAd.store }
    var price: String? { nativeAd.price }
    var starRating: KDouble? { nativeAd.starRating.map { KDouble(double: $0.doubleValue) } }
    var icon: KNativeAdImage? { iconImage }
    var images: [KNativeAdImage] { allImages }
    var mediaContent: KMediaContent? { media }
    /// The iOS SDK does not expose AdChoices info (use `NativeAdView.adChoicesView`).
    var adChoicesInfo: KAdChoicesInfo? { nil }
    var extras: [String: Any] { nativeAd.extraAssets ?? [:] }
    var responseInfo: KResponseInfo? { nativeAd.responseInfo.toKmp() }

    var placementId: Int64 {
        get { nativeAd.placementID }
        set { nativeAd.placementID = newValue }
    }

    var isCustomMuteThisAdEnabled: Bool { nativeAd.isCustomMuteThisAdAvailable }

    var muteThisAdReasons: [KMuteThisAdReason] {
        (nativeAd.muteThisAdReasons ?? []).map { KmpMuteThisAdReason($0) as KMuteThisAdReason }
    }

    func muteThisAd(reason: KMuteThisAdReason) {
        nativeAd.muteThisAd(with: (reason as? KmpMuteThisAdReason)?.reason)
    }

    var isCustomClickGestureEnabled: Bool { nativeAd.isCustomClickGestureEnabled }

    func enableCustomClickGesture() {
        nativeAd.enableCustomClickGestures()
    }

    func recordCustomClickGesture() {
        nativeAd.recordCustomClickGesture()
    }

    func createOverlay() -> KIosNativeAdOverlay {
        KmpNativeAdOverlay(nativeAd: nativeAd)
    }

    /// iOS has no destroy: this only removes the delegate and listeners.
    func destroy() {
        nativeAd.delegate = nil
        nativeAd.paidEventHandler = nil
        listener = nil
        onPaidEventListener = nil
        onAdMuted = nil
    }

    // MARK: NativeAdDelegate

    func nativeAdDidRecordImpression(_ nativeAd: NativeAd) {
        listener?.onAdImpression()
    }

    func nativeAdDidRecordClick(_ nativeAd: NativeAd) {
        listener?.onAdClicked()
    }

    func nativeAdDidRecordSwipeGestureClick(_ nativeAd: NativeAd) {
        listener?.onAdSwipeGestureClicked()
    }

    func nativeAdWillPresentScreen(_ nativeAd: NativeAd) {
        listener?.onAdOpened()
    }

    func nativeAdDidDismissScreen(_ nativeAd: NativeAd) {
        listener?.onAdClosed()
    }

    func nativeAdIsMuted(_ nativeAd: NativeAd) {
        onAdMuted?()
    }
}

// MARK: - Overlay for Compose

/// A transparent `GADNativeAdView` that the Compose module overlays on native ad content (iOS).
///
/// Each composable asset reports its frame; the overlay places a transparent `UIView` at the right spot and registers it as
/// `headlineView`, `bodyView`... so the SDK records clicks. `MEDIA` is a real `MediaView` that shows the image / video.
/// AdChoices is placed by the SDK in the corner of `nativeAdView`.
final class KmpNativeAdOverlay: NSObject, KIosNativeAdOverlay {

    private let nativeAd: NativeAd
    let nativeAdView: NativeAdView = KmpOverlayNativeAdView(frame: .zero)

    /// `NativeAdView` only holds weak references to asset views: keep strong ones here. Key = ordinal of `NativeAdAsset`.
    private var assetViews: [Int32: UIView] = [:]
    private var bindScheduled = false
    private var disposed = false

    init(nativeAd: NativeAd) {
        self.nativeAd = nativeAd
        super.init()
        nativeAdView.backgroundColor = .clear
        nativeAdView.isOpaque = false
    }

    var view: UIView { nativeAdView }

    func updateAssetFrame(asset: KNativeAdAsset, x: Double, y: Double, width: Double, height: Double) {
        guard !disposed else { return }
        let frame = CGRect(x: x, y: y, width: width, height: height)
        if let existing = assetViews[asset.ordinal] {
            if existing.frame != frame { existing.frame = frame }
            return
        }

        let assetView: UIView
        if asset == .media {
            let mediaView = MediaView(frame: frame)
            mediaView.mediaContent = nativeAd.mediaContent
            assetView = mediaView
        } else {
            assetView = UIView(frame: frame)
            assetView.backgroundColor = .clear
        }
        assetViews[asset.ordinal] = assetView
        nativeAdView.addSubview(assetView)
        register(asset, assetView)
        scheduleBind()
    }

    func removeAsset(asset: KNativeAdAsset) {
        guard let assetView = assetViews.removeValue(forKey: asset.ordinal) else { return }
        register(asset, nil)
        assetView.removeFromSuperview()
    }

    func dispose() {
        disposed = true
        nativeAdView.nativeAd = nil
        assetViews.values.forEach { $0.removeFromSuperview() }
        assetViews.removeAll()
    }

    /// Re-assigns `nativeAd` after registering assets so the SDK picks up the new views. Coalesces registrations within the same run-loop turn.
    private func scheduleBind() {
        guard !bindScheduled else { return }
        bindScheduled = true
        DispatchQueue.main.async { [weak self] in
            guard let self else { return }
            self.bindScheduled = false
            guard !self.disposed else { return }
            self.nativeAdView.nativeAd = self.nativeAd
        }
    }

    private func register(_ asset: KNativeAdAsset, _ view: UIView?) {
        switch asset {
        case .headline: nativeAdView.headlineView = view
        case .body: nativeAdView.bodyView = view
        case .callToAction: nativeAdView.callToActionView = view
        case .icon: nativeAdView.iconView = view
        case .advertiser: nativeAdView.advertiserView = view
        case .store: nativeAdView.storeView = view
        case .price: nativeAdView.priceView = view
        case .starRating: nativeAdView.starRatingView = view
        case .image: nativeAdView.imageView = view
        case .media: nativeAdView.mediaView = view as? MediaView
        default: break
        }
    }
}

/// Compose resizes the wrapping view (`InteropWrappingView`, two levels up) to the scroll region but leaves
/// `clipsToBounds = false`: media would draw over content outside the scroll region (banner, title bar...). Clipping is enabled there.
private final class KmpOverlayNativeAdView: NativeAdView {
    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard window != nil else { return }
        superview?.superview?.clipsToBounds = true
    }
}

// MARK: - Images, media, mute reason

final class KmpNativeAdImage: NSObject, KIosNativeAdImage {

    /// Google's underlying image.
    let image: NativeAdImage

    init(_ image: NativeAdImage) {
        self.image = image
        super.init()
    }

    var uri: String? { image.imageURL?.absoluteString }
    var scale: Double { Double(image.scale) }
    var uiImage: UIImage? { image.image }
}

final class KmpMediaContent: NSObject, KMediaContent {

    /// Google's underlying media (assign to `MediaView.mediaContent`).
    let mediaContent: MediaContent
    private lazy var controller = KmpVideoController(mediaContent: mediaContent)

    init(_ mediaContent: MediaContent) {
        self.mediaContent = mediaContent
        super.init()
    }

    var aspectRatio: Float { Float(mediaContent.aspectRatio) }
    var hasVideoContent: Bool { mediaContent.hasVideoContent }
    var duration: Float { Float(mediaContent.duration) }
    var currentTime: Float { Float(mediaContent.currentTime) }
    var videoController: KVideoController { controller }
}

final class KmpMuteThisAdReason: NSObject, KMuteThisAdReason {

    let reason: MuteThisAdReason

    init(_ reason: MuteThisAdReason) {
        self.reason = reason
        super.init()
    }

    var descriptionText: String { reason.reason }
}

// MARK: - Video controller

final class KmpVideoController: NSObject, KVideoController, VideoControllerDelegate {

    private let mediaContent: MediaContent
    private var controller: VideoController { mediaContent.videoController }
    private var started = false

    var videoLifecycleCallbacks: KVideoLifecycleCallbacks? {
        didSet { controller.delegate = videoLifecycleCallbacks == nil ? nil : self }
    }

    init(mediaContent: MediaContent) {
        self.mediaContent = mediaContent
        super.init()
    }

    var hasVideoContent: Bool { mediaContent.hasVideoContent }
    var isMuted: Bool { controller.isMuted }
    var isCustomControlsEnabled: Bool { controller.areCustomControlsEnabled }
    var isClickToExpandEnabled: Bool { controller.isClickToExpandEnabled }

    func play() { controller.play() }
    func pause() { controller.pause() }
    func stop() { controller.stop() }
    func mute(mute: Bool) { controller.isMuted = mute }

    // MARK: VideoControllerDelegate

    func videoControllerDidPlayVideo(_ videoController: VideoController) {
        if !started {
            started = true
            videoLifecycleCallbacks?.onVideoStart()
        }
        videoLifecycleCallbacks?.onVideoPlay()
    }

    func videoControllerDidPauseVideo(_ videoController: VideoController) {
        videoLifecycleCallbacks?.onVideoPause()
    }

    func videoControllerDidEndVideoPlayback(_ videoController: VideoController) {
        started = false
        videoLifecycleCallbacks?.onVideoEnd()
    }

    func videoControllerDidMuteVideo(_ videoController: VideoController) {
        videoLifecycleCallbacks?.onVideoMute(isMuted: true)
    }

    func videoControllerDidUnmuteVideo(_ videoController: VideoController) {
        videoLifecycleCallbacks?.onVideoMute(isMuted: false)
    }
}

// MARK: - NativeAdOptions

extension KNativeAdOptions {
    func toGad() -> [GADAdLoaderOptions] {
        let media = NativeAdMediaAdLoaderOptions()
        switch mediaAspectRatio {
        case .unknown: media.mediaAspectRatio = .unknown
        case .landscape: media.mediaAspectRatio = .landscape
        case .portrait: media.mediaAspectRatio = .portrait
        case .square: media.mediaAspectRatio = .square
        default: media.mediaAspectRatio = .any
        }

        let view = NativeAdViewAdOptions()
        switch adChoicesPlacement {
        case .topLeft: view.preferredAdChoicesPosition = .topLeftCorner
        case .bottomRight: view.preferredAdChoicesPosition = .bottomRightCorner
        case .bottomLeft: view.preferredAdChoicesPosition = .bottomLeftCorner
        default: view.preferredAdChoicesPosition = .topRightCorner
        }

        let image = NativeAdImageAdLoaderOptions()
        image.isImageLoadingDisabled = returnUrlsForImageAssets
        image.shouldRequestMultipleImages = requestMultipleImages

        let video = VideoOptions()
        video.shouldStartMuted = videoOptions.startMuted
        video.areCustomControlsRequested = videoOptions.customControlsRequested
        video.isClickToExpandRequested = videoOptions.clickToExpandRequested

        var result: [GADAdLoaderOptions] = [media, view, image, video]

        if requestCustomMuteThisAd {
            let mute = NativeMuteThisAdLoaderOptions()
            mute.isCustomMuteThisAdRequested = true
            result.append(mute)
        }

        if let gesture = customClickGesture {
            let direction: UISwipeGestureRecognizer.Direction
            switch gesture.direction {
            case .left: direction = .left
            case .up: direction = .up
            case .down: direction = .down
            default: direction = .right
            }
            result.append(
                NativeAdCustomClickGestureOptions(swipeGestureDirection: direction, tapsAllowed: gesture.tapsAllowed)
            )
        }
        return result
    }
}
