package com.arrowlock.game.data

/** Minimal key-value storage so the repository can be tested without Android. */
interface KeyValueStore {
    fun getInt(key: String, def: Int): Int
    fun getString(key: String): String?
    fun getBoolean(key: String, def: Boolean): Boolean
    fun edit(block: Editor.() -> Unit)

    interface Editor {
        fun putInt(key: String, value: Int)
        fun putString(key: String, value: String?)
        fun putBoolean(key: String, value: Boolean)
        fun clear()
    }
}

class MemoryStore : KeyValueStore {
    val map = HashMap<String, Any?>()
    override fun getInt(key: String, def: Int) = map[key] as? Int ?: def
    override fun getString(key: String) = map[key] as? String
    override fun getBoolean(key: String, def: Boolean) = map[key] as? Boolean ?: def
    override fun edit(block: KeyValueStore.Editor.() -> Unit) {
        object : KeyValueStore.Editor {
            override fun putInt(key: String, value: Int) { map[key] = value }
            override fun putString(key: String, value: String?) { if (value == null) map.remove(key) else map[key] = value }
            override fun putBoolean(key: String, value: Boolean) { map[key] = value }
            override fun clear() { map.clear() }
        }.block()
    }
}

/** A board in progress: which arrows are gone, hearts, hints left and crashes so far. */
data class SavedBoard(
    val level: Int,
    val removed: Set<Int>,
    val hearts: Int,
    val hints: Int,
    val crashes: Int,
    val date: String? = null,
) {
    fun encode(): String = listOf(date ?: "", level, hearts, hints, crashes, removed.sorted().joinToString(","))
        .joinToString(";")

    companion object {
        fun decode(s: String?): SavedBoard? {
            if (s.isNullOrEmpty()) return null
            return try {
                val p = s.split(';')
                SavedBoard(
                    level = p[1].toInt(),
                    hearts = p[2].toInt(),
                    hints = p[3].toInt(),
                    crashes = p[4].toInt(),
                    removed = if (p[5].isEmpty()) emptySet() else p[5].split(',').map { it.toInt() }.toSet(),
                    date = p[0].ifEmpty { null },
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

data class Settings(val sound: Boolean = true, val vibration: Boolean = true, val music: Boolean = true, val grid: Boolean = false)

/** Everything the game saves, stored on the device only. */
class ProgressRepository(private val store: KeyValueStore) {

    var unlocked: Int
        get() = store.getInt(K_UNLOCKED, 1)
        set(v) = store.edit { putInt(K_UNLOCKED, v) }

    var current: Int
        get() = store.getInt(K_CURRENT, 1)
        set(v) = store.edit { putInt(K_CURRENT, v) }

    fun stars(): Map<Int, Int> = decodeMap(store.getString(K_STARS)).mapKeys { it.key.toInt() }

    fun setStars(level: Int, stars: Int) {
        val m = stars().toMutableMap()
        m[level] = maxOf(m[level] ?: 0, stars)
        store.edit { putString(K_STARS, m.entries.joinToString(",") { "${it.key}:${it.value}" }) }
    }

    var board: SavedBoard?
        get() = SavedBoard.decode(store.getString(K_BOARD))
        set(v) = store.edit { putString(K_BOARD, v?.encode()) }

    fun dailyDone(): Map<String, Int> = decodeMap(store.getString(K_DAILY_DONE))

    fun setDailyDone(date: String, stars: Int) {
        val m = dailyDone().toMutableMap()
        m[date] = maxOf(m[date] ?: 0, stars)
        store.edit { putString(K_DAILY_DONE, m.entries.joinToString(",") { "${it.key}:${it.value}" }) }
    }

    var dailyBoard: SavedBoard?
        get() = SavedBoard.decode(store.getString(K_DAILY_BOARD))
        set(v) = store.edit { putString(K_DAILY_BOARD, v?.encode()) }

    var settings: Settings
        get() = Settings(
            sound = store.getBoolean(K_SOUND, true),
            vibration = store.getBoolean(K_VIBRATION, true),
            music = store.getBoolean(K_MUSIC, true),
            grid = store.getBoolean(K_GRID, false),
        )
        set(s) = store.edit {
            putBoolean(K_SOUND, s.sound)
            putBoolean(K_VIBRATION, s.vibration)
            putBoolean(K_MUSIC, s.music)
            putBoolean(K_GRID, s.grid)
        }

    /** Clears unlocked levels, stars, boards and daily results. Settings are kept. */
    fun resetProgress() {
        val keep = settings
        store.edit { clear() }
        settings = keep
    }

    private fun decodeMap(s: String?): Map<String, Int> {
        if (s.isNullOrEmpty()) return emptyMap()
        return s.split(',').mapNotNull {
            val i = it.lastIndexOf(':')
            if (i <= 0) null else it.substring(0, i) to (it.substring(i + 1).toIntOrNull() ?: return@mapNotNull null)
        }.toMap()
    }

    companion object {
        private const val K_UNLOCKED = "unlocked"
        private const val K_CURRENT = "current"
        private const val K_STARS = "stars"
        private const val K_BOARD = "board"
        private const val K_DAILY_DONE = "daily_done"
        private const val K_DAILY_BOARD = "daily_board"
        private const val K_SOUND = "sound"
        private const val K_VIBRATION = "vibration"
        private const val K_MUSIC = "music"
        private const val K_GRID = "grid"
    }
}
