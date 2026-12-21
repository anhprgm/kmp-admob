package com.teh.software.tehkmpadmob.sample

import androidx.compose.runtime.Composable

/** Ghi log. Android: Logcat, tag [SampleConfig.TAG] | iOS: console Xcode. */
internal expect fun logDebug(message: String)

/** Small settings of the sample app. Android: SharedPreferences | iOS: NSUserDefaults. */
internal expect fun prefGetBoolean(key: String, default: Boolean): Boolean

internal expect fun prefPutBoolean(key: String, value: Boolean)

/**
 * Calls [onForeground] each time the app returns to the foreground, not on the first launch.
 * Android: `ProcessLifecycleOwner` ON_START (like `MyApplication` in the Next-Gen example)
 * | iOS: `UIApplicationDidBecomeActiveNotification` (like `sceneDidBecomeActive` in AppOpenExample).
 */
internal expect fun observeAppForeground(onForeground: () -> Unit)

/** System back button. Android: `BackHandler` | iOS: none (use the back button in the title bar). */
@Composable
internal expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

internal expect val platformName: String
