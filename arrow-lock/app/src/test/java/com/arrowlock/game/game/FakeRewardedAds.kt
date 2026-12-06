package com.arrowlock.game.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** A rewarded ad that is "watched" at once. Set [watchToEnd] = false to simulate skipping it. */
class FakeRewardedAds(ready: Boolean = true) : RewardedAds {
    override var isReady by mutableStateOf(ready)
    var shows = 0
    var watchToEnd = true

    override fun show(onReward: () -> Unit) {
        shows++
        isReady = false
        if (watchToEnd) onReward()
    }
}
