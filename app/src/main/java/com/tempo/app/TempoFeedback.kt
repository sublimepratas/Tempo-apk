package com.tempo.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class TempoSoundCue { CLICK, NAVIGATION, WATER_DROP, SUCCESS, FOCUS, BACK }

class TempoFeedback(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("tempo_preferences", Context.MODE_PRIVATE)

    init { TempoSoundEngine.prepare(app) }

    fun play(cue: TempoSoundCue = TempoSoundCue.CLICK, view: View? = null) {
        if (!prefs.getBoolean("sounds", true)) return
        runCatching { view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        TempoSoundEngine.play(app, cue)
    }

    fun isEnabled(): Boolean = prefs.getBoolean("sounds", true)
}

private object TempoSoundEngine {
    private const val SAMPLE_RATE = 44_100
    private var pool: SoundPool? = null
    private val samples = mutableMapOf<TempoSoundCue, Int>()
    private val loaded = mutableSetOf<Int>()

    @Synchronized
    fun prepare(context: Context) {
        val soundPool = pool ?: createPool().also { pool = it }
        TempoSoundCue.values().forEach { cue ->
            if (cue !in samples) samples[cue] = loadSample(context, soundPool, cue)
        }
    }

    @Synchronized
    fun play(context: Context, cue: TempoSoundCue) {
        val soundPool = pool ?: createPool().also { pool = it }
        val sampleId = samples[cue] ?: loadSample(context, soundPool, cue).also { samples[cue] = it }
        if (sampleId in loaded) soundPool.play(sampleId, 0.96f, 0.96f, 1, 0, 1f)
    }

    private fun createPool(): SoundPool {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        return SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attributes).build().also { soundPool ->
            soundPool.setOnLoadCompleteListener { _, sampleId, status ->
                synchronized(this) { if (status == 0) loaded.add(sampleId) }
            }
        }
    }

    private fun loadSample(context: Context, soundPool: SoundPool, cue: TempoSoundCue): Int {
        val file = File(context.cacheDir, "tempo_sound_${cue.name.lowercase()}.wav")
        if (!file.exists() || file.length() < 44) FileOutputStream(file).use { it.write(createWave(cue)) }
        return soundPool.load(file.absolutePath, 1)
    }

    private fun createWave(cue: TempoSoundCue): ByteArray {
        val duration = when (cue) {
            TempoSoundCue.CLICK -> 0.075
            TempoSoundCue.NAVIGATION -> 0.145
            TempoSoundCue.WATER_DROP -> 0.245
            TempoSoundCue.SUCCESS -> 0.28
            TempoSoundCue.FOCUS -> 0.20
            TempoSoundCue.BACK -> 0.105
        }
        val count = (SAMPLE_RATE * duration).toInt()
        val pcm = ByteArrayOutputStream(count * 2)
        for (index in 0 until count) {
            val t = index.toDouble() / SAMPLE_RATE
            val progress = t / duration
            val envelope = when (cue) {
                TempoSoundCue.WATER_DROP -> exp(-5.2 * progress) * (1.0 - progress).coerceAtLeast(0.0)
                TempoSoundCue.SUCCESS -> exp(-4.0 * progress)
                TempoSoundCue.NAVIGATION -> sin(PI * progress).coerceAtLeast(0.0) * exp(-1.0 * progress)
                else -> exp(-7.0 * progress)
            }
            val wave = when (cue) {
                TempoSoundCue.CLICK -> sin(2.0 * PI * (910.0 - 240.0 * progress) * t)
                TempoSoundCue.NAVIGATION -> {
                    val frequency = 440.0 + 430.0 * progress
                    0.72 * sin(2.0 * PI * frequency * t) + 0.18 * sin(2.0 * PI * frequency * 2.0 * t)
                }
                TempoSoundCue.WATER_DROP -> {
                    val frequency = 1120.0 * exp(-2.0 * progress) + 360.0
                    0.78 * sin(2.0 * PI * frequency * t) + 0.22 * sin(2.0 * PI * frequency * 2.03 * t)
                }
                TempoSoundCue.SUCCESS -> 0.52 * sin(2.0 * PI * 660.0 * t) + 0.48 * sin(2.0 * PI * 880.0 * t)
                TempoSoundCue.FOCUS -> 0.68 * sin(2.0 * PI * 523.25 * t) + 0.24 * sin(2.0 * PI * 784.0 * t)
                TempoSoundCue.BACK -> sin(2.0 * PI * (620.0 - 170.0 * progress) * t)
            }
            val sample = (wave * envelope * 0.92).coerceIn(-1.0, 1.0).times(Short.MAX_VALUE).toInt()
            pcm.write(sample and 0xFF)
            pcm.write((sample shr 8) and 0xFF)
        }
        val audio = pcm.toByteArray()
        val output = ByteArrayOutputStream(audio.size + 44)
        output.write("RIFF".toByteArray(Charsets.US_ASCII))
        writeLe32(output, audio.size + 36)
        output.write("WAVE".toByteArray(Charsets.US_ASCII))
        output.write("fmt ".toByteArray(Charsets.US_ASCII))
        writeLe32(output, 16)
        writeLe16(output, 1)
        writeLe16(output, 1)
        writeLe32(output, SAMPLE_RATE)
        writeLe32(output, SAMPLE_RATE * 2)
        writeLe16(output, 2)
        writeLe16(output, 16)
        output.write("data".toByteArray(Charsets.US_ASCII))
        writeLe32(output, audio.size)
        output.write(audio)
        return output.toByteArray()
    }

    private fun writeLe16(output: ByteArrayOutputStream, value: Int) {
        output.write(value and 0xFF)
        output.write((value shr 8) and 0xFF)
    }

    private fun writeLe32(output: ByteArrayOutputStream, value: Int) {
        output.write(value and 0xFF)
        output.write((value shr 8) and 0xFF)
        output.write((value shr 16) and 0xFF)
        output.write((value shr 24) and 0xFF)
    }
}

@Composable
fun rememberTempoFeedback(): Pair<TempoFeedback, View> {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context.applicationContext) { TempoFeedback(context) } to view
}
