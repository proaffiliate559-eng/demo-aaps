package com.arrowdrift.game.core

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

/** Board silhouettes. Each builds a mask of playable cells inside a width x height box. */
enum class Shape {
    RECT, ROUNDED, DIAMOND, CIRCLE, HEART, PLUS, RING, HOURGLASS, ARCH, STEPS, MIRROR_BLOB, SCATTER;

    fun mask(w: Int, h: Int, rng: Random): BooleanArray {
        val m = BooleanArray(w * h)
        val cx = (w - 1) / 2.0
        val cy = (h - 1) / 2.0
        fun set(f: (x: Int, y: Int) -> Boolean) {
            for (y in 0 until h) for (x in 0 until w) m[y * w + x] = f(x, y)
        }
        when (this) {
            RECT -> set { _, _ -> true }
            ROUNDED -> set { x, y ->
                val corner = (x == 0 || x == w - 1) && (y == 0 || y == h - 1)
                !corner
            }
            DIAMOND -> set { x, y -> abs(x - cx) / (cx + 0.6) + abs(y - cy) / (cy + 0.6) <= 1.05 }
            CIRCLE -> set { x, y -> hypot((x - cx) / (cx + 0.55), (y - cy) / (cy + 0.55)) <= 1.0 }
            HEART -> set { x, y ->
                // Classic implicit heart curve, flipped so the point faces down.
                val nx = (x - cx) / (cx + 0.6) * 1.25
                val ny = -((y - cy) / (cy + 0.6)) * 1.25 + 0.15
                val a = nx * nx + ny * ny - 1
                a * a * a - nx * nx * ny * ny * ny <= 0.0
            }
            PLUS -> {
                val bw = maxOf(2, (w * 0.4).toInt())
                val bh = maxOf(2, (h * 0.4).toInt())
                set { x, y -> abs(x - cx) <= bw / 2.0 + 0.01 || abs(y - cy) <= bh / 2.0 + 0.01 }
            }
            RING -> {
                val hw = maxOf(1, w / 4)
                val hh = maxOf(1, h / 4)
                set { x, y -> !(abs(x - cx) < hw / 2.0 + 0.3 && abs(y - cy) < hh / 2.0 + 0.3) }
            }
            HOURGLASS -> set { x, y ->
                val t = abs(y - cy) / (cy + 0.5) // 0 in middle, 1 at top/bottom
                abs(x - cx) <= (0.3 + 0.7 * t) * (cx + 0.5)
            }
            ARCH -> {
                val legW = maxOf(2, w / 3)
                val topH = maxOf(2, h / 2)
                set { x, y -> y < topH || x < legW || x >= w - legW }
            }
            STEPS -> set { x, y ->
                val band = (y * w) / h
                x >= band / 2 && x <= w - 1 - (h - 1 - y) * w / (3 * h)
            }
            MIRROR_BLOB -> {
                // Random organic blob, mirrored left-right for a designed look.
                val half = (w + 1) / 2
                val base = BooleanArray(half * h) { rng.nextFloat() < 0.78f }
                repeat(2) { smooth(base, half, h) }
                set { x, y ->
                    val mx = if (x < half) x else w - 1 - x
                    base[y * half + mx]
                }
            }
            SCATTER -> set { _, _ -> rng.nextFloat() < 0.86f }
        }
        return m
    }

    private fun smooth(m: BooleanArray, w: Int, h: Int) {
        val copy = m.copyOf()
        for (y in 0 until h) for (x in 0 until w) {
            var n = 0
            for (dy in -1..1) for (dx in -1..1) {
                val nx = x + dx
                val ny = y + dy
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                if (copy[ny * w + nx]) n++
            }
            m[y * w + x] = n >= 5
        }
    }
}
