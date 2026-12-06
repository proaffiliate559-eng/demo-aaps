package com.arrowlock.game.game

import com.arrowlock.game.core.Difficulty
import com.arrowlock.game.core.Solver
import com.arrowlock.game.data.MemoryStore
import com.arrowlock.game.data.ProgressRepository
import com.arrowlock.game.data.SavedBoard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private lateinit var repo: ProgressRepository
    private lateinit var vm: GameViewModel
    private val today = LocalDate.of(2026, 12, 6)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = ProgressRepository(MemoryStore())
        vm = GameViewModel(repo, today = { today }, timing = Timing(0, 0))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun clearBoard() {
        while (true) {
            val g = vm.game ?: return
            if (g.left == 0) return
            vm.tapArrow(Solver.freeSet(g.level, g.removedArray()).first())
        }
    }

    private fun blockedArrow(): Int {
        val g = vm.game!!
        return g.level.arrows.indices.first { !g.removed[it] && !Solver.laneInfo(g.level, g.removedArray(), it).free }
    }

    @Test
    fun splashThenHomeAndNewGameShowsPreview() {
        assertEquals(Screen.SPLASH, vm.screen)
        vm.finishSplash()
        assertEquals(Screen.HOME, vm.screen)
        vm.newGame()
        assertEquals(Screen.GAME, vm.screen)
        assertTrue(vm.game!!.showPreview)
        assertEquals(1, vm.game!!.number)
    }

    @Test
    fun winningUnlocksNextLevelWithStars() {
        vm.newGame(); vm.startLevel()
        clearBoard()
        assertEquals(Screen.WIN, vm.screen)
        val w = vm.win!!
        assertEquals("Level Completed!", w.title)
        assertEquals(3, w.stars)
        assertEquals("Level 1 · 3 arrows · 0 crashes", w.line)
        assertEquals(2, vm.unlocked)
        assertEquals(2, repo.unlocked)
        assertEquals(mapOf(1 to 3), repo.stars())
        assertNull(repo.board)
        vm.winNext()
        assertEquals(2, vm.game!!.number)
    }

    @Test
    fun crashCostsAHeartAndStarsEqualHeartsLeft() {
        vm.startMain(2); vm.startLevel()
        vm.tapArrow(blockedArrow())
        assertEquals(2, vm.game!!.hearts)
        assertEquals(1, vm.game!!.crashes)
        assertEquals(2, repo.board!!.hearts)
        clearBoard()
        assertEquals(2, vm.win!!.stars)
        assertTrue(vm.win!!.line.endsWith("1 crash"))
    }

    @Test
    fun threeCrashesShowOutOfHearts() {
        vm.startMain(40); vm.startLevel()
        repeat(3) { vm.tapArrow(blockedArrow()) }
        assertTrue(vm.game!!.showLose)
        assertTrue(vm.game!!.over)
        vm.restart()
        assertEquals(3, vm.game!!.hearts)
        assertFalse(vm.game!!.showLose)
        repeat(3) { vm.tapArrow(blockedArrow()) }
        vm.loseToMain()
        assertEquals(Screen.HOME, vm.screen)
        assertNull(repo.board)
    }

    @Test
    fun threeHintsWhileLearningThenOne() {
        vm.startMain(3); vm.startLevel()
        assertEquals(3, vm.game!!.hints)
        vm.startMain(30); vm.startLevel()
        assertEquals(1, vm.game!!.hints)
        repeat(1) {
            vm.useHint()
            val h = vm.game!!.hintArrow
            assertTrue(Solver.laneInfo(vm.game!!.level, vm.game!!.removedArray(), h).free)
        }
        assertEquals(0, vm.game!!.hints)
        vm.useHint()
        assertEquals("No hints left on this level (1 per level).", vm.toast)
    }

    @Test
    fun resumingSkipsPreviewAndKeepsHints() {
        repo.board = SavedBoard(7, setOf(0), hearts = 2, hints = 1, crashes = 1)
        repo.unlocked = 7
        vm = GameViewModel(repo, today = { today }, timing = Timing(0, 0))
        vm.newGame()
        val g = vm.game!!
        assertFalse(g.showPreview)
        assertEquals(2, g.hearts)
        assertEquals(1, g.hints)
        assertTrue(g.removed[0])
    }

    @Test
    fun dailyChallengeIsSeparateFromMainProgress() {
        vm.go(Screen.DAILY)
        assertEquals(today, vm.selectedDate)
        vm.playDaily()
        val g = vm.game!!
        assertEquals(Mode.DAILY, g.mode)
        assertEquals(Difficulty.dailyLevel("2026-12-06"), g.number)
        assertTrue(g.number in 751..1500)
        vm.startLevel()
        clearBoard()
        assertEquals("Challenge Completed!", vm.win!!.title)
        assertEquals("Daily Challenges", vm.win!!.button)
        assertTrue(vm.win!!.line.startsWith("December 6"))
        assertEquals(1, vm.unlocked)
        assertEquals(3, repo.dailyDone()["2026-12-06"])
        vm.winNext()
        assertEquals(Screen.DAILY, vm.screen)
        assertEquals(1, vm.monthDoneCount())
    }

    @Test
    fun calendarLimits() {
        vm.selectDate(today.plusDays(1))
        assertEquals(today, vm.selectedDate)
        vm.nextMonth()
        assertEquals(0, vm.monthOffset)
        repeat(20) { vm.prevMonth() }
        assertEquals(-11, vm.monthOffset)
        assertEquals(today.minusMonths(11).withDayOfMonth(1), vm.selectedDate)
    }

    @Test
    fun backNavigation() {
        vm.finishSplash()
        vm.go(Screen.PROFILE); vm.go(Screen.SETTINGS); vm.go(Screen.PRIVACY)
        assertTrue(vm.back()); assertEquals(Screen.SETTINGS, vm.screen)
        assertTrue(vm.back()); assertEquals(Screen.PROFILE, vm.screen)
        assertTrue(vm.back()); assertEquals(Screen.HOME, vm.screen)
        assertFalse(vm.back())
    }

    @Test
    fun settingsPersistAndResetClearsProgress() {
        vm.setSound(false); vm.toggleGrid(); vm.setMusic(false)
        assertFalse(repo.settings.sound)
        assertTrue(repo.settings.grid)
        assertFalse(repo.settings.music)
        repo.unlocked = 50
        vm.confirmReset()
        assertEquals(1, vm.unlocked)
        assertFalse(repo.settings.sound)
        assertNotNull(vm.toast)
    }

    @Test
    fun tapSnapsToNearestArrowCell() {
        vm.startMain(1); vm.startLevel()
        val g = vm.game!!
        val free = Solver.freeSet(g.level, g.removedArray()).first()
        val cell = g.level.arrows[free][0]
        vm.tapBoard(cell % g.level.width + 0.6f, cell / g.level.width + 0.4f, 0.85f)
        assertTrue(g.removed[free])
        // far outside the board: ignored
        val before = g.left
        vm.tapBoard(-10f, -10f, 0.85f)
        assertEquals(before, g.left)
    }

    @Test
    fun rewardedAdGivesAHintWhenHintsRunOut() {
        val ads = FakeRewardedAds(ready = false)
        vm.rewardedAds = ads
        vm.startMain(30); vm.startLevel()
        vm.useHint()
        assertEquals(0, vm.game!!.hints)
        assertFalse(vm.hintAdOffer)
        vm.useHint() // no ad ready: just the toast
        assertFalse(vm.game!!.showHintAd)
        assertEquals("No hints left on this level (1 per level).", vm.toast)

        ads.isReady = true
        assertTrue(vm.hintAdOffer)
        vm.useHint() // opens the offer, does not play the ad by itself
        assertTrue(vm.game!!.showHintAd)
        assertEquals(0, ads.shows)
        vm.watchAdForHint()
        assertEquals(1, ads.shows)
        assertFalse(vm.game!!.showHintAd)
        assertEquals(0, vm.game!!.hints) // the earned hint was used at once
        val h = vm.game!!.hintArrow
        assertTrue(Solver.laneInfo(vm.game!!.level, vm.game!!.removedArray(), h).free)
    }

    @Test
    fun skippedAdGivesNoHint() {
        val ads = FakeRewardedAds().apply { watchToEnd = false }
        vm.rewardedAds = ads
        vm.startMain(30); vm.startLevel()
        vm.useHint()
        val shown = vm.game!!.hintArrow
        vm.useHint()
        vm.watchAdForHint()
        assertEquals(1, ads.shows)
        assertEquals(shown, vm.game!!.hintArrow) // no new hint
        assertEquals(0, vm.game!!.hints)
    }

    @Test
    fun rewardedAdRevivesOncePerTry() {
        val ads = FakeRewardedAds()
        vm.rewardedAds = ads
        vm.startMain(40); vm.startLevel()
        repeat(3) { vm.tapArrow(blockedArrow()) }
        assertTrue(vm.game!!.showLose)
        assertTrue(vm.reviveAdOffer)
        val removedBefore = vm.game!!.removedArray().count { it }
        vm.watchAdToContinue()
        val g = vm.game!!
        assertFalse(g.showLose)
        assertFalse(g.over)
        assertEquals(1, g.hearts)
        assertEquals(removedBefore, g.removedArray().count { it }) // same board
        assertEquals(1, repo.board!!.hearts) // saved again

        ads.isReady = true
        vm.tapArrow(blockedArrow())
        assertTrue(g.showLose)
        assertFalse(vm.reviveAdOffer) // only once per try
        vm.watchAdToContinue()
        assertTrue(g.showLose)
        assertEquals(1, ads.shows)

        vm.restart() // a new try can revive again
        assertFalse(g.reviveUsed)
    }

    @Test
    fun noAdsMeansNoOffers() {
        vm.startMain(40); vm.startLevel()
        repeat(3) { vm.tapArrow(blockedArrow()) }
        assertFalse(vm.reviveAdOffer)
        vm.watchAdToContinue()
        assertTrue(vm.game!!.showLose)
        assertEquals(GameViewModel.AD_NOT_READY, vm.toast)
    }
}
