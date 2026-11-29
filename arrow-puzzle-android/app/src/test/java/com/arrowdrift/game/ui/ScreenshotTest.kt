package com.arrowdrift.game.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.arrowdrift.game.core.LevelGenerator
import com.arrowdrift.game.core.Solver
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.game.Status
import com.arrowdrift.game.ui.screens.GameScreen
import com.arrowdrift.game.ui.screens.HomeScreen
import com.arrowdrift.game.ui.screens.LevelSelectScreen
import com.arrowdrift.game.ui.theme.ArrowDriftTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the real screens off-device (Robolectric native graphics) and also plays a
 * level end-to-end through the ViewModel: solve, mistakes, lives, win, unlock and save.
 * PNGs land in app/build/screenshots for visual review.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createComposeRule()

    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun snap(name: String) {
        rule.waitForIdle()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun newVm(): GameViewModel = GameViewModel(RuntimeEnvironment.getApplication() as Application)

    private fun waitPlaying(vm: GameViewModel) {
        rule.waitUntil(20_000) {
            Thread.sleep(5)
            vm.status == Status.PLAYING
        }
    }

    @Test
    fun homeAndLevels() {
        val vm = newVm()
        rule.setContent { ArrowDriftTheme { if (vm.screen == Screen.LEVELS) LevelSelectScreen(vm) else HomeScreen(vm) } }
        rule.mainClock.advanceTimeBy(1500)
        snap("01_home")
        rule.runOnIdle { vm.navigate(Screen.LEVELS) }
        rule.mainClock.advanceTimeBy(800)
        snap("02_levels")
    }

    @Test
    fun gameplayFlow() {
        val vm = newVm()
        rule.mainClock.autoAdvance = false
        rule.setContent { ArrowDriftTheme { GameScreen(vm) } }
        rule.runOnIdle { vm.openLevel(1) }
        waitPlaying(vm)
        rule.mainClock.advanceTimeBy(1200)
        snap("03_level1")

        // Win level 1 by following the solver.
        val l1 = LevelGenerator.level(1)
        for (id in Solver.solve(l1).order) {
            rule.runOnIdle { vm.tapArrow(id) }
            rule.mainClock.advanceTimeBy(900)
        }
        assertEquals(Status.WON, vm.status)
        rule.mainClock.advanceTimeBy(1700)
        snap("04_level_complete")
        assertEquals(2, vm.unlockedLevel)
        assertEquals(3, vm.stars[0])

        // The next level unlocks and opens.
        rule.runOnIdle { vm.openLevel(2) }
        waitPlaying(vm)
        rule.mainClock.advanceTimeBy(1000)
        snap("05_level2")
    }

    @Test
    fun hardBoardWithHintGridAndMistake() {
        com.arrowdrift.game.data.ProgressRepository(RuntimeEnvironment.getApplication()).unlockedLevel = 1500
        val vm = newVm()
        rule.mainClock.autoAdvance = false
        rule.setContent { ArrowDriftTheme { GameScreen(vm) } }
        for ((n, name) in listOf(420 to "06_normal_420", 860 to "07_hard_860", 1450 to "08_expert_1450")) {
            rule.runOnIdle { vm.openLevel(n) }
            waitPlaying(vm)
            rule.mainClock.advanceTimeBy(1200)
            if (n == 860) {
                rule.runOnIdle { if (!vm.gridOn) vm.toggleGrid() }
                rule.runOnIdle { vm.useHint() }
                val lvl = vm.level!!
                val blocked = lvl.arrows.first { it.id !in Solver.freeArrows(lvl, emptySet()) }
                rule.runOnIdle { vm.tapArrow(blocked.id) }
                rule.mainClock.advanceTimeBy(120)
                snap("${name}_bump")
                rule.mainClock.advanceTimeBy(900)
                assertEquals(2, vm.lives)
            }
            snap(name)
            rule.runOnIdle { if (vm.gridOn) vm.toggleGrid() }
        }
        // Run out of lives.
        val lvl = vm.level!!
        val blocked = lvl.arrows.first { it.id !in Solver.freeArrows(lvl, vm.removed) }
        repeat(3) {
            rule.runOnIdle { vm.tapArrow(blocked.id) }
            rule.mainClock.advanceTimeBy(700)
        }
        assertEquals(Status.LOST, vm.status)
        rule.mainClock.advanceTimeBy(1500)
        snap("09_out_of_lives")
    }
}
