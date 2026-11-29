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
            val score = abs(built.depth - spec.targetDepth) * 8.0 +
                (if (spec.targetArrows > 0) abs(built.arrows.size - spec.targetArrows) * 0.6 else 0.0) - built.coverage * 6.0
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

        val coverage = current.sumOf { it.length }.toDouble() / activeCells.size
        if (coverage < density * 0.85) return null
        return Built(current, result.depth, coverage, mask)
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
