package com.arrowdrift.game.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.arrowdrift.game.core.LevelGenerator
import com.arrowdrift.game.core.Solver
import com.arrowdrift.game.data.ProgressRepository
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.game.Status
import com.arrowdrift.game.ui.screens.GameScreen
import com.arrowdrift.game.ui.screens.HomeScreen
import com.arrowdrift.game.ui.screens.LevelSelectScreen
import com.arrowdrift.game.ui.screens.ProfileScreen
import com.arrowdrift.game.ui.theme.ArrowDriftTheme
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the real Compose screens off-device and plays levels end-to-end through the
 * ViewModel (preview → solve → win → unlock; crashes → out of hearts).
 * PNGs are written to app/build/screenshots for visual review.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun snap(name: String) {
        rule.waitForIdle()
        // Software-draw the activity's view tree (captureToImage needs a real window).
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bmp)) }
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun vm(unlockAll: Boolean = false): GameViewModel {
        val app = RuntimeEnvironment.getApplication() as Application
        if (unlockAll) ProgressRepository(app).unlockedLevel = 1500
        return GameViewModel(app)
    }

    private fun waitFor(vm: GameViewModel, s: Status) {
        // Let the main-thread coroutine that installs the generated level run.
        val deadline = System.currentTimeMillis() + 120_000
        while (vm.status != s && System.currentTimeMillis() < deadline) {
            rule.mainClock.advanceTimeBy(50)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
        }
        assertEquals(s, vm.status)
    }

    @Test
    fun tabsAndLevels() {
        val vm = vm()
        rule.setContent {
            ArrowDriftTheme {
                when (vm.screen) {
                    Screen.PROFILE -> ProfileScreen(vm)
                    Screen.SETTINGS -> com.arrowdrift.game.ui.screens.SettingsHubScreen(vm)
                    Screen.GAME_SETTINGS -> com.arrowdrift.game.ui.screens.GameSettingsScreen(vm)
                    Screen.HOW_TO_PLAY -> com.arrowdrift.game.ui.screens.HowToPlayScreen(vm)
                    Screen.PRIVACY -> com.arrowdrift.game.ui.screens.PrivacyPolicyScreen(vm)
                    Screen.LEVELS -> LevelSelectScreen(vm)
                    else -> HomeScreen(vm)
                }
            }
        }
        rule.waitUntil(30_000) { Thread.sleep(5); vm.upNext != null }
        rule.mainClock.advanceTimeBy(800)
        snap("01_home")
        rule.runOnIdle { vm.navigate(Screen.PROFILE) }
        rule.mainClock.advanceTimeBy(600)
        snap("02_profile")
        for ((screen, name) in listOf(Screen.SETTINGS to "02a_settings", Screen.GAME_SETTINGS to "02b_game_settings", Screen.HOW_TO_PLAY to "02c_how_to_play", Screen.PRIVACY to "02d_privacy")) {
            rule.runOnIdle { vm.navigate(screen) }
            rule.mainClock.advanceTimeBy(600)
            snap(name)
        }
        rule.runOnIdle { vm.navigate(Screen.LEVELS) }
        rule.mainClock.advanceTimeBy(600)
        snap("03_levels")
    }

    @Test
    fun previewPlayAndWin() {
        val vm = vm()
        rule.mainClock.autoAdvance = false
        rule.setContent { ArrowDriftTheme { GameScreen(vm) } }
        rule.runOnIdle { vm.openLevel(1) }
        waitFor(vm, Status.INTRO)
        rule.mainClock.advanceTimeBy(900)
        snap("04_preview")
        rule.runOnIdle { vm.startLevel() }
        for (id in Solver.solve(LevelGenerator.level(1)).order) {
            rule.runOnIdle { vm.tapArrow(id) }
            rule.mainClock.advanceTimeBy(900)
        }
        assertEquals(Status.WON, vm.status)
        rule.mainClock.advanceTimeBy(2200)
        snap("07_level_completed")
        assertEquals(2, vm.unlockedLevel)
        assertEquals(3, vm.stars[0])
        // Hints are fixed at 3 per level and are not earned by winning.
        assertEquals(3, vm.hints)
    }

    @Test
    fun hintCrashAndOutOfHearts() {
        val vm = vm(unlockAll = true)
        rule.mainClock.autoAdvance = false
        rule.setContent { ArrowDriftTheme { GameScreen(vm) } }
        rule.runOnIdle { vm.openLevel(906) }
        waitFor(vm, Status.INTRO)
        rule.runOnIdle { vm.startLevel() }
        val lvl = vm.level!!
        // Clear a few arrows, then ask for a hint.
        for (id in Solver.solve(lvl).order.take(8)) {
            rule.runOnIdle { vm.tapArrow(id) }
            rule.mainClock.advanceTimeBy(900)
        }
        rule.runOnIdle { vm.useHint() }
        rule.mainClock.advanceTimeBy(1000)
        assertEquals(2, vm.hints)
        snap("05_gameplay_hint")

        rule.runOnIdle { vm.toggleGrid() }
        val blocked = lvl.arrows.first { it.id !in vm.removed && it.id !in Solver.freeArrows(lvl, vm.removed) }
        rule.runOnIdle { vm.tapArrow(blocked.id) }
        rule.mainClock.advanceTimeBy(140)
        snap("06_gameplay_crash")
        rule.mainClock.advanceTimeBy(900)
        assertEquals(2, vm.lives)
        repeat(2) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper(700, java.util.concurrent.TimeUnit.MILLISECONDS)
            rule.runOnIdle { vm.tapArrow(blocked.id) }
            rule.mainClock.advanceTimeBy(700)
        }
        assertEquals(Status.LOST, vm.status)
        rule.mainClock.advanceTimeBy(1500)
        snap("08_out_of_hearts")
    }

    @Test
    fun splashAnimationAndIcon() {
        rule.mainClock.autoAdvance = false
        var done = false
        rule.setContent { ArrowDriftTheme { com.arrowdrift.game.ui.screens.SplashScreen(onUnlock = {}, onFinished = { done = true }) } }
        for ((t, name) in listOf(150L to "00a_splash_lock", 600L to "00b_splash_shackle", 1050L to "00c_splash_arrowhead", 1900L to "00d_splash_unlocked")) {
            rule.mainClock.advanceTimeBy(t - rule.mainClock.currentTime % 100000)
            snap(name)
        }
        rule.mainClock.advanceTimeBy(1500)
        rule.waitForIdle()
        org.junit.Assert.assertTrue("splash should hand over to the app", done)

        // Render the adaptive launcher icon (masked to a rounded square like most launchers).
        val app = RuntimeEnvironment.getApplication()
        val d = androidx.core.content.ContextCompat.getDrawable(app, com.arrowdrift.game.R.mipmap.ic_launcher)!!
        val px = 432
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val clip = android.graphics.Path().apply { addRoundRect(0f, 0f, px.toFloat(), px.toFloat(), px * 0.22f, px * 0.22f, android.graphics.Path.Direction.CW) }
        c.clipPath(clip)
        d.setBounds(0, 0, px, px)
        d.draw(c)
        File(outDir, "00_icon.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun pinchZoomOnBigBoard() {
        val vm = vm(unlockAll = true)
        rule.mainClock.autoAdvance = false
        rule.setContent { ArrowDriftTheme { GameScreen(vm) } }
        rule.runOnIdle { vm.openLevel(1400) }
        waitFor(vm, Status.INTRO)
        rule.runOnIdle { vm.startLevel() }
        rule.mainClock.advanceTimeBy(1000)
        snap("09_zoom_before")
        // Two-finger pinch outwards in the middle of the board.
        rule.onRoot().performTouchInput {
            val c = center
            pinch(
                start0 = c + androidx.compose.ui.geometry.Offset(-60f, -60f), end0 = c + androidx.compose.ui.geometry.Offset(-260f, -260f),
                start1 = c + androidx.compose.ui.geometry.Offset(60f, 60f), end1 = c + androidx.compose.ui.geometry.Offset(260f, 260f),
                durationMillis = 400,
            )
        }
        rule.mainClock.advanceTimeBy(800)
        snap("10_zoom_after")
        // A pinch must never count as a tap on an arrow.
        assertEquals(3, vm.lives)
        assertEquals(0, vm.removed.size)
    }
}
