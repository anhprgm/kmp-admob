package com.teh.software.tehkmpadmob.sample.examples

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.teh.software.tehkmpadmob.AdLoadResult
import com.teh.software.tehkmpadmob.AdMob
import com.teh.software.tehkmpadmob.AdShowResult
import com.teh.software.tehkmpadmob.fullscreen.InterstitialAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedInterstitialAd
import com.teh.software.tehkmpadmob.loadInterstitialAd
import com.teh.software.tehkmpadmob.loadRewardedAd
import com.teh.software.tehkmpadmob.loadRewardedInterstitialAd
import com.teh.software.tehkmpadmob.sample.Preloads
import com.teh.software.tehkmpadmob.sample.Toaster
import com.teh.software.tehkmpadmob.sample.attachLogging
import com.teh.software.tehkmpadmob.sample.logDebug
import com.teh.software.tehkmpadmob.sample.testAdUnits
import com.teh.software.tehkmpadmob.sample.ui.SampleButton
import com.teh.software.tehkmpadmob.sample.ui.SampleDialog
import com.teh.software.tehkmpadmob.sample.ui.SampleScaffold
import com.teh.software.tehkmpadmob.sample.ui.rememberCountdownGame
import com.teh.software.tehkmpadmob.showAndAwait
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val GAME_OVER_REWARD = 1

private fun availability(available: Boolean) = if (available) "Available" else "Exhausted"

// ---------------------------------------------------------------------------
// Interstitial
// ---------------------------------------------------------------------------

/** Like `InterstitialFragment` of NextGenExample: a 5-second game, when you lose it shows an interstitial taken from the preloader. */
@Composable
internal fun InterstitialScreen(onBack: () -> Unit) {
    val adUnitId = testAdUnits.interstitial
    LaunchedEffect(Unit) { Preloads.startInterstitial() }
    val available = remember(Preloads.version) { AdMob.interstitialPreloader.isAdAvailable(adUnitId) }
    var showGameOver by remember { mutableStateOf(false) }
    val game = rememberCountdownGame { showGameOver = true }

    fun pollAndShowAd() {
        val ad = AdMob.interstitialPreloader.pollAd(adUnitId)
        Preloads.changed()
        if (ad == null) {
            Toaster.show("Interstitial is not ready.")
            return
        }
        ad.attachLogging("Interstitial")
        ad.show()
    }

    SampleScaffold("Interstitial", onBack) {
        GameContent(game, status = availability(available)) {
            if (game.isOver) SampleButton("Play again") { game.restart() }
        }
        if (showGameOver) {
            SampleDialog("Game over", "You lasted ${game.lengthMillis / 1000} seconds.", confirmText = "OK", onConfirm = {
                showGameOver = false
                pollAndShowAd()
            })
        }
    }
}

/** Like `InterstitialSingleLoadFragment`: loads one ad at a time, shows it with the library `showAndAwait()`. */
@Composable
internal fun InterstitialSingleLoadScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var interstitialAd by remember { mutableStateOf<InterstitialAd?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showGameOver by remember { mutableStateOf(false) }
    val game = rememberCountdownGame { showGameOver = true }

    fun loadAd() {
        if (interstitialAd != null || isLoading) return
        isLoading = true
        scope.launch {
            when (val result = AdMob.loadInterstitialAd(testAdUnits.interstitial)) {
                is AdLoadResult.Success -> {
                    interstitialAd = result.ad
                    Toaster.show("Interstitial loaded.")
                }
                is AdLoadResult.Failure -> {
                    Toaster.show("Interstitial ad failed to load: ${result.error.reason}")
                    logDebug(result.error.toString())
                }
            }
            isLoading = false
        }
    }

    fun showInterstitial() {
        val ad = interstitialAd
        if (ad == null) {
            logDebug("Interstitial is not ready.")
            loadAd()
            game.restart()
            return
        }
        interstitialAd = null
        ad.attachLogging("Interstitial")
        scope.launch {
            when (val result = ad.showAndAwait()) {
                is AdShowResult.Dismissed -> logDebug("Interstitial: showAndAwait → Dismissed")
                is AdShowResult.Failed -> logDebug("Interstitial: showAndAwait → Failed ${result.error.reason}")
            }
        }
    }

    LaunchedEffect(Unit) { loadAd() }

    SampleScaffold("Interstitial (single load)", onBack) {
        GameContent(game, status = if (interstitialAd != null) "loaded" else if (isLoading) "loading" else "none") {
            if (game.isOver) {
                SampleButton("Play again") {
                    loadAd()
                    game.restart()
                }
            }
        }
        if (showGameOver) {
            SampleDialog("Game over", "You lasted ${game.lengthMillis / 1000} seconds.", confirmText = "OK", onConfirm = {
                showGameOver = false
                showInterstitial()
            })
        }
    }
}

// ---------------------------------------------------------------------------
// Rewarded
// ---------------------------------------------------------------------------

/** Like `RewardedFragment` of NextGenExample: losing gives 1 coin, watching a video gives more coins, the ad comes from the preloader. */
@Composable
internal fun RewardedScreen(onBack: () -> Unit) {
    val adUnitId = testAdUnits.rewarded
    LaunchedEffect(Unit) { Preloads.startRewarded() }
    val available = remember(Preloads.version) { AdMob.rewardedPreloader.isAdAvailable(adUnitId) }
    var coins by rememberSaveable { mutableIntStateOf(0) }
    val game = rememberCountdownGame { coins += GAME_OVER_REWARD }

    fun pollAndShowAd() {
        val ad = AdMob.rewardedPreloader.pollAd(adUnitId)
        Preloads.changed()
        if (ad == null) {
            Toaster.show("Rewarded is not ready.")
            return
        }
        ad.attachLogging("Rewarded")
        ad.show { reward ->
            coins += reward.amount
            Toaster.show("Reward earned: ${reward.amount} ${reward.type}")
        }
    }

    SampleScaffold("Rewarded", onBack) {
        GameContent(game, status = availability(available), coins = coins) {
            SampleButton("Watch video for more coins", enabled = available) { pollAndShowAd() }
            if (game.isOver) SampleButton("Play again") { game.restart() }
        }
    }
}

/** Like `RewardedSingleLoadFragment`: loads one ad at a time; the reward comes from the `showAndAwait()` result. */
@Composable
internal fun RewardedSingleLoadScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var rewardedAd by remember { mutableStateOf<RewardedAd?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var coins by rememberSaveable { mutableIntStateOf(0) }
    val game = rememberCountdownGame { coins += GAME_OVER_REWARD }

    fun loadAd() {
        if (rewardedAd != null || isLoading) return
        isLoading = true
        scope.launch {
            when (val result = AdMob.loadRewardedAd(testAdUnits.rewarded)) {
                is AdLoadResult.Success -> {
                    rewardedAd = result.ad
                    Toaster.show("Rewarded loaded: ${result.ad.rewardItem.amount} ${result.ad.rewardItem.type}")
                }
                is AdLoadResult.Failure -> Toaster.show("Rewarded ad failed to load: ${result.error.reason}")
            }
            isLoading = false
        }
    }

    fun showAd() {
        val ad = rewardedAd ?: return
        rewardedAd = null
        ad.attachLogging("Rewarded")
        scope.launch {
            when (val result = ad.showAndAwait()) {
                is AdShowResult.Dismissed -> {
                    val reward = result.reward
                    if (reward != null) {
                        coins += reward.amount
                        Toaster.show("Reward earned: ${reward.amount} ${reward.type}")
                    } else {
                        Toaster.show("Close the ad before receiving the reward.")
                    }
                }
                is AdShowResult.Failed -> logDebug("Rewarded: show error ${result.error.reason}")
            }
            loadAd()
        }
    }

    LaunchedEffect(Unit) { loadAd() }

    SampleScaffold("Rewarded (single load)", onBack) {
        GameContent(game, status = if (rewardedAd != null) "loaded" else if (isLoading) "loading" else "none", coins = coins) {
            SampleButton("Watch video for more coins", enabled = rewardedAd != null) { showAd() }
            if (game.isOver) SampleButton("Play again") { game.restart() }
        }
    }
}

// ---------------------------------------------------------------------------
// Rewarded interstitial
// ---------------------------------------------------------------------------

/** Like `AdDialogFragment` / `AdDialogContentView`: counts down 5 seconds then shows the ad, the user can skip. */
@Composable
private fun AdCountdownDialog(onSkip: () -> Unit, onFinish: () -> Unit) {
    var seconds by remember { mutableIntStateOf(5) }
    LaunchedEffect(Unit) {
        while (seconds > 0) {
            delay(1_000)
            seconds--
        }
        onFinish()
    }
    SampleDialog(
        "Watch an ad to earn a reward",
        "Video starts in $seconds seconds.",
        dismissText = "No, thanks",
        onDismiss = onSkip,
    )
}

/**
 * Like `RewardedInterstitialFragment` of NextGenExample. The Android SDK has `RewardedInterstitialAdPreloader` but the library
 * does not wrap it yet (iOS 13.11 has no preloader for this format), so it uses [com.teh.software.tehkmpadmob.preload.BufferedAdPreloader].
 */
@Composable
internal fun RewardedInterstitialScreen(onBack: () -> Unit) {
    val adUnitId = testAdUnits.rewardedInterstitial
    LaunchedEffect(Unit) { Preloads.startRewardedInterstitial() }
    val available = remember(Preloads.version) { Preloads.rewardedInterstitial.isAdAvailable(adUnitId) }
    var coins by rememberSaveable { mutableIntStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }
    val game = rememberCountdownGame {
        coins += GAME_OVER_REWARD
        showDialog = true
    }

    fun pollAndShowAd() {
        val ad = Preloads.rewardedInterstitial.pollAd(adUnitId)
        Preloads.changed()
        if (ad == null) {
            Toaster.show("Rewarded interstitial is not ready.")
            return
        }
        ad.attachLogging("Rewarded interstitial")
        ad.show { reward ->
            coins += reward.amount
            Toaster.show("Rewarded interstitial earned: ${reward.amount} ${reward.type}")
        }
    }

    SampleScaffold("Rewarded interstitial", onBack) {
        GameContent(game, status = availability(available), coins = coins) {
            if (game.isOver) SampleButton("Play again") { game.restart() }
        }
        if (showDialog) {
            AdCountdownDialog(
                onSkip = { showDialog = false },
                onFinish = {
                    showDialog = false
                    pollAndShowAd()
                },
            )
        }
    }
}

/** Like `RewardedInterstitialSingleLoadFragment`: loads one ad at a time. */
@Composable
internal fun RewardedInterstitialSingleLoadScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var ad by remember { mutableStateOf<RewardedInterstitialAd?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var coins by rememberSaveable { mutableIntStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }

    fun loadAd() {
        if (ad != null || isLoading) return
        isLoading = true
        scope.launch {
            when (val result = AdMob.loadRewardedInterstitialAd(testAdUnits.rewardedInterstitial)) {
                is AdLoadResult.Success -> {
                    ad = result.ad
                    Toaster.show("Rewarded interstitial loaded.")
                }
                is AdLoadResult.Failure -> Toaster.show("Rewarded interstitial failed to load: ${result.error.reason}")
            }
            isLoading = false
        }
    }

    val game = rememberCountdownGame {
        coins += GAME_OVER_REWARD
        if (ad != null) showDialog = true
    }

    fun showAd() {
        val current = ad ?: return
        ad = null
        current.attachLogging("Rewarded interstitial", onDismissed = { loadAd() })
        current.show { reward ->
            coins += reward.amount
            Toaster.show("Rewarded interstitial earned: ${reward.amount} ${reward.type}")
        }
    }

    LaunchedEffect(Unit) { loadAd() }

    SampleScaffold("Rewarded interstitial (single load)", onBack) {
        GameContent(game, status = if (ad != null) "loaded" else if (isLoading) "loading" else "none", coins = coins) {
            if (game.isOver) {
                SampleButton("Play again") {
                    loadAd()
                    game.restart()
                }
            }
        }
        if (showDialog) {
            AdCountdownDialog(
                onSkip = { showDialog = false },
                onFinish = {
                    showDialog = false
                    showAd()
                },
            )
        }
    }
}
