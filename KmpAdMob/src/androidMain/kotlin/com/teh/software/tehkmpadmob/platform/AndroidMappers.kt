package com.teh.software.tehkmpadmob.platform

import android.os.Bundle
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.BaseRequestBuilder
import com.google.android.libraries.ads.mobile.sdk.common.PrecisionType
import com.teh.software.tehkmpadmob.AdError
import com.teh.software.tehkmpadmob.AdErrorReason
import com.teh.software.tehkmpadmob.AdRequest
import com.teh.software.tehkmpadmob.AdValue
import com.teh.software.tehkmpadmob.AdapterResponseInfo
import com.teh.software.tehkmpadmob.AdapterStatus
import com.teh.software.tehkmpadmob.AgeRestrictedTreatment
import com.teh.software.tehkmpadmob.InitializationStatus
import com.teh.software.tehkmpadmob.LoadAdError
import com.teh.software.tehkmpadmob.MaxAdContentRating
import com.teh.software.tehkmpadmob.PublisherPrivacyPersonalizationState
import com.teh.software.tehkmpadmob.RequestConfiguration
import com.teh.software.tehkmpadmob.ResponseInfo
import com.teh.software.tehkmpadmob.banner.CollapsiblePlacement
import com.teh.software.tehkmpadmob.fullscreen.RewardItem
import com.teh.software.tehkmpadmob.fullscreen.ServerSideVerificationOptions
import java.util.UUID
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize as GmaAdSize
import com.google.android.libraries.ads.mobile.sdk.common.AdInspectorError as GmaAdInspectorError
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest as GmaAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdSourceResponseInfo as GmaAdSourceResponseInfo
import com.google.android.libraries.ads.mobile.sdk.common.AdValue as GmaAdValue
import com.google.android.libraries.ads.mobile.sdk.common.AgeRestrictedTreatment as GmaAgeRestrictedTreatment
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError as GmaFullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError as GmaLoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.MediationAdError as GmaMediationAdError
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration as GmaRequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo as GmaResponseInfo
import com.google.android.libraries.ads.mobile.sdk.initialization.AdapterStatus as GmaAdapterStatus
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationStatus as GmaInitializationStatus
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem as GmaRewardItem
import com.google.android.libraries.ads.mobile.sdk.rewarded.ServerSideVerificationOptions as GmaServerSideVerificationOptions

// ---------------------------------------------------------------------------
// Request
// ---------------------------------------------------------------------------

internal fun AdRequest.toNative(adUnitId: String): GmaAdRequest =
    GmaAdRequest.Builder(adUnitId).applyCommon(this).build()

internal fun AdRequest.toNativeBanner(
    adUnitId: String,
    adSize: GmaAdSize,
    collapsible: CollapsiblePlacement?,
): BannerAdRequest {
    // collapsible_request_id: links collapsible banner refreshes to the first request.
    val collapsibleExtras = if (collapsible == null) emptyMap() else mapOf(
        "collapsible" to collapsible.value,
        "collapsible_request_id" to UUID.randomUUID().toString(),
    )
    return BannerAdRequest.Builder(adUnitId, adSize).applyCommon(copy(extras = collapsibleExtras + extras)).build()
}

/** Next-Gen: one builder per format, shared parameters live in [BaseRequestBuilder]. */
internal fun <B : BaseRequestBuilder<B>> B.applyCommon(request: AdRequest): B {
    request.keywords.forEach { addKeyword(it) }
    request.contentUrl?.let { setContentUrl(it) }
    if (request.neighboringContentUrls.isNotEmpty()) setNeighboringContentUrls(request.neighboringContentUrls.toSet())
    request.requestAgent?.let { setRequestAgent(it) }
    request.placementId?.let { setPlacementId(it) }
    if (request.extras.isNotEmpty()) {
        setGoogleExtrasBundle(Bundle().apply { request.extras.forEach { (key, value) -> putString(key, value) } })
    }
    return this
}

// tagForChildDirectedTreatment / tagForUnderAgeOfConsent are deprecated (replaced by ageRestrictedTreatment)
// but still supported for compatibility.
@Suppress("DEPRECATION")
internal fun RequestConfiguration.toNative(): GmaRequestConfiguration {
    val builder = GmaRequestConfiguration.Builder().setTestDeviceIds(testDeviceIds)
    ageRestrictedTreatment?.let {
        builder.setAgeRestrictedTreatment(
            when (it) {
                AgeRestrictedTreatment.CHILD -> GmaAgeRestrictedTreatment.CHILD
                AgeRestrictedTreatment.TEEN -> GmaAgeRestrictedTreatment.TEEN
            },
        )
    }
    tagForChildDirectedTreatment?.let {
        builder.setTagForChildDirectedTreatment(
            if (it) GmaRequestConfiguration.TagForChildDirectedTreatment.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE
            else GmaRequestConfiguration.TagForChildDirectedTreatment.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE,
        )
    }
    tagForUnderAgeOfConsent?.let {
        builder.setTagForUnderAgeOfConsent(
            if (it) GmaRequestConfiguration.TagForUnderAgeOfConsent.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE
            else GmaRequestConfiguration.TagForUnderAgeOfConsent.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE,
        )
    }
    maxAdContentRating?.let {
        builder.setMaxAdContentRating(
            when (it) {
                MaxAdContentRating.G -> GmaRequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_G
                MaxAdContentRating.PG -> GmaRequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_PG
                MaxAdContentRating.T -> GmaRequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_T
                MaxAdContentRating.MA -> GmaRequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_MA
            },
        )
    }
    publisherPrivacyPersonalizationState?.let {
        builder.setPublisherPrivacyPersonalizationState(
            when (it) {
                PublisherPrivacyPersonalizationState.ENABLED ->
                    GmaRequestConfiguration.PublisherPrivacyPersonalizationState.ENABLED
                PublisherPrivacyPersonalizationState.DISABLED ->
                    GmaRequestConfiguration.PublisherPrivacyPersonalizationState.DISABLED
            },
        )
    }
    return builder.build()
}

internal fun ServerSideVerificationOptions.toNative() =
    GmaServerSideVerificationOptions(userId.orEmpty(), customData.orEmpty())

// ---------------------------------------------------------------------------
// Errors. Next-Gen uses enums instead of numeric codes: match by NAME, `code` is for lookup only.
// ---------------------------------------------------------------------------

internal fun GmaLoadAdError.toCommon(): LoadAdError = LoadAdError(
    code = code.value,
    message = message,
    domain = GmaMediationAdError.GOOGLE_MOBILE_ADS_DOMAIN,
    reason = when (code) {
        GmaLoadAdError.ErrorCode.INTERNAL_ERROR -> AdErrorReason.INTERNAL_ERROR
        GmaLoadAdError.ErrorCode.INVALID_REQUEST -> AdErrorReason.INVALID_REQUEST
        GmaLoadAdError.ErrorCode.NETWORK_ERROR -> AdErrorReason.NETWORK_ERROR
        GmaLoadAdError.ErrorCode.NO_FILL -> AdErrorReason.NO_FILL
        GmaLoadAdError.ErrorCode.TIMEOUT -> AdErrorReason.TIMEOUT
        GmaLoadAdError.ErrorCode.APP_ID_MISSING -> AdErrorReason.APP_ID_MISSING
        GmaLoadAdError.ErrorCode.REQUEST_ID_MISMATCH -> AdErrorReason.REQUEST_ID_MISMATCH
        GmaLoadAdError.ErrorCode.INVALID_AD_RESPONSE -> AdErrorReason.INVALID_AD_STRING
        GmaLoadAdError.ErrorCode.AD_RESPONSE_ALREADY_USED -> AdErrorReason.AD_REUSED
        else -> AdErrorReason.UNKNOWN
    },
    responseInfo = responseInfo?.toCommon(),
)

internal fun GmaFullScreenContentError.toCommon(): AdError = AdError(
    code = code.value,
    message = message,
    domain = GmaMediationAdError.GOOGLE_MOBILE_ADS_DOMAIN,
    reason = when (code) {
        GmaFullScreenContentError.ErrorCode.INTERNAL_ERROR -> AdErrorReason.INTERNAL_ERROR
        GmaFullScreenContentError.ErrorCode.AD_REUSED -> AdErrorReason.AD_REUSED
        GmaFullScreenContentError.ErrorCode.APP_NOT_FOREGROUND -> AdErrorReason.APP_NOT_FOREGROUND
        GmaFullScreenContentError.ErrorCode.MEDIATION_SHOW_ERROR -> AdErrorReason.MEDIATION_SHOW_ERROR
        else -> AdErrorReason.UNKNOWN
    },
    cause = mediationAdError?.toCommon(),
)

internal fun GmaAdInspectorError.toCommon(): AdError = AdError(
    code = code.value,
    message = message,
    domain = GmaMediationAdError.GOOGLE_MOBILE_ADS_DOMAIN,
    reason = when (code) {
        GmaAdInspectorError.ErrorCode.INTERNAL_ERROR -> AdErrorReason.INTERNAL_ERROR
        GmaAdInspectorError.ErrorCode.FAILED_TO_LOAD -> AdErrorReason.AD_INSPECTOR_FAILED_TO_LOAD
        GmaAdInspectorError.ErrorCode.NOT_IN_TEST_MODE -> AdErrorReason.AD_INSPECTOR_NOT_IN_TEST_MODE
        GmaAdInspectorError.ErrorCode.ALREADY_OPEN -> AdErrorReason.AD_INSPECTOR_ALREADY_OPEN
        else -> AdErrorReason.UNKNOWN
    },
)

private fun GmaMediationAdError.toCommon(): AdError = AdError(code, message, domain)

/** An SDK call throws an exception (e.g. not initialized) instead of reporting through a callback. */
internal fun Throwable.toAdError(): LoadAdError = libraryError(message ?: toString(), AdErrorReason.INTERNAL_ERROR)

internal fun preloadRejectedError(): AdError =
    libraryError("The SDK preloader does not accept this configuration", AdErrorReason.INVALID_REQUEST)

internal fun noActivityError(): AdError =
    libraryError("No Activity found to show the ad", AdErrorReason.NO_ACTIVITY)

internal fun appNotForegroundError(): AdError =
    libraryError("The app is in the background, cannot show the ad", AdErrorReason.APP_NOT_FOREGROUND)

private fun libraryError(message: String, reason: AdErrorReason) =
    LoadAdError(code = -1, message = message, domain = LIBRARY_ERROR_DOMAIN, reason = reason)

internal const val LIBRARY_ERROR_DOMAIN = "com.teh.software.tehkmpadmob"

// ---------------------------------------------------------------------------
// Response / value / status
// ---------------------------------------------------------------------------

internal fun GmaResponseInfo.toCommon(): ResponseInfo = ResponseInfo(
    responseId = responseId,
    mediationAdapterClassName = adapterClassName,
    adapterResponses = adSourceResponses.map { it.toCommon() },
    loadedAdapterResponseInfo = loadedAdSourceResponseInfo?.toCommon(),
    responseExtras = responseExtras.toStringMap(),
)

private fun GmaAdSourceResponseInfo.toCommon(): AdapterResponseInfo = AdapterResponseInfo(
    adapterClassName = adapterClassName,
    latencyMillis = latencyMillis,
    adError = adError?.toCommon(),
    adUnitMapping = credentials.toStringMap(),
    adSourceName = name,
    adSourceId = id,
    adSourceInstanceName = instanceName,
    adSourceInstanceId = instanceId,
)

internal fun GmaAdValue.toCommon(): AdValue = AdValue(
    valueMicros = valueMicros,
    currencyCode = currencyCode,
    precisionType = when (precisionType) {
        PrecisionType.ESTIMATED -> AdValue.PrecisionType.ESTIMATED
        PrecisionType.PUBLISHER_PROVIDED -> AdValue.PrecisionType.PUBLISHER_PROVIDED
        PrecisionType.PRECISE -> AdValue.PrecisionType.PRECISE
        else -> AdValue.PrecisionType.UNKNOWN
    },
)

internal fun GmaInitializationStatus.toCommon(): InitializationStatus = InitializationStatus(
    adapterStatusMap = adapterStatusMap.mapValues { (_, status) ->
        AdapterStatus(
            state = when (status.initializationState) {
                GmaAdapterStatus.InitializationState.COMPLETE -> AdapterStatus.State.READY
                else -> AdapterStatus.State.NOT_READY
            },
            descriptionText = status.description,
            latencyMillis = status.latency.toLong(),
        )
    },
)

internal fun GmaRewardItem.toCommon(): RewardItem = RewardItem(amount = amount, type = type)

@Suppress("DEPRECATION")
internal fun Bundle?.toStringMap(): Map<String, String> {
    if (this == null) return emptyMap()
    return keySet().mapNotNull { key -> get(key)?.let { key to it.toString() } }.toMap()
}

@Suppress("DEPRECATION")
internal fun Bundle?.toAnyMap(): Map<String, Any?> {
    if (this == null) return emptyMap()
    return keySet().associateWith { get(it) }
}
