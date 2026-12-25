package com.example.ui.sound

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Lightweight, low-volume UI feedback tones. Uses system-generated tones,
 * so no media assets or network access are required.
 */
object SoundEffects {
    @Volatile private var toneGenerator: ToneGenerator? = null

    private fun play(context: Context, tone: Int, durationMs: Int, volume: Int = 28) {
        val enabled = context.applicationContext
            .getSharedPreferences("nova_builder_preferences", Context.MODE_PRIVATE)
            .getBoolean("sound_effects_enabled", true)
        if (!enabled) return

        runCatching {
            val generator = synchronized(this) {
                toneGenerator ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
                    .also { toneGenerator = it }
            }
            generator.startTone(tone, durationMs)
        }
    }

    fun click(context: Context) = play(context, ToneGenerator.TONE_PROP_BEEP, 45, 22)
    fun success(context: Context) = play(context, ToneGenerator.TONE_PROP_ACK, 150, 28)
    fun warning(context: Context) = play(context, ToneGenerator.TONE_PROP_NACK, 180, 24)
    fun launch(context: Context) = play(context, ToneGenerator.TONE_PROP_ACK, 220, 24)
}
