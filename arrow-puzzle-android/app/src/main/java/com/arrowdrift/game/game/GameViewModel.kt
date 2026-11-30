package com.arrowdrift.game.game

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arrowdrift.game.audio.Haptic
import com.arrowdrift.game.audio.MusicPlayer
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

/** Destinations. HOME and PROFILE are the bottom-bar tabs; SETTINGS and its pages hang off Profile. */
enum class Screen { HOME, PROFILE, SETTINGS, GAME_SETTINGS, HOW_TO_PLAY, PRIVACY, LEVELS, GAME }

/** INTRO = the level preview card is showing and taps on the board are ignored. */
enum class Status { LOADING, INTRO, PLAYING, WON, LOST }

/** One-shot animation events for the board. */
sealed interface BoardEvent {
    data class Exit(val arrowId: Int, val freeCells: Int) : BoardEvent
    data class Bump(val arrowId: Int, val freeCells: Int, val blockerId: Int) : BoardEvent
}

data class Toast(val text: String, val error: Boolean, val id: Long = System.nanoTime())

const val MAX_LIVES = 3

/** Every level gives exactly this many hints; they do not carry over or stack up. */
const val HINTS_PER_LEVEL = 3

class GameViewModel(app: Application) : AndroidViewModel(app) {

    val repo = ProgressRepository(app)
    val sound = SoundManager(app).also {
        it.soundEnabled = repo.soundOn
        it.hapticsEnabled = repo.hapticsOn
    }
    private val music = MusicPlayer(app)

    // ---- app-level state -----------------------------------------------------------------
    var screen by mutableStateOf(Screen.HOME)
        private set
    var soundOn by mutableStateOf(repo.soundOn)
        private set
    var hapticsOn by mutableStateOf(repo.hapticsOn)
        private set
    var musicOn by mutableStateOf(repo.musicOn)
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
    var totalMistakes by mutableIntStateOf(repo.totalMistakes)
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
    var lifeLostTick by mutableIntStateOf(0)
        private set
    var toast by mutableStateOf<Toast?>(null)
        private set

    private val _events = MutableSharedFlow<BoardEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<BoardEvent> = _events

    private val bumping = HashSet<Int>()
    private var combo = 0
    private var lastRemoveAt = 0L
    private var startedAt = 0L
    private var elapsedMs = 0L
    private var loadJob: Job? = null
    private var toastJob: Job? = null

    /** Level shown on Home's "Up next" card, generated in the background. */
    var upNext by mutableStateOf<Level?>(null)
        private set

    init {
        refreshUpNext()
    }

    private fun refreshUpNext() {
        val n = currentLevel
        viewModelScope.launch {
            upNext = withContext(Dispatchers.Default) { LevelGenerator.level(n) }
        }
    }

    // ---- navigation ---------------------------------------------------------------------
    fun navigate(to: Screen) {
        sound.play(Sfx.CLICK)
        if (to != Screen.GAME) pauseClock()
        if (to == Screen.HOME) refreshUpNext()
        screen = to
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
        load((levelNumber + 1).coerceAtMost(Level.TOTAL_LEVELS), resume = true)
    }

    /** Dismisses the preview card and starts the clock. */
    fun startLevel() {
        if (status != Status.INTRO) return
        sound.play(Sfx.CLICK)
        status = Status.PLAYING
        startedAt = System.currentTimeMillis()
    }

    private fun load(number: Int, resume: Boolean) {
        loadJob?.cancel()
        levelNumber = number
        currentLevel = number
        repo.currentLevel = number
        status = Status.LOADING
        hintArrow = null
        toast = null
        bumping.clear()
        combo = 0
        loadJob = viewModelScope.launch {
            val lvl = withContext(Dispatchers.Default) { LevelGenerator.level(number) }
            val saved = if (resume) repo.loadRun(number) else null
            level = lvl
            removed = saved?.removed?.filter { it in lvl.arrows.indices }?.toSet() ?: emptySet()
            lives = saved?.lives ?: MAX_LIVES
            mistakes = MAX_LIVES - lives
            // A fresh attempt always starts with a full set of 3 hints; a resumed board keeps what was left.
            hints = if (saved != null) repo.hints.coerceIn(0, HINTS_PER_LEVEL) else HINTS_PER_LEVEL
            repo.hints = hints
            elapsedMs = 0L
            // A fresh board shows the picture preview first; a resumed one goes straight to play.
            if (removed.isEmpty()) {
                status = Status.INTRO
                startedAt = 0L
            } else {
                status = Status.PLAYING
                startedAt = System.currentTimeMillis()
            }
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
        if (status == Status.PLAYING && startedAt == 0L && screen == Screen.GAME) startedAt = System.currentTimeMillis()
        music.setPlaying(musicOn)
    }

    fun onPause() {
        pauseClock()
        music.setPlaying(false)
    }

    fun totalElapsed(): Long = elapsedMs + if (startedAt > 0) System.currentTimeMillis() - startedAt else 0

    private fun showToast(text: String, error: Boolean) {
        val t = Toast(text, error)
        toast = t
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(1800)
            if (toast?.id == t.id) toast = null
        }
    }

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
            if (removed.size == lvl.arrows.size) win() else repo.saveRun(SavedRun(levelNumber, removed, lives))
        } else {
            bumping += id
            lives -= 1
            mistakes += 1
            totalMistakes += 1
            repo.totalMistakes = totalMistakes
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
                toast = null
                pauseClock()
                viewModelScope.launch {
                    delay(700)
                    sound.play(Sfx.GAME_OVER)
                }
            } else {
                showToast("Blocked! That arrow crashed. −1 heart", error = true)
                repo.saveRun(SavedRun(levelNumber, removed, lives))
            }
        }
    }

    private fun win() {
        pauseClock()
        status = Status.WON
        hintArrow = null
        toast = null
        repo.recordCompletion(levelNumber, lives)
        stars = repo.stars()
        unlockedLevel = repo.unlockedLevel
        val next = (levelNumber + 1).coerceAtMost(Level.TOTAL_LEVELS)
        currentLevel = next
        repo.currentLevel = next
        viewModelScope.launch {
            delay(650)
            sound.play(Sfx.COMPLETE)
            sound.vibrate(Haptic.SUCCESS)
        }
    }

    fun useHint() {
        val lvl = level ?: return
        if (status != Status.PLAYING || hintArrow != null) return
        if (hints <= 0) {
            sound.play(Sfx.MISTAKE, 1.4f)
            showToast("No hints left on this level (3 per level).", error = false)
            return
        }
        // Any free arrow is safe (removing never blocks anything); pick the one that frees the most.
        val free = Solver.freeArrows(lvl, removed)
        if (free.isEmpty()) return
        hintArrow = free.maxBy { Solver.freeArrows(lvl, removed + it).size }
        hints -= 1
        repo.hints = hints
        sound.play(Sfx.HINT)
        sound.vibrate(Haptic.LIGHT)
        showToast("Hint: the glowing arrow can slide out now", error = false)
    }

    fun toggleGrid() {
        gridOn = !gridOn
        repo.gridOn = gridOn
        sound.play(Sfx.CLICK)
        if (status == Status.PLAYING) {
            showToast(if (gridOn) "Grid on: dotted lines show each arrow's path" else "Grid off", error = false)
        }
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

    fun toggleMusic() {
        musicOn = !musicOn
        repo.musicOn = musicOn
        music.setPlaying(musicOn)
        sound.play(Sfx.CLICK)
    }

    fun resetProgress() {
        repo.resetProgress()
        hints = repo.hints
        unlockedLevel = repo.unlockedLevel
        currentLevel = repo.currentLevel
        stars = repo.stars()
        totalMistakes = 0
        sound.play(Sfx.CLICK)
        refreshUpNext()
    }

    fun playStarSound(index: Int) = sound.play(Sfx.STAR, 1f + index * 0.12f)

    override fun onCleared() {
        sound.release()
        music.release()
    }
}
