package com.arrowlock.game.core

import kotlin.math.max
import kotlin.math.min

/** Level numbering, tiers, sizes and arrow counts. Mirrors the JS engine exactly. */
object Difficulty {
    const val TOTAL_LEVELS = 1500

    fun levelSeed(n: Int): Int = (n * 2654435761L.toInt()) xor 0x5bd1e995

    fun tierOf(n: Int): Tier = when {
        n <= 15 -> Tier.EASY
        n <= 750 -> Tier.HARD
        else -> Tier.EXPERT
    }

    /** Exact arrow count, never decreasing: 3,4,5,6,8 then round(20 + 90 * f^0.9). */
    fun arrowCount(n: Int): Int {
        if (n <= 5) return intArrayOf(3, 4, 5, 6, 8)[n - 1]
        val f = (n - 6).toDouble() / (TOTAL_LEVELS - 6)
        return roundHalfUp(20 + 90 * StrictMath.pow(f, 0.9))
    }

    /** Board size. Consumes exactly one PRNG value for picture levels (none for the tutorial). */
    fun boardSize(n: Int, r: Mulberry32): Pair<Int, Int> {
        if (n <= 5) {
            val s = arrayOf(3 to 4, 4 to 4, 4 to 5, 5 to 5, 5 to 6)
            return s[n - 1]
        }
        val w0: Int; val w1: Int; val h0: Int; val h1: Int; val t: Double
        when {
            n <= 15 -> { w0 = 9; w1 = 11; h0 = 12; h1 = 14; t = (n - 6).toDouble() / 9 }
            n <= 750 -> { w0 = 12; w1 = 17; h0 = 16; h1 = 23; t = (n - 16).toDouble() / 734 }
            else -> { w0 = 17; w1 = 20; h0 = 24; h1 = 28; t = (n - 751).toDouble() / 749 }
        }
        var w = roundHalfUp(w0 + (w1 - w0) * t)
        var h = roundHalfUp(h0 + (h1 - h0) * t)
        val v = r.int(3) - 1
        w += v; h += v
        if (n % 10 == 0) { w += 1; h += 1 }
        w = max(w0 - 1, min(20, w))
        h = max(h0 - 1, min(28, h))
        return w to h
    }

    fun targetDepth(n: Int): Double = when {
        n <= 5 -> 2.0
        n <= 15 -> 6 + 3 * (n - 6).toDouble() / 9
        n <= 750 -> 10 + 8 * (n - 16).toDouble() / 734
        else -> 17 + 9 * (n - 751).toDouble() / 749
    }

    /** 32-bit FNV-1a over UTF-16 code units (same as the JS charCodeAt loop). */
    fun fnv1a(s: String): Int {
        var h = 0x811c9dc5.toInt()
        for (ch in s) {
            h = h xor ch.code
            h *= 0x01000193
        }
        return h
    }

    /** Daily challenge: hash "YYYY-MM-DD" and pick an Expert level 751..1500. */
    fun dailyLevel(date: String): Int = 751 + ((fnv1a(date).toLong() and 0xFFFFFFFFL) % 750).toInt()
}
