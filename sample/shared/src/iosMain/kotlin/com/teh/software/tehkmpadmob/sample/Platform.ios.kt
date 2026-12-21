package com.teh.software.tehkmpadmob.sample

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIDevice
import platform.UIKit.UIViewController

/** Called from Swift (`MainViewControllerKt.MainViewController()`), after `KmpAdMobSdk.install()`. */
fun MainViewController(): UIViewController = ComposeUIViewController { App() }

internal actual fun logDebug(message: String) {
    println("[${SampleConfig.TAG}] $message")
}

internal actual fun prefGetBoolean(key: String, default: Boolean): Boolean {
    val defaults = NSUserDefaults.standardUserDefaults
    return if (defaults.objectForKey(key) == null) default else defaults.boolForKey(key)
}

internal actual fun prefPutBoolean(key: String, value: Boolean) {
    NSUserDefaults.standardUserDefaults.setBool(value, forKey = key)
}

internal actual fun observeAppForeground(onForeground: () -> Unit) {
    // Registered while the app is not active, so the first didBecomeActive is the app launch: skip it.
    var skipNext = UIApplication.sharedApplication.applicationState != UIApplicationState.UIApplicationStateActive
    NSNotificationCenter.defaultCenter.addObserverForName(
        name = UIApplicationDidBecomeActiveNotification,
        `object` = null,
        queue = NSOperationQueue.mainQueue,
    ) { _ ->
        if (skipNext) skipNext = false else onForeground()
    }
}

@Composable
internal actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS: use the back button in the title bar.
}

internal actual val platformName: String = "iOS ${UIDevice.currentDevice.systemVersion}"

internal actual val testAdUnits = TestAdUnits(
    appOpen = "ca-app-pub-3940256099942544/5575463023",
    adaptiveBanner = "ca-app-pub-3940256099942544/2435281174",
    fixedBanner = "ca-app-pub-3940256099942544/2934735716",
    // Constants.collapsibleBannerAdUnitID of APIDemo
    collapsibleBanner = "ca-app-pub-3940256099942544/8388050270",
    interstitial = "ca-app-pub-3940256099942544/4411468910",
    rewarded = "ca-app-pub-3940256099942544/1712485313",
    rewardedInterstitial = "ca-app-pub-3940256099942544/6978759866",
    native = "ca-app-pub-3940256099942544/3986624511",
    nativeVideo = "ca-app-pub-3940256099942544/2521693316",
)
