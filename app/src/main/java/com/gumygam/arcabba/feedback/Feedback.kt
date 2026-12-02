package com.gumygam.arcabba.feedback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class Cue { TAP, PAINT, WRONG, CORRECT, SOLVED, UNLOCK }

/**
 * Tiny synthesised sound effects (no audio assets) plus haptics.
 * Tones are rendered once and played on a single background thread.
 */
class Feedback {
    var soundOn = true
    var hapticsOn = true

    private val rate = 44_100
    private val exec = Executors.newSingleThreadExecutor()
    private val clips: Map<Cue, ShortArray> by lazy {
        mapOf(
            Cue.TAP to tone(listOf(880.0), 0.035, 0.18),
            Cue.PAINT to tone(listOf(1320.0), 0.02, 0.08),
            Cue.WRONG to tone(listOf(220.0, 185.0), 0.12, 0.30),
            Cue.CORRECT to tone(listOf(660.0, 990.0), 0.08, 0.28),
            Cue.SOLVED to tone(listOf(523.25, 659.25, 783.99, 1046.5), 0.09, 0.30),
            Cue.UNLOCK to tone(listOf(392.0, 587.33, 880.0), 0.07, 0.25),
        )
    }

    private fun tone(freqs: List<Double>, noteSec: Double, volume: Double): ShortArray {
        val n = (noteSec * rate).toInt()
        val out = ShortArray(n * freqs.size)
        freqs.forEachIndexed { k, f ->
            for (i in 0 until n) {
                val t = i.toDouble() / rate
                val env = minOf(1.0, i / 200.0) * exp(-4.0 * t / noteSec)
                // Square-ish chiptune voice: fundamental + soft odd harmonics.
                val s = sin(2 * PI * f * t) + 0.3 * sin(6 * PI * f * t) + 0.12 * sin(10 * PI * f * t)
                out[k * n + i] = (s * env * volume * Short.MAX_VALUE / 1.42).toInt().toShort()
            }
        }
        return out
    }

    fun play(cue: Cue, view: View?) {
        if (hapticsOn && view != null) haptic(cue, view)
        if (!soundOn) return
        val pcm = clips[cue] ?: return
        exec.execute {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L / rate) + 30)
                track.release()
            }
        }
    }

    private fun haptic(cue: Cue, view: View) {
        val c = when (cue) {
            Cue.TAP -> HapticFeedbackConstants.KEYBOARD_TAP
            Cue.PAINT -> HapticFeedbackConstants.CLOCK_TICK
            Cue.WRONG -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            Cue.CORRECT, Cue.SOLVED, Cue.UNLOCK ->
                if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(c)
    }
}
