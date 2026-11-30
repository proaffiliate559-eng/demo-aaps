package com.arrowdrift.game.core

import kotlin.math.abs
import kotlin.random.Random

/**
 * Deterministic procedural level generator.
 *
 * Each level number maps to a fixed seed, so level N is always the same board on every
 * device and no level data has to be shipped. Every board is built in three steps:
 *
 * 1. Carve the silhouette mask and grow random snake-shaped arrows through it.
 * 2. Orient every arrow so its exit lane never runs into its own body.
 * 3. Run the exact [Solver]; while some arrows are deadlocked in a cycle, repair the
 *    board by flipping, splitting or (as a last resort) removing a deadlocked arrow.
 *
 * Several candidates are built per level and the one whose dependency depth best
 * matches the level's target difficulty is kept. Only fully solvable boards are ever
 * returned.
 */
object LevelGenerator {

    private val cache = object : LinkedHashMap<Int, Level>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Level>?) = size > 12
    }

    fun seedFor(number: Int): Long = number.toLong() * -0x61c8864680b583ebL + 0x2545F4914F6CDD1DL

    fun level(number: Int): Level = synchronized(cache) {
        cache.getOrPut(number) { generate(number) }
    }

    fun generate(number: Int): Level {
        val seed = seedFor(number)
        val spec = Difficulty.specFor(number, seed)
        val rng = Random(seed)
        var best: Built? = null
        var bestScore = Double.MAX_VALUE
        var attempts = 0
        var relax = 0
        while (best == null || attempts < spec.candidates) {
            attempts++
            // In the (very unlikely) case nothing valid comes out, gradually relax density.
            if (best == null && attempts % 25 == 0) relax++
            if (attempts > 400) error("level $number could not be generated")
            val built = build(spec, rng, relax) ?: continue
            val score = abs(built.depth - spec.targetDepth) * 8.0 - built.coverage * 6.0
            if (score < bestScore) {
                bestScore = score
                best = built
            }
        }
        val b = best!!
        return Level(
            number, spec.width, spec.height, b.arrows, b.depth, spec.shape, b.mask,
            if (spec.shape == Shape.BUNNY) Shape.bunnyHole(spec.width, spec.height) else null,
        )
    }

    private class Built(val arrows: List<Arrow>, val depth: Int, val coverage: Double, val mask: BooleanArray)

    private fun build(spec: LevelSpec, rng: Random, relax: Int): Built? {
        val w = spec.width
        val h = spec.height
        val mask = spec.shape.mask(w, h, rng)
        val activeCells = (0 until w * h).filter { mask[it] }
        if (activeCells.size < 6) return null
        val density = (spec.density - relax * 0.05f).coerceAtLeast(0.4f)

        // ---- 1. grow snakes ------------------------------------------------------------
        val owner = IntArray(w * h) { -1 }
        val paths = ArrayList<MutableList<Cell>>()
        val target = (activeCells.size * density).toInt()
        var covered = 0
        fun free(c: Cell) = c.x in 0 until w && c.y in 0 until h && mask[c.y * w + c.x] && owner[c.y * w + c.x] == -1

        for (idx in activeCells.shuffled(rng)) {
            if (covered >= target) break
            if (owner[idx] != -1) continue
            val start = Cell(idx % w, idx / w)
            val len = rng.nextInt(spec.minLen, spec.maxLen + 1)
            val path = ArrayDeque<Cell>().apply { add(start) }
            val pid = paths.size
            owner[idx] = pid
            var headDir = Dir.entries[rng.nextInt(4)]
            var tailDir = Dir.entries[rng.nextInt(4)]
            while (path.size < len) {
                val nextHead = pickNext(path.last(), headDir, spec.straightness, rng, ::free)
                if (nextHead != null) {
                    headDir = Dir.of(nextHead.x - path.last().x, nextHead.y - path.last().y)
                    path.addLast(nextHead)
                    owner[nextHead.y * w + nextHead.x] = pid
                    continue
                }
                val nextTail = pickNext(path.first(), tailDir, spec.straightness, rng, ::free) ?: break
                tailDir = Dir.of(nextTail.x - path.first().x, nextTail.y - path.first().y)
                path.addFirst(nextTail)
                owner[nextTail.y * w + nextTail.x] = pid
            }
            if (path.size >= 2) {
                paths += path.toMutableList()
                covered += path.size
            } else {
                owner[idx] = -1
            }
        }

        // Fill single-cell holes on dense boards by extending a neighbouring arrow.
        if (density >= 0.9f) {
            for (idx in activeCells) {
                if (owner[idx] != -1) continue
                val c = Cell(idx % w, idx / w)
                for (d in Dir.entries.shuffled(rng)) {
                    val n = c + d
                    if (n.x !in 0 until w || n.y !in 0 until h) continue
                    val pid = owner[n.y * w + n.x]
                    if (pid < 0) continue
                    val p = paths[pid]
                    if (p.size > spec.maxLen) continue
                    when (n) {
                        p.last() -> p.add(c)
                        p.first() -> p.add(0, c)
                        else -> continue
                    }
                    owner[idx] = pid
                    covered++
                    break
                }
            }
        }

        // ---- 2. orient -------------------------------------------------------------------
        val arrows = ArrayList<Arrow>()
        fun addOriented(cells: List<Cell>) {
            val options = listOf(cells, cells.reversed()).shuffled(rng)
                .map { Arrow(0, it) }
                .filter { !Solver.selfBlocked(w, h, it) }
            if (options.isNotEmpty()) {
                arrows += options.first()
            } else if (cells.size >= 4) {
                addOriented(cells.subList(0, cells.size / 2))
                addOriented(cells.subList(cells.size / 2, cells.size))
            }
        }
        paths.forEach { addOriented(it) }
        fun reindex(list: List<Arrow>) = list.mapIndexed { i, a -> Arrow(i, a.cells) }
        var current = reindex(arrows)

        // ---- 3. validate & repair --------------------------------------------------------
        var result = Solver.solve(w, h, current)
        var guard = 0
        var failures = 0
        while (!result.solvable && guard++ < 400) {
            val victimId = result.stuck[rng.nextInt(result.stuck.size)]
            val victim = current[victimId]
            val flipped = Arrow(victimId, victim.cells.reversed())
            var improved = false
            if (!Solver.selfBlocked(w, h, flipped)) {
                val trial = current.toMutableList().also { it[victimId] = flipped }
                val r = Solver.solve(w, h, trial)
                if (r.order.size > result.order.size) {
                    current = trial
                    result = r
                    improved = true
                }
            }
            if (improved) {
                failures = 0
                continue
            }
            failures++
            if (failures < 3) continue
            failures = 0
            val next = current.toMutableList()
            next.removeAt(victimId)
            if (victim.length >= 4) {
                val half = victim.length / 2
                for (part in listOf(victim.cells.subList(0, half), victim.cells.subList(half, victim.length))) {
                    val opts = listOf(part, part.reversed()).shuffled(rng).map { Arrow(0, it) }
                        .filter { !Solver.selfBlocked(w, h, it) }
                    if (opts.isNotEmpty()) next += opts.first()
                }
            }
            current = reindex(next)
            result = Solver.solve(w, h, current)
        }
        if (!result.solvable || current.size < 2) return null

        // ---- 4. hit the exact arrow count for this level -----------------------------------
        current = adjustCount(w, h, current, spec.targetArrows, spec.maxLen + 3, rng) ?: return null
        result = Solver.solve(w, h, current)
        if (!result.solvable) return null

        val coverage = current.sumOf { it.length }.toDouble() / activeCells.size
        if (coverage < density * 0.85) return null
        return Built(current, result.depth, coverage, mask)
    }

    /**
     * Splits long arrows (to add arrows) or joins touching ones (to remove arrows) until the
     * board has exactly [target] arrows. Every change is kept only if the board stays solvable.
     */
    private fun adjustCount(w: Int, h: Int, start: List<Arrow>, target: Int, maxJoined: Int, rng: Random): List<Arrow>? {
        fun reindex(list: List<Arrow>) = list.mapIndexed { i, a -> Arrow(i, a.cells) }
        fun oriented(cells: List<Cell>): List<Arrow> =
            listOf(cells, cells.reversed()).shuffled(rng).map { Arrow(0, it) }.filter { !Solver.selfBlocked(w, h, it) }
        fun adjacent(a: Cell, b: Cell) = kotlin.math.abs(a.x - b.x) + kotlin.math.abs(a.y - b.y) == 1
        var cur = start
        var guard = 0
        while (cur.size != target && guard++ < 600) {
            var changed = false
            if (cur.size < target) {
                // Split one of the longest arrows into two pieces of at least two cells.
                val candidates = cur.filter { it.length >= 4 }.map { it to it.length + rng.nextInt(3) }.sortedByDescending { it.second }.map { it.first }.take(8)
                loop@ for (a in candidates) {
                    val cut = (a.length / 2 + rng.nextInt(-1, 2)).coerceIn(2, a.length - 2)
                    for (p1 in oriented(a.cells.subList(0, cut))) for (p2 in oriented(a.cells.subList(cut, a.length))) {
                        val trial = reindex(cur.filter { it !== a } + p1 + p2)
                        if (Solver.solve(w, h, trial).solvable) { cur = trial; changed = true; break@loop }
                    }
                }
            } else {
                // Join two arrows whose ends touch into one longer arrow.
                val order = cur.shuffled(rng)
                loop@ for (a in order) for (b in order) {
                    if (a === b || a.length + b.length > maxJoined) continue
                    val joined = when {
                        adjacent(a.cells.last(), b.cells.first()) -> a.cells + b.cells
                        adjacent(a.cells.last(), b.cells.last()) -> a.cells + b.cells.reversed()
                        adjacent(a.cells.first(), b.cells.first()) -> a.cells.reversed() + b.cells
                        else -> continue
                    }
                    for (j in oriented(joined)) {
                        val trial = reindex(cur.filter { it !== a && it !== b } + j)
                        if (Solver.solve(w, h, trial).solvable) { cur = trial; changed = true; break@loop }
                    }
                }
            }
            if (!changed) return null
        }
        return if (cur.size == target) cur else null
    }

    private inline fun pickNext(
        from: Cell,
        dir: Dir,
        straightness: Float,
        rng: Random,
        free: (Cell) -> Boolean,
    ): Cell? {
        val straight = from + dir
        if (free(straight) && rng.nextFloat() < straightness) return straight
        val options = Dir.entries.map { from + it }.filter(free)
        if (options.isEmpty()) return null
        return options[rng.nextInt(options.size)]
    }
}
