package com.arrowlock.game.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arrowlock.game.core.Solver
import com.arrowlock.game.data.MemoryStore
import com.arrowlock.game.game.FakeRewardedAds
import com.arrowlock.game.data.ProgressRepository
import com.arrowlock.game.game.GameViewModel
import com.arrowlock.game.game.Screen
import com.arrowlock.game.game.Timing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Renders every screen and plays levels end to end (Robolectric, no device needed).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ScreensTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var repo: ProgressRepository
    private lateinit var vm: GameViewModel

    private var privacyChoicesOpened = 0

    private fun launch(skipSplash: Boolean = true, withBanner: Boolean = false) {
        repo = ProgressRepository(MemoryStore())
        vm = GameViewModel(repo, today = { LocalDate.of(2026, 12, 6) }, timing = Timing(0, 0))
        rule.setContent {
            AppRoot(
                vm, reducedMotion = true,
                banner = if (withBanner) ({ androidx.compose.material3.Text("AD BANNER") }) else null,
                onPrivacyChoices = if (withBanner) ({ privacyChoicesOpened++ }) else null,
            )
        }
        if (skipSplash) {
            rule.runOnIdle { vm.finishSplash() }
            rule.waitForIdle()
        }
    }

    private fun text(s: String) = rule.onNodeWithText(s, useUnmergedTree = true)

    /** For text shown in more than one place (top bar and preview card). */
    private fun has(s: String) =
        assertTrue("'$s' not shown", rule.onAllNodes(hasText(s), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())

    private fun waitFor(screen: Screen) = rule.waitUntil(5_000) { vm.screen == screen }

    private fun clearBoard() {
        while (true) {
            val g = vm.game ?: return
            if (g.left == 0) break
            rule.runOnIdle { vm.tapArrow(Solver.freeSet(g.level, g.removedArray()).first()) }
            rule.waitForIdle()
        }
    }

    private fun blockedArrow(): Int {
        val g = vm.game!!
        return g.level.arrows.indices.first { !g.removed[it] && !Solver.laneInfo(g.level, g.removedArray(), it).free }
    }

    @Test
    fun splashLeadsToHome() {
        launch(skipSplash = false)
        rule.onNodeWithTag("splash").assertExists()
        rule.mainClock.advanceTimeBy(3_000)
        rule.waitUntil(5_000) { vm.screen == Screen.HOME }
        text("New Game").assertIsDisplayed()
        text("Level 1").assertIsDisplayed()
        text("Arrow Lock").assertIsDisplayed()
    }

    @Test
    fun tabsAndSettingsPages() {
        launch()
        rule.onNodeWithTag("tab_Daily").performClick()
        text("Daily Challenges").assertIsDisplayed()
        text("December 2026").assertIsDisplayed()
        text("0/31").assertIsDisplayed()
        rule.onNodeWithTag("dailyPlay").performScrollTo().assertIsDisplayed()
        text("Play").assertExists()

        rule.onNodeWithTag("tab_Profile").performClick()
        text("Player").assertIsDisplayed()
        text("Easy tier · Level 1 unlocked").assertIsDisplayed()
        text("Settings").performClick()

        text("Game settings").assertIsDisplayed()
        text("Sound effects").assertIsDisplayed()
        text("Reset progress").performClick()
        text("This clears your unlocked levels and stars. It cannot be undone.").assertIsDisplayed()
        text("Cancel").performClick()

        text("How to play").performClick()
        text("Free: path clear").assertExists()
        text("Blocked: path stopped").assertExists()
        text("Play one level at a time. Finish a level to unlock the next one. Levels get harder as you go: bigger pictures and more arrows. Every level can be solved.").assertExists()
        rule.onNodeWithContentDescription("Back").performClick()

        text("Privacy policy").performClick()
        text("Arrow Lock has no account and keeps your game progress on your device. It shows banner ads from Google AdMob, which uses some device information to show and measure ads.").assertIsDisplayed()
        text("Information we collect").assertExists()
        text("Ads").assertExists()
        rule.onNodeWithContentDescription("Back").performClick()
        text("Game settings").assertIsDisplayed()
    }

    @Test
    fun playFirstLevelsEndToEnd() {
        launch()
        text("New Game").performClick()
        // preview card
        text("Square").assertIsDisplayed()
        text("3 arrows").assertIsDisplayed()
        text("Clear every arrow to finish the Square picture.").assertIsDisplayed()
        rule.onNodeWithTag("start").performClick()
        text("Tap an arrow whose path to the edge is clear.").assertIsDisplayed()

        // a real tap on the board, on a free arrow
        val g = vm.game!!
        val free = Solver.freeSet(g.level, g.removedArray()).first()
        val cellIdx = g.level.arrows[free][0]
        rule.onNodeWithTag("board").performTouchInput {
            val pad = 14.dp.toPx()
            val cell = minOf(56.dp.toPx(), (width - pad * 2) / g.level.width, (height - pad * 2) / g.level.height)
            val ox = (width - cell * g.level.width) / 2
            val oy = (height - cell * g.level.height) / 2
            click(Offset(ox + (cellIdx % g.level.width + 0.5f) * cell, oy + (cellIdx / g.level.width + 0.5f) * cell))
        }
        rule.waitForIdle()
        assertTrue("tap removed the arrow", g.removed[free])
        text("2").assertExists() // arrows left

        clearBoard()
        waitFor(Screen.WIN)
        text("Level Completed!").assertIsDisplayed()
        text("Level 1 · 3 arrows · 0 crashes").assertIsDisplayed()
        rule.onNodeWithTag("winNext").performClick()

        // level 2: one crash, then finish with two stars
        has("Level 2")
        rule.onNodeWithTag("start").performClick()
        text("Blocked arrows crash and cost a heart.").assertIsDisplayed()
        rule.runOnIdle { vm.tapArrow(blockedArrow()) }
        rule.onNodeWithContentDescription("2 hearts").assertExists()
        clearBoard()
        waitFor(Screen.WIN)
        assertEquals(2, vm.win!!.stars)
        text("Level 2 · 4 arrows · 1 crash").assertIsDisplayed()
        text("Main").performClick()
        text("Level 3").assertIsDisplayed() // Home shows the next level
        assertEquals(3, repo.unlocked)
    }

    @Test
    fun hintGridAndGameSettingsSheet() {
        launch()
        rule.runOnIdle { vm.startMain(30) }
        rule.onNodeWithTag("start").performClick()
        rule.onNodeWithTag("Hint").performClick()
        assertEquals(0, vm.game!!.hints)
        rule.onNodeWithTag("Hint").performClick()
        text("No hints left on this level (1 per level).").assertIsDisplayed()
        rule.onNodeWithTag("Grid").performClick()
        assertTrue(vm.settings.grid)
        rule.onNodeWithContentDescription("Game settings").performClick()
        rule.onNodeWithTag("sheet").assertIsDisplayed()
        text("Restart").assertIsDisplayed()
        text("Resume").performClick()
        rule.waitForIdle()
        assertTrue(!vm.game!!.showSheet)
    }

    @Test
    fun outOfHeartsAndTryAgain() {
        launch()
        rule.runOnIdle { vm.startMain(60) }
        rule.onNodeWithTag("start").performClick()
        repeat(3) {
            rule.runOnIdle { vm.tapArrow(blockedArrow()) }
            rule.waitForIdle()
        }
        rule.waitUntil(5_000) { vm.game?.showLose == true }
        text("Out of Hearts").assertIsDisplayed()
        text("Three crashes reset the board. Look down each arrow's path before you tap.").assertIsDisplayed()
        rule.onNodeWithTag("tryAgain").performClick()
        rule.onNodeWithContentDescription("3 hearts").assertExists()
    }

    @Test
    fun dailyChallengeFlow() {
        launch()
        rule.onNodeWithTag("tab_Daily").performClick()
        rule.onNodeWithTag("dailyPlay").performScrollTo().performClick()
        has("December 6")
        has("Expert")
        rule.onNodeWithTag("start").performClick()
        clearBoard()
        waitFor(Screen.WIN)
        text("Challenge Completed!").assertIsDisplayed()
        text("Daily Challenges").performClick()
        waitFor(Screen.DAILY)
        rule.onNodeWithTag("dailyPlay").performScrollTo()
        text("Play Again").assertIsDisplayed()
        text("1/31").assertExists()
        assertEquals(1, repo.unlocked) // main progress unchanged
    }

    @Test
    fun bannerSlotOnScreensButNotOnWin() {
        launch(withBanner = true)
        rule.onNodeWithTag("banner").assertExists()
        text("AD BANNER").assertIsDisplayed()
        text("New Game").performClick()
        rule.onNodeWithTag("start").performClick()
        text("AD BANNER").assertIsDisplayed() // banner below the game board
        clearBoard()
        waitFor(Screen.WIN)
        rule.onNodeWithTag("banner").assertDoesNotExist()

        rule.onNodeWithTag("winNext").performClick()
        rule.runOnIdle { vm.go(Screen.SETTINGS) }
        text("Ad privacy choices").performClick()
        assertEquals(1, privacyChoicesOpened)
    }

    @Test
    fun noBannerOrPrivacyChoicesWithoutAds() {
        launch()
        rule.onNodeWithTag("banner").assertDoesNotExist()
        rule.runOnIdle { vm.go(Screen.SETTINGS) }
        text("Ad privacy choices").assertDoesNotExist()
    }

    @Test
    fun rewardedAdForHintAndRevive() {
        launch()
        val ads = FakeRewardedAds()
        rule.runOnIdle { vm.rewardedAds = ads; vm.startMain(60) }
        rule.onNodeWithTag("start").performClick()
        rule.onNodeWithTag("Hint").performClick()
        text("AD").assertIsDisplayed() // badge once the level's hint is used
        rule.onNodeWithTag("Hint").performClick()
        text("Need a hint?").assertIsDisplayed()
        rule.onNodeWithTag("hintAd").performClick()
        text("Need a hint?").assertDoesNotExist()
        assertEquals(1, ads.shows)

        ads.isReady = true
        repeat(3) {
            rule.runOnIdle { vm.tapArrow(blockedArrow()) }
            rule.waitForIdle()
        }
        rule.waitUntil(5_000) { vm.game?.showLose == true }
        rule.onNodeWithTag("reviveAd").performClick()
        text("Out of Hearts").assertDoesNotExist()
        rule.onNodeWithContentDescription("1 heart").assertExists()
    }
}
