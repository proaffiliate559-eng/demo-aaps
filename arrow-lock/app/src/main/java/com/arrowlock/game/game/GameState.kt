package com.arrowlock.game.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.arrowlock.game.core.Difficulty
import com.arrowlock.game.core.Level
import java.time.LocalDate

/**
 * Rewarded video ads. [isReady] must be Compose state so the UI updates when an ad loads.
 * [show] plays the ad and calls onReward only if the player watched it to the end.
 */
interface RewardedAds {
    val isReady: Boolean
    fun show(onReward: () -> Unit)
}

/** No ads (tests, and before the ads SDK has started). */
object NoRewardedAds : RewardedAds {
    override val isReady: Boolean get() = false
    override fun show(onReward: () -> Unit) = Unit
}

/** Sound effects the game asks for. */
interface SoundFx {
    fun tap()
    fun remove(combo: Int)
    fun mistake()
    fun hint()
    fun star(i: Int)
    fun win()
    fun lose()
    fun unlock()
}

object SilentSound : SoundFx {
    override fun tap() {}
    override fun remove(combo: Int) {}
    override fun mistake() {}
    override fun hint() {}
    override fun star(i: Int) {}
    override fun win() {}
    override fun lose() {}
    override fun unlock() {}
}

/** Short vibrations on remove and crash. */
interface Haptics {
    fun tick()
    fun crash()
}

object NoHaptics : Haptics {
    override fun tick() {}
    override fun crash() {}
}

enum class Screen { SPLASH, HOME, DAILY, PROFILE, SETTINGS, HOW_TO, PRIVACY, GAME, WIN }

enum class Mode { MAIN, DAILY }

/**
 * Board animations. `start` is filled in by the board renderer with the frame time of the
 * first frame that shows the animation, so animation timing follows the Compose frame clock.
 */
sealed class BoardAnim(val arrow: Int, val duration: Long) {
    var start: Long = -1L

    class Exit(arrow: Int, duration: Long, val total: Float) : BoardAnim(arrow, duration)
    class Bump(arrow: Int, val distance: Float, val blocker: Int) : BoardAnim(arrow, 620L)
    class Ripple(val x: Float, val y: Float) : BoardAnim(-1, 450L)
}

/** One level being played (main or daily). All fields are Compose state. */
class GameSession(
    val mode: Mode,
    val date: LocalDate?,
    val number: Int,
    val level: Level,
) {
    val removed = mutableStateListOf<Boolean>().apply { repeat(level.arrowCount) { add(false) } }
    var hearts by mutableIntStateOf(3)
    var hints by mutableIntStateOf(Difficulty.hintsFor(number))
    var crashes by mutableIntStateOf(0)
    var hintArrow by mutableIntStateOf(-1)
    var over by mutableStateOf(false)
    var showPreview by mutableStateOf(false)
    var showLose by mutableStateOf(false)
    /** The "watch an ad for a hint?" dialog is open. */
    var showHintAd by mutableStateOf(false)
    /** The player already used the one ad revive this attempt. */
    var reviveUsed by mutableStateOf(false)
    var showSheet by mutableStateOf(false)
    var heartShake by mutableIntStateOf(0)
    val anims = mutableStateListOf<BoardAnim>()
    var combo = 0
    var lastRemoveAt = 0L

    val left: Int get() = removed.count { !it }
    fun removedArray(): BooleanArray = BooleanArray(removed.size) { removed[it] }
}

/** What the level-complete screen shows. */
data class WinInfo(
    val title: String,
    val line: String,
    val stars: Int,
    val button: String,
    val daily: Boolean,
    val level: Level,
)
