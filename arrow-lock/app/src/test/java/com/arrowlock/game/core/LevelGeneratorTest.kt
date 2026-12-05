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
            if (level.arrows.size < prevCount) errs.add("arrow count decreased")
            if (n > 6 && level.shapeName == prevShape) errs.add("same shape as previous level")
            if (level.width > 20 || level.height > 28) errs.add("board too big")
            if (errs.isNotEmpty()) problems.add("Level $n: ${errs.joinToString()}")
            prevCount = level.arrows.size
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
        assertEquals(20, Difficulty.arrowCount(6))
        assertEquals(110, Difficulty.arrowCount(1500))
        for (n in 2..Difficulty.TOTAL_LEVELS) assertTrue(Difficulty.arrowCount(n) >= Difficulty.arrowCount(n - 1))
    }

    @Test
    fun tiersAndSeeds() {
        assertEquals(Tier.EASY, Difficulty.tierOf(15))
        assertEquals(Tier.HARD, Difficulty.tierOf(16))
        assertEquals(Tier.HARD, Difficulty.tierOf(750))
        assertEquals(Tier.EXPERT, Difficulty.tierOf(751))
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
