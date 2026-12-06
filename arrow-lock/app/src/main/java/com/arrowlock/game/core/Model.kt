package com.arrowlock.game.core

import kotlin.math.floor

/** Difficulty tier of a level. */
enum class Tier(val label: String) { EASY("Easy"), HARD("Hard"), EXPERT("Expert") }

/** Directions: 0 = up, 1 = right, 2 = down, 3 = left. */
object Dir {
    val DX = intArrayOf(0, 1, 0, -1)
    val DY = intArrayOf(-1, 0, 1, 0)
}

/**
 * One generated board. Cells are indexed `y * width + x`. Each arrow is a chain of
 * orthogonally adjacent cells; the last cell is the head.
 */
class Level(
    val number: Int,
    val width: Int,
    val height: Int,
    val tier: Tier,
    val shapeName: String,
    val mask: BooleanArray,
    val arrows: List<IntArray>,
    val depth: Int,
) {
    val arrowCount: Int get() = arrows.size
    /** Every 5th level from 10 on: more arrows, longer chains. */
    val danger: Boolean get() = Difficulty.isDanger(number)
    fun dirOf(i: Int): Int = Solver.dirOf(arrows[i], width)
}

/**
 * mulberry32 PRNG, bit-for-bit identical to the JavaScript version in web/arrow-drift.html.
 */
class Mulberry32(seed: Int) {
    private var a = seed

    fun next(): Double {
        a += 0x6D2B79F5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
    }

    /** floor(next() * n), like `Math.floor(r() * n)` in JS. */
    fun int(n: Int): Int = floor(next() * n).toInt()
}

internal fun roundHalfUp(x: Double): Int = floor(x + 0.5).toInt()

internal fun <T> MutableList<T>.shuffleWith(r: Mulberry32): MutableList<T> {
    for (i in size - 1 downTo 1) {
        val j = r.int(i + 1)
        val t = this[i]
        this[i] = this[j]
        this[j] = t
    }
    return this
}

internal fun IntArray.reversedArray(): IntArray = IntArray(size) { this[size - 1 - it] }
