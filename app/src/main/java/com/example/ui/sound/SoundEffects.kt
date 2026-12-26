package com.example.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pleasant, zero-asset synthesized UI feedback tones rendered via AudioTrack
 * on USAGE_MEDIA so feedback remains audible even when the notification ringer
 * stream is muted or on vibrate.
 */
object SoundEffects {
    private const val SAMPLE_RATE = 44_100
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "nova-sound-fx").apply { isDaemon = true }
    }

    private fun shouldPlay(context: Context): Boolean {
        val appCtx = context.applicationContext
        val enabled = appCtx
            .getSharedPreferences("nova_builder_preferences", Context.MODE_PRIVATE)
            .getBoolean("sound_effects_enabled", true)
        if (!enabled) return false
        val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val mediaVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 1
        return mediaVolume > 0
    }

    private fun renderTone(
        startFreqHz: Double,
        endFreqHz: Double = startFreqHz,
        durationMs: Int,
        amplitude: Double = 0.28,
        harmonicMix: Double = 0.14,
        decayRate: Double = 5.0
    ): ShortArray {
        val count = ((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        val attackSamples = (SAMPLE_RATE * 0.006).toInt().coerceAtLeast(1)
        val releaseSamples = (SAMPLE_RATE * 0.018).toInt().coerceAtLeast(1)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreqHz + (endFreqHz - startFreqHz) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val fundamental = sin(phase)
            val harmonic = sin(phase * 2.0) * harmonicMix
            val envAttack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val envRelease = if (i >= count - releaseSamples) {
                ((count - i).toDouble() / releaseSamples).coerceAtLeast(0.0)
            } else {
                1.0
            }
            val envDecay = exp(-decayRate * t)
            val sample = (fundamental + harmonic) * amplitude * envAttack * envRelease * envDecay
            out[i] = (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playSequence(context: Context, samples: ShortArray) {
        if (!shouldPlay(context) || samples.isEmpty()) return
        executor.execute {
            var track: AudioTrack? = null
            runCatching {
                val byteSize = samples.size * 2
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(byteSize.coerceAtLeast(2048))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                val t = track ?: return@runCatching
                t.write(samples, 0, samples.size)
                t.play()
                val waitMs = ((samples.size * 1000L) / SAMPLE_RATE) + 45L
                Thread.sleep(waitMs)
            }
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }

    private fun concat(vararg parts: ShortArray): ShortArray {
        val total = parts.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (p in parts) {
            System.arraycopy(p, 0, result, offset, p.size)
            offset += p.size
        }
        return result
    }

    private fun silence(durationMs: Int): ShortArray =
        ShortArray(((SAMPLE_RATE * durationMs) / 1000).coerceAtLeast(0))

    fun click(context: Context) {
        val tap = renderTone(
            startFreqHz = 900.0,
            endFreqHz = 620.0,
            durationMs = 42,
            amplitude = 0.22,
            harmonicMix = 0.10,
            decayRate = 8.0
        )
        playSequence(context, tap)
    }

    fun success(context: Context) {
        val note1 = renderTone(1046.5, 1046.5, durationMs = 78, amplitude = 0.24, harmonicMix = 0.16, decayRate = 4.2)
        val note2 = renderTone(1318.5, 1318.5, durationMs = 140, amplitude = 0.26, harmonicMix = 0.14, decayRate = 3.8)
        playSequence(context, concat(note1, silence(18), note2))
    }

    fun warning(context: Context) {
        val note1 = renderTone(340.0, 300.0, durationMs = 90, amplitude = 0.24, harmonicMix = 0.08, decayRate = 4.5)
        val note2 = renderTone(260.0, 220.0, durationMs = 120, amplitude = 0.22, harmonicMix = 0.08, decayRate = 4.0)
        playSequence(context, concat(note1, silence(28), note2))
    }

    fun launch(context: Context) {
        val n1 = renderTone(523.25, 523.25, durationMs = 95, amplitude = 0.20, harmonicMix = 0.15, decayRate = 3.2)
        val n2 = renderTone(659.25, 659.25, durationMs = 105, amplitude = 0.22, harmonicMix = 0.15, decayRate = 3.0)
        val n3 = renderTone(783.99, 783.99, durationMs = 220, amplitude = 0.24, harmonicMix = 0.18, decayRate = 3.6)
        playSequence(context, concat(n1, silence(14), n2, silence(14), n3))
    }
}
