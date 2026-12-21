package com.teh.software.tehkmpadmob

/**
 * SDK initialization result.
 *
 * Android: `InitializationStatus` | iOS: `GADInitializationStatus`
 */
data class InitializationStatus(
    /** Keyed by adapter class name. Android: `getAdapterStatusMap()` | iOS: `adapterStatusesByClassName` */
    val adapterStatusMap: Map<String, AdapterStatus>,
)

/** Android: `AdapterStatus` | iOS: `GADAdapterStatus` */
data class AdapterStatus(
    /** Android: `getInitializationState()` | iOS: `state` */
    val state: State,
    /** Android: `getDescription()` | iOS: `description` */
    val descriptionText: String,
    /** Android: `getLatency()` | iOS: `latency` (seconds → converted to ms) */
    val latencyMillis: Long,
) {
    enum class State { NOT_READY, READY }
}
