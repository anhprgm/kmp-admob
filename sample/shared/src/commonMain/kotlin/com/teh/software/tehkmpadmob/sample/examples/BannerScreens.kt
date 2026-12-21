package com.teh.software.tehkmpadmob.sample.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.teh.software.tehkmpadmob.banner.AdSize
import com.teh.software.tehkmpadmob.banner.BannerAd
import com.teh.software.tehkmpadmob.banner.CollapsiblePlacement
import com.teh.software.tehkmpadmob.compose.AdMobBanner
import com.teh.software.tehkmpadmob.sample.Toaster
import com.teh.software.tehkmpadmob.sample.testAdUnits
import com.teh.software.tehkmpadmob.sample.ui.ButtonRow
import com.teh.software.tehkmpadmob.sample.ui.Caption
import com.teh.software.tehkmpadmob.sample.ui.Card
import com.teh.software.tehkmpadmob.sample.ui.ChoiceChips
import com.teh.software.tehkmpadmob.sample.ui.InfoLine
import com.teh.software.tehkmpadmob.sample.ui.SampleButton
import com.teh.software.tehkmpadmob.sample.ui.SampleCheckbox
import com.teh.software.tehkmpadmob.sample.ui.SampleColors
import com.teh.software.tehkmpadmob.sample.ui.SampleScaffold
import com.teh.software.tehkmpadmob.sample.ui.SampleText

private fun BannerAd.describe(): String {
    val size = loadedSize?.let { "${it.width}x${it.height}" } ?: "?"
    return "$size" + (if (isCollapsible) ", collapsible" else "") +
        (responseInfo?.mediationAdapterClassName?.let { ", ${it.substringAfterLast('.')}" } ?: "")
}

/** Like `BannerFragment` (Android) / `BannerContentView` (iOS): large anchored adaptive banner anchored to the bottom. */
@Composable
internal fun BannerScreen(onBack: () -> Unit) {
    var info by remember { mutableStateOf("Loading…") }
    var loads by remember { mutableIntStateOf(0) }
    SampleScaffold(
        "Banner",
        onBack,
        bottomBar = {
            AdMobBanner(
                adUnitId = testAdUnits.adaptiveBanner,
                modifier = Modifier.fillMaxWidth(),
                adSize = AdSize.AnchoredAdaptive(),
                onAdLoaded = { banner ->
                    loads++
                    info = banner.describe()
                    Toaster.show(if (loads == 1) "Banner ad loaded." else "Banner ad refreshed.")
                },
                onAdFailedToLoad = { error ->
                    info = "Error: ${error.reason}"
                    Toaster.show("Banner failed to load: ${error.reason}")
                },
                adListener = loggingAdListener("Banner"),
                onPaidEvent = loggingPaidListener("Banner"),
            )
        },
    ) {
        ScrollContent {
            Card {
                SampleText("Anchored adaptive banner (large version) anchored to the bottom of the screen.")
                Caption("AdMobBanner takes the width of its container. The banner refreshes according to the ad unit configuration.")
                InfoLine("Banner", info)
                InfoLine("Ads received", loads.toString())
            }
        }
    }
}

/** Like `CollapsibleBannerFragment` (Android) / `CollapsibleBannerViewController` (iOS). */
@Composable
internal fun CollapsibleBannerScreen(onBack: () -> Unit) {
    var collapsible by remember { mutableStateOf(true) }
    var reloads by remember { mutableIntStateOf(0) }
    var info by remember { mutableStateOf("Loading…") }
    SampleScaffold(
        "Collapsible banner",
        onBack,
        bottomBar = {
            // Changing `collapsible` → AdMobBanner reloads on the old banner; "Recreate" → a new banner.
            key(reloads) {
                AdMobBanner(
                    adUnitId = testAdUnits.collapsibleBanner,
                    modifier = Modifier.fillMaxWidth(),
                    adSize = AdSize.AnchoredAdaptive(),
                    collapsible = if (collapsible) CollapsiblePlacement.BOTTOM else null,
                    onAdLoaded = { banner ->
                        info = banner.describe()
                        Toaster.show(
                            "Collapsible banner loaded: " + if (banner.isCollapsible) "collapsible" else "not collapsible",
                        )
                    },
                    onAdFailedToLoad = { error ->
                        info = "Error: ${error.reason}"
                        Toaster.show("Banner failed to load: ${error.reason}")
                    },
                    adListener = loggingAdListener("Collapsible banner"),
                    onPaidEvent = loggingPaidListener("Collapsible banner"),
                )
            }
        },
    ) {
        ScrollContent {
            Card {
                SampleText("Collapsible banner anchored to the bottom: it starts expanded over the content, tap the collapse button to get the normal banner.")
                Caption("Sends the extras collapsible=bottom. Only on the first load / a manual reload, not on auto refresh.")
                InfoLine("Banner", info)
                SampleCheckbox("Collapsible (bottom)", collapsible) { collapsible = it }
                ButtonRow { SampleButton("Recreate banner") { reloads++ } }
            }
            repeat(6) { index ->
                Card { SampleText("Content #${index + 1}"); Caption("Dummy content so you can see the banner cover it when expanded.") }
            }
        }
    }
}

private val foods = listOf(
    "Beef Pho" to "$4.50", "Grilled Pork Noodles" to "$3.50", "Broken Rice" to "$3.25", "Banh Mi" to "$2.00",
    "Hue Beef Noodles" to "$4.00", "Quang Noodles" to "$3.50", "Hu Tieu" to "$3.25", "Banh Xeo" to "$2.75",
)

/** One row of the inline list: a dish (numbered separately) or a banner. */
private sealed interface InlineRow {
    val key: String

    data class Food(val number: Int) : InlineRow {
        override val key get() = "food-$number"
    }

    data class Ad(val number: Int) : InlineRow {
        override val key get() = "ad-$number"
    }
}

/** One banner for every [ITEMS_PER_AD] rows, the first banner at position [AD_OFFSET]. */
private fun inlineRows(count: Int): List<InlineRow> {
    var food = 0
    var ad = 0
    return List(count) { index ->
        if (index % ITEMS_PER_AD == AD_OFFSET) InlineRow.Ad(++ad) else InlineRow.Food(++food)
    }
}

/** Like `InlineBannerFragment` (Android) / InlineAdaptiveBannerExample (iOS): inline adaptive banner in a list. */
@Composable
internal fun InlineBannerScreen(onBack: () -> Unit) {
    val rows = remember { inlineRows(40) }
    SampleScaffold("Inline adaptive banner", onBack) {
        LazyColumn(Modifier.fillMaxSize()) {
            items(rows, key = { it.key }) { row ->
                when (row) {
                    is InlineRow.Ad -> Column(
                        Modifier.fillMaxWidth().background(SampleColors.surface).padding(vertical = 8.dp),
                    ) {
                        Caption("Banner inline #${row.number}", Modifier.padding(horizontal = 16.dp))
                        AdMobBanner(
                            adUnitId = testAdUnits.adaptiveBanner,
                            modifier = Modifier.fillMaxWidth(),
                            adSize = AdSize.InlineAdaptive(),
                            onAdLoaded = { banner -> Toaster.show("Inline banner loaded: ${banner.describe()}") },
                            onAdFailedToLoad = { error -> Toaster.show("Inline banner failed: ${error.reason}") },
                            adListener = loggingAdListener("Inline banner"),
                        )
                    }

                    is InlineRow.Food -> {
                        val (name, price) = foods[(row.number - 1) % foods.size]
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                SampleText(name, fontWeight = FontWeight.Medium)
                                Caption("Dish #${row.number}")
                            }
                            SampleText(price)
                        }
                    }
                }
            }
        }
    }
}

private const val ITEMS_PER_AD = 8
private const val AD_OFFSET = 3

private val bannerSizes: List<AdSize> = listOf(
    AdSize.BANNER,
    AdSize.LARGE_BANNER,
    AdSize.MEDIUM_RECTANGLE,
    AdSize.InlineAdaptiveWithMaxHeight(maxHeight = 150),
)

private fun AdSize.label(): String = when (this) {
    AdSize.BANNER -> "BANNER 320x50"
    AdSize.LARGE_BANNER -> "LARGE_BANNER 320x100"
    AdSize.MEDIUM_RECTANGLE -> "MEDIUM_RECTANGLE 300x250"
    is AdSize.InlineAdaptiveWithMaxHeight -> "Inline adaptive, max ${maxHeight}dp"
    else -> toString()
}

/** Like `AdMobBannerSizesViewController` of APIDemo (iOS). */
@Composable
internal fun BannerSizesScreen(onBack: () -> Unit) {
    var size by remember { mutableStateOf(bannerSizes.first()) }
    var info by remember { mutableStateOf("Loading…") }
    SampleScaffold("Banner sizes", onBack) {
        ScrollContent {
            Card {
                ChoiceChips(bannerSizes, size, { it.label() }) {
                    size = it
                    info = "Loading…"
                }
                InfoLine("Banner", info)
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AdMobBanner(
                    adUnitId = if (size is AdSize.Fixed) testAdUnits.fixedBanner else testAdUnits.adaptiveBanner,
                    adSize = size,
                    onAdLoaded = { banner ->
                        info = banner.describe()
                        Toaster.show("Banner ${size.label()} loaded.")
                    },
                    onAdFailedToLoad = { error -> info = "Error: ${error.reason}" },
                    adListener = loggingAdListener("Banner ${size.label()}"),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Caption("Fixed size uses the fixed banner test ad unit, inline adaptive uses the adaptive banner test ad unit.")
            }
        }
    }
}
