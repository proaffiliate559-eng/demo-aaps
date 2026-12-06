package com.arrowlock.game.core

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Deterministic level generator. This is a line-by-line port of the engine in
 * web/arrow-drift.html: every PRNG call happens in the same order, so both versions build
 * exactly the same boards (checked by LevelGeneratorTest against fingerprints from the JS engine).
 */
object LevelGenerator {

    private val chosen = ArrayList<Int>() // chosen[m - 6] = shape index of level m
    private val cache = object : LinkedHashMap<Int, Level>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Level>?): Boolean = size > 8
    }

    @Synchronized
    fun level(n: Int): Level = cache.getOrPut(n) { generate(n) }

    // ---------------- shape choice ----------------

    private fun blockOrder(block: Int): IntArray {
        val r = Mulberry32(((block + 1) * 0x9E3779B1L.toInt()) xor 0x85ebca6bL.toInt())
        val p = MutableList(Shapes.ALL.size) { it }
        p.shuffleWith(r)
        return p.toIntArray()
    }

    private fun shapeFits(si: Int, n: Int): Boolean {
        val (w, h) = Difficulty.boardSize(n, Mulberry32(Difficulty.levelSeed(n)))
        return Shapes.count(Shapes.carve(Shapes.ALL[si], w, h)) >= ceil(Difficulty.arrowCount(n) * 3.8)
    }

    /** Shape index for level n (-1 for the tutorial squares). Neighbouring levels never share a shape. */
    @Synchronized
    fun shapeIndexFor(n: Int): Int {
        if (n <= 5) return -1
        while (chosen.size <= n - 6) {
            val m = chosen.size + 6
            val prev = if (chosen.isNotEmpty()) chosen[chosen.size - 1] else -1
            val count = Shapes.ALL.size
            val order = blockOrder((m - 6) / count)
            val pos = (m - 6) % count
            var pick = -1
            var fallback = -1
            for (k in 0 until count) {
                val si = order[(pos + k) % count]
                if (si == prev) continue
                if (fallback < 0) fallback = si
                if (shapeFits(si, m)) { pick = si; break }
            }
            chosen.add(if (pick >= 0) pick else fallback)
        }
        return chosen[n - 6]
    }

    // ---------------- generation ----------------

    fun generate(n: Int): Level {
        val r = Mulberry32(Difficulty.levelSeed(n))
        val (w, h) = Difficulty.boardSize(n, r)
        val target = Difficulty.arrowCount(n)
        val si = shapeIndexFor(n)
        val shape = if (si < 0) Shapes.SQUARE else Shapes.ALL[si]
        val mask = Shapes.carve(shape, w, h)
        val p = if (n <= 5) 0.0 else (n - 6).toDouble() / (Difficulty.TOTAL_LEVELS - 6)
        val straight = 0.6 - 0.2 * p
        val density = if (n <= 5) 1.0 else 0.9 + 0.1 * p
        val wantDepth = Difficulty.targetDepth(n)
        val want = if (n <= 5) 2 else 4
        var best: List<IntArray>? = null
        var bestDepth = 0
        var built = 0
        var c = 0
        while (c < 16 && built < want) {
            c++
            val arrows = buildCandidate(w, h, mask, target, straight, density, r) ?: continue
            built++
            val d = Solver.solve(arrows, w, h).depth
            if (best == null || abs(d - wantDepth) < abs(bestDepth - wantDepth)) {
                best = arrows
                bestDepth = d
            }
        }
        if (best != null && n > 5) {
            val grown = ArrayList(best)
            extendTails(grown, w, h, mask, 12)
            harden(grown, w, h, 6)
            extendTails(grown, w, h, mask, 12)
            harden(grown, w, h, 6)
            best = grown
            bestDepth = Solver.solve(grown, w, h).depth
        }
        return Level(n, w, h, Difficulty.tierOf(n), shape.name, mask, best ?: emptyList(), bestDepth)
    }

    /**
     * Grows arrows into empty picture cells, shortest arrows first: backwards from the tail, or
     * else the head one cell further along its own direction. Every step keeps the board solvable.
     */
    private fun extendTails(arrows: MutableList<IntArray>, w: Int, h: Int, mask: BooleanArray, maxLen: Int) {
        val occ = BooleanArray(w * h)
        for (a in arrows) for (c in a) occ[c] = true
        var changed = true
        var pass = 0
        while (pass < maxLen && changed) {
            pass++
            changed = false
            val order = arrows.indices.sortedWith { p, q ->
                if (arrows[p].size != arrows[q].size) arrows[p].size - arrows[q].size else p - q
            }
            for (i in order) {
                val a = arrows[i]
                if (a.size >= maxLen) continue
                val t = a[0]
                val tx = t % w
                val ty = t / w
                for (d in 0 until 4) {
                    val nx = tx + Dir.DX[d]
                    val ny = ty + Dir.DY[d]
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                    val nc = ny * w + nx
                    if (!mask[nc] || occ[nc]) continue
                    val cand = intArrayOf(nc) + a
                    if (!Solver.validOrient(cand, w, h)) continue
                    arrows[i] = cand
                    if (Solver.solve(arrows, w, h).ok) { occ[nc] = true; changed = true; break }
                    arrows[i] = a
                }
                if (arrows[i] !== a) continue
                val dh = Solver.dirOf(a, w)
                val hd = a[a.size - 1]
                val hx = hd % w + Dir.DX[dh]
                val hy = hd / w + Dir.DY[dh]
                if (hx < 0 || hy < 0 || hx >= w || hy >= h) continue
                val hc = hy * w + hx
                if (!mask[hc] || occ[hc]) continue
                arrows[i] = a + hc
                if (Solver.solve(arrows, w, h).ok) { occ[hc] = true; changed = true } else arrows[i] = a
            }
        }
    }

    /**
     * Flips arrows around (head becomes tail) when that raises 2 * depth - (arrows free at the
     * start). Fewer safe moves and longer chains make the level harder.
     */
    private fun harden(arrows: MutableList<IntArray>, w: Int, h: Int, passes: Int) {
        fun firstWave(s: SolveResult): Int = s.wave.count { it == 1 }
        var s = Solver.solve(arrows, w, h)
        var f0 = firstWave(s)
        for (p in 0 until passes) {
            var improved = false
            for (i in arrows.indices) {
                val a = arrows[i]
                val rev = a.reversedArray()
                if (!Solver.validOrient(rev, w, h)) continue
                arrows[i] = rev
                val s2 = Solver.solve(arrows, w, h)
                if (s2.ok) {
                    val f2 = firstWave(s2)
                    if (2 * s2.depth - f2 > 2 * s.depth - f0) { s = s2; f0 = f2; improved = true; continue }
                }
                arrows[i] = a
            }
            if (!improved) break
        }
    }

    private fun growPaths(
        w: Int, h: Int, mask: BooleanArray, target: Int, straight: Double, density: Double, r: Mulberry32,
    ): MutableList<MutableList<Int>> {
        val n = w * h
        val own = IntArray(n) { -1 }
        val cells = ArrayList<Int>()
        for (i in 0 until n) if (mask[i]) cells.add(i)
        val cCount = cells.size
        val avgLen = max(2.0, cCount * density / target * 1.4)
        val coverTarget = roundHalfUp(cCount * density)
        val order = ArrayList(cells).shuffleWith(r)
        val paths = ArrayList<MutableList<Int>>()
        var covered = 0
        for (s in order.indices) {
            if (covered >= coverTarget) break
            val start = order[s]
            if (own[start] != -1) continue
            val len = max(2, roundHalfUp(avgLen * (0.6 + 0.8 * r.next())))
            val path = ArrayList<Int>()
            path.add(start)
            own[start] = paths.size
            var dir = r.int(4)
            while (path.size < len) {
                val cur = path[path.size - 1]
                val cx = cur % w
                val cy = cur / w
                val opts: List<Int> = if (r.next() < straight) {
                    val rest = mutableListOf(0, 1, 2, 3).filter { it != dir }.toMutableList().shuffleWith(r)
                    listOf(dir) + rest
                } else {
                    mutableListOf(0, 1, 2, 3).shuffleWith(r)
                }
                var moved = false
                for (k in 0 until 4) {
                    val d = opts[k]
                    val nx = cx + Dir.DX[d]
                    val ny = cy + Dir.DY[d]
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                    val nc = ny * w + nx
                    if (!mask[nc] || own[nc] != -1) continue
                    path.add(nc); own[nc] = paths.size; dir = d; moved = true
                    break
                }
                if (!moved) break
            }
            if (path.size >= 2) {
                paths.add(path)
                covered += path.size
            } else {
                own[start] = -1
            }
        }
        // Fill single leftover cells by extending a neighbouring path end.
        val maxLen = max(3, roundHalfUp(avgLen * 2))
        for (s in order.indices) {
            if (covered >= coverTarget) break
            val c = order[s]
            if (own[c] != -1) continue
            val cx = c % w
            val cy = c / w
            for (d in 0 until 4) {
                val nx = cx + Dir.DX[d]
                val ny = cy + Dir.DY[d]
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                val nc = ny * w + nx
                val pi = own[nc]
                if (pi < 0) continue
                val p = paths[pi]
                if (p.size >= maxLen) continue
                if (p[0] == nc) { p.add(0, c); own[c] = pi; covered++; break }
                if (p[p.size - 1] == nc) { p.add(c); own[c] = pi; covered++; break }
            }
        }
        return paths
    }

    private fun trySplit(cells: IntArray, k: Int, w: Int, h: Int): Pair<IntArray, IntArray>? {
        var a = cells.copyOfRange(0, k)
        var b = cells.copyOfRange(k, cells.size)
        if (!Solver.validOrient(a, w, h)) {
            a = a.reversedArray()
            if (!Solver.validOrient(a, w, h)) return null
        }
        if (!Solver.validOrient(b, w, h)) {
            b = b.reversedArray()
            if (!Solver.validOrient(b, w, h)) return null
        }
        return a to b
    }

    private fun buildCandidate(
        w: Int, h: Int, mask: BooleanArray, target: Int, straight: Double, density: Double, r: Mulberry32,
    ): List<IntArray>? {
        val paths = growPaths(w, h, mask, target, straight, density, r)
        val arrows = ArrayList<IntArray>()
        for (path in paths) {
            var p = path.toIntArray()
            if (r.next() < 0.5) p = p.reversedArray()
            if (!Solver.validOrient(p, w, h)) p = p.reversedArray()
            if (Solver.validOrient(p, w, h)) { arrows.add(p); continue }
            var k = 2
            while (k <= p.size - 2) {
                val s = trySplit(p, k, w, h)
                if (s != null) { arrows.add(s.first); arrows.add(s.second); break }
                k++
            }
        }
        // Repair deadlocks: flip, split, or (last resort) remove a stuck arrow.
        for (iter in 0 until 400) {
            val s = Solver.solve(arrows, w, h)
            if (s.ok) break
            val stuck = ArrayList<Int>()
            for (i in arrows.indices) if (s.wave[i] == 0) stuck.add(i)
            val i = stuck[r.int(stuck.size)]
            val old = arrows[i]
            val rev = old.reversedArray()
            if (Solver.validOrient(rev, w, h)) {
                arrows[i] = rev
                val s2 = Solver.solve(arrows, w, h)
                if (s2.ok || s2.count > s.count) continue
                arrows[i] = old
            }
            if (old.size >= 4) {
                val span = old.size - 3
                val k0 = r.int(span)
                var split: Pair<IntArray, IntArray>? = null
                var q = 0
                while (q < span && split == null) {
                    split = trySplit(old, 2 + (k0 + q) % span, w, h)
                    q++
                }
                if (split != null) {
                    arrows.removeAt(i)
                    arrows.add(i, split.first)
                    arrows.add(i + 1, split.second)
                    continue
                }
            }
            arrows.removeAt(i)
        }
        if (!Solver.solve(arrows, w, h).ok) return null

        // Reach the exact arrow count.
        var guard = 0
        while (arrows.size > target && guard++ < 1000) {
            if (!joinOne(arrows, w, h, r)) {
                var best = 0
                for (i in 1 until arrows.size) if (arrows[i].size < arrows[best].size) best = i
                arrows.removeAt(best)
            }
        }
        while (arrows.size < target && guard++ < 1000) {
            if (splitOne(arrows, w, h, r)) continue
            if (addPair(arrows, w, h, mask, r)) continue
            return null
        }
        if (arrows.size != target) return null
        return arrows
    }

    private fun joinOne(arrows: ArrayList<IntArray>, w: Int, h: Int, r: Mulberry32): Boolean {
        val endAt = IntArray(w * h) { -1 }
        for (i in arrows.indices) {
            val c = arrows[i]
            endAt[c[0]] = i
            endAt[c[c.size - 1]] = i
        }
        val a = arrows.size
        val start = r.int(a)
        var tries = 0
        for (q in 0 until a) {
            val i = (start + q) % a
            val ci = arrows[i]
            for (e in 0 until 2) {
                val end = if (e == 0) ci[0] else ci[ci.size - 1]
                val ex = end % w
                val ey = end / w
                for (d in 0 until 4) {
                    val nx = ex + Dir.DX[d]
                    val ny = ey + Dir.DY[d]
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                    val nb = ny * w + nx
                    val j = endAt[nb]
                    if (j < 0 || j == i) continue
                    val cj = arrows[j]
                    val first = if (e == 0) ci.reversedArray() else ci
                    val second = if (cj[0] == nb) cj else cj.reversedArray()
                    val joined = first + second
                    for (o in 0 until 2) {
                        val cand = if (o == 0) joined else joined.reversedArray()
                        if (!Solver.validOrient(cand, w, h)) continue
                        if (++tries > 80) return false
                        val next = ArrayList<IntArray>()
                        for (k in arrows.indices) if (k != i && k != j) next.add(arrows[k])
                        next.add(cand)
                        if (Solver.solve(next, w, h).ok) {
                            arrows.clear()
                            arrows.addAll(next)
                            return true
                        }
                    }
                }
            }
        }
        return false
    }

    private fun splitOne(arrows: ArrayList<IntArray>, w: Int, h: Int, r: Mulberry32): Boolean {
        val idx = arrows.indices.filter { arrows[it].size >= 4 }.sortedWith(compareByDescending { arrows[it].size })
        val lim = min(idx.size, 12)
        for (q in 0 until lim) {
            val i = idx[q]
            val c = arrows[i]
            val span = c.size - 3
            val k0 = r.int(span)
            for (s in 0 until span) {
                val k = 2 + (k0 + s) % span
                val a0 = c.copyOfRange(0, k)
                val b0 = c.copyOfRange(k, c.size)
                for (o in 0 until 4) {
                    val a = if (o and 1 != 0) a0.reversedArray() else a0
                    val b = if (o and 2 != 0) b0.reversedArray() else b0
                    if (!Solver.validOrient(a, w, h) || !Solver.validOrient(b, w, h)) continue
                    arrows.removeAt(i)
                    arrows.add(i, a)
                    arrows.add(i + 1, b)
                    if (Solver.solve(arrows, w, h).ok) return true
                    arrows.removeAt(i)
                    arrows.removeAt(i)
                    arrows.add(i, c)
                }
            }
        }
        return false
    }

    private fun addPair(arrows: ArrayList<IntArray>, w: Int, h: Int, mask: BooleanArray, r: Mulberry32): Boolean {
        val n = w * h
        val occ = BooleanArray(n)
        for (a in arrows) for (c in a) occ[c] = true
        val start = r.int(n)
        for (q in 0 until n) {
            val c = (start + q) % n
            if (!mask[c] || occ[c]) continue
            val cx = c % w
            val cy = c / w
            for (d in 0 until 4) {
                val nx = cx + Dir.DX[d]
                val ny = cy + Dir.DY[d]
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                val nc = ny * w + nx
                if (!mask[nc] || occ[nc]) continue
                arrows.add(intArrayOf(c, nc))
                if (Solver.solve(arrows, w, h).ok) return true
                arrows.removeAt(arrows.size - 1)
            }
        }
        return false
    }

    // ---------------- checks ----------------

    /** Same string-and-hash fingerprint as `Engine.fingerprint` in the JS engine. */
    fun fingerprint(level: Level): String {
        val sb = StringBuilder()
        sb.append(level.width).append('x').append(level.height).append(':').append(level.shapeName)
            .append(':').append(level.depth).append(':')
        for (a in level.arrows) sb.append(a.joinToString(",")).append(';')
        return String.format("%08x", Difficulty.fnv1a(sb.toString()))
    }

    /** Returns a list of problems; empty means the level is valid. */
    fun validate(level: Level): List<String> {
        val errs = ArrayList<String>()
        val w = level.width
        val h = level.height
        if (level.arrows.size != Difficulty.arrowCount(level.number)) {
            errs.add("count ${level.arrows.size} != ${Difficulty.arrowCount(level.number)}")
        }
        val seen = BooleanArray(w * h)
        level.arrows.forEachIndexed { i, c ->
            if (c.size < 2) errs.add("arrow $i too short")
            for (k in c.indices) {
                val x = c[k]
                if (x < 0 || x >= w * h) { errs.add("arrow $i out of bounds"); continue }
                if (seen[x]) errs.add("overlap at $x")
                seen[x] = true
                if (!level.mask[x]) errs.add("arrow $i outside picture")
                if (k > 0) {
                    val p = c[k - 1]
                    val md = abs(x % w - p % w) + abs(x / w - p / w)
                    if (md != 1) errs.add("arrow $i not connected")
                }
            }
            if (c.size >= 2 && !Solver.validOrient(c, w, h)) errs.add("arrow $i lane hits own body")
        }
        if (!Solver.solve(level.arrows, w, h).ok) errs.add("not solvable")
        return errs
    }
}
