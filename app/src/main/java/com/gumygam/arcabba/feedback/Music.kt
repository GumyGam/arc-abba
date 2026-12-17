package com.gumygam.arcabba.feedback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * A small synthesiser that writes an original four-bar loop (kick, hat, bass and a lead line) for a tempo and
 * seed, then loops it. No audio files: every tune is generated on the phone.
 */
class Music {
    private val exec = Executors.newSingleThreadExecutor()
    @Volatile private var track: AudioTrack? = null
    @Volatile private var wanted = 0

    fun start(bpm: Int, seed: Int) {
        val ticket = ++wanted
        exec.execute {
            runCatching {
                val pcm = render(bpm, seed)
                if (ticket != wanted) return@runCatching
                val t = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                t.write(pcm, 0, pcm.size)
                t.setLoopPoints(0, pcm.size, -1)
                release()
                if (ticket == wanted) { track = t; t.play() } else t.release()
            }
        }
    }

    /** Jump back to the first beat (a new attempt). */
    fun restart() {
        exec.execute { track?.let { runCatching { it.pause(); it.playbackHeadPosition = 0; it.play() } } }
    }

    fun stop() {
        wanted++
        exec.execute { release() }
    }

    private fun release() {
        track?.let { runCatching { it.pause(); it.flush(); it.release() } }
        track = null
    }

    companion object {
        const val RATE = 22_050
        private val SCALE = intArrayOf(0, 3, 5, 7, 10, 12, 15, 17) // minor pentatonic
        private val ROOTS = intArrayOf(0, -4, 3, -2) // i, VI, III, VII

        fun render(bpm: Int, seed: Int): ShortArray {
            val beat = 60.0 / bpm
            val n = (16 * beat * RATE).toInt()
            val out = DoubleArray(n)
            val rnd = Random(seed)
            val base = 110.0 * 2.0.pow((seed % 5 - 2) / 12.0)
            fun add(start: Double, len: Double, f: (t: Double) -> Double) {
                val s0 = (start * RATE).toInt()
                val m = (len * RATE).toInt()
                for (i in 0 until m) { val k = s0 + i; if (k in 0 until n) out[k] += f(i.toDouble() / RATE) }
            }
            val noise = Random(7)
            val pattern = IntArray(16) { rnd.nextInt(SCALE.size) }
            for (b in 0 until 16) {
                val t0 = b * beat
                val root = base * 2.0.pow(ROOTS[b / 4] / 12.0)
                // Kick on every beat.
                add(t0, 0.16) { t -> sin(2 * PI * (45.0 * t + 75.0 * (1 - exp(-t * 28)) / 28)) * exp(-t * 16) * 0.9 }
                // Hat on the off-beat, clap-ish noise on beats 2 and 4.
                add(t0 + beat / 2, 0.04) { t -> (noise.nextDouble() * 2 - 1) * exp(-t * 90) * 0.22 }
                if (b % 2 == 1) add(t0, 0.09) { t -> (noise.nextDouble() * 2 - 1) * exp(-t * 38) * 0.26 }
                // Bass: two eighth notes per beat.
                for (h in 0..1) add(t0 + h * beat / 2, beat / 2 * 0.9) { t ->
                    val p = 2 * PI * root * t
                    (sin(p) + 0.35 * sin(2 * p) + 0.15 * sin(3 * p)) * exp(-t * 7) * 0.34
                }
                // Lead: four sixteenths per beat, walking the scale.
                for (q in 0..3) {
                    val step = pattern[(b * 4 + q * (1 + b / 4)) % 16]
                    if ((q + b) % 4 == 3 && rnd.nextBoolean()) continue
                    val f = root * 4 * 2.0.pow(SCALE[step] / 12.0)
                    add(t0 + q * beat / 4, beat / 4 * 0.95) { t ->
                        val p = 2 * PI * f * t
                        (sin(p) + 0.3 * sin(3 * p) + 0.1 * sin(5 * p)) * exp(-t * 14) * 0.15
                    }
                }
            }
            return ShortArray(n) { i -> (kotlin.math.tanh(out[i] * 1.1) * 0.75 * Short.MAX_VALUE).toInt().toShort() }
        }
    }
}
