package com.teh.software.tehkmpadmob

/**
 * Controls video in banner / native ads.
 *
 * Android: `VideoController` | iOS: `GADVideoController` (+ `GADMediaContent.hasVideoContent`)
 */
interface VideoController {
    /** Android: `mediaContent.hasVideoContent` | iOS: `mediaContent.hasVideoContent` */
    val hasVideoContent: Boolean

    /** Android: `isMuted()` | iOS: tracked through `GADVideoControllerDelegate` */
    val isMuted: Boolean

    /** Android: `isCustomControlsEnabled()` | iOS: `customControlsEnabled()` */
    val isCustomControlsEnabled: Boolean

    /** Android: cannot be read → `false` | iOS: `clickToExpandEnabled()` */
    val isClickToExpandEnabled: Boolean

    /** Android: `setVideoLifecycleCallbacks()` | iOS: `delegate` */
    var videoLifecycleCallbacks: VideoLifecycleCallbacks?

    /** Android: `play()` | iOS: `play()` */
    fun play()

    /** Android: `pause()` | iOS: `pause()` */
    fun pause()

    /** Android: `stop()` | iOS: `stop()` */
    fun stop()

    /** Android: `mute()` | iOS: `setMute(_:)` */
    fun mute(mute: Boolean)
}

/** Android: `VideoController.VideoLifecycleCallbacks` | iOS: `GADVideoControllerDelegate` */
abstract class VideoLifecycleCallbacks {
    /** Android: `onVideoStart()` | iOS: the first `videoControllerDidPlayVideo` call */
    open fun onVideoStart() {}

    /** Android: `onVideoPlay()` | iOS: `videoControllerDidPlayVideo` */
    open fun onVideoPlay() {}

    /** Android: `onVideoPause()` | iOS: `videoControllerDidPauseVideo` */
    open fun onVideoPause() {}

    /** Android: `onVideoEnd()` | iOS: `videoControllerDidEndVideoPlayback` */
    open fun onVideoEnd() {}

    /** Android: `onVideoMute()` | iOS: `videoControllerDidMuteVideo` / `videoControllerDidUnmuteVideo` */
    open fun onVideoMute(isMuted: Boolean) {}
}
