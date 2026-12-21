// KmpAdMob – Banner.

import GoogleMobileAds
import UIKit

/// iOS banner. Add `bannerView` (or `adView`) to the view hierarchy to display it.
/// Keep a reference to this object until `destroy()` (the BannerView delegate is weak).
final class KmpBannerAd: NSObject, KIosBannerAd, BannerViewDelegate {

    /// Google's underlying view.
    let bannerView: BannerView

    let adUnitId: String
    let adSize: KAdSize
    var adListener: KAdListener?
    var onPaidEventListener: ((KAdValue) -> Void)?
    private(set) var isLoading = false
    private var hasAd = false

    init(adUnitId: String, adSize: KAdSize, viewController: UIViewController?) {
        let rootViewController = viewController ?? kmpTopViewController()
        self.adUnitId = adUnitId
        self.adSize = adSize
        bannerView = BannerView(adSize: adSize.toGad(viewController: rootViewController))
        super.init()
        bannerView.adUnitID = adUnitId
        bannerView.rootViewController = rootViewController
        bannerView.delegate = self
        // Xem KmpFullScreenAd.paidEventHandler().
        bannerView.paidEventHandler = { [weak self] value in self?.onPaidEventListener?(value.toKmp()) }
    }

    var adView: UIView { bannerView }
    var isCollapsible: Bool { bannerView.isCollapsible }
    var responseInfo: KResponseInfo? { bannerView.responseInfo?.toKmp() }

    /// Same as Android: available right after creation (fixed / anchored adaptive); fluid is only available after load.
    var loadedSize: KAdSizeFixed? {
        let fluid = isAdSizeFluid(size: bannerView.adSize)
        if fluid && !hasAd { return nil }
        let size = fluid ? bannerView.bounds.size : bannerView.adSize.size
        guard size.width > 0, size.height > 0 else { return nil }
        return KAdSizeFixed(width: Int32(size.width.rounded()), height: Int32(size.height.rounded()))
    }

    var placementId: Int64 {
        get { bannerView.placementID }
        set { bannerView.placementID = newValue }
    }

    func loadAd(request: KAdRequest, collapsible: KCollapsiblePlacement?) {
        if bannerView.rootViewController == nil {
            bannerView.rootViewController = kmpTopViewController()
        }
        isLoading = true
        if let adString = request.adString {
            bannerView.load(with: adString)
        } else {
            bannerView.load(request.toGad(collapsible: collapsible))
        }
    }

    /// iOS has no pause/resume for banners.
    func pause() {}
    func resume() {}

    func destroy() {
        bannerView.delegate = nil
        bannerView.paidEventHandler = nil
        bannerView.removeFromSuperview()
        adListener = nil
        onPaidEventListener = nil
        isLoading = false
    }

    // MARK: BannerViewDelegate

    func bannerViewDidReceiveAd(_ bannerView: BannerView) {
        isLoading = false
        hasAd = true
        adListener?.onAdLoaded()
    }

    func bannerView(_ bannerView: BannerView, didFailToReceiveAdWithError error: Error) {
        isLoading = false
        adListener?.onAdFailedToLoad(error: kmpLoadAdError(error))
    }

    func bannerViewDidRecordImpression(_ bannerView: BannerView) {
        adListener?.onAdImpression()
    }

    func bannerViewDidRecordClick(_ bannerView: BannerView) {
        adListener?.onAdClicked()
    }

    func bannerViewWillPresentScreen(_ bannerView: BannerView) {
        adListener?.onAdOpened()
    }

    func bannerViewDidDismissScreen(_ bannerView: BannerView) {
        adListener?.onAdClosed()
    }
}

// MARK: - AdSize

extension KAdSize {
    func toGad(viewController: UIViewController?) -> AdSize {
        if let fixed = self as? KAdSizeFixed {
            return adSizeFor(cgSize: CGSize(width: CGFloat(fixed.width), height: CGFloat(fixed.height)))
        }
        if self is KAdSizeFluid {
            return AdSizeFluid
        }
        if let anchored = self as? KAdSizeAnchoredAdaptive {
            let width = kmpResolveWidth(anchored.width, anchored.orientation, viewController)
            let legacy: KmpLegacyAnchoredSizes.Type = KmpLegacyAnchoredSizesImpl.self
            switch anchored.orientation {
            case .portrait:
                return anchored.large ? largePortraitAnchoredAdaptiveBanner(width: width) : legacy.portrait(width)
            case .landscape:
                return anchored.large ? largeLandscapeAnchoredAdaptiveBanner(width: width) : legacy.landscape(width)
            default:
                return anchored.large ? largeAnchoredAdaptiveBanner(width: width) : legacy.currentOrientation(width)
            }
        }
        if let inline = self as? KAdSizeInlineAdaptive {
            let width = kmpResolveWidth(inline.width, inline.orientation, viewController)
            switch inline.orientation {
            case .portrait: return portraitInlineAdaptiveBanner(width: width)
            case .landscape: return landscapeInlineAdaptiveBanner(width: width)
            default: return currentOrientationInlineAdaptiveBanner(width: width)
            }
        }
        if let inline = self as? KAdSizeInlineAdaptiveWithMaxHeight {
            let width = kmpResolveWidth(inline.width, .current, viewController)
            return inlineAdaptiveBanner(width: width, maxHeight: CGFloat(inline.maxHeight))
        }
        return AdSizeBanner
    }
}

/// The non-"large" anchored functions are deprecated on iOS but kept so that `large = false` keeps working.
/// Calling through a protocol avoids deprecation warnings in the project.
private protocol KmpLegacyAnchoredSizes {
    static func portrait(_ width: CGFloat) -> AdSize
    static func landscape(_ width: CGFloat) -> AdSize
    static func currentOrientation(_ width: CGFloat) -> AdSize
}

private enum KmpLegacyAnchoredSizesImpl: KmpLegacyAnchoredSizes {
    @available(*, deprecated)
    static func portrait(_ width: CGFloat) -> AdSize { portraitAnchoredAdaptiveBanner(width: width) }

    @available(*, deprecated)
    static func landscape(_ width: CGFloat) -> AdSize { landscapeAnchoredAdaptiveBanner(width: width) }

    @available(*, deprecated)
    static func currentOrientation(_ width: CGFloat) -> AdSize { currentOrientationAnchoredAdaptiveBanner(width: width) }
}

/// `width` > 0: used as is (points). FULL_WIDTH (-1): safe-area width of the screen in the requested orientation.
private func kmpResolveWidth(
    _ width: Int32,
    _ orientation: KAdSizeOrientation,
    _ viewController: UIViewController?
) -> CGFloat {
    if width > 0 { return CGFloat(width) }

    let window = viewController?.view.window ?? kmpKeyWindow()
    guard let window = window else { return 320 }
    let insets = window.safeAreaInsets
    let current = window.bounds.inset(by: insets).width
    let shortSide = min(window.bounds.width, window.bounds.height)
    let longSide = max(window.bounds.width, window.bounds.height)

    switch orientation {
    case .portrait: return shortSide
    case .landscape: return longSide - insets.left - insets.right
    default: return current
    }
}
