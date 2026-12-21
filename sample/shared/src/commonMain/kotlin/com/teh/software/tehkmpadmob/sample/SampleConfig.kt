package com.teh.software.tehkmpadmob.sample

internal object SampleConfig {
    const val TAG = "KmpAdMobSample"

    /**
     * Like `Constant.TEST_DEVICE_HASHED_ID` in the Google examples. Leave empty: the test ad units below always return test ads.
     *
     * Fill in the device hashed id (Logcat / Xcode console prints "Use RequestConfiguration.Builder().setTestDeviceIds(...)"
     * or "addTestDeviceHashedId(...)") when you need Ad Inspector or UMP debug geography on a real device.
     * The iOS simulator is always a test device; the Android emulator is a UMP test device but not an Ad Inspector one.
     */
    val TEST_DEVICE_HASHED_IDS: List<String> = emptyList()
}

/**
 * Google test ad units (pub 3940256099942544): always return test ads, no revenue.
 * Do NOT replace them with real ids when running on an emulator / test device: real ids still produce real impressions.
 *
 * Android: https://developers.google.com/admob/android/next-gen/test-ads
 * | iOS: https://developers.google.com/admob/ios/test-ads
 */
internal class TestAdUnits(
    val appOpen: String,
    val adaptiveBanner: String,
    val fixedBanner: String,
    val collapsibleBanner: String,
    val interstitial: String,
    val rewarded: String,
    val rewardedInterstitial: String,
    val native: String,
    val nativeVideo: String,
)

internal expect val testAdUnits: TestAdUnits
