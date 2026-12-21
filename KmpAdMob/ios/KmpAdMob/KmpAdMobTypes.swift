// KmpAdMob – iOS (Swift) implementation of the KMP AdMob library.
//
// The app's KMP framework exports the :KmpAdMob module, so Swift sees Kotlin types such as
// InterstitialAd, AdSize, ConsentForm, VideoController... with the SAME NAMES as in GoogleMobileAds /
// UserMessagingPlatform. To avoid ambiguity:
//   - ONLY this file imports the KMP framework, and it aliases every Kotlin type it needs with a `K` prefix.
//   - The other files import only GoogleMobileAds OR UserMessagingPlatform and use the K* names.
//
// CHANGE `Shared` below to the baseName of your app's KMP framework (e.g. `ComposeApp`).
//
// Kotlin/Native names nested classes in Swift as `Outer.Inner` (e.g. `AdSize.Fixed`).
// If Xcode cannot find a nested type, switch to the concatenated form (e.g. `AdSizeFixed`).

import Shared

// MARK: - Installation

typealias KAdMobIos = AdMobIos
typealias KAdMobSdk = AdMobSdk
typealias KIosBannerAd = IosBannerAd

// MARK: - Kotlin numeric types (boxed nullable types)

typealias KBoolean = KotlinBoolean
typealias KInt = KotlinInt
typealias KLong = KotlinLong
typealias KDouble = KotlinDouble

// MARK: - Chung

typealias KAdRequest = AdRequest
typealias KRequestConfiguration = RequestConfiguration
typealias KAgeRestrictedTreatment = AgeRestrictedTreatment
typealias KMaxAdContentRating = MaxAdContentRating
typealias KPublisherPrivacyPersonalizationState = PublisherPrivacyPersonalizationState
typealias KInitializationStatus = InitializationStatus
typealias KAdapterStatus = AdapterStatus
typealias KAdapterState = AdapterStatus.State
typealias KAdError = AdError
typealias KLoadAdError = LoadAdError
typealias KAdErrorReason = AdErrorReason
typealias KResponseInfo = ResponseInfo
typealias KAdapterResponseInfo = AdapterResponseInfo
typealias KAdValue = AdValue
typealias KPrecisionType = AdValue.PrecisionType
typealias KAdLoadCallback<T: AnyObject> = AdLoadCallback<T>
typealias KAdListener = AdListener
typealias KVideoController = VideoController
typealias KVideoLifecycleCallbacks = VideoLifecycleCallbacks

// MARK: - Full screen

typealias KFullScreenAd = FullScreenAd
typealias KFullScreenContentCallback = FullScreenContentCallback
typealias KInterstitialAd = InterstitialAd
typealias KAppOpenAd = AppOpenAd
typealias KRewardedAd = RewardedAd
typealias KRewardedInterstitialAd = RewardedInterstitialAd
typealias KRewardItem = RewardItem
typealias KServerSideVerificationOptions = ServerSideVerificationOptions

// MARK: - Banner

typealias KBannerAd = BannerAd
typealias KCollapsiblePlacement = CollapsiblePlacement
typealias KAdSize = AdSize
typealias KAdSizeFixed = AdSize.Fixed
typealias KAdSizeAnchoredAdaptive = AdSize.AnchoredAdaptive
typealias KAdSizeInlineAdaptive = AdSize.InlineAdaptive
typealias KAdSizeInlineAdaptiveWithMaxHeight = AdSize.InlineAdaptiveWithMaxHeight
typealias KAdSizeFluid = AdSize.Fluid
typealias KAdSizeOrientation = AdSize.Orientation

// MARK: - Native

typealias KNativeAd = NativeAd
typealias KNativeAdImage = NativeAdImage
typealias KMediaContent = MediaContent
typealias KAdChoicesInfo = AdChoicesInfo
typealias KMuteThisAdReason = MuteThisAdReason
typealias KNativeAdListener = NativeAdListener
typealias KNativeAdLoader = NativeAdLoader
typealias KNativeAdOptions = NativeAdOptions
typealias KNativeAdAsset = NativeAdAsset
// Used by the Compose module (KmpAdMobCompose)
typealias KIosNativeAd = IosNativeAd
typealias KIosNativeAdOverlay = IosNativeAdOverlay
typealias KIosNativeAdImage = IosNativeAdImage

// MARK: - Consent (UMP)

typealias KConsentManager = ConsentManager
typealias KConsentForm = ConsentForm
typealias KConsentStatus = ConsentStatus
typealias KPrivacyOptionsRequirementStatus = PrivacyOptionsRequirementStatus
typealias KConsentRequestParameters = ConsentRequestParameters
typealias KFormError = FormError
typealias KFormErrorReason = FormErrorReason

// MARK: - Preload

typealias KAdPreloader = AdPreloader
typealias KIosAdPreloader = IosAdPreloader
typealias KPreloadConfiguration = PreloadConfiguration
typealias KPreloadCallback = PreloadCallback
