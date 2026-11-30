package com.arrowdrift.game.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sin
import kotlin.random.Random

/** Empty window in the middle of a Bunny board where the bunny mascot is drawn. */
data class Hole(val x0: Int, val y0: Int, val x1: Int, val y1: Int)

/**
 * Board silhouettes. Most levels are "picture" boards (heart, brain, cat…) so the
 * arrows form a recognisable image; the faint outline is drawn behind the arrows.
 */
enum class Shape(val displayName: String) {
    RECT("Square"), ROUNDED("Tile"), DIAMOND("Diamond"), CIRCLE("Moon"), HEART("Heart"), PLUS("Cross"),
    RING("Frame"), HOURGLASS("Hourglass"), ARCH("Arch"), STEPS("Steps"), BLOB("Butterfly"), SCATTER("Confetti"),
    STAR("Star"), CAT("Cat"), HOUSE("House"), CLOUD("Cloud"), BRAIN("Brain"), APPLE("Apple"), BUNNY("Bunny");

    fun mask(w: Int, h: Int, rng: Random): BooleanArray {
        val m = BooleanArray(w * h)
        val cx = (w - 1) / 2.0
        val cy = (h - 1) / 2.0
        fun set(f: (x: Int, y: Int) -> Boolean) {
            for (y in 0 until h) for (x in 0 until w) m[y * w + x] = f(x, y)
        }
        when (this) {
            RECT -> set { _, _ -> true }
            ROUNDED -> set { x, y -> !((x == 0 || x == w - 1) && (y == 0 || y == h - 1)) }
            DIAMOND -> set { x, y -> abs(x - cx) / (cx + 0.6) + abs(y - cy) / (cy + 0.6) <= 1.05 }
            CIRCLE -> set { x, y -> hypot((x - cx) / (cx + 0.55), (y - cy) / (cy + 0.55)) <= 1.0 }
            HEART -> set { x, y ->
                val nx = (x - cx) / (cx + 0.6) * 1.25
                val ny = -((y - cy) / (cy + 0.6)) * 1.25 + 0.15
                val a = nx * nx + ny * ny - 1
                a * a * a - nx * nx * ny * ny * ny <= 0.0
            }
            PLUS -> {
                val bw = max(2, (w * 0.4).toInt())
                val bh = max(2, (h * 0.4).toInt())
                set { x, y -> abs(x - cx) <= bw / 2.0 + 0.01 || abs(y - cy) <= bh / 2.0 + 0.01 }
            }
            RING -> {
                val hw = max(1, w / 4)
                val hh = max(1, h / 4)
                set { x, y -> !(abs(x - cx) < hw / 2.0 + 0.3 && abs(y - cy) < hh / 2.0 + 0.3) }
            }
            HOURGLASS -> set { x, y -> abs(x - cx) <= (0.3 + 0.7 * (abs(y - cy) / (cy + 0.5))) * (cx + 0.5) }
            ARCH -> {
                val legW = max(2, w / 3)
                val topH = max(2, h / 2)
                set { x, y -> y < topH || x < legW || x >= w - legW }
            }
            STEPS -> set { x, y -> x >= (y * w) / h / 2 && x <= w - 1 - (h - 1 - y) * w / (3 * h) }
            BLOB -> {
                val half = (w + 1) / 2
                val base = BooleanArray(half * h) { rng.nextFloat() < 0.78f }
                repeat(2) { smooth(base, half, h) }
                set { x, y -> base[y * half + if (x < half) x else w - 1 - x] }
            }
            SCATTER -> set { _, _ -> rng.nextFloat() < 0.86f }
            else -> {
                val f = picture(this)
                set { x, y -> f((x - cx) / (cx + 0.5), (y - cy) / (cy + 0.5)) }
                if (this == BUNNY) {
                    val b = bunnyHole(w, h)
                    for (y in b.y0 until b.y1) for (x in b.x0 until b.x1) m[y * w + x] = false
                }
            }
        }
        return m
    }

    companion object {
        /** Shapes most likely to read as a picture; repeated entries are weighted higher. */
        val PICTURES = listOf(HEART, STAR, CAT, HOUSE, CLOUD, BRAIN, APPLE, BUNNY, DIAMOND, CIRCLE, HEART, BRAIN, BUNNY, BLOB, RING, HOURGLASS)
        /** Distinct picture shapes used after the tutorial (no plain squares). */
        val PICTURE_SET = listOf(HEART, STAR, CAT, HOUSE, CLOUD, BRAIN, APPLE, BUNNY, DIAMOND, CIRCLE, BLOB, RING, HOURGLASS, PLUS, ARCH)
        val EASY_PICTURES = listOf(RECT, HEART, STAR, CAT, HOUSE, CLOUD, APPLE, DIAMOND, CIRCLE, BRAIN, BUNNY)

        fun bunnyHole(w: Int, h: Int): Hole {
            val hw = max(3, round(w * 0.36).toInt())
            val hh = max(4, round(h * 0.3).toInt())
            val x0 = (w - hw) / 2
            val y0 = (h - hh) / 2
            return Hole(x0, y0, x0 + hw, y0 + hh)
        }

        private fun inPoly(px: Double, py: Double, pts: List<Pair<Double, Double>>): Boolean {
            var c = false
            var j = pts.size - 1
            for (i in pts.indices) {
                val (xi, yi) = pts[i]
                val (xj, yj) = pts[j]
                if ((yi > py) != (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) c = !c
                j = i
            }
            return c
        }

        private val starPts = (0 until 10).map { i ->
            val r = if (i % 2 == 1) 0.45 else 1.05
            val a = -PI / 2 + i * PI / 5
            cos(a) * r to sin(a) * r + 0.08
        }

        /** Picture silhouettes in normalised coordinates u, v in [-1, 1]. */
        private fun picture(s: Shape): (Double, Double) -> Boolean = when (s) {
            STAR -> { u, v -> inPoly(u, v, starPts) }
            CAT -> { u, v ->
                hypot(u / 0.95, (v - 0.22) / 0.78) <= 1 ||
                    inPoly(u, v, listOf(-0.95 to -0.2, -0.8 to -1.0, -0.25 to -0.5)) ||
                    inPoly(u, v, listOf(0.95 to -0.2, 0.8 to -1.0, 0.25 to -0.5))
            }
            HOUSE -> { u, v ->
                (v >= -0.15 && abs(u) <= 0.82) || inPoly(u, v, listOf(-1.0 to -0.1, 0.0 to -1.0, 1.0 to -0.1)) ||
                    (u > 0.45 && u < 0.75 && v > -0.85 && v < -0.3)
            }
            CLOUD -> { u, v ->
                hypot((u + 0.45) / 0.55, (v - 0.2) / 0.5) <= 1 || hypot((u - 0.1) / 0.62, (v + 0.2) / 0.62) <= 1 ||
                    hypot((u - 0.55) / 0.48, (v - 0.22) / 0.48) <= 1 || (abs(u) < 0.95 && v > 0.05 && v < 0.7)
            }
            BRAIN -> { u, v ->
                fun lobe(c: Double) = hypot((u - c) / 0.56, v / 0.86) <= 1 + 0.07 * sin(atan2(v, u - c) * 7)
                (lobe(-0.42) || lobe(0.42)) && !(abs(u) < 0.05 && v < -0.45)
            }
            APPLE -> { u, v ->
                ((hypot((u + 0.33) / 0.67, (v - 0.12) / 0.86) <= 1 || hypot((u - 0.33) / 0.67, (v - 0.12) / 0.86) <= 1) &&
                    !(abs(u) < 0.14 && v < -0.55)) || (u > -0.06 && u < 0.08 && v < -0.6 && v > -1)
            }
            else -> { _, _ -> true }
        }

        private fun smooth(m: BooleanArray, w: Int, h: Int) {
            val copy = m.copyOf()
            for (y in 0 until h) for (x in 0 until w) {
                var n = 0
                for (dy in -1..1) for (dx in -1..1) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx in 0 until w && ny in 0 until h && copy[ny * w + nx]) n++
                }
                m[y * w + x] = n >= 5
            }
        }
    }
}
