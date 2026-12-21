package com.teh.software.tehkmpadmob.sample

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner

/** Android-specific part of the sample. Call [init] before building the UI (MainActivity does this). */
object SampleAndroid {
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    internal val prefs: SharedPreferences
        get() = requireNotNull(appContext) { "Call SampleAndroid.init(context) before building App()" }
            .getSharedPreferences("kmp_admob_sample", Context.MODE_PRIVATE)
}

internal actual fun logDebug(message: String) {
    Log.d(SampleConfig.TAG, message)
}

internal actual fun prefGetBoolean(key: String, default: Boolean): Boolean = SampleAndroid.prefs.getBoolean(key, default)

internal actual fun prefPutBoolean(key: String, value: Boolean) {
    SampleAndroid.prefs.edit().putBoolean(key, value).apply()
}

internal actual fun observeAppForeground(onForeground: () -> Unit) {
    ProcessLifecycleOwner.get().lifecycle.addObserver(
        object : DefaultLifecycleObserver {
            // The first ON_START (app launch, or the state synced right when the observer is added) does not count.
            private var first = true

            override fun onStart(owner: LifecycleOwner) {
                if (first) {
                    first = false
                    return
                }
                onForeground()
            }
        },
    )
}

@Composable
internal actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled, onBack)
}

internal actual val platformName: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

internal actual val testAdUnits = TestAdUnits(
    appOpen = "ca-app-pub-3940256099942544/9257395921",
    adaptiveBanner = "ca-app-pub-3940256099942544/9214589741",
    fixedBanner = "ca-app-pub-3940256099942544/6300978111",
    // The Next-Gen example CollapsibleBannerFragment shares the adaptive banner ad unit, plus collapsible extras.
    collapsibleBanner = "ca-app-pub-3940256099942544/9214589741",
    interstitial = "ca-app-pub-3940256099942544/1033173712",
    rewarded = "ca-app-pub-3940256099942544/5224354917",
    rewardedInterstitial = "ca-app-pub-3940256099942544/5354046379",
    native = "ca-app-pub-3940256099942544/2247696110",
    nativeVideo = "ca-app-pub-3940256099942544/1044960115",
)
