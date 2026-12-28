package com.tempo.app

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

class TempoFeedback(context: Context) {
    private val appContext = context.applicationContext
    fun tap(view: View, soundEnabled: Boolean) {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        if (soundEnabled) runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 18).startTone(ToneGenerator.TONE_PROP_ACK, 55)
        }
    }
}

@Composable
fun rememberTempoFeedback(): Pair<TempoFeedback, View> {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view) { TempoFeedback(context) to view }
}
