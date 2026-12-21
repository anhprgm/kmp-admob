package com.teh.software.tehkmpadmob.fullscreen

import com.teh.software.tehkmpadmob.PlatformActivity

/**
 * App open ad (shown when the app enters the foreground). Google recommends discarding ads loaded more than 4 hours ago.
 *
 * Load: [com.teh.software.tehkmpadmob.AdMobSdk.loadAppOpenAd]
 * Android: `AppOpenAd` | iOS: `GADAppOpenAd`
 */
interface AppOpenAd : FullScreenAd {
    /** Android: `show(activity)` | iOS: `present(from:)` */
    fun show(activity: PlatformActivity? = null)
}
