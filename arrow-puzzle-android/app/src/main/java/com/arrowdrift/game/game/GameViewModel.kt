package com.arrowdrift.game.game

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arrowdrift.game.audio.Haptic
import com.arrowdrift.game.audio.Sfx
import com.arrowdrift.game.audio.SoundManager
import com.arrowdrift.game.core.Level
import com.arrowdrift.game.core.LevelGenerator
import com.arrowdrift.game.core.Solver
import com.arrowdrift.game.data.ProgressRepository
import com.arrowdrift.game.data.SavedRun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { HOME, LEVELS, GAME }

enum class Status { LOADING, PLAYING, WON, LOST }

/** One-shot animation events for the board. */
sealed interface BoardEvent {
    data class Exit(val arrowId: Int, val freeCells: Int) : BoardEvent
    data class Bump(val arrowId: Int, val freeCells: Int, val blockerId: Int) : BoardEvent
}

const val MAX_LIVES = 3

class GameViewModel(app: Application) : AndroidViewModel(app) {

    val repo = ProgressRepository(app)
    val sound = SoundManager(app).also {
        it.soundEnabled = repo.soundOn
        it.hapticsEnabled = repo.hapticsOn
    }

    // ---- app-level state -----------------------------------------------------------------
    var screen by mutableStateOf(Screen.HOME)
        private set
    var soundOn by mutableStateOf(repo.soundOn)
        private set
    var hapticsOn by mutableStateOf(repo.hapticsOn)
        private set
    var gridOn by mutableStateOf(repo.gridOn)
        private set
    var hints by mutableIntStateOf(repo.hints)
        private set
    var unlockedLevel by mutableIntStateOf(repo.unlockedLevel)
        private set
    var currentLevel by mutableIntStateOf(repo.currentLevel)
        private set
    var stars by mutableStateOf(repo.stars())
        private set

    // ---- current game ----------------------------------------------------------------------
    var level by mutableStateOf<Level?>(null)
        private set
    var levelNumber by mutableIntStateOf(repo.currentLevel)
        private set
    var removed by mutableStateOf<Set<Int>>(emptySet())
        private set
    var lives by mutableIntStateOf(MAX_LIVES)
        private set
    var status by mutableStateOf(Status.LOADING)
        private set
    var hintArrow by mutableStateOf<Int?>(null)
        private set
    var mistakes by mutableIntStateOf(0)
        private set
    var elapsedMs by mutableStateOf(0L)
        private set
    /** Lives at the moment a heart was lost, so the UI can animate the breaking heart. */
    var lifeLostTick by mutableIntStateOf(0)
        private set

    private val _events = MutableSharedFlow<BoardEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<BoardEvent> = _events

    private val bumping = HashSet<Int>()
    private var combo = 0
    private var lastRemoveAt = 0L
    private var startedAt = 0L
    private var loadJob: Job? = null

    // ---- navigation ---------------------------------------------------------------------
    fun navigate(to: Screen) {
        sound.play(Sfx.CLICK)
        screen = to
        if (to != Screen.GAME) pauseClock()
    }

    fun playCurrent() = openLevel(currentLevel)

    fun openLevel(number: Int) {
        if (number > unlockedLevel) return
        sound.play(Sfx.CLICK)
        screen = Screen.GAME
        load(number, resume = true)
    }

    fun restart() {
        sound.play(Sfx.CLICK)
        repo.clearRun()
        load(levelNumber, resume = false)
    }

    fun nextLevel() {
        sound.play(Sfx.CLICK)
        val next = (levelNumber + 1).coerceAtMost(Level.TOTAL_LEVELS)
        load(next, resume = true)
    }

    private fun load(number: Int, resume: Boolean) {
        loadJob?.cancel()
        levelNumber = number
        currentLevel = number
        repo.currentLevel = number
        status = Status.LOADING
        hintArrow = null
        bumping.clear()
        combo = 0
        loadJob = viewModelScope.launch {
            val lvl = withContext(Dispatchers.Default) { LevelGenerator.level(number) }
            val saved = if (resume) repo.loadRun(number) else null
            level = lvl
            removed = saved?.removed?.filter { it in lvl.arrows.indices }?.toSet() ?: emptySet()
            lives = saved?.lives ?: MAX_LIVES
            mistakes = MAX_LIVES - lives
            elapsedMs = 0L
            startedAt = System.currentTimeMillis()
            status = Status.PLAYING
            // Warm the cache for the next board so "New Game" is instant.
            if (number < Level.TOTAL_LEVELS) launch(Dispatchers.Default) { LevelGenerator.level(number + 1) }
        }
    }

    private fun pauseClock() {
        if (status == Status.PLAYING && startedAt > 0) {
            elapsedMs += System.currentTimeMillis() - startedAt
            startedAt = 0
        }
    }

    fun onResume() {
        if (status == Status.PLAYING && startedAt == 0L) startedAt = System.currentTimeMillis()
    }

    fun onPause() = pauseClock()

    fun totalElapsed(): Long = elapsedMs + if (startedAt > 0) System.currentTimeMillis() - startedAt else 0

    // ---- gameplay -----------------------------------------------------------------------
    fun tapArrow(id: Int) {
        val lvl = level ?: return
        if (status != Status.PLAYING || id in removed || id in bumping) return
        val arrow = lvl.arrows[id]
        val occ = IntArray(lvl.width * lvl.height) { -1 }
        for (a in lvl.arrows) if (a.id !in removed) for (c in a.cells) occ[c.y * lvl.width + c.x] = a.id
        val lane = Solver.checkLane(lvl.width, lvl.height, occ, arrow)
        if (lane.blockerId == -1) {
            removed = removed + id
            if (hintArrow == id) hintArrow = null
            val now = System.currentTimeMillis()
            combo = if (now - lastRemoveAt < 1400) (combo + 1).coerceAtMost(8) else 0
            lastRemoveAt = now
            sound.play(Sfx.REMOVE, 1f + combo * 0.06f)
            sound.vibrate(Haptic.LIGHT)
            _events.tryEmit(BoardEvent.Exit(id, lane.freeCells))
            if (removed.size == lvl.arrows.size) {
                win()
            } else {
                repo.saveRun(SavedRun(levelNumber, removed, lives))
            }
        } else {
            bumping += id
            lives -= 1
            mistakes += 1
            lifeLostTick++
            combo = 0
            sound.play(Sfx.TAP)
            sound.play(Sfx.MISTAKE)
            sound.vibrate(Haptic.ERROR)
            _events.tryEmit(BoardEvent.Bump(id, lane.freeCells, lane.blockerId))
            viewModelScope.launch {
                delay(520)
                bumping -= id
            }
            if (lives <= 0) {
                repo.clearRun()
                status = Status.LOST
                pauseClock()
                viewModelScope.launch {
                    delay(700)
                    sound.play(Sfx.GAME_OVER)
                }
            } else {
                repo.saveRun(SavedRun(levelNumber, removed, lives))
            }
        }
    }

    private fun win() {
        pauseClock()
        status = Status.WON
        hintArrow = null
        repo.recordCompletion(levelNumber, lives)
        repo.hints = repo.hints + 1
        hints = repo.hints
        stars = repo.stars()
        unlockedLevel = repo.unlockedLevel
        val next = (levelNumber + 1).coerceAtMost(Level.TOTAL_LEVELS)
        currentLevel = next
        repo.currentLevel = next
        viewModelScope.launch {
            delay(450)
            sound.play(Sfx.COMPLETE)
            sound.vibrate(Haptic.SUCCESS)
        }
    }

    fun useHint() {
        val lvl = level ?: return
        if (status != Status.PLAYING) return
        if (hintArrow != null) return
        if (hints <= 0) {
            sound.play(Sfx.MISTAKE, 1.4f)
            return
        }
        // Any free arrow is a safe move (removal never blocks anything), but prefer the
        // one that unblocks the most others so the hint feels genuinely helpful.
        val free = Solver.freeArrows(lvl, removed)
        if (free.isEmpty()) return
        val best = free.maxBy { candidate ->
            Solver.freeArrows(lvl, removed + candidate).size
        }
        hintArrow = best
        hints -= 1
        repo.hints = hints
        sound.play(Sfx.HINT)
        sound.vibrate(Haptic.LIGHT)
    }

    fun toggleGrid() {
        gridOn = !gridOn
        repo.gridOn = gridOn
        sound.play(Sfx.CLICK)
    }

    fun toggleSound() {
        soundOn = !soundOn
        repo.soundOn = soundOn
        sound.soundEnabled = soundOn
        sound.play(Sfx.CLICK)
    }

    fun toggleHaptics() {
        hapticsOn = !hapticsOn
        repo.hapticsOn = hapticsOn
        sound.hapticsEnabled = hapticsOn
        sound.play(Sfx.CLICK)
        sound.vibrate(Haptic.LIGHT)
    }

    fun playStarSound(index: Int) = sound.play(Sfx.STAR, 1f + index * 0.12f)

    override fun onCleared() {
        sound.release()
    }
}
