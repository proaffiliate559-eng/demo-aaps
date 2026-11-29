package com.arrowdrift.game.data

import android.content.Context
import com.arrowdrift.game.core.Level

/** Snapshot of a level in progress, so the player can resume exactly where they left off. */
data class SavedRun(val level: Int, val removed: Set<Int>, val lives: Int)

/**
 * Persists all player progress automatically through SharedPreferences.
 * Writes use apply(), which is asynchronous and safe to call on every move.
 */
class ProgressRepository(context: Context) {

    private val prefs = context.getSharedPreferences("arrow_drift_progress", Context.MODE_PRIVATE)

    /** Highest level the player may open (1-based). */
    var unlockedLevel: Int
        get() = prefs.getInt(KEY_UNLOCKED, 1).coerceIn(1, Level.TOTAL_LEVELS)
        set(v) = prefs.edit().putInt(KEY_UNLOCKED, v.coerceIn(1, Level.TOTAL_LEVELS)).apply()

    /** Level shown on the Play button. */
    var currentLevel: Int
        get() = prefs.getInt(KEY_CURRENT, 1).coerceIn(1, Level.TOTAL_LEVELS)
        set(v) = prefs.edit().putInt(KEY_CURRENT, v.coerceIn(1, Level.TOTAL_LEVELS)).apply()

    var hints: Int
        get() = prefs.getInt(KEY_HINTS, STARTING_HINTS)
        set(v) = prefs.edit().putInt(KEY_HINTS, v.coerceIn(0, MAX_HINTS)).apply()

    var soundOn: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(v) = prefs.edit().putBoolean(KEY_SOUND, v).apply()

    var hapticsOn: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(v) = prefs.edit().putBoolean(KEY_HAPTICS, v).apply()

    var musicOn: Boolean
        get() = prefs.getBoolean(KEY_MUSIC, true)
        set(v) = prefs.edit().putBoolean(KEY_MUSIC, v).apply()

    /** Lifetime number of crashes, shown on the Profile screen. */
    var totalMistakes: Int
        get() = prefs.getInt(KEY_MISTAKES, 0)
        set(v) = prefs.edit().putInt(KEY_MISTAKES, v).apply()

    /** Wipes level progress but keeps the player's sound, vibration and music choices. */
    fun resetProgress() {
        prefs.edit()
            .remove(KEY_UNLOCKED).remove(KEY_CURRENT).remove(KEY_STARS).remove(KEY_COMPLETED)
            .remove(KEY_MISTAKES).remove(KEY_RUN_LEVEL).remove(KEY_RUN_REMOVED).remove(KEY_RUN_LIVES)
            .putInt(KEY_HINTS, STARTING_HINTS)
            .apply()
    }

    var gridOn: Boolean
        get() = prefs.getBoolean(KEY_GRID, false)
        set(v) = prefs.edit().putBoolean(KEY_GRID, v).apply()

    /** Stars (0..3) for every level, stored compactly as one character per level. */
    fun stars(): IntArray {
        val s = prefs.getString(KEY_STARS, "") ?: ""
        return IntArray(Level.TOTAL_LEVELS) { i -> if (i < s.length) (s[i] - '0').coerceIn(0, 3) else 0 }
    }

    fun totalStars(): Int = stars().sum()

    /** Records a completed level; keeps the best star result and unlocks the next level. */
    fun recordCompletion(level: Int, stars: Int) {
        val all = stars()
        all[level - 1] = maxOf(all[level - 1], stars)
        val next = (level + 1).coerceAtMost(Level.TOTAL_LEVELS)
        val edit = prefs.edit()
            .putString(KEY_STARS, all.joinToString("") { it.toString() })
            .putInt(KEY_UNLOCKED, maxOf(unlockedLevel, next))
            .putInt(KEY_COMPLETED, prefs.getInt(KEY_COMPLETED, 0) + 1)
        edit.apply()
        clearRun()
    }

    fun completedCount(): Int = stars().count { it > 0 }

    fun saveRun(run: SavedRun) {
        prefs.edit()
            .putInt(KEY_RUN_LEVEL, run.level)
            .putString(KEY_RUN_REMOVED, run.removed.joinToString(","))
            .putInt(KEY_RUN_LIVES, run.lives)
            .apply()
    }

    fun loadRun(level: Int): SavedRun? {
        if (prefs.getInt(KEY_RUN_LEVEL, -1) != level) return null
        val removed = prefs.getString(KEY_RUN_REMOVED, "").orEmpty()
            .split(',').mapNotNull { it.toIntOrNull() }.toSet()
        val lives = prefs.getInt(KEY_RUN_LIVES, 3)
        if (lives <= 0) return null
        return SavedRun(level, removed, lives)
    }

    fun clearRun() {
        prefs.edit().remove(KEY_RUN_LEVEL).remove(KEY_RUN_REMOVED).remove(KEY_RUN_LIVES).apply()
    }

    companion object {
        const val STARTING_HINTS = 3
        const val MAX_HINTS = 99
        private const val KEY_UNLOCKED = "unlocked"
        private const val KEY_CURRENT = "current"
        private const val KEY_HINTS = "hints"
        private const val KEY_SOUND = "sound"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_GRID = "grid"
        private const val KEY_MUSIC = "music"
        private const val KEY_MISTAKES = "mistakes_total"
        private const val KEY_STARS = "stars"
        private const val KEY_COMPLETED = "completed_total"
        private const val KEY_RUN_LEVEL = "run_level"
        private const val KEY_RUN_REMOVED = "run_removed"
        private const val KEY_RUN_LIVES = "run_lives"
    }
}
