package com.arrowlock.game.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SynthTest {
    private fun peak(pcm: ShortArray) = pcm.maxOf { abs(it.toInt()) }

    @Test
    fun everySoundIsAudibleAndUnclipped() {
        val sounds = mapOf(
            "tap" to Synth.tap(), "remove" to Synth.remove(0), "mistake" to Synth.mistake(),
            "hint" to Synth.hint(), "star" to Synth.star(1), "win" to Synth.win(),
            "lose" to Synth.lose(), "unlock" to Synth.unlock(),
        )
        for ((name, pcm) in sounds) {
            assertTrue("$name is empty", pcm.isNotEmpty())
            assertTrue("$name is silent", peak(pcm) > 1000)
            assertTrue("$name clips", peak(pcm) <= 32000)
        }
    }

    @Test
    fun comboRaisesThePitch() {
        // Count zero crossings: a higher-pitched whoosh crosses zero more often.
        fun crossings(p: ShortArray) = (1 until p.size).count { (p[it - 1] < 0) != (p[it] < 0) }
        assertTrue(crossings(Synth.remove(6)) > crossings(Synth.remove(0)))
    }

    @Test
    fun musicFadesInAndKeepsPlaying() {
        val gen = MusicGenerator(22050)
        val first = ShortArray(2205)
        gen.render(first)
        val later = ShortArray(22050 * 6)
        gen.render(later)
        assertTrue(peak(first) < peak(later))
        assertTrue(peak(later) > 500)
        assertFalse(later.all { it.toInt() == 0 })
    }
}
