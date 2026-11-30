package com.arrowdrift.game.core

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
    private val curves = mapOf(
        Tier.EASY to Curve(Range(9f, 12f), Range(12f, 16f), Range(3f, 4f), Range(7f, 12f), Range(0.6f, 0.5f), Range(0.9f, 0.96f), Range(6f, 11f), 5, Shape.PICTURE_SET),
        Tier.NORMAL to Curve(Range(12f, 15f), Range(16f, 20f), Range(4f, 4f), Range(11f, 16f), Range(0.5f, 0.45f), Range(0.94f, 0.98f), Range(10f, 15f), 5, Shape.PICTURE_SET),
        Tier.HARD to Curve(Range(15f, 18f), Range(20f, 24f), Range(4f, 5f), Range(14f, 20f), Range(0.45f, 0.42f), Range(0.96f, 1f), Range(13f, 19f), 6, Shape.PICTURE_SET),
        Tier.EXPERT to Curve(Range(18f, 20f), Range(24f, 28f), Range(5f, 6f), Range(18f, 28f), Range(0.42f, 0.38f), Range(0.98f, 1f), Range(17f, 26f), 7, Shape.PICTURE_SET),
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
            val perm = set.shuffled(Random(block * 7919L + 17)).toMutableList()
            if (out.isNotEmpty() && perm[0] == out.last()) { val t = perm[0]; perm[0] = perm[1]; perm[1] = t }
            out += perm
            block++
        }
        out
    }

    fun pictureFor(number: Int): Shape = pictureSequence[number - TUTORIAL_LEVELS - 1]

    fun specFor(number: Int, seed: Long): LevelSpec {
        require(number in 1..Level.TOTAL_LEVELS)
        if (number <= TUTORIAL_LEVELS) {
            // Tutorial ramp: tiny boards that teach "clear lane = free arrow".
            return LevelSpec(
                number, 3 + (number - 1) / 2, 4 + (number - 1) / 2, 2, 3 + number / 3, 0.8f,
                0.6f + number * 0.04f, Shape.RECT, candidates = 3, targetDepth = 1 + number / 2, targetArrows = 0,
            )
        }
        val tier = Tier.forLevel(number)
        val c = curves.getValue(tier)
        val first = if (tier == Tier.EASY) TUTORIAL_LEVELS + 1 else tier.firstLevel
        val t = (number - first).toFloat() / (tier.lastLevel - first)
        val wave = when (number % 10) { 0 -> 1; 1 -> -1; else -> 0 }
        val mix = Random(seed xor 0x9E3779B9L)
        val w = (c.w.at(t) + wave * 0.6f + mix.nextFloat() * 0.8f - 0.4f).roundToInt().coerceIn(3, MAX_W)
        val h = (c.h.at(t) + wave * 0.8f + mix.nextFloat() - 0.5f).roundToInt().coerceIn(4, MAX_H)
        val shape = pictureFor(number)

        // Silhouettes drop cells, so enlarge the box (up to the max board) to keep the playable area.
        var bw = w
        var bh = h
        for (k in 0 until 6) {
            val on = shape.mask(bw, bh, Random(1)).count { it }
            if (on >= w * h * 0.92 || (bw >= MAX_W && bh >= MAX_H)) break
            bw = min(MAX_W, bw + 1)
            bh = min(MAX_H, bh + 1)
        }
        val minLen = c.minLen.at(t).roundToInt()
        val maxLen = max(minLen + 1, floor(c.maxLen.at(t) + wave * 0.5f).toInt())
        return LevelSpec(
            number = number, width = bw, height = bh, minLen = minLen, maxLen = maxLen,
            straightness = c.straight.at(t), density = min(1f, c.density.at(t)), shape = shape,
            candidates = c.candidates,
            targetDepth = max(1, (c.depth.at(t) + wave * 1.5f).roundToInt()),
            targetArrows = (18 + 62 * ((number - TUTORIAL_LEVELS - 1) / (Level.TOTAL_LEVELS - TUTORIAL_LEVELS - 1.0)).pow(0.8)).roundToInt(),
        )
    }
}
