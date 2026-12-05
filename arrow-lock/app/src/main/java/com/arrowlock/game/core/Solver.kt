package com.arrowlock.game.core

/** Result of the greedy wave solver. `wave[i]` is the 1-based removal round of arrow i, 0 if stuck. */
class SolveResult(val ok: Boolean, val invalid: Boolean, val count: Int, val depth: Int, val wave: IntArray)

/** Lane information for one arrow on a partially cleared board. */
data class LaneInfo(val free: Boolean, val steps: Int, val blocker: Int, val dir: Int)

object Solver {

    fun dirOf(cells: IntArray, w: Int): Int {
        val h = cells[cells.size - 1]
        val p = cells[cells.size - 2]
        val dx = (h % w) - (p % w)
        val dy = h / w - p / w
        return when {
            dy < 0 -> 0
            dx > 0 -> 1
            dy > 0 -> 2
            else -> 3
        }
    }

    /** An orientation is valid when the exit lane never runs through the arrow's own body. */
    fun validOrient(cells: IntArray, w: Int, h: Int): Boolean {
        val d = dirOf(cells, w)
        val head = cells[cells.size - 1]
        var x = head % w + Dir.DX[d]
        var y = head / w + Dir.DY[d]
        while (x >= 0 && y >= 0 && x < w && y < h) {
            val c = y * w + x
            for (k in cells.indices) if (cells[k] == c) return false
            x += Dir.DX[d]; y += Dir.DY[d]
        }
        return true
    }

    /**
     * Greedy removal in waves. Removing an arrow only ever frees lanes, so this is an exact
     * solver: the board is solvable iff this clears it. The number of waves is the depth.
     */
    fun solve(arrows: List<IntArray>, w: Int, h: Int): SolveResult {
        val n = w * h
        val a = arrows.size
        val owner = IntArray(n) { -1 }
        for (i in 0 until a) for (c in arrows[i]) owner[c] = i
        val head = IntArray(n) { -1 }
        var nxt = IntArray(64)
        var vals = IntArray(64)
        var entries = 0
        val blockers = IntArray(a)
        var invalid = false
        for (i in 0 until a) {
            val c = arrows[i]
            val d = dirOf(c, w)
            val hd = c[c.size - 1]
            var x = hd % w + Dir.DX[d]
            var y = hd / w + Dir.DY[d]
            while (x >= 0 && y >= 0 && x < w && y < h) {
                val cell = y * w + x
                val o = owner[cell]
                if (o == i) invalid = true
                else if (o >= 0) {
                    blockers[i]++
                    if (entries == nxt.size) {
                        nxt = nxt.copyOf(entries * 2)
                        vals = vals.copyOf(entries * 2)
                    }
                    nxt[entries] = head[cell]
                    vals[entries] = i
                    head[cell] = entries
                    entries++
                }
                x += Dir.DX[d]; y += Dir.DY[d]
            }
        }
        val wave = IntArray(a)
        var cur = ArrayList<Int>()
        for (i in 0 until a) if (blockers[i] == 0) cur.add(i)
        var depth = 0
        var count = 0
        while (cur.isNotEmpty()) {
            depth++
            val next = ArrayList<Int>()
            for (i in cur) {
                wave[i] = depth
                count++
                for (cell in arrows[i]) {
                    var e = head[cell]
                    while (e >= 0) {
                        val j = vals[e]
                        blockers[j]--
                        if (blockers[j] == 0) next.add(j)
                        e = nxt[e]
                    }
                }
            }
            cur = next
        }
        return SolveResult(!invalid && count == a, invalid, count, depth, wave)
    }

    fun ownerGrid(level: Level, removed: BooleanArray): IntArray {
        val g = IntArray(level.width * level.height) { -1 }
        level.arrows.forEachIndexed { i, c -> if (!removed[i]) for (k in c) g[k] = i }
        return g
    }

    fun laneInfo(level: Level, removed: BooleanArray, i: Int, owner: IntArray = ownerGrid(level, removed)): LaneInfo {
        val w = level.width
        val h = level.height
        val c = level.arrows[i]
        val d = dirOf(c, w)
        val hd = c[c.size - 1]
        var x = hd % w + Dir.DX[d]
        var y = hd / w + Dir.DY[d]
        var steps = 0
        while (x >= 0 && y >= 0 && x < w && y < h) {
            val o = owner[y * w + x]
            if (o >= 0 && o != i) return LaneInfo(false, steps, o, d)
            steps++
            x += Dir.DX[d]; y += Dir.DY[d]
        }
        return LaneInfo(true, steps, -1, d)
    }

    fun freeSet(level: Level, removed: BooleanArray): List<Int> {
        val owner = ownerGrid(level, removed)
        return level.arrows.indices.filter { !removed[it] && laneInfo(level, removed, it, owner).free }
    }

    /** Hint: the free arrow whose removal frees the most other arrows (lowest index on ties). */
    fun hint(level: Level, removed: BooleanArray): Int {
        val free = freeSet(level, removed)
        if (free.isEmpty()) return -1
        val before = free.toSet()
        var best = -1
        var bestGain = -1
        for (f in free) {
            val r2 = removed.copyOf()
            r2[f] = true
            val gain = freeSet(level, r2).count { it !in before }
            if (gain > bestGain) { bestGain = gain; best = f }
        }
        return best
    }
}
