package com.tempo.app

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

class TempoFeedback(context: Context) {
    private val audio = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    fun tap(view: View, soundEnabled: Boolean) {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        if (soundEnabled) runCatching { audio.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.25f) }
    }
}

@Composable
fun rememberTempoFeedback(): Pair<TempoFeedback, View> {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view) { TempoFeedback(context) to view }
}
