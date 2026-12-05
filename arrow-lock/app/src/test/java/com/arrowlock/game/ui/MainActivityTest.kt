package com.arrowlock.game.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arrowlock.game.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Launches the real activity (splash screen API, view model factory, SharedPreferences). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchesToHomeAndStartsAGame() {
        rule.mainClock.advanceTimeBy(3_000)
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount("New Game") > 0 }
        rule.onNodeWithText("New Game", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("newGame").performClick()
        rule.onNodeWithTag("start").assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTextCount(t: String) =
        onAllNodes(androidx.compose.ui.test.hasText(t), useUnmergedTree = true).fetchSemanticsNodes().size
}
