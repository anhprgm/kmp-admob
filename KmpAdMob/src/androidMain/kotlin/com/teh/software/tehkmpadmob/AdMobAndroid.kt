package com.teh.software.tehkmpadmob

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.startup.Initializer
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

/**
 * Android-specific part: holds the application context and the foreground Activity
 * (used when the common APIs receive `activity = null`).
 *
 * Initializes itself at app start through androidx.startup ([AdMobInitializer]).
 * If the app has disabled androidx.startup, call [init] in `Application.onCreate()`.
 */
object AdMobAndroid {
    private var appContext: Context? = null
    private var currentActivityRef: WeakReference<Activity>? = null

    /** Activities currently visible, including ad Activities. */
    private val startedActivities: MutableSet<Activity> = Collections.newSetFromMap(WeakHashMap())
    private var lifecycleSeen = false

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** The visible Activity (excluding Google ad Activities). */
    val currentActivity: Activity?
        get() = currentActivityRef?.get()?.takeUnless { it.isFinishing || it.isDestroyed }

    val isInitialized: Boolean get() = appContext != null

    /**
     * Whether the app has a visible Activity. With no start / stop event received yet (e.g. [init] called late), assume it does,
     * and let the SDK decide.
     */
    internal val isAppInForeground: Boolean get() = !lifecycleSeen || startedActivities.isNotEmpty()

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext ?: context
        (appContext as? Application)?.registerActivityLifecycleCallbacks(lifecycleCallbacks)
        if (context is Activity) track(context)
    }

    internal fun requireContext(): Context =
        appContext ?: error(
            "AdMobAndroid is not initialized. Do not disable androidx.startup, " +
                "or call AdMobAndroid.init(context) in Application.onCreate().",
        )

    internal fun resolveActivity(activity: Activity?): Activity? = activity ?: currentActivity

    internal fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    internal fun postOnMain(delayMillis: Long, block: () -> Unit) {
        mainHandler.postDelayed(block, delayMillis)
    }

    /**
     * Moves SDK callbacks to the main thread: GMA Next-Gen calls back on a background thread, the old SDK called on main.
     *
     * Errors thrown by the app inside a callback are logged instead of crashing, as the old SDK did (Next-Gen lets them escape to the main Looper).
     */
    internal fun callbackOnMain(block: () -> Unit) = runOnMain { guarded(block) }

    /** Like [callbackOnMain] but never runs inline. */
    internal fun postCallbackOnMain(block: () -> Unit) {
        mainHandler.post { guarded(block) }
    }

    private fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            Log.e("KmpAdMob", "App ad callback threw", t)
        }
    }

    private fun track(activity: Activity) {
        // Ignore Google Mobile Ads full-screen Activities (AdActivity...)
        if (activity.javaClass.name.startsWith("com.google.android.libraries.ads.mobile.sdk")) return
        currentActivityRef = WeakReference(activity)
    }

    private fun markStarted(activity: Activity) {
        lifecycleSeen = true
        startedActivities += activity
    }

    private fun markStopped(activity: Activity) {
        lifecycleSeen = true
        startedActivities -= activity
    }

    private val lifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = track(activity)
        override fun onActivityStarted(activity: Activity) {
            markStarted(activity)
            track(activity)
        }
        override fun onActivityResumed(activity: Activity) {
            markStarted(activity)
            track(activity)
        }
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = markStopped(activity)
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) {
            startedActivities -= activity
            if (currentActivityRef?.get() === activity) currentActivityRef = null
        }
    }
}

/** Initializes [AdMobAndroid] automatically through androidx.startup (declared in the library AndroidManifest). */
class AdMobInitializer : Initializer<AdMobAndroid> {
    override fun create(context: Context): AdMobAndroid {
        AdMobAndroid.init(context)
        return AdMobAndroid
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
