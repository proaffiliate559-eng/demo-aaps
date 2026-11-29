package com.arrowdrift.game.core

/** Cardinal direction an arrow head points to. Screen coordinates: y grows downward. */
enum class Dir(val dx: Int, val dy: Int) {
    UP(0, -1), RIGHT(1, 0), DOWN(0, 1), LEFT(-1, 0);

    companion object {
        fun of(dx: Int, dy: Int): Dir = entries.first { it.dx == dx && it.dy == dy }
    }
}

data class Cell(val x: Int, val y: Int) {
    operator fun plus(d: Dir) = Cell(x + d.dx, y + d.dy)
}

/**
 * A "snake" arrow occupying a chain of orthogonally adjacent cells.
 * [cells] runs from the tail (index 0) to the head (last index). The arrow always
 * points in the direction of its final segment, and when released it glides
 * forward along its own body and then straight out of the board.
 */
class Arrow(val id: Int, val cells: List<Cell>) {
    init {
        require(cells.size >= 2) { "An arrow needs at least two cells" }
    }

    val head: Cell get() = cells.last()
    val dir: Dir = Dir.of(cells.last().x - cells[cells.size - 2].x, cells.last().y - cells[cells.size - 2].y)
    val length: Int get() = cells.size
}

enum class Tier(val label: String, val firstLevel: Int, val lastLevel: Int) {
    EASY("Easy", 1, 300),
    NORMAL("Normal", 301, 700),
    HARD("Hard", 701, 1100),
    EXPERT("Expert", 1101, 1500);

    val count: Int get() = lastLevel - firstLevel + 1

    companion object {
        fun forLevel(level: Int): Tier = entries.first { level in it.firstLevel..it.lastLevel }
    }
}

/** A fully generated, solver-validated puzzle. */
class Level(
    val number: Int,
    val width: Int,
    val height: Int,
    val arrows: List<Arrow>,
    /** Number of "waves" needed when removing every free arrow at once; a difficulty measure. */
    val depth: Int,
    val shape: Shape,
    /** Playable cells of the picture silhouette (drawn faintly behind the arrows). */
    val mask: BooleanArray = BooleanArray(width * height) { true },
    /** Window for the bunny mascot on Bunny boards. */
    val hole: Hole? = null,
) {
    val name: String get() = shape.displayName

    val tier: Tier get() = Tier.forLevel(number)

    /** Occupancy map: arrow id for each cell, or -1. */
    fun occupancy(): IntArray {
        val occ = IntArray(width * height) { -1 }
        for (a in arrows) for (c in a.cells) occ[c.y * width + c.x] = a.id
        return occ
    }

    /** Canonical text form used to verify that every level layout is unique. */
    fun signature(): String = buildString {
        append(width).append('x').append(height).append(':')
        arrows.sortedBy { it.cells.first().y * width + it.cells.first().x }.forEach { a ->
            a.cells.forEach { append(it.x).append(',').append(it.y).append(';') }
            append('|')
        }
    }

    companion object {
        const val TOTAL_LEVELS = 1500
    }
}
