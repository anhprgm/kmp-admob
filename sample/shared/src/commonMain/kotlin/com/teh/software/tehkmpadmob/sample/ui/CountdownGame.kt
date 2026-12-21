package com.teh.software.tehkmpadmob.sample.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay

/**
 * The "impossible game" of the Google interstitial / rewarded examples: counts down 5 seconds, then you lose.
 * Pauses when the screen is not RESUMED (like `pauseGame()` / `resumeGame()`).
 */
@Stable
internal class CountdownGame(val lengthMillis: Long) {
    var remainingMillis by mutableLongStateOf(lengthMillis)
        internal set
    var isOver by mutableStateOf(false)
        internal set
    internal var round by mutableIntStateOf(0)

    val secondsLeft: Long get() = (remainingMillis + 999) / 1000

    fun restart() {
        remainingMillis = lengthMillis
        isOver = false
        round++
    }
}

@Composable
internal fun rememberCountdownGame(lengthMillis: Long = 5_000, onGameOver: () -> Unit): CountdownGame {
    val game = remember { CountdownGame(lengthMillis) }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val currentOnGameOver by rememberUpdatedState(onGameOver)

    LaunchedEffect(game.round, resumed) {
        if (!resumed || game.isOver) return@LaunchedEffect
        while (game.remainingMillis > 0) {
            delay(TICK_MILLIS)
            game.remainingMillis = (game.remainingMillis - TICK_MILLIS).coerceAtLeast(0)
        }
        game.isOver = true
        currentOnGameOver()
    }
    return game
}

private const val TICK_MILLIS = 50L
