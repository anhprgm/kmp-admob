package com.teh.software.tehkmpadmob.sample.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Minimal UI using only compose.foundation (Material 3 for Compose Multiplatform 1.11 is only alpha).

internal object SampleColors {
    val primary = Color(0xFF1A73E8)
    val onPrimary = Color.White
    val background = Color(0xFFF1F3F4)
    val surface = Color.White
    val text = Color(0xFF202124)
    val secondaryText = Color(0xFF5F6368)
    val divider = Color(0xFFDADCE0)
    val disabled = Color(0xFFBDC1C6)
    val scrim = Color(0x99000000)
}

@Composable
internal fun SampleText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SampleColors.text,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(color = color, fontSize = fontSize, fontWeight = fontWeight, textAlign = textAlign),
        maxLines = maxLines,
    )
}

/** Screen frame: title bar (back button if any), content, bottom bar (e.g. a bottom-anchored banner). */
@Composable
internal fun SampleScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(SampleColors.background)) {
        Box(Modifier.fillMaxWidth().background(SampleColors.primary).windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    SampleText(
                        "‹",
                        Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onBack)
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        color = SampleColors.onPrimary,
                        fontSize = 30.sp,
                    )
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                SampleText(
                    title,
                    Modifier.weight(1f),
                    color = SampleColors.onPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
                actions()
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), content = content)
        bottomBar()
        Spacer(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars))
    }
}

/** Text button on the title bar. */
@Composable
internal fun TopBarAction(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    SampleText(
        text,
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        color = if (enabled) SampleColors.onPrimary else SampleColors.onPrimary.copy(alpha = 0.45f),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
    )
}

/** Not placed in the native ad assets (it swallows the ad clicks). */
@Composable
internal fun SampleButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (enabled) SampleColors.primary else SampleColors.disabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        SampleText(text, color = SampleColors.onPrimary, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun SampleCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable { onCheckedChange(!checked) }.padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(RoundedCornerShape(4.dp))
                .background(if (checked) SampleColors.primary else SampleColors.surface)
                .border(2.dp, if (checked) SampleColors.primary else SampleColors.secondaryText, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) SampleText("✓", color = SampleColors.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        SampleText(label)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceChips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            SampleText(
                label(option),
                Modifier.clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) SampleColors.primary else SampleColors.surface)
                    .border(1.dp, if (isSelected) SampleColors.primary else SampleColors.divider, RoundedCornerShape(16.dp))
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = if (isSelected) SampleColors.onPrimary else SampleColors.text,
                fontSize = 13.sp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ButtonRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}

@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    SampleText(text, modifier.padding(top = 8.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold)
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier) {
    SampleText(text, modifier, color = SampleColors.secondaryText, fontSize = 13.sp)
}

@Composable
internal fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        SampleText(label, Modifier.weight(1f), color = SampleColors.secondaryText, fontSize = 14.sp)
        SampleText(value, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SampleColors.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

/** Dialog drawn over the screen (replaces AlertDialog / AdDialogFragment of the Google examples). */
@Composable
internal fun SampleDialog(
    title: String,
    message: String,
    confirmText: String? = null,
    onConfirm: () -> Unit = {},
    dismissText: String? = null,
    onDismiss: () -> Unit = {},
) {
    Box(
        Modifier.fillMaxSize().background(SampleColors.scrim).clickable(enabled = false, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(32.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SampleColors.surface).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SampleText(title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            SampleText(message)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                if (dismissText != null) SampleButton(dismissText, onClick = onDismiss)
                if (confirmText != null) SampleButton(confirmText, onClick = onConfirm)
            }
        }
    }
}
