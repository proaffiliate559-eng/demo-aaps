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
    const val MAX_W = 18
    const val MAX_H = 25

    private class Range(val a: Float, val b: Float) {
        fun at(t: Float) = a + (b - a) * t
    }

    private class Curve(
        val w: Range, val h: Range, val minLen: Range, val maxLen: Range,
        val straight: Range, val density: Range, val depth: Range,
        val candidates: Int, val shapes: List<Shape>,
    )

    private val curves = mapOf(
        Tier.EASY to Curve(Range(5f, 9f), Range(6f, 12f), Range(2f, 3f), Range(4f, 9f), Range(0.7f, 0.55f), Range(0.8f, 0.94f), Range(2f, 7f), 4, Shape.EASY_PICTURES),
        Tier.NORMAL to Curve(Range(9f, 13f), Range(12f, 17f), Range(3f, 4f), Range(8f, 15f), Range(0.55f, 0.5f), Range(0.88f, 0.96f), Range(6f, 12f), 5, Shape.PICTURES),
        Tier.HARD to Curve(Range(13f, 16f), Range(17f, 21f), Range(4f, 5f), Range(12f, 20f), Range(0.5f, 0.45f), Range(0.94f, 1f), Range(11f, 17f), 6, Shape.PICTURES),
        Tier.EXPERT to Curve(Range(16f, 18f), Range(21f, 25f), Range(5f, 6f), Range(18f, 28f), Range(0.45f, 0.4f), Range(0.97f, 1f), Range(15f, 24f), 7, Shape.PICTURES),
    )

    fun specFor(number: Int, seed: Long): LevelSpec {
        require(number in 1..Level.TOTAL_LEVELS)
        if (number <= 8) {
            // Tutorial ramp: tiny boards that teach "clear lane = free arrow".
            return LevelSpec(
                number, 3 + (number - 1) / 2, 4 + (number - 1) / 2, 2, 3 + number / 3, 0.8f,
                0.55f + number * 0.03f, Shape.RECT, candidates = 3, targetDepth = 1 + number / 3, targetArrows = 0,
            )
        }
        val tier = Tier.forLevel(number)
        val c = curves.getValue(tier)
        val t = (number - tier.firstLevel).toFloat() / (tier.count - 1)
        val wave = when (number % 10) { 0 -> 1; 1 -> -1; else -> 0 }
        val mix = Random(seed xor 0x9E3779B9L)
        val w = (c.w.at(t) + wave * 0.6f + mix.nextFloat() * 0.8f - 0.4f).roundToInt().coerceIn(3, MAX_W)
        val h = (c.h.at(t) + wave * 0.8f + mix.nextFloat() - 0.5f).roundToInt().coerceIn(4, MAX_H)
        var shape = if (number < 12 || mix.nextFloat() < 0.18f) Shape.RECT else c.shapes[mix.nextInt(c.shapes.size)]

        // Silhouettes drop cells, so enlarge the box until the playable area matches a full board.
        var bw = w
        var bh = h
        if (shape != Shape.RECT) {
            for (k in 0 until 6) {
                val on = shape.mask(bw, bh, Random(1)).count { it }
                if (on >= w * h * 0.92) break
                if (bw >= MAX_W && bh >= MAX_H) {
                    if (on < w * h * 0.8) { shape = Shape.ROUNDED; bw = w; bh = h }
                    break
                }
                bw = min(MAX_W, bw + 1)
                bh = min(MAX_H, bh + 1)
            }
        }
        val minLen = c.minLen.at(t).roundToInt()
        val maxLen = max(minLen + 1, floor(c.maxLen.at(t) + wave * 0.5f).toInt())
        return LevelSpec(
            number = number, width = bw, height = bh, minLen = minLen, maxLen = maxLen,
            straightness = c.straight.at(t), density = min(1f, c.density.at(t)), shape = shape,
            candidates = c.candidates,
            targetDepth = max(1, (c.depth.at(t) + wave * 1.5f).roundToInt()),
            targetArrows = (3 + 55 * ((number - 1) / 1499.0).pow(0.8)).roundToInt(),
        )
    }
}
