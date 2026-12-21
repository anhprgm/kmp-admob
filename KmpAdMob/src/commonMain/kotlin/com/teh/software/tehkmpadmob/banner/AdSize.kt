package com.teh.software.tehkmpadmob.banner

/**
 * Banner size. Unit: dp (Android) / point (iOS).
 *
 * Android: `com.google.android.libraries.ads.mobile.sdk.banner.AdSize` | iOS: `GADAdSize`
 */
sealed class AdSize {

    /** Fixed size. Android: `AdSize(width, height)` | iOS: `GADAdSizeFromCGSize()` */
    data class Fixed(val width: Int, val height: Int) : AdSize()

    /**
     * Anchored adaptive banner (pinned to the top/bottom of the screen). Required for collapsible banners.
     *
     * Android: `get[Large][CurrentOrientation/Portrait/Landscape]AnchoredAdaptiveBannerAdSize(context, width)`
     * | iOS: `GAD[Large][CurrentOrientation/Portrait/Landscape]AnchoredAdaptiveBannerAdSizeWithWidth(width)`
     *
     * @param width [FULL_WIDTH] = use the screen width (minus the safe area on iOS).
     * @param large `true` = the "large" variant Google currently recommends (iOS deprecated the regular one).
     */
    data class AnchoredAdaptive(
        val width: Int = FULL_WIDTH,
        val orientation: Orientation = Orientation.CURRENT,
        val large: Boolean = true,
    ) : AdSize()

    /**
     * Inline adaptive banner (placed inside scrolling content).
     *
     * Android: `getCurrentOrientation/Portrait/LandscapeInlineAdaptiveBannerAdSize(context, width)`
     * | iOS: `GADCurrentOrientation/Portrait/LandscapeInlineAdaptiveBannerAdSizeWithWidth(width)`
     */
    data class InlineAdaptive(
        val width: Int = FULL_WIDTH,
        val orientation: Orientation = Orientation.CURRENT,
    ) : AdSize()

    /**
     * Inline adaptive banner with a maximum height.
     *
     * Android: `getInlineAdaptiveBannerAdSize(width, maxHeight)`
     * | iOS: `GADInlineAdaptiveBannerAdSizeWithWidthAndMaxHeight(width, maxHeight)`
     */
    data class InlineAdaptiveWithMaxHeight(
        val width: Int = FULL_WIDTH,
        val maxHeight: Int,
    ) : AdSize()

    /** Android: `AdSize.FLUID` | iOS: `GADAdSizeFluid` */
    data object Fluid : AdSize()

    enum class Orientation { CURRENT, PORTRAIT, LANDSCAPE }

    companion object {
        /** For `width`: use the screen width. */
        const val FULL_WIDTH: Int = -1

        /** 320x50. Android: `AdSize.BANNER` | iOS: `GADAdSizeBanner` */
        val BANNER: Fixed = Fixed(320, 50)

        /** 320x100. Android: `AdSize.LARGE_BANNER` | iOS: `GADAdSizeLargeBanner` */
        val LARGE_BANNER: Fixed = Fixed(320, 100)

        /** 300x250. Android: `AdSize.MEDIUM_RECTANGLE` | iOS: `GADAdSizeMediumRectangle` */
        val MEDIUM_RECTANGLE: Fixed = Fixed(300, 250)

        /** 468x60. Android: `AdSize.FULL_BANNER` | iOS: `GADAdSizeFullBanner` */
        val FULL_BANNER: Fixed = Fixed(468, 60)

        /** 728x90. Android: `AdSize.LEADERBOARD` | iOS: `GADAdSizeLeaderboard` */
        val LEADERBOARD: Fixed = Fixed(728, 90)
    }
}
