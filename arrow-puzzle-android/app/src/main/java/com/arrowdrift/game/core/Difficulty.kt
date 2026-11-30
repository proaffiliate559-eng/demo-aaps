package com.arrowdrift.game.core

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/** Tunable generation parameters for one level. */
data class LevelSpec(
    val number: Int,
    val width: Int,
    val height: Int,
    val minLen: Int,
    val maxLen: Int,
    /** Probability that a growing arrow keeps going straight instead of turning. */
    val straightness: Float,
    /** Fraction of playable cells that should be covered by arrows. */
    val density: Float,
    val shape: Shape,
    /** How many candidate boards to build; the one closest to the targets wins. */
    val candidates: Int,
    val targetDepth: Int,
    /** Smoothly rising arrow count so every level is a little heavier than the last. */
    val targetArrows: Int,
)

/**
 * Maps a level number (1..1500) to generation parameters. Boards grow from 3x4 to
 * 18x25, arrows get longer and the dependency chain deeper, so difficulty keeps
 * climbing. Every tenth level is a slightly bigger "challenge" board and the one after
 * it a breather, so progression comes in waves rather than as a wall.
 */
object Difficulty {
    const val MAX_W = 20
    const val MAX_H = 28

    private class Range(val a: Float, val b: Float) {
        fun at(t: Float) = a + (b - a) * t
    }

    private class Curve(
        val w: Range, val h: Range, val minLen: Range, val maxLen: Range,
        val straight: Range, val density: Range, val depth: Range,
        val candidates: Int, val shapes: List<Shape>,
    )

    // From level 6 the "danger" ramp starts: boards jump to 9x12 and keep growing.
    // Easy = tutorial (1-5) plus a short warm-up (6-15); from 16 the board is Hard, and Expert from 751.
    private val curves = mapOf(
        Tier.EASY to Curve(Range(9f, 11f), Range(12f, 14f), Range(3f, 4f), Range(7f, 10f), Range(0.6f, 0.55f), Range(0.9f, 0.94f), Range(6f, 9f), 5, Shape.PICTURE_SET),
        Tier.HARD to Curve(Range(12f, 17f), Range(16f, 23f), Range(4f, 5f), Range(11f, 19f), Range(0.5f, 0.42f), Range(0.94f, 1f), Range(10f, 18f), 6, Shape.PICTURE_SET),
        Tier.EXPERT to Curve(Range(17f, 20f), Range(23f, 28f), Range(5f, 6f), Range(18f, 28f), Range(0.42f, 0.38f), Range(0.98f, 1f), Range(17f, 26f), 7, Shape.PICTURE_SET),
    )

    const val TUTORIAL_LEVELS = 5

    /**
     * Picture sequence for levels after the tutorial: the picture set is shuffled once per
     * block, and a block never starts with the shape the previous block ended on, so every
     * shape comes round regularly and two neighbouring levels never share a shape.
     */
    private val pictureSequence: List<Shape> by lazy {
        val set = Shape.PICTURE_SET
        val out = ArrayList<Shape>(Level.TOTAL_LEVELS)
        var block = 0
        while (out.size < Level.TOTAL_LEVELS - TUTORIAL_LEVELS) {
            val perm = set.shuffled(Random(block * 7919L + 17))
            for (s in perm) {
                if (out.size >= Level.TOTAL_LEVELS - TUTORIAL_LEVELS) break
                val n = TUTORIAL_LEVELS + 1 + out.size
                val prev = out.lastOrNull()
                // Thin pictures on the biggest boards cannot hold enough arrows; swap in one that can.
                val pick = if (s != prev && fits(n, s)) s
                else (perm + set).firstOrNull { it != prev && fits(n, it) } ?: set.filter { it != prev }.maxBy { layout(n, it).cells }
                out += pick
            }
            block++
        }
        out
    }

    private class Layout(val w: Int, val h: Int, val cells: Double, val t: Float, val wave: Int, val curve: Curve)

    /** Board size and playable cell count for level [number] drawn as [shape]. */
    private fun layout(number: Int, shape: Shape): Layout {
        val tier = Tier.forLevel(number)
        val c = curves.getValue(tier)
        val first = if (tier == Tier.EASY) TUTORIAL_LEVELS + 1 else tier.firstLevel
        val t = (number - first).toFloat() / (tier.lastLevel - first)
        val wave = when (number % 10) { 0 -> 1; 1 -> -1; else -> 0 }
        val mix = Random(LevelGenerator.seedFor(number) xor 0x9E3779B9L)
        val w = (c.w.at(t) + wave * 0.6f + mix.nextFloat() * 0.8f - 0.4f).roundToInt().coerceIn(3, MAX_W)
        val h = (c.h.at(t) + wave * 0.8f + mix.nextFloat() - 0.5f).roundToInt().coerceIn(4, MAX_H)
        // Silhouettes drop cells, so enlarge the box (up to the max board) to keep the playable area.
        var bw = w
        var bh = h
        for (k in 0 until 6) {
            val on = shape.mask(bw, bh, Random(1)).count { it }
            if (on >= w * h * 0.92 || (bw >= MAX_W && bh >= MAX_H)) break
            bw = min(MAX_W, bw + 1)
            bh = min(MAX_H, bh + 1)
        }
        val density = min(1f, c.density.at(t))
        return Layout(bw, bh, shape.mask(bw, bh, Random(1)).count { it } * density.toDouble(), t, wave, c)
    }

    /** A board can hold the level's arrows if there are about three cells per arrow. */
    private fun fits(number: Int, shape: Shape) = layout(number, shape).cells >= arrowTarget(number) * 3.0

    /**
     * Exact number of arrows on every level. It never goes down from one level to the next:
     * 3-8 in the tutorial, 20 at level 6, rising steadily to 110 at level 1500.
     */
    fun arrowTarget(number: Int): Int {
        if (number <= TUTORIAL_LEVELS) return intArrayOf(3, 4, 5, 6, 8)[number - 1]
        val f = (number - TUTORIAL_LEVELS - 1).toDouble() / (Level.TOTAL_LEVELS - TUTORIAL_LEVELS - 1)
        return (20 + 90 * f.pow(0.9)).roundToInt()
    }

    fun pictureFor(number: Int): Shape = pictureSequence[number - TUTORIAL_LEVELS - 1]

    @Suppress("UNUSED_PARAMETER")
    fun specFor(number: Int, seed: Long): LevelSpec {
        require(number in 1..Level.TOTAL_LEVELS)
        if (number <= TUTORIAL_LEVELS) {
            // Tutorial ramp: tiny boards that teach "clear lane = free arrow".
            return LevelSpec(
                number, 3 + (number - 1) / 2, 4 + (number - 1) / 2, 2, 3 + number / 3, 0.8f,
                0.6f + number * 0.04f, Shape.RECT, candidates = 3, targetDepth = 1 + number / 2, targetArrows = arrowTarget(number),
            )
        }
        val shape = pictureFor(number)
        val lay = layout(number, shape)
        val c = lay.curve
        val t = lay.t
        // Arrow lengths follow from the exact arrow count: cells to fill / arrows wanted.
        val target = arrowTarget(number)
        val avgLen = max(2.2, lay.cells / target.toDouble())
        val minLen = max(2, floor(avgLen * 0.6).toInt())
        val maxLen = max(minLen + 1, ceil(avgLen * 1.5).toInt())
        return LevelSpec(
            number = number, width = lay.w, height = lay.h, minLen = minLen, maxLen = maxLen,
            straightness = c.straight.at(t), density = min(1f, c.density.at(t)), shape = shape,
            candidates = c.candidates,
            targetDepth = max(1, (c.depth.at(t) + lay.wave * 1.5f).roundToInt()),
            targetArrows = target,
        )
    }
}
