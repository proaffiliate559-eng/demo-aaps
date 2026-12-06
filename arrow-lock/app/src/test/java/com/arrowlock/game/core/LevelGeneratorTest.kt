package com.arrowlock.game.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelGeneratorTest {

    /** Regenerates all 1500 levels and checks each one is valid, solvable and has the exact arrow count. */
    @Test
    fun allLevelsAreValidSolvableAndExact() {
        val problems = ArrayList<String>()
        var prevCount = 0
        var prevShape = ""
        for (n in 1..Difficulty.TOTAL_LEVELS) {
            val level = LevelGenerator.generate(n)
            val errs = LevelGenerator.validate(level).toMutableList()
            if (level.arrows.size != Difficulty.arrowCount(n)) errs.add("wrong count")
            if (Difficulty.baseCount(n) < prevCount) errs.add("base arrow count decreased")
            if (n > 6 && level.shapeName == prevShape) errs.add("same shape as previous level")
            if (level.width > 28 || level.height > 38) errs.add("board too big")
            if (errs.isNotEmpty()) problems.add("Level $n: ${errs.joinToString()}")
            prevCount = Difficulty.baseCount(n)
            prevShape = level.shapeName
        }
        assertTrue(problems.take(20).joinToString("\n"), problems.isEmpty())
    }

    /** The Android generator must build exactly the same boards as the browser version. */
    @Test
    fun matchesBrowserEngineFingerprints() {
        val stream = javaClass.classLoader!!.getResourceAsStream("level-fingerprints.txt")
        val expected = stream.bufferedReader().readLines().filter { it.isNotBlank() }
        assertEquals(Difficulty.TOTAL_LEVELS, expected.size)
        val mismatches = ArrayList<Int>()
        for (line in expected) {
            val (n, fp) = line.split(' ')
            if (LevelGenerator.fingerprint(LevelGenerator.level(n.toInt())) != fp) mismatches.add(n.toInt())
        }
        assertTrue("Levels differing from the JS engine: ${mismatches.take(30)}", mismatches.isEmpty())
    }

    @Test
    fun arrowCountsMatchSpec() {
        assertEquals(listOf(3, 4, 5, 6, 8), (1..5).map { Difficulty.arrowCount(it) })
        assertEquals(28, Difficulty.arrowCount(6))
        assertEquals(42, Difficulty.arrowCount(10)) // first Danger level
        assertEquals(32, Difficulty.arrowCount(11))
        assertEquals(120, Difficulty.arrowCount(1499))
        assertEquals(150, Difficulty.arrowCount(1500))
        for (n in 2..Difficulty.TOTAL_LEVELS) assertTrue(Difficulty.baseCount(n) >= Difficulty.baseCount(n - 1))
        for (n in 6..Difficulty.TOTAL_LEVELS) assertTrue(Difficulty.arrowCount(n) >= 28)
        assertEquals(listOf(10, 15, 20, 25), (6..25).filter { Difficulty.isDanger(it) })
    }

    @Test
    fun tiersAndSeeds() {
        assertEquals(Tier.EASY, Difficulty.tierOf(5))
        assertEquals(Tier.HARD, Difficulty.tierOf(6))
        assertEquals(Tier.HARD, Difficulty.tierOf(300))
        assertEquals(Tier.EXPERT, Difficulty.tierOf(301))
        // (1 * 2654435761) XOR 0x5bd1e995 as unsigned 32-bit
        assertEquals(((2654435761L xor 0x5bd1e995L) and 0xFFFFFFFFL), Difficulty.levelSeed(1).toLong() and 0xFFFFFFFFL)
    }

    @Test
    fun mulberryMatchesReferenceValues() {
        // Reference values from the JS implementation: mulberry32(42) first three outputs.
        val r = Mulberry32(42)
        assertEquals(0.6011037519201636, r.next(), 0.0)
        assertEquals(0.44829055899754167, r.next(), 0.0)
        assertEquals(0.8524657934904099, r.next(), 0.0)
    }

    @Test
    fun dailyLevelsAreExpertAndStable() {
        val a = Difficulty.dailyLevel("2026-12-06")
        assertTrue(a in 751..1500)
        assertEquals(a, Difficulty.dailyLevel("2026-12-06"))
        assertNotEquals(Difficulty.dailyLevel("2026-12-06"), Difficulty.dailyLevel("2026-12-07"))
    }

    @Test
    fun hintPicksAFreeArrow() {
        val level = LevelGenerator.level(40)
        val removed = BooleanArray(level.arrowCount)
        val h = Solver.hint(level, removed)
        assertTrue(h >= 0)
        assertTrue(Solver.laneInfo(level, removed, h).free)
    }

    @Test
    fun greedyPlayClearsEveryLevelSample() {
        for (n in listOf(1, 5, 6, 77, 400, 751, 1500)) {
            val level = LevelGenerator.level(n)
            val removed = BooleanArray(level.arrowCount)
            var left = level.arrowCount
            while (left > 0) {
                val free = Solver.freeSet(level, removed)
                assertTrue("Level $n stuck", free.isNotEmpty())
                for (f in free) { removed[f] = true; left-- }
            }
        }
    }
}
