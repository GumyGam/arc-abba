package com.gumygam.arcabba.feedback

import java.util.concurrent.TimeUnit
import android.media.AudioManager
import android.content.Context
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

enum class Cue { TAP, PAINT, WRONG, CORRECT, SOLVED, UNLOCK, COIN, POP, WHOOSH, JUMP, SPLASH, DICE, TICK, BIG_WIN, HURT, CATCH, CRASH }

/**
 * Tiny synthesised sound effects (no audio assets) plus haptics.
 * Tones are rendered once and played on a single background thread.
 */
class Feedback {
    var soundOn = true
    var hapticsOn = true

    private val rate = 44_100
    private val exec = Executors.newScheduledThreadPool(2)
    private val clips: Map<Cue, ShortArray> by lazy {
        mapOf(
            Cue.TAP to tone(listOf(880.0), 0.035, 0.18),
            Cue.PAINT to tone(listOf(1320.0), 0.02, 0.08),
            Cue.WRONG to tone(listOf(220.0, 185.0), 0.12, 0.30),
            Cue.CORRECT to tone(listOf(660.0, 990.0), 0.08, 0.28),
            Cue.SOLVED to tone(listOf(523.25, 659.25, 783.99, 1046.5), 0.09, 0.30),
            Cue.UNLOCK to tone(listOf(392.0, 587.33, 880.0), 0.07, 0.25),
            Cue.COIN to tone(listOf(1318.5, 1760.0), 0.045, 0.16),
            Cue.POP to sweep(520.0, 1100.0, 0.07, 0.22),
            Cue.WHOOSH to noise(0.22, 0.16, 0.25),
            Cue.JUMP to sweep(330.0, 760.0, 0.11, 0.2),
            Cue.SPLASH to noise(0.3, 0.2, 0.08),
            Cue.DICE to noise(0.16, 0.24, 0.6),
            Cue.TICK to tone(listOf(1568.0), 0.018, 0.14),
            Cue.BIG_WIN to tone(listOf(523.25, 659.25, 783.99, 1046.5, 1318.5, 1568.0, 2093.0), 0.085, 0.3),
            Cue.HURT to sweep(300.0, 90.0, 0.2, 0.3),
            Cue.CATCH to tone(listOf(783.99, 1174.66, 1568.0), 0.05, 0.22),
            Cue.CRASH to noise(0.28, 0.3, 0.35),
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

    /** A sliding pitch: rising for jumps and pops, falling for hurts. */
    private fun sweep(from: Double, to: Double, sec: Double, volume: Double): ShortArray {
        val n = (sec * rate).toInt()
        var phase = 0.0
        return ShortArray(n) { i ->
            val k = i.toDouble() / n
            phase += 2 * PI * (from + (to - from) * k) / rate
            val env = minOf(1.0, i / 150.0) * (1.0 - k)
            ((sin(phase) + 0.25 * sin(3 * phase)) * env * volume * Short.MAX_VALUE / 1.25).toInt().toShort()
        }
    }

    /** Filtered noise for dice, splashes and whooshes. [bright] 0..1 is how much high end is kept. */
    private fun noise(sec: Double, volume: Double, bright: Double): ShortArray {
        val n = (sec * rate).toInt()
        val rnd = java.util.Random(42)
        var low = 0.0
        return ShortArray(n) { i ->
            val k = i.toDouble() / n
            low += (rnd.nextDouble() * 2 - 1 - low) * (0.04 + bright * 0.5)
            val env = minOf(1.0, i / 120.0) * (1.0 - k) * (1.0 - k)
            (low * env * volume * 2.2 * Short.MAX_VALUE).toInt().coerceIn(-32000, 32000).toShort()
        }
    }

    /** One pentatonic note per ARC colour (C major pentatonic over two octaves): painting makes little melodies. */
    private val notes: List<ShortArray> by lazy {
        listOf(261.63, 293.66, 329.63, 392.0, 440.0, 523.25, 587.33, 659.25, 783.99, 880.0).map { f ->
            val n = (0.2 * rate).toInt()
            ShortArray(n) { i ->
                val t = i.toDouble() / rate
                val env = minOf(1.0, i / 220.0) * exp(-5.0 * t / 0.2)
                ((sin(2 * PI * f * t) + 0.25 * sin(4 * PI * f * t)) * env * 0.2 * Short.MAX_VALUE / 1.25).toInt().toShort()
            }
        }
    }

    val music = Music()

    /** Start the looping beat for a Beat Hop level (silent when sound is off or the phone is on silent). */
    fun startMusic(bpm: Int, seed: Int, view: View?) {
        val am = view?.context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (!soundOn || (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL)) return
        music.start(bpm, seed)
    }

    fun stopMusic() = music.stop()

    fun play(cue: Cue, view: View?) {
        if (hapticsOn && view != null) haptic(cue, view)
        clips[cue]?.let { sound(it, view) }
    }

    /** Paint feedback: a light tick plus the colour's note. */
    fun note(colour: Int, view: View?) {
        if (hapticsOn && view != null) haptic(Cue.PAINT, view)
        sound(notes[colour.coerceIn(0, 9)], view)
    }

    private fun sound(pcm: ShortArray, view: View?) {
        if (!soundOn) return
        // Stay quiet when the phone is on silent or vibrate.
        val am = view?.context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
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
                // Release later without blocking the next sound, so fast strokes overlap like a melody.
                exec.schedule({ runCatching { track.release() } }, pcm.size * 1000L / rate + 60, TimeUnit.MILLISECONDS)
            }
        }
    }

    private fun haptic(cue: Cue, view: View) {
        val c = when (cue) {
            Cue.TAP, Cue.COIN, Cue.POP, Cue.JUMP, Cue.DICE -> HapticFeedbackConstants.KEYBOARD_TAP
            Cue.PAINT, Cue.TICK, Cue.WHOOSH, Cue.SPLASH -> HapticFeedbackConstants.CLOCK_TICK
            Cue.WRONG, Cue.HURT, Cue.CRASH -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            Cue.CORRECT, Cue.SOLVED, Cue.UNLOCK, Cue.BIG_WIN, Cue.CATCH ->
                if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(c)
    }
}
