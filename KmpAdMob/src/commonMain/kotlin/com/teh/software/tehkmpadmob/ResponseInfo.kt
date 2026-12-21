package com.teh.software.tehkmpadmob

/**
 * Response info for a single load (for debugging mediation / waterfall).
 *
 * Android: `ResponseInfo` | iOS: `GADResponseInfo`
 */
data class ResponseInfo(
    /** Android: `getResponseId()` | iOS: `responseIdentifier` */
    val responseId: String?,

    /**
     * Class name of the adapter that returned the ad.
     * Android: `getAdapterClassName()` | iOS: `loadedAdNetworkResponseInfo.adNetworkClassName`
     */
    val mediationAdapterClassName: String?,

    /** All adapters that were tried. Android: `getAdSourceResponses()` | iOS: `adNetworkInfoArray` */
    val adapterResponses: List<AdapterResponseInfo>,

    /** The adapter that returned the ad. Android: `getLoadedAdSourceResponseInfo()` | iOS: `loadedAdNetworkResponseInfo` */
    val loadedAdapterResponseInfo: AdapterResponseInfo?,

    /**
     * e.g. `mediation_group_name`, `mediation_ab_test_name`...
     * Android: `getResponseExtras()` | iOS: `extrasDictionary`
     */
    val responseExtras: Map<String, String>,
)

/** Android: `AdSourceResponseInfo` | iOS: `GADAdNetworkResponseInfo` */
data class AdapterResponseInfo(
    /** Android: `getAdapterClassName()` | iOS: `adNetworkClassName` */
    val adapterClassName: String,

    /** Android: `getLatencyMillis()` | iOS: `latency` (seconds → converted to ms) */
    val latencyMillis: Long,

    /** `null` if the adapter had no error. Android: `getAdError()` | iOS: `error` */
    val adError: AdError?,

    /** Android: `getCredentials()` | iOS: `adUnitMapping` */
    val adUnitMapping: Map<String, String>,

    /** Android: `getName()` | iOS: `adSourceName` */
    val adSourceName: String,

    /** Android: `getId()` | iOS: `adSourceID` */
    val adSourceId: String,

    /** Android: `getInstanceName()` | iOS: `adSourceInstanceName` */
    val adSourceInstanceName: String,

    /** Android: `getInstanceId()` | iOS: `adSourceInstanceID` */
    val adSourceInstanceId: String,
)
