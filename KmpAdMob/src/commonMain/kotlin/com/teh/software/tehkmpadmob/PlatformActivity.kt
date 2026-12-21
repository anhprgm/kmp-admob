package com.teh.software.tehkmpadmob

/**
 * The screen used to present full-screen ads, the consent form, Ad Inspector, etc.
 *
 * - Android: `android.app.Activity`
 * - iOS: `platform.UIKit.UIViewController`
 *
 * Every function that takes `activity: PlatformActivity? = null` accepts `null`: the platform layer then
 * uses the foreground Activity (Android) / the top-most ViewController of the key window (iOS).
 */
expect class PlatformActivity
