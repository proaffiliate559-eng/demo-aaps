package com.arrowlock.game.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressRepositoryTest {
    private val repo = ProgressRepository(MemoryStore())

    @Test
    fun defaults() {
        assertEquals(1, repo.unlocked)
        assertEquals(1, repo.current)
        assertTrue(repo.stars().isEmpty())
        assertNull(repo.board)
        assertEquals(Settings(sound = true, vibration = true, music = true, grid = false), repo.settings)
    }

    @Test
    fun savesBoardsStarsAndDaily() {
        repo.unlocked = 12
        repo.setStars(11, 2)
        repo.setStars(11, 1) // keeps the best
        repo.board = SavedBoard(12, setOf(3, 1, 7), hearts = 2, hints = 1, crashes = 1)
        repo.setDailyDone("2026-12-06", 3)
        repo.dailyBoard = SavedBoard(900, emptySet(), 3, 3, 0, date = "2026-12-07")
        assertEquals(12, repo.unlocked)
        assertEquals(mapOf(11 to 2), repo.stars())
        assertEquals(SavedBoard(12, setOf(1, 3, 7), 2, 1, 1), repo.board)
        assertEquals(mapOf("2026-12-06" to 3), repo.dailyDone())
        assertEquals("2026-12-07", repo.dailyBoard!!.date)
        assertTrue(repo.dailyBoard!!.removed.isEmpty())
    }

    @Test
    fun resetKeepsSettings() {
        repo.unlocked = 40
        repo.settings = Settings(sound = false, vibration = false, music = false, grid = true)
        repo.setDailyDone("2026-12-01", 2)
        repo.resetProgress()
        assertEquals(1, repo.unlocked)
        assertTrue(repo.dailyDone().isEmpty())
        assertFalse(repo.settings.sound)
        assertTrue(repo.settings.grid)
    }

    @Test
    fun corruptBoardIsIgnored() {
        val store = MemoryStore()
        store.edit { putString("board", "garbage") }
        assertNull(ProgressRepository(store).board)
    }
}
