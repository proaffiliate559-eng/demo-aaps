package com.arrowdrift.game.audio

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Small offline synthesizer that renders the game's sound effects from scratch, so the
 * app ships with fully original audio and zero audio assets. Every effect is rendered
 * once at startup into a 16-bit mono WAV and played through SoundPool for low latency.
 */
object Synth {
    const val RATE = 44100
    private const val TAU = 2 * PI

    private fun buffer(seconds: Double) = DoubleArray((seconds * RATE).toInt())

    private fun env(t: Double, attack: Double, decay: Double): Double =
        if (t < attack) t / attack else exp(-(t - attack) / decay)

    /** Bell-like partial stack. */
    private fun bell(out: DoubleArray, start: Double, freq: Double, amp: Double, decay: Double) {
        val s0 = (start * RATE).toInt()
        for (i in s0 until out.size) {
            val t = (i - s0).toDouble() / RATE
            val e = env(t, 0.004, decay)
            if (e < 1e-4) break
            out[i] += amp * e * (
                sin(TAU * freq * t) +
                    0.35 * sin(TAU * freq * 2.0 * t) * exp(-t / (decay * 0.5)) +
                    0.18 * sin(TAU * freq * 3.01 * t) * exp(-t / (decay * 0.3))
                )
        }
    }

    fun tap(): DoubleArray {
        val out = buffer(0.06)
        val rnd = Random(1)
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            val body = sin(TAU * 1250 * t) * exp(-t / 0.010) + 0.4 * sin(TAU * 2500 * t) * exp(-t / 0.006)
            val click = if (t < 0.002) (rnd.nextDouble() * 2 - 1) * (1 - t / 0.002) * 0.5 else 0.0
            out[i] = body * 0.7 + click
        }
        return out
    }

    fun uiClick(): DoubleArray {
        val out = buffer(0.05)
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            out[i] = sin(TAU * 1800 * t) * exp(-t / 0.007) * 0.6 + sin(TAU * 900 * t) * exp(-t / 0.012) * 0.3
        }
        return out
    }

    /** Rising "bubble pop" with an airy swoosh tail: an arrow gliding away. */
    fun remove(): DoubleArray {
        val out = buffer(0.32)
        val rnd = Random(7)
        var phase = 0.0
        var lp = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            val f = 520 + 1100 * (1 - exp(-t / 0.05))
            phase += TAU * f / RATE
            val pop = sin(phase) * env(t, 0.003, 0.055)
            // Low-passed noise swoosh.
            val n = rnd.nextDouble() * 2 - 1
            lp += (n - lp) * 0.08
            val swoosh = lp * (if (t < 0.06) t / 0.06 else exp(-(t - 0.06) / 0.07)) * 2.2
            out[i] = pop * 0.75 + swoosh * 0.45
        }
        return out
    }

    /** Soft low "bonk" with a short buzz: a blocked arrow. */
    fun mistake(): DoubleArray {
        val out = buffer(0.36)
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            val thump = sin(TAU * (110 - 40 * t) * t) * exp(-t / 0.07)
            val tri1 = triangle(196.0 * t) * exp(-t / 0.09)
            val tri2 = triangle(185.0 * t) * exp(-t / 0.09)
            out[i] = tanh((thump * 0.9 + (tri1 + tri2) * 0.35) * 1.4) * 0.8
        }
        return out
    }

    fun hint(): DoubleArray {
        val out = buffer(0.9)
        bell(out, 0.00, 1318.5, 0.35, 0.18)
        bell(out, 0.07, 1661.2, 0.30, 0.20)
        bell(out, 0.14, 1975.5, 0.28, 0.28)
        bell(out, 0.21, 2637.0, 0.18, 0.30)
        return reverb(out)
    }

    fun levelComplete(): DoubleArray {
        val out = buffer(2.2)
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
        notes.forEachIndexed { i, f -> bell(out, i * 0.11, f, 0.32, 0.25) }
        // Final shimmering chord.
        for (f in doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.5)) bell(out, 0.48, f, 0.16, 0.6)
        return reverb(out)
    }

    fun gameOver(): DoubleArray {
        val out = buffer(1.3)
        bell(out, 0.0, 392.0, 0.35, 0.22)
        bell(out, 0.18, 329.6, 0.35, 0.24)
        bell(out, 0.36, 261.6, 0.40, 0.45)
        return reverb(out)
    }

    fun star(): DoubleArray {
        val out = buffer(0.6)
        bell(out, 0.0, 1568.0, 0.4, 0.15)
        bell(out, 0.05, 2093.0, 0.3, 0.2)
        return reverb(out)
    }

    /**
     * Calm 16-second background loop: a slow four-chord pad with soft pentatonic plucks.
     * Notes near the end are faded so the loop joins without a click.
     */
    fun music(): DoubleArray {
        val bars = 4
        val barLen = 4.0
        val out = buffer(bars * barLen)
        val chords = arrayOf(
            doubleArrayOf(261.63, 329.63, 392.0), doubleArrayOf(220.0, 261.63, 329.63),
            doubleArrayOf(174.61, 220.0, 261.63), doubleArrayOf(196.0, 246.94, 293.66),
        )
        val scale = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5)
        val rnd = Random(42)
        for (b in 0 until bars) {
            val s0 = (b * barLen * RATE).toInt()
            for (f in chords[b]) for (k in 0 until (barLen * RATE).toInt()) {
                val i = s0 + k
                if (i >= out.size) break
                val t = k.toDouble() / RATE
                val env = minOf(1.0, t / 0.8) * minOf(1.0, (barLen - t) / 0.9)
                out[i] += env * 0.05 * (sin(TAU * f * t) + 0.6 * sin(TAU * f / 2 * t))
            }
            for (step in 0 until 16 step 2) {
                if (rnd.nextDouble() > 0.6) continue
                val start = b * barLen + step * 0.25
                if (start > bars * barLen - 1.0) continue
                bell(out, start, scale[rnd.nextInt(scale.size)], 0.05, 0.6)
            }
        }
        return out
    }

    private fun triangle(cycles: Double): Double {
        val p = cycles - kotlin.math.floor(cycles)
        return 4 * abs(p - 0.5) - 1
    }

    /** Light multi-tap feedback delay for a sense of space. */
    private fun reverb(dry: DoubleArray): DoubleArray {
        val out = dry.copyOf()
        val taps = intArrayOf(1557, 2617, 3491, 4409)
        for ((k, d) in taps.withIndex()) {
            val g = 0.22 / (k + 1)
            for (i in d until out.size) out[i] += out[i - d] * g
        }
        return out
    }

    fun toWav(samples: DoubleArray): ByteArray {
        var peak = 1e-9
        for (s in samples) peak = maxOf(peak, abs(s))
        val gain = 0.85 / peak
        // Short fade-out to avoid clicks at the very end.
        val fade = minOf(samples.size, RATE / 200)
        val pcm = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEachIndexed { i, s ->
            val f = if (i >= samples.size - fade) (samples.size - i).toDouble() / fade else 1.0
            pcm.putShort((s * gain * f * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort())
        }
        val data = pcm.array()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + data.size); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1)
            putInt(RATE); putInt(RATE * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(data.size)
        }
        return ByteArrayOutputStream().apply { write(header.array()); write(data) }.toByteArray()
    }
}
