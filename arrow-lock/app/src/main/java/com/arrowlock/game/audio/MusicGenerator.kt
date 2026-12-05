package com.arrowlock.game.audio

/** The music itself, kept free of Android classes so it can be unit tested. */
class MusicGenerator(private val rate: Int) {
    private val chords = arrayOf(
        doubleArrayOf(130.81, 164.81, 196.0), // C
        doubleArrayOf(110.0, 130.81, 164.81), // Am
        doubleArrayOf(87.31, 110.0, 130.81), // F
        doubleArrayOf(98.0, 123.47, 146.83), // G
    )
    private val penta = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5, 1174.66)
    private var sample = 0L
    private var lp = 0.0
    private var seed = 99L
    private val plucks = ArrayList<DoubleArray>() // [freq, startSample]
    var fadeOut = false
    private var fadeOutGain = 1.0

    private fun rand(): Double {
        seed = (seed * 16807) % 2147483647
        return seed / 2147483647.0
    }

    private fun padAt(bar: Long, tInBar: Double): Double {
        if (bar < 0 || tInBar > 4.4) return 0.0
        val env = if (tInBar < 1.2) tInBar / 1.2 else 1 - (tInBar - 1.2) / 3.2
        val ch = chords[(bar % 4).toInt()]
        var s = 0.0
        val t = sample.toDouble() / rate
        for (i in ch.indices) {
            val f = ch[i] * (1 + (i - 1) * 0.0023)
            val p = (f * t) % 1.0
            s += (1 - 4 * kotlin.math.abs(p - 0.5)) * 0.035
            s += kotlin.math.sin(2 * Math.PI * f * 2 * t) * 0.02
        }
        return s * env.coerceAtLeast(0.0)
    }

    fun render(out: ShortArray) {
        val barLen = rate * 4L
        val pluckLen = rate / 2L
        val cutoff = 1 - kotlin.math.exp(-2 * Math.PI * 1400.0 / rate)
        for (i in out.indices) {
            if (sample % pluckLen == 0L && rand() < 0.55) {
                plucks.add(doubleArrayOf(penta[(rand() * penta.size).toInt().coerceAtMost(penta.size - 1)], sample.toDouble()))
            }
            val bar = sample / barLen
            val tInBar = (sample % barLen).toDouble() / rate
            var s = padAt(bar, tInBar) + padAt(bar - 1, tInBar + 4)
            val t = sample.toDouble() / rate
            val it = plucks.iterator()
            while (it.hasNext()) {
                val p = it.next()
                val age = (sample - p[1]) / rate
                if (age > 1.6) { it.remove(); continue }
                val env = if (age < 0.01) age / 0.01 else kotlin.math.exp(-4.3 * (age - 0.01))
                s += kotlin.math.sin(2 * Math.PI * p[0] * t) * 0.05 * env
            }
            lp += (s - lp) * cutoff
            val fadeIn = (t / 4.0).coerceAtMost(1.0)
            if (fadeOut) fadeOutGain = (fadeOutGain - 1.0 / (rate * 0.15)).coerceAtLeast(0.0)
            val v = lp * 0.9 * fadeIn * fadeOutGain
            out[i] = (v.coerceIn(-1.0, 1.0) * 32000).toInt().toShort()
            sample++
        }
    }
}
