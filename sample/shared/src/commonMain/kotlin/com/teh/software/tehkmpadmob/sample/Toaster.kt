package com.teh.software.tehkmpadmob.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.teh.software.tehkmpadmob.sample.ui.SampleText
import kotlinx.coroutines.delay

/** Replaces `showToast()` + `Log.d()` of the Google examples (common code has no Toast). Call on the main thread. */
internal object Toaster {
    private class Message(val id: Int, val text: String)

    private var counter = 0
    private var current by mutableStateOf<Message?>(null)

    fun show(text: String) {
        logDebug(text)
        current = Message(++counter, text)
    }

    @Composable
    fun Host(modifier: Modifier = Modifier) {
        val message = current ?: return
        LaunchedEffect(message.id) {
            delay(2_500)
            if (current?.id == message.id) current = null
        }
        Box(
            modifier
                .padding(16.dp)
                .background(Color(0xE6323232), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            SampleText(message.text, color = Color.White)
        }
    }
}
