package com.arrowlock.game.core

import kotlin.math.abs
import kotlin.math.max

/**
 * Picture masks. Design box: u in [-1, 1] (left to right), v in [-1.2, 1.2] (top to bottom).
 * `cs` is the width of one cell in design units, used to keep thin details at least one cell wide.
 * Every expression mirrors the JS engine operation for operation so both produce the same masks.
 */
class Shape(val name: String, val test: (u: Double, v: Double, cs: Double) -> Boolean)

object Shapes {
    private val STAR = doubleArrayOf(
        0.0, -1.0875, 0.3527, -0.3897, 1.0937, -0.2531, 0.5706, 0.3147, 0.676, 1.0969,
        0.0, 0.75, -0.676, 1.0969, -0.5706, 0.3147, -1.0937, -0.2531, -0.3527, -0.3897,
    )
    private val GEM = doubleArrayOf(-1.0, -0.35, -0.55, -0.95, 0.55, -0.95, 1.0, -0.35, 0.0, 1.15)
    private val ROOF = doubleArrayOf(-1.0, -0.05, 0.0, -1.1, 1.0, -0.05)
    private val EAR_L = doubleArrayOf(-0.88, -0.1, -0.68, -1.15, -0.12, -0.5)
    private val EAR_R = doubleArrayOf(0.88, -0.1, 0.68, -1.15, 0.12, -0.5)

    fun inPoly(px: Double, py: Double, p: DoubleArray): Boolean {
        var c = false
        val n = p.size
        var i = 0
        var j = n - 2
        while (i < n) {
            val xi = p[i]; val yi = p[i + 1]; val xj = p[j]; val yj = p[j + 1]
            if (((yi > py) != (yj > py)) && (px < (xj - xi) * (py - yi) / (yj - yi) + xi)) c = !c
            j = i
            i += 2
        }
        return c
    }

    private fun circ(u: Double, v: Double, cx: Double, cy: Double, r: Double): Boolean {
        val a = u - cx; val b = v - cy
        return a * a + b * b <= r * r
    }

    private fun ell(u: Double, v: Double, cx: Double, cy: Double, rx: Double, ry: Double): Boolean {
        val a = (u - cx) / rx; val b = (v - cy) / ry
        return a * a + b * b <= 1
    }

    val SQUARE = Shape("Square") { _, _, _ -> true }

    val ALL: List<Shape> = listOf(
        Shape("Heart") { u, v, _ ->
            val x = u * 1.2
            val y = -v * 1.05 + 0.2
            val q = x * x + y * y - 1
            q * q * q - x * x * y * y * y <= 0
        },
        Shape("Star") { u, v, _ -> inPoly(u, v, STAR) },
        Shape("Cat") { u, v, cs ->
            val head = ell(u, v, 0.0, 0.3, 0.95, 0.85) || inPoly(u, v, EAR_L) || inPoly(u, v, EAR_R)
            if (!head) false
            else {
                val er = max(0.12, cs * 0.55)
                !(circ(u, v, -0.38, 0.18, er) || circ(u, v, 0.38, 0.18, er))
            }
        },
        Shape("House") { u, v, cs ->
            val body = (u >= -0.78 && u <= 0.78 && v >= -0.1 && v <= 1.18) || inPoly(u, v, ROOF) ||
                (u >= 0.42 && u <= 0.68 && v >= -0.95 && v <= -0.4)
            if (!body) false
            else {
                val dw = max(0.18, cs * 0.6)
                !(u > -dw && u < dw && v > 0.5)
            }
        },
        Shape("Cloud") { u, v, _ ->
            circ(u, v, -0.5, 0.15, 0.55) || circ(u, v, 0.1, -0.32, 0.72) ||
                circ(u, v, 0.58, 0.18, 0.5) || (u >= -0.98 && u <= 0.98 && v >= 0.15 && v <= 0.72) ||
                circ(u, v, -0.15, 0.55, 0.55) || circ(u, v, 0.45, 0.55, 0.45)
        },
        Shape("Brain") { u, v, cs ->
            val blob = circ(u, v, -0.52, -0.5, 0.48) || circ(u, v, 0.0, -0.68, 0.46) || circ(u, v, 0.52, -0.5, 0.48) ||
                circ(u, v, -0.62, 0.1, 0.46) || circ(u, v, 0.62, 0.1, 0.46) || circ(u, v, -0.28, 0.42, 0.46) ||
                circ(u, v, 0.28, 0.42, 0.46) || circ(u, v, 0.0, -0.1, 0.55)
            val stem = u >= 0.02 && u <= 0.38 && v >= 0.6 && v <= 1.15
            when {
                stem -> true
                !blob -> false
                abs(u) < cs * 0.6 && v < 0.35 -> false
                else -> true
            }
        },
        Shape("Apple") { u, v, cs ->
            if (circ(u, v, -0.42, 0.3, 0.62) || circ(u, v, 0.42, 0.3, 0.62) || ell(u, v, 0.0, 0.42, 0.92, 0.72)) {
                !circ(u, v, 0.0, -0.42, max(0.16, cs * 0.55))
            } else {
                val sw = max(0.09, cs * 0.6)
                if (abs(u - 0.02) < sw && v >= -1.05 && v <= -0.3) true
                else ell(u, v, 0.42, -0.78, 0.32, 0.16)
            }
        },
        Shape("Bunny") { u, v, cs ->
            val frame = !(u > -0.7 && u < 0.7 && v > -0.92 && v < 0.92)
            if (frame) true
            else {
                val er = max(0.1, cs * 0.55)
                circ(u, v, 0.0, 0.12, 0.33) || ell(u, v, -0.15, -0.42, er, 0.3) || ell(u, v, 0.15, -0.42, er, 0.3) ||
                    ell(u, v, 0.0, 0.6, 0.4, 0.26)
            }
        },
        Shape("Diamond") { u, v, _ -> inPoly(u, v, GEM) },
        Shape("Moon") { u, v, _ -> circ(u, v, 0.0, 0.0, 1.0) },
        Shape("Butterfly") { u, v, cs ->
            val a = abs(u)
            val bw = max(0.08, cs * 0.6)
            if (a < bw && v > -0.85 && v < 0.9) true
            else ell(a, v, 0.52, -0.42, 0.48, 0.58) || ell(a, v, 0.45, 0.5, 0.42, 0.45)
        },
        Shape("Frame") { u, v, _ -> !(u > -0.5 && u < 0.5 && v > -0.7 && v < 0.7) },
        Shape("Hourglass") { u, v, _ ->
            if (v <= -0.95 || v >= 0.95) true
            else abs(u) <= 0.14 + 0.8 * abs(v) / 0.95
        },
        Shape("Cross") { u, v, _ -> (u > -0.4 && u < 0.4) || (v > -0.4 && v < 0.4) },
        Shape("Arch") { u, v, _ ->
            val outer = (v >= -0.2) || circ(u, v, 0.0, -0.2, 1.0)
            val inner = (u > -0.48 && u < 0.48 && v >= -0.2) || circ(u, v, 0.0, -0.2, 0.48)
            outer && !inner
        },
    )

    fun carve(shape: Shape, w: Int, h: Int): BooleanArray {
        val mask = BooleanArray(w * h)
        val cs = 2.0 / w
        for (y in 0 until h) {
            for (x in 0 until w) {
                val u = ((x + 0.5) - w / 2.0) / (w / 2.0)
                val v = ((y + 0.5) - h / 2.0) / (h / 2.0) * 1.2
                mask[y * w + x] = shape.test(u, v, cs)
            }
        }
        return mask
    }

    fun count(mask: BooleanArray): Int = mask.count { it }
}
