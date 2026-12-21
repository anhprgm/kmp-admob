package com.teh.software.tehkmpadmob

import com.teh.software.tehkmpadmob.fullscreen.RewardItem

/** Result of a suspending ad load. */
sealed interface AdLoadResult<out T> {
    data class Success<out T>(val ad: T) : AdLoadResult<T>
    data class Failure(val error: LoadAdError) : AdLoadResult<Nothing>
}

fun <T> AdLoadResult<T>.getOrNull(): T? = (this as? AdLoadResult.Success)?.ad

fun AdLoadResult<*>.errorOrNull(): LoadAdError? = (this as? AdLoadResult.Failure)?.error

/** Result of a suspending full-screen ad show. */
sealed interface AdShowResult {
    /** The user closed the ad. [reward] is non-`null` for a rewarded ad when the user earned the reward. */
    data class Dismissed(val reward: RewardItem? = null) : AdShowResult

    data class Failed(val error: AdError) : AdShowResult
}
