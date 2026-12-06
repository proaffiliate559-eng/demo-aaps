package com.arrowlock.game.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arrowlock.game.core.Difficulty
import com.arrowlock.game.core.LevelGenerator
import com.arrowlock.game.core.Solver
import com.arrowlock.game.core.Tier
import com.arrowlock.game.data.ProgressRepository
import com.arrowlock.game.data.SavedBoard
import com.arrowlock.game.data.Settings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Delays used for screen changes; tests set them to zero. */
data class Timing(val winDelayMs: Long = 750, val loseDelayMs: Long = 900)

class GameViewModel(
    private val repo: ProgressRepository,
    val sound: SoundFx = SilentSound,
    private val haptics: Haptics = NoHaptics,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val clockMs: () -> Long = { System.nanoTime() / 1_000_000 },
    private val timing: Timing = Timing(),
) : ViewModel() {

    var screen by mutableStateOf(Screen.SPLASH)
        private set
    var unlocked by mutableIntStateOf(repo.unlocked)
        private set
    var settings by mutableStateOf(repo.settings)
        private set
    var dailyDone by mutableStateOf(repo.dailyDone())
        private set
    var monthOffset by mutableIntStateOf(0)
        private set
    var selectedDate by mutableStateOf(today())
        private set
    var game by mutableStateOf<GameSession?>(null)
        private set
    var win by mutableStateOf<WinInfo?>(null)
        private set
    /** Set by the activity once ads are available; the view model outlives the activity. */
    var rewardedAds: RewardedAds by mutableStateOf(NoRewardedAds)

    var toast by mutableStateOf<String?>(null)
        private set
    var toastId by mutableIntStateOf(0)
        private set
    var resetConfirm by mutableStateOf(false)
        private set

    /** Called by the activity whenever music should start or stop. */
    var onMusicSetting: (Boolean) -> Unit = {}

    val tier: Tier get() = Difficulty.tierOf(unlocked)

    // ---------------- navigation ----------------

    fun finishSplash() {
        if (screen == Screen.SPLASH) screen = Screen.HOME
    }

    fun go(target: Screen) {
        sound.tap()
        if (target == Screen.SETTINGS) resetConfirm = false
        screen = target
    }

    /** System back. Returns false when the app should close (back on Home). */
    fun back(): Boolean {
        val g = game
        when (screen) {
            Screen.SPLASH -> finishSplash()
            Screen.HOME -> return false
            Screen.DAILY, Screen.PROFILE -> screen = Screen.HOME
            Screen.SETTINGS -> screen = Screen.PROFILE
            Screen.HOW_TO, Screen.PRIVACY -> screen = Screen.SETTINGS
            Screen.GAME -> if (g != null && g.showSheet) g.showSheet = false else leaveGame()
            Screen.WIN -> winMain()
        }
        return true
    }

    fun leaveGame() {
        sound.tap()
        val back = if (game?.mode == Mode.DAILY) Screen.DAILY else Screen.HOME
        game = null
        screen = back
    }

    // ---------------- main game ----------------

    fun newGame() {
        sound.tap()
        startMain(unlocked)
    }

    fun startMain(n: Int) {
        val num = n.coerceIn(1, Difficulty.TOTAL_LEVELS)
        repo.current = num
        val saved = repo.board?.takeIf { it.level == num }
        open(GameSession(Mode.MAIN, null, num, LevelGenerator.level(num)), saved)
    }

    // ---------------- daily ----------------

    fun todayDate(): LocalDate = today()

    val viewMonth: YearMonth get() = YearMonth.from(today()).plusMonths(monthOffset.toLong())

    fun prevMonth() {
        if (monthOffset > -11) { monthOffset--; pickDefaultDay(); sound.tap() }
    }

    fun nextMonth() {
        if (monthOffset < 0) { monthOffset++; pickDefaultDay(); sound.tap() }
    }

    private fun pickDefaultDay() {
        selectedDate = if (monthOffset == 0) today() else viewMonth.atDay(1)
    }

    fun selectDate(d: LocalDate) {
        if (d.isAfter(today())) return
        selectedDate = d
        sound.tap()
    }

    fun playDaily() {
        sound.tap()
        startDaily(selectedDate)
    }

    fun startDaily(date: LocalDate) {
        val n = Difficulty.dailyLevel(date.toString())
        val saved = repo.dailyBoard?.takeIf { it.date == date.toString() }
        open(GameSession(Mode.DAILY, date, n, LevelGenerator.level(n)), saved)
    }

    fun monthDoneCount(): Int {
        val m = viewMonth
        return (1..m.lengthOfMonth()).count { dailyDone.containsKey(m.atDay(it).toString()) }
    }

    // ---------------- playing ----------------

    private fun open(s: GameSession, saved: SavedBoard?) {
        if (saved != null) {
            saved.removed.forEach { if (it < s.removed.size) s.removed[it] = true }
            s.hearts = saved.hearts.coerceIn(1, 3)
            s.hints = saved.hints.coerceIn(0, Difficulty.hintsFor(s.number))
            s.crashes = saved.crashes
        } else {
            s.showPreview = true
        }
        win = null
        game = s
        screen = Screen.GAME
        if (saved != null) persist()
    }

    fun startLevel() {
        val g = game ?: return
        sound.tap()
        g.showPreview = false
        persist()
    }

    private fun persist() {
        val g = game ?: return
        val removed = g.removed.indices.filter { g.removed[it] }.toSet()
        if (g.mode == Mode.DAILY) {
            repo.dailyBoard = SavedBoard(g.number, removed, g.hearts, g.hints, g.crashes, g.date.toString())
        } else {
            repo.board = SavedBoard(g.number, removed, g.hearts, g.hints, g.crashes)
            repo.current = g.number
        }
    }

    private fun clearSaved(g: GameSession) {
        if (g.mode == Mode.DAILY) repo.dailyBoard = null else repo.board = null
    }

    /**
     * A tap on the board at board coordinates (in cells). Snaps to the nearest cell of a remaining
     * arrow within `reach` cells.
     */
    fun tapBoard(bx: Float, by: Float, reach: Float) {
        val g = game ?: return
        if (g.over || g.showPreview || g.showSheet) return
        val level = g.level
        val w = level.width
        val busy = g.anims.filterIsInstance<BoardAnim.Exit>().map { it.arrow }.toSet()
        var best = -1
        var bd = Float.MAX_VALUE
        level.arrows.forEachIndexed { i, cells ->
            if (g.removed[i] || i in busy) return@forEachIndexed
            for (k in cells) {
                val d = hypot(k % w + 0.5f - bx, k / w + 0.5f - by)
                if (d < bd) { bd = d; best = i }
            }
        }
        if (best < 0 || bd > reach) return
        g.anims.add(BoardAnim.Ripple(bx, by))
        tapArrow(best)
    }

    fun tapArrow(i: Int) {
        val g = game ?: return
        if (g.over || g.removed[i]) return
        val info = Solver.laneInfo(g.level, g.removedArray(), i)
        val now = clockMs()
        if (info.free) {
            g.removed[i] = true
            g.combo = if (now - g.lastRemoveAt < 1300) g.combo + 1 else 0
            g.lastRemoveAt = now
            if (g.hintArrow == i) g.hintArrow = -1
            val len = g.level.arrows[i].size
            val total = info.steps + len + 1.5f
            g.anims.add(BoardAnim.Exit(i, max(380L, (total * 45).toLong()), total))
            sound.remove(g.combo)
            if (settings.vibration) haptics.tick()
            persist()
            if (g.left == 0) {
                g.over = true
                viewModelScope.launch {
                    delay(timing.winDelayMs)
                    onWin(g)
                }
            }
        } else {
            g.crashes++
            g.hearts--
            g.combo = 0
            g.heartShake++
            g.hintArrow = -1
            g.anims.add(BoardAnim.Bump(i, info.steps + 0.18f, info.blocker))
            sound.mistake()
            if (settings.vibration) haptics.crash()
            persist()
            if (g.hearts <= 0) {
                g.over = true
                clearSaved(g)
                viewModelScope.launch {
                    delay(timing.loseDelayMs)
                    if (game === g) {
                        sound.lose()
                        g.showLose = true
                    }
                }
            }
        }
    }

    fun useHint() {
        val g = game ?: return
        if (g.over) return
        if (g.hints <= 0) {
            if (rewardedAds.isReady) g.showHintAd = true
            else showToast("No hints left on this level (${Difficulty.hintsFor(g.number)} per level).")
            return
        }
        val h = Solver.hint(g.level, g.removedArray())
        if (h < 0) return
        g.hints--
        g.hintArrow = h
        sound.hint()
        persist()
    }

    /** The hint button shows an "AD" badge: hints are used up and a rewarded ad is ready. */
    val hintAdOffer: Boolean
        get() = game?.let { !it.over && it.hints <= 0 } == true && rewardedAds.isReady

    /** Ad revive in the Out of Hearts dialog: once per attempt, when an ad is ready. */
    val reviveAdOffer: Boolean
        get() = game?.let { it.showLose && !it.reviveUsed } == true && rewardedAds.isReady

    fun closeHintAd() { sound.tap(); game?.showHintAd = false }

    /** Plays a rewarded ad; when watched, gives 1 hint and uses it right away. */
    fun watchAdForHint() {
        val g = game ?: return
        g.showHintAd = false
        if (g.over || g.hints > 0) return
        if (!rewardedAds.isReady) { showToast(AD_NOT_READY); return }
        rewardedAds.show {
            if (game === g && !g.over) {
                g.hints++
                useHint()
            }
        }
    }

    /** Plays a rewarded ad; when watched, the board continues with 1 heart. */
    fun watchAdToContinue() {
        val g = game ?: return
        if (!g.showLose || g.reviveUsed) return
        if (!rewardedAds.isReady) { showToast(AD_NOT_READY); return }
        rewardedAds.show {
            if (game === g && g.showLose) {
                g.reviveUsed = true
                g.hearts = 1
                g.hintArrow = -1
                g.over = false
                g.showLose = false
                sound.hint()
                persist()
            }
        }
    }

    fun toggleGrid() {
        sound.tap()
        updateSettings(settings.copy(grid = !settings.grid))
    }

    fun setSound(on: Boolean) = updateSettings(settings.copy(sound = on)).also { sound.tap() }
    fun setVibration(on: Boolean) {
        updateSettings(settings.copy(vibration = on))
        if (on) haptics.tick()
    }

    fun setMusic(on: Boolean) {
        updateSettings(settings.copy(music = on))
        onMusicSetting(on)
    }

    private fun updateSettings(s: Settings) {
        settings = s
        repo.settings = s
    }

    fun openSheet() { sound.tap(); game?.showSheet = true }
    fun closeSheet() { sound.tap(); game?.showSheet = false }

    fun restart() {
        val g = game ?: return
        sound.tap()
        for (i in g.removed.indices) g.removed[i] = false
        g.hearts = 3; g.hints = Difficulty.hintsFor(g.number); g.crashes = 0; g.combo = 0
        g.anims.clear()
        g.hintArrow = -1
        g.over = false
        g.showLose = false
        g.showSheet = false
        g.showHintAd = false
        g.reviveUsed = false
        persist()
    }

    fun loseToMain() {
        val g = game ?: return
        sound.tap()
        clearSaved(g)
        game = null
        screen = Screen.HOME
    }

    private fun onWin(g: GameSession) {
        if (game !== g) return
        val stars = max(1, g.hearts)
        val daily = g.mode == Mode.DAILY
        if (daily) {
            repo.setDailyDone(g.date.toString(), stars)
            repo.dailyBoard = null
            dailyDone = repo.dailyDone()
        } else {
            repo.setStars(g.number, stars)
            unlocked = max(unlocked, min(Difficulty.TOTAL_LEVELS, g.number + 1))
            repo.unlocked = unlocked
            repo.current = min(Difficulty.TOTAL_LEVELS, g.number + 1)
            repo.board = null
        }
        val last = !daily && g.number == Difficulty.TOTAL_LEVELS
        val name = if (daily) prettyDate(g.date!!) else "Level ${g.number}"
        val crashes = if (g.crashes == 1) "1 crash" else "${g.crashes} crashes"
        win = WinInfo(
            title = when {
                daily -> "Challenge Completed!"
                last -> "All 1500 Cleared!"
                else -> "Level Completed!"
            },
            line = "$name · ${g.level.arrowCount} arrows · $crashes",
            stars = stars,
            button = if (daily) "Daily Challenges" else "New Game",
            daily = daily,
            level = g.level,
        )
        screen = Screen.WIN
        sound.win()
    }

    fun winNext() {
        sound.tap()
        val w = win
        game = null
        if (w != null && w.daily) {
            screen = Screen.DAILY
        } else {
            startMain(unlocked)
        }
    }

    fun winMain() {
        sound.tap()
        game = null
        screen = Screen.HOME
    }

    // ---------------- settings ----------------

    fun requestReset() { resetConfirm = true }
    fun cancelReset() { resetConfirm = false }
    fun confirmReset() {
        repo.resetProgress()
        unlocked = repo.unlocked
        dailyDone = repo.dailyDone()
        resetConfirm = false
        showToast("Progress reset")
    }

    fun showToast(msg: String) {
        toast = msg
        toastId++
    }

    fun clearToast(id: Int) {
        if (id == toastId) toast = null
    }

    companion object {
        const val AD_NOT_READY = "No video ad is available right now. Try again in a moment."

        fun prettyDate(d: LocalDate): String =
            d.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + d.dayOfMonth

        fun monthTitle(m: YearMonth): String =
            m.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + m.year
    }
}
