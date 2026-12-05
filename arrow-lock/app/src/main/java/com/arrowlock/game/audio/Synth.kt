package com.arrowlock.game.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Tiny offline synthesizer. Every game sound is generated in code here: no audio files.
 * Output is mono 16-bit PCM at [RATE].
 */
object Synth {
    const val RATE = 44100

    enum class Wave { SINE, TRIANGLE, SQUARE }

    class Buffer(seconds: Double) {
        val data = FloatArray((seconds * RATE).toInt())
    }

    private fun waveAt(w: Wave, phase: Double): Double {
        val p = phase - kotlin.math.floor(phase)
        return when (w) {
            Wave.SINE -> sin(2 * PI * p)
            Wave.TRIANGLE -> 1 - 4 * abs(p - 0.5)
            Wave.SQUARE -> if (p < 0.5) 1.0 else -1.0
        }
    }

    /** Envelope: linear attack, then exponential decay reaching -60 dB at `dur`. */
    private fun env(t: Double, attack: Double, dur: Double): Double {
        if (t < attack) return t / attack
        val k = ln(1000.0) / (dur - attack).coerceAtLeast(0.001)
        return exp(-k * (t - attack))
    }

    fun osc(
        buf: Buffer, wave: Wave, f0: Double, start: Double, dur: Double, peak: Double,
        attack: Double = 0.005, f1: Double = f0,
    ) {
        val s0 = (start * RATE).toInt()
        val n = (dur * RATE).toInt()
        var phase = 0.0
        for (i in 0 until n) {
            val idx = s0 + i
            if (idx >= buf.data.size) break
            val t = i.toDouble() / RATE
            val f = if (f1 == f0) f0 else f0 * (f1 / f0).pow(t / dur)
            phase += f / RATE
            buf.data[idx] += (waveAt(wave, phase) * env(t, attack, dur) * peak).toFloat()
        }
    }

    /** A soft bell: fundamental plus two inharmonic partials. */
    fun bell(buf: Buffer, f: Double, start: Double, dur: Double, peak: Double) {
        osc(buf, Wave.SINE, f, start, dur, peak, 0.004)
        osc(buf, Wave.SINE, f * 2.76, start, dur * 0.45, peak * 0.25, 0.003)
        osc(buf, Wave.SINE, f * 5.4, start, dur * 0.2, peak * 0.08, 0.002)
    }

    /** RBJ biquad filter. */
    class Biquad(private val bandpass: Boolean) {
        private var b0 = 0.0; private var b1 = 0.0; private var b2 = 0.0; private var a1 = 0.0; private var a2 = 0.0
        private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0

        fun set(freq: Double, q: Double) {
            val w0 = 2 * PI * freq.coerceIn(20.0, RATE * 0.45) / RATE
            val alpha = sin(w0) / (2 * q)
            val cw = cos(w0)
            val a0: Double
            if (bandpass) {
                b0 = alpha; b1 = 0.0; b2 = -alpha
            } else {
                b0 = (1 - cw) / 2; b1 = 1 - cw; b2 = (1 - cw) / 2
            }
            a0 = 1 + alpha
            a1 = -2 * cw
            a2 = 1 - alpha
            b0 /= a0; b1 /= a0; b2 /= a0; a1 /= a0; a2 /= a0
        }

        fun process(x: Double): Double {
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            return y
        }
    }

    private var noiseSeed = 12345L
    private fun noiseSample(): Double {
        noiseSeed = (noiseSeed * 1103515245 + 12345) and 0x7fffffff
        return noiseSeed / 1073741823.5 - 1
    }

    fun noise(
        buf: Buffer, start: Double, dur: Double, peak: Double, bandpass: Boolean,
        f0: Double, f1: Double = f0, q: Double = 1.0,
    ) {
        val flt = Biquad(bandpass)
        val s0 = (start * RATE).toInt()
        val n = (dur * RATE).toInt()
        for (i in 0 until n) {
            val idx = s0 + i
            if (idx >= buf.data.size) break
            val t = i.toDouble() / RATE
            if (i % 32 == 0) flt.set(f0 * (f1 / f0).pow(t / dur), q)
            buf.data[idx] += (flt.process(noiseSample()) * env(t, 0.01, dur) * peak).toFloat()
        }
    }

    fun toPcm(buf: Buffer, gain: Double = 1.0): ShortArray {
        val out = ShortArray(buf.data.size)
        // short fade at both ends avoids clicks
        val fade = 64
        for (i in buf.data.indices) {
            var v = tanh(buf.data[i] * gain)
            if (i < fade) v *= i / fade.toDouble()
            if (i > buf.data.size - fade) v *= (buf.data.size - i) / fade.toDouble()
            out[i] = (v * 32000).toInt().toShort()
        }
        return out
    }

    // ---------------- the game's sounds ----------------

    fun tap(): ShortArray = Buffer(0.08).also { osc(it, Wave.SINE, 1300.0, 0.0, 0.04, 0.25, 0.002, 700.0) }.let(::toPcm)

    /** Rising whoosh; pitch climbs two semitones per combo step. */
    fun remove(combo: Int): ShortArray {
        val k = 2.0.pow(combo.coerceIn(0, 10) * 2 / 12.0)
        val b = Buffer(0.36)
        osc(b, Wave.TRIANGLE, 260 * k, 0.0, 0.26, 0.4, 0.01, 720 * k)
        osc(b, Wave.SINE, 520 * k, 0.02, 0.2, 0.16, 0.01, 1300 * k)
        noise(b, 0.0, 0.28, 0.5, true, 700 * k, 4200 * k, 1.2)
        return toPcm(b)
    }

    fun mistake(): ShortArray {
        val b = Buffer(0.4)
        osc(b, Wave.SINE, 120.0, 0.0, 0.3, 0.9, 0.004, 55.0)
        osc(b, Wave.SQUARE, 90.0, 0.0, 0.08, 0.1, 0.002, 60.0)
        noise(b, 0.0, 0.18, 0.6, false, 500.0, 120.0, 0.7)
        return toPcm(b)
    }

    fun hint(): ShortArray {
        val b = Buffer(0.8)
        listOf(1318.5, 1568.0, 1975.5, 2637.0).forEachIndexed { i, f -> bell(b, f, i * 0.07, 0.5, 0.22) }
        return toPcm(b)
    }

    fun star(i: Int): ShortArray {
        val b = Buffer(1.0)
        bell(b, listOf(880.0, 1108.7, 1318.5)[i.coerceIn(0, 2)], 0.0, 0.9, 0.36)
        return toPcm(b)
    }

    fun win(): ShortArray {
        val b = Buffer(2.3)
        listOf(523.25, 659.25, 783.99, 1046.5, 1318.5).forEachIndexed { i, f -> bell(b, f, i * 0.09, 0.8, 0.26) }
        for (f in listOf(523.25, 659.25, 783.99, 1046.5)) {
            osc(b, Wave.TRIANGLE, f, 0.5, 1.6, 0.11, 0.05)
            bell(b, f, 0.5, 1.6, 0.11)
        }
        return toPcm(b)
    }

    fun lose(): ShortArray {
        val b = Buffer(1.3)
        listOf(783.99, 659.25, 523.25, 440.0).forEachIndexed { i, f -> bell(b, f, i * 0.16, 0.7, 0.28) }
        return toPcm(b)
    }

    fun unlock(): ShortArray {
        val b = Buffer(1.1)
        osc(b, Wave.SQUARE, 2200.0, 0.0, 0.03, 0.1, 0.001)
        bell(b, 1046.5, 0.05, 0.6, 0.24)
        bell(b, 1568.0, 0.13, 0.9, 0.24)
        return toPcm(b)
    }
}
