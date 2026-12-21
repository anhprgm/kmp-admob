package com.teh.software.tehkmpadmob

/**
 * Estimated revenue of an impression (paid event / ILRD).
 *
 * Android: `AdValue` | iOS: `GADAdValue`
 */
data class AdValue(
    /** Value in micros (1 USD = 1_000_000). Android: `getValueMicros()` | iOS: `value` × 1_000_000 */
    val valueMicros: Long,
    /** ISO 4217, e.g. "USD". Android: `getCurrencyCode()` | iOS: `currencyCode` */
    val currencyCode: String,
    /** Android: `getPrecisionType()` | iOS: `precision` */
    val precisionType: PrecisionType,
) {
    /** Value in currency units (e.g. 0.0025 USD). */
    val value: Double get() = valueMicros / 1_000_000.0

    /** Android: `PrecisionType` | iOS: `GADAdValuePrecision` */
    enum class PrecisionType { UNKNOWN, ESTIMATED, PUBLISHER_PROVIDED, PRECISE }
}

/** Android: `AdEventCallback.onAdPaid()` | iOS: `paidEventHandler` */
typealias OnPaidEventListener = (AdValue) -> Unit
