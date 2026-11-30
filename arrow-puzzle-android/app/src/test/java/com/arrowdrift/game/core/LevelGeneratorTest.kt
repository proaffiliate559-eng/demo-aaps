package com.arrowdrift.game.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Generates and validates all 1500 levels. This is the guarantee that every level in
 * the shipped game is solvable, unique and correctly ramped in difficulty: because
 * generation is deterministic, the boards checked here are exactly the boards players get.
 */
class LevelGeneratorTest {

    companion object {
        /** Generated once and shared by every test in this class. */
        private val levels: List<Level> by lazy {
            val t0 = System.currentTimeMillis()
            val all = (1..Level.TOTAL_LEVELS).toList().parallelStream().map { LevelGenerator.generate(it) }.toList()
            println("Generated ${all.size} levels in ${System.currentTimeMillis() - t0} ms")
            all
        }
    }

    @Test
    fun everyLevelIsStructurallyValid() {
        for (level in levels) {
            val seen = HashSet<Cell>()
            assertTrue("level ${level.number} has too few arrows", level.arrows.size >= 2)
            level.arrows.forEachIndexed { i, a ->
                assertEquals("level ${level.number}: ids must be indices", i, a.id)
                assertTrue(a.length >= 2)
                a.cells.zipWithNext().forEach { (p, q) ->
                    assertEquals("level ${level.number}: arrow ${a.id} not contiguous", 1, kotlin.math.abs(p.x - q.x) + kotlin.math.abs(p.y - q.y))
                }
                for (c in a.cells) {
                    assertTrue("level ${level.number}: out of bounds", c.x in 0 until level.width && c.y in 0 until level.height)
                    assertTrue("level ${level.number}: overlapping arrows at $c", seen.add(c))
                }
                assertFalse("level ${level.number}: arrow ${a.id} points into itself", Solver.selfBlocked(level.width, level.height, a))
            }
        }
    }

    @Test
    fun everyLevelIsSolvable() {
        for (level in levels) {
            val r = Solver.solve(level)
            assertTrue("level ${level.number} is not solvable", r.solvable)
            assertEquals(level.arrows.size, r.order.size)
            assertEquals(level.depth, r.depth)
            // Replay the solver's order move by move with the in-game lane rule.
            val occ = level.occupancy()
            for (id in r.order) {
                val a = level.arrows[id]
                assertEquals("level ${level.number}: move $id blocked on replay", -1, Solver.checkLane(level.width, level.height, occ, a).blockerId)
                for (c in a.cells) occ[c.y * level.width + c.x] = -1
            }
            assertTrue(occ.all { it == -1 })
        }
    }

    @Test
    fun everyLevelIsUnique() {
        val signatures = levels.map { it.signature() }
        assertEquals("duplicate layouts found", signatures.size, signatures.toSet().size)
    }

    @Test
    fun generationIsDeterministic() {
        for (n in listOf(1, 77, 300, 301, 999, 1234, 1500)) {
            assertEquals(LevelGenerator.generate(n).signature(), levels[n - 1].signature())
        }
    }

    @Test
    fun difficultyRampsAcrossTiers() {
        val byTier = levels.groupBy { it.tier }
        fun avg(t: Tier, f: (Level) -> Double) = byTier.getValue(t).map(f).average()
        val tiers = Tier.entries
        println("tier      arrows  depth  cells  avgLen  freeAtStart")
        for (t in tiers) {
            println(
                "%-8s %7.1f %6.1f %6.1f %7.2f %10.2f".format(
                    t.label,
                    avg(t) { it.arrows.size.toDouble() },
                    avg(t) { it.depth.toDouble() },
                    avg(t) { it.arrows.sumOf { a -> a.length }.toDouble() },
                    avg(t) { it.arrows.map { a -> a.length }.average() },
                    avg(t) { Solver.solve(it).initiallyFree.toDouble() / it.arrows.size },
                )
            )
        }
        for (i in 1 until tiers.size) {
            assertTrue(avg(tiers[i]) { it.depth.toDouble() } > avg(tiers[i - 1]) { it.depth.toDouble() })
            assertTrue(avg(tiers[i]) { it.arrows.size.toDouble() } > avg(tiers[i - 1]) { it.arrows.size.toDouble() })
        }
        println("shapes: " + levels.groupingBy { it.shape }.eachCount())
    }

    @Test
    fun printSampleBoards() {
        // Human-readable previews (shown in the test report) of a few boards from every tier.
        for (n in listOf(1, 5, 40, 150, 300, 450, 700, 900, 1100, 1300, 1500)) {
            val l = levels[n - 1]
            val grid = Array(l.height) { CharArray(l.width) { ' ' } }
            for (a in l.arrows) {
                a.cells.zipWithNext().forEach { (p, q) -> grid[p.y][p.x] = if (p.y == q.y) '-' else '|' }
                grid[a.head.y][a.head.x] = when (a.dir) { Dir.UP -> '^'; Dir.DOWN -> 'v'; Dir.LEFT -> '<'; Dir.RIGHT -> '>' }
            }
            println("Level $n (${l.tier.label}, ${l.shape}, ${l.width}x${l.height}, ${l.arrows.size} arrows, depth ${l.depth})")
            grid.forEach { println("  " + String(it).map { c -> "$c " }.joinToString("")) }
        }
    }

    @Test
    fun afterTutorialEveryLevelIsADifferentPicture() {
        for (n in Difficulty.TUTORIAL_LEVELS + 1..Level.TOTAL_LEVELS) {
            val l = levels[n - 1]
            assertTrue("level $n should be a picture, not a plain square", l.shape != Shape.RECT && l.shape != Shape.SCATTER)
            if (n > Difficulty.TUTORIAL_LEVELS + 1) {
                assertTrue("levels ${n - 1} and $n share the shape ${l.shape}", l.shape != levels[n - 2].shape)
            }
        }
        println("distinct shapes after tutorial: " + levels.drop(Difficulty.TUTORIAL_LEVELS).map { it.shape }.toSet())
    }

    @Test
    fun dangerRampStartsAtLevelSix() {
        val tutorial = levels.take(Difficulty.TUTORIAL_LEVELS)
        val six = levels[Difficulty.TUTORIAL_LEVELS]
        println("level 5: ${tutorial.last().arrows.size} arrows, level 6: ${six.arrows.size} arrows (${six.width}x${six.height}, depth ${six.depth})")
        assertTrue(six.arrows.size >= 2 * tutorial.maxOf { it.arrows.size })
        assertTrue(six.depth > tutorial.maxOf { it.depth })
        // Rolling averages keep climbing after the jump.
        val avg = { from: Int -> levels.subList(from - 1, from + 49).map { it.arrows.size }.average() }
        assertTrue(avg(6) < avg(400)); assertTrue(avg(400) < avg(900)); assertTrue(avg(900) < avg(1400))
    }

    @Test
    fun arrowCountNeverDropsAsLevelsGoUp() {
        for (n in 1..Level.TOTAL_LEVELS) {
            assertEquals("level $n arrow count", Difficulty.arrowTarget(n), levels[n - 1].arrows.size)
            if (n > 1) assertTrue("level $n has fewer arrows than level ${n - 1}", levels[n - 1].arrows.size >= levels[n - 2].arrows.size)
        }
        println("arrows: L1=${levels[0].arrows.size} L5=${levels[4].arrows.size} L6=${levels[5].arrows.size} L100=${levels[99].arrows.size} L750=${levels[749].arrows.size} L1500=${levels[1499].arrows.size}")
    }
}
