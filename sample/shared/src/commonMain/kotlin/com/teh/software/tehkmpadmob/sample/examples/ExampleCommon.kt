package com.teh.software.tehkmpadmob.sample.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teh.software.tehkmpadmob.AdListener
import com.teh.software.tehkmpadmob.LoadAdError
import com.teh.software.tehkmpadmob.OnPaidEventListener
import com.teh.software.tehkmpadmob.sample.logDebug
import com.teh.software.tehkmpadmob.sample.ui.Caption
import com.teh.software.tehkmpadmob.sample.ui.CountdownGame
import com.teh.software.tehkmpadmob.sample.ui.SampleText

@Composable
internal fun ScrollContent(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** Shared part of the game screens (interstitial, rewarded, rewarded interstitial). */
@Composable
internal fun GameContent(
    game: CountdownGame,
    status: String? = null,
    coins: Int? = null,
    controls: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        SampleText("The Impossible Game", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        SampleText(if (game.isOver) "You lost!" else "${game.secondsLeft} seconds left", fontSize = 20.sp)
        if (coins != null) SampleText("Xu: $coins", fontSize = 18.sp)
        if (status != null) Caption("Ad: $status")
        controls()
    }
}

/** Logs banner / native events, like `BannerAdEventCallback` in the Google examples. */
internal fun loggingAdListener(name: String) = object : AdListener() {
    override fun onAdImpression() = logDebug("$name: impression")
    override fun onAdClicked() = logDebug("$name: click")
    override fun onAdOpened() = logDebug("$name: opened")
    override fun onAdClosed() = logDebug("$name: closed")
    override fun onAdFailedToLoad(error: LoadAdError) = logDebug("$name: load error $error")
}

internal fun loggingPaidListener(name: String): OnPaidEventListener = { value ->
    logDebug("$name: paid ${value.valueMicros} ${value.currencyCode} (${value.precisionType})")
}
