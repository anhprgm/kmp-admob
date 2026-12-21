package com.teh.software.tehkmpadmob

/**
 * Marks APIs that wrap beta features of the Google Mobile Ads SDK (e.g. preload).
 * The underlying native API may change between SDK versions.
 */
@RequiresOptIn(
    message = "This API wraps a beta feature of the Google Mobile Ads SDK and may change.",
    level = RequiresOptIn.Level.WARNING,
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
annotation class ExperimentalAdMobApi
