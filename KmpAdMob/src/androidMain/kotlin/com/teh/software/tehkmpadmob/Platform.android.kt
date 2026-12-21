package com.teh.software.tehkmpadmob

import com.teh.software.tehkmpadmob.platform.AndroidAdMobSdk

actual typealias PlatformActivity = android.app.Activity

internal actual fun createPlatformAdMobSdk(): AdMobSdk = AndroidAdMobSdk()
