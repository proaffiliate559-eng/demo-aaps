package com.arrowlock.game.core

import kotlin.math.max
import kotlin.math.min

/** Level numbering, tiers, sizes and arrow counts. Mirrors the JS engine exactly. */
object Difficulty {
    const val TOTAL_LEVELS = 1500

    fun levelSeed(n: Int): Int = (n * 2654435761L.toInt()) xor 0x5bd1e995

    /** Easy = tutorial (1-5), Hard from level 6, Expert from 301. */
    fun tierOf(n: Int): Tier = when {
        n <= 5 -> Tier.EASY
        n <= 300 -> Tier.HARD
        else -> Tier.EXPERT
    }

    /** Every 5th level from 10 on is a Danger level: 30% more arrows and deeper chains. */
    fun isDanger(n: Int): Boolean = n >= 10 && n % 5 == 0

    /** Hints per level: 3 while learning (levels 1-5), then only 1. */
    fun hintsFor(n: Int): Int = if (n <= 5) 3 else 1

    /** Arrow count before the Danger bonus, never decreasing: 3,4,5,6,8 then round(28 + 92 * f^0.55). */
    fun baseCount(n: Int): Int {
        if (n <= 5) return intArrayOf(3, 4, 5, 6, 8)[n - 1]
        val f = (n - 6).toDouble() / (TOTAL_LEVELS - 6)
        return roundHalfUp(28 + 92 * StrictMath.pow(f, 0.55))
    }

    /** Exact arrow count of level n. */
    fun arrowCount(n: Int): Int {
        val b = baseCount(n)
        return if (isDanger(n)) min(150, roundHalfUp(b * 1.3)) else b
    }

    /** Board size. Consumes exactly one PRNG value for picture levels (none for the tutorial). */
    fun boardSize(n: Int, r: Mulberry32): Pair<Int, Int> {
        if (n <= 5) {
            val s = arrayOf(3 to 4, 4 to 4, 4 to 5, 5 to 5, 5 to 6)
            return s[n - 1]
        }
        // About 8 board cells per arrow, portrait 0.72 aspect.
        val area = arrowCount(n) * 8.0
        var w = roundHalfUp(StrictMath.sqrt(area * 0.72))
        var h = roundHalfUp(area / w)
        val v = r.int(3) - 1
        w += v; h += v
        w = max(8, min(28, w))
        h = max(11, min(38, h))
        return w to h
    }

    fun targetDepth(n: Int): Double {
        if (n <= 5) return 2.0
        val d = if (n <= 300) 10 + 12 * (n - 6).toDouble() / 294 else 22 + 16 * (n - 301).toDouble() / 1199
        return if (isDanger(n)) d + 5 else d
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
