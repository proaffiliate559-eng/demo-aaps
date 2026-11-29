package com.arrowdrift.game.core

/** Result of looking down an arrow's exit lane. */
data class LaneCheck(
    /** Id of the first arrow in the way, or -1 if the lane to the edge is clear. */
    val blockerId: Int,
    /** Number of empty cells between the head and the blocker (or the board edge). */
    val freeCells: Int,
)

data class SolveResult(
    val solvable: Boolean,
    /** A valid removal order (complete only when [solvable]). */
    val order: List<Int>,
    /** Number of removal waves when every free arrow is removed simultaneously. */
    val depth: Int,
    /** Arrows free at the very start. */
    val initiallyFree: Int,
    /** Ids that could never be removed (non-empty only when unsolvable). */
    val stuck: List<Int>,
)

/**
 * Exact solver for the tap-away rule set.
 *
 * Removing an arrow can only ever clear lanes, never block them, so the puzzle is
 * monotone: greedily removing any free arrow never hurts. A level is therefore
 * solvable if and only if repeated greedy removal empties the board.
 */
object Solver {

    fun checkLane(width: Int, height: Int, occ: IntArray, arrow: Arrow): LaneCheck {
        var c = arrow.head + arrow.dir
        var free = 0
        while (c.x in 0 until width && c.y in 0 until height) {
            val id = occ[c.y * width + c.x]
            if (id != -1 && id != arrow.id) return LaneCheck(id, free)
            if (id == arrow.id) return LaneCheck(arrow.id, free) // would hit itself
            free++
            c += arrow.dir
        }
        return LaneCheck(-1, free)
    }

    /** True if the arrow's head lane runs into its own body (never allowed in a level). */
    fun selfBlocked(width: Int, height: Int, arrow: Arrow): Boolean {
        var c = arrow.head + arrow.dir
        val body = arrow.cells.toHashSet()
        while (c.x in 0 until width && c.y in 0 until height) {
            if (c in body) return true
            c += arrow.dir
        }
        return false
    }

    fun solve(width: Int, height: Int, arrows: List<Arrow>): SolveResult {
        val occ = IntArray(width * height) { -1 }
        for (a in arrows) for (c in a.cells) occ[c.y * width + c.x] = a.id
        val remaining = arrows.toMutableList()
        val order = ArrayList<Int>(arrows.size)
        var depth = 0
        var initiallyFree = -1
        while (remaining.isNotEmpty()) {
            val wave = remaining.filter { checkLane(width, height, occ, it).blockerId == -1 }
            if (initiallyFree < 0) initiallyFree = wave.size
            if (wave.isEmpty()) break
            depth++
            for (a in wave) {
                for (c in a.cells) occ[c.y * width + c.x] = -1
                order += a.id
            }
            remaining.removeAll(wave.toSet())
        }
        return SolveResult(
            solvable = remaining.isEmpty(),
            order = order,
            depth = depth,
            initiallyFree = maxOf(initiallyFree, 0),
            stuck = remaining.map { it.id },
        )
    }

    fun solve(level: Level): SolveResult = solve(level.width, level.height, level.arrows)

    /**
     * Ids of arrows that can be released right now, given the set of arrows already
     * removed. Used for hints.
     */
    fun freeArrows(level: Level, removed: Set<Int>): List<Int> {
        val occ = IntArray(level.width * level.height) { -1 }
        val alive = level.arrows.filter { it.id !in removed }
        for (a in alive) for (c in a.cells) occ[c.y * level.width + c.x] = a.id
        return alive.filter { checkLane(level.width, level.height, occ, it).blockerId == -1 }.map { it.id }
    }

    /** Whether the remaining board (after [removed]) can still be fully cleared. */
    fun stillSolvable(level: Level, removed: Set<Int>): Boolean =
        solve(level.width, level.height, level.arrows.filter { it.id !in removed }).solvable
}
