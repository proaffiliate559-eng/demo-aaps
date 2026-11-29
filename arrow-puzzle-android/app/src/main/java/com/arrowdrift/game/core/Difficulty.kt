package com.arrowdrift.game.core

import kotlin.math.roundToInt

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
    /** How many candidate boards to build; the one closest to [targetDepth] wins. */
    val candidates: Int,
    val targetDepth: Int,
)

/**
 * Maps a level number (1..1500) to generation parameters. Within each tier the
 * board grows, arrows get longer and twistier, and the dependency chain deepens.
 * Every tenth level is a slightly bigger "challenge" board, and the level after
 * it is a gentler breather, so progression feels like waves rather than a wall.
 */
object Difficulty {

    private data class Range(val a: Float, val b: Float) {
        fun at(t: Float) = a + (b - a) * t
    }

    private class TierCurve(
        val w: Range, val h: Range,
        val minLen: Range, val maxLen: Range,
        val straight: Range, val density: Range,
        val depth: Range, val candidates: Int,
        val shapes: List<Shape>,
    )

    private val curves = mapOf(
        Tier.EASY to TierCurve(
            w = Range(4f, 7f), h = Range(5f, 9f),
            minLen = Range(2f, 2f), maxLen = Range(3f, 4.4f),
            straight = Range(0.75f, 0.6f), density = Range(0.62f, 0.86f),
            depth = Range(2f, 6f), candidates = 4,
            shapes = listOf(Shape.RECT, Shape.RECT, Shape.ROUNDED, Shape.DIAMOND, Shape.CIRCLE, Shape.PLUS, Shape.HEART),
        ),
        Tier.NORMAL to TierCurve(
            w = Range(7f, 9f), h = Range(9f, 12f),
            minLen = Range(2f, 2f), maxLen = Range(4.5f, 6.4f),
            straight = Range(0.6f, 0.5f), density = Range(0.84f, 0.95f),
            depth = Range(5f, 10f), candidates = 10,
            shapes = Shape.entries.toList(),
        ),
        Tier.HARD to TierCurve(
            w = Range(9f, 11f), h = Range(11f, 14f),
            minLen = Range(2f, 3f), maxLen = Range(6f, 8.4f),
            straight = Range(0.5f, 0.42f), density = Range(0.93f, 1f),
            depth = Range(9f, 15f), candidates = 20,
            shapes = Shape.entries.toList(),
        ),
        Tier.EXPERT to TierCurve(
            w = Range(11f, 12f), h = Range(14f, 16f),
            minLen = Range(3f, 3f), maxLen = Range(8f, 10.4f),
            straight = Range(0.42f, 0.35f), density = Range(0.97f, 1f),
            depth = Range(13f, 20f), candidates = 32,
            shapes = Shape.entries.toList(),
        ),
    )

    fun specFor(number: Int, seed: Long): LevelSpec {
        require(number in 1..Level.TOTAL_LEVELS)
        val tier = Tier.forLevel(number)
        val c = curves.getValue(tier)
        val t = (number - tier.firstLevel).toFloat() / (tier.count - 1)
        val wave = when (number % 10) {
            0 -> 1     // challenge
            1 -> -1    // breather
            else -> 0
        }
        val mix = kotlin.random.Random(seed xor 0x5DEECE66DL)

        // Tutorial ramp for the very first levels.
        if (number <= 8) {
            val w = 3 + (number - 1) / 3
            val h = 4 + (number - 1) / 2
            return LevelSpec(
                number, w, h, 2, 3, 0.8f, 0.55f + number * 0.03f, Shape.RECT,
                candidates = 3, targetDepth = 1 + number / 3,
            )
        }

        val w = (c.w.at(t) + wave * 0.6f + mix.nextFloat() * 0.8f - 0.4f).roundToInt().coerceIn(3, 12)
        val h = (c.h.at(t) + wave * 0.8f + mix.nextFloat() * 1.0f - 0.5f).roundToInt().coerceIn(4, 16)
        val shape = if (number < 30 || mix.nextFloat() < 0.35f) Shape.RECT else c.shapes[mix.nextInt(c.shapes.size)]
        // Non-rectangular silhouettes lose cells, so compensate with a slightly larger box.
        val grow = if (shape == Shape.RECT || shape == Shape.ROUNDED || shape == Shape.SCATTER) 0 else 1
        val minLen = c.minLen.at(t).roundToInt()
        val maxLen = maxOf(minLen + 1, (c.maxLen.at(t) + wave * 0.5f).toInt())
        return LevelSpec(
            number = number,
            width = (w + grow).coerceAtMost(12),
            height = (h + grow).coerceAtMost(16),
            minLen = minLen,
            maxLen = maxLen,
            straightness = c.straight.at(t),
            density = c.density.at(t).coerceAtMost(1f),
            shape = shape,
            candidates = c.candidates,
            targetDepth = (c.depth.at(t) + wave * 1.5f).roundToInt().coerceAtLeast(1),
        )
    }
}
