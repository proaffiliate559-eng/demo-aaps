package com.arrowlock.game.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.game.GameSession
import com.arrowlock.game.game.GameViewModel
import com.arrowlock.game.game.Mode
import com.arrowlock.game.ui.components.AlIcons
import com.arrowlock.game.ui.components.Board
import com.arrowlock.game.ui.components.BoardViewState
import com.arrowlock.game.ui.components.BrokenHeart
import com.arrowlock.game.ui.components.DockButton
import com.arrowlock.game.ui.components.HeartsRow
import com.arrowlock.game.ui.components.IconCircleButton
import com.arrowlock.game.ui.components.LevelPicture
import com.arrowlock.game.ui.components.PillButton
import com.arrowlock.game.ui.components.PillGradient
import com.arrowlock.game.ui.components.StatusChip
import com.arrowlock.game.ui.components.SwitchRow
import com.arrowlock.game.ui.components.TextButtonAl
import com.arrowlock.game.ui.components.TopBar
import com.arrowlock.game.ui.components.pressable
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.DmSans
import com.arrowlock.game.ui.theme.LocalReducedMotion
import com.arrowlock.game.ui.theme.Sora

fun GameSession.title(): String = if (mode == Mode.DAILY && date != null) GameViewModel.prettyDate(date) else "Level $number"

private val TIPS = mapOf(
    1 to "Tap an arrow whose path to the edge is clear.",
    2 to "Blocked arrows crash and cost a heart.",
    3 to "Tap an arrow whose path to the edge is clear.",
)

@Composable
fun GameScreen(vm: GameViewModel, g: GameSession) {
    val reduced = LocalReducedMotion.current
    val view = remember(g) { BoardViewState() }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(g.title(), vm::leaveGame) { IconCircleButton(AlIcons.Gear, "Game settings", vm::openSheet) }
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    StatusChip {
                        Icon(AlIcons.ArrowChip, contentDescription = null, tint = AL.Blue, modifier = Modifier.size(16.dp))
                        Text("${g.left}", Modifier.testTag("arrowsLeft"), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AL.Ink)
                    }
                }
                HeartsRow(g.hearts, g.heartShake, reduced)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    val danger = g.level.danger
                    StatusChip(color = if (danger) AL.Danger else AL.Pale) {
                        Text(
                            if (danger) "Danger" else g.level.tier.label,
                            fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (danger) Color.White else AL.Ink,
                        )
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp).clipToBounds()) {
                Board(g, vm.settings.grid, reduced, view, vm::tapBoard)
                if (view.zoom > 1.02f) {
                    Text(
                        "Fit " + String.format("%.1f", view.zoom) + "×",
                        Modifier.align(Alignment.TopEnd).padding(10.dp)
                            .shadow(6.dp, CircleShape).background(Color.White, CircleShape)
                            .pressable({ view.reset() }).padding(horizontal = 13.dp, vertical = 7.dp)
                            .testTag("fit"),
                        fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AL.Blue,
                    )
                }
            }
            val tip = if (g.mode == Mode.MAIN) TIPS[g.number] else null
            Text(
                tip ?: "", Modifier.fillMaxWidth().heightIn(min = 22.dp).padding(horizontal = 20.dp),
                fontFamily = DmSans, fontSize = 14.sp, color = AL.Muted, textAlign = TextAlign.Center,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(34.dp, Alignment.CenterHorizontally),
            ) {
                if (vm.hintAdOffer) DockButton(AlIcons.Bulb, "Hint", vm::useHint, badge = "AD", badgeColor = AL.AdOrange)
                else DockButton(AlIcons.Bulb, "Hint", vm::useHint, badge = "${g.hints}")
                DockButton(AlIcons.Grid, "Grid", vm::toggleGrid, active = vm.settings.grid)
            }
        }

        // preview card
        if (g.showPreview) {
            Scrim {
                Card {
                    Text(g.title(), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = AL.Ink)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip(g.level.shapeName)
                        if (g.level.danger) Chip("Danger · ${g.level.tier.label}", danger = true) else Chip(g.level.tier.label)
                        Chip("${g.level.arrowCount} arrows")
                    }
                    LevelPicture(g.level, Modifier.padding(top = 14.dp).size(220.dp, 240.dp))
                    Text(
                        if (g.level.danger) "Danger level: 30% more arrows and very long chains. Plan every move before you tap."
                        else "Clear every arrow to finish the ${g.level.shapeName} picture.",
                        Modifier.padding(vertical = 14.dp), textAlign = TextAlign.Center,
                        fontFamily = DmSans, fontSize = 15.sp, lineHeight = 22.sp, color = AL.Muted,
                    )
                    PillButton("Start", vm::startLevel, tag = "start")
                }
            }
        }

        // out of hearts
        if (g.showLose) {
            Scrim {
                Card {
                    BrokenHeart()
                    Text("Out of Hearts", Modifier.padding(top = 8.dp), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = AL.Ink)
                    Text(
                        "Three crashes reset the board. Look down each arrow's path before you tap.",
                        Modifier.padding(vertical = 14.dp), textAlign = TextAlign.Center,
                        fontFamily = DmSans, fontSize = 15.sp, lineHeight = 22.sp, color = AL.Muted,
                    )
                    if (vm.reviveAdOffer) {
                        PillButton("Watch ad: +1 heart", vm::watchAdToContinue, tag = "reviveAd")
                        Text(
                            "Keep this board and continue with one heart. Once per try.",
                            Modifier.padding(top = 6.dp, bottom = 10.dp), textAlign = TextAlign.Center,
                            fontFamily = DmSans, fontSize = 13.sp, color = AL.Muted,
                        )
                    }
                    PillButton("Try Again", vm::restart, tag = "tryAgain")
                    Spacer(Modifier.height(6.dp))
                    TextButtonAl("Main", vm::loseToMain)
                }
            }
        }

        // rewarded ad offer for a hint (only opened when an ad is ready)
        if (g.showHintAd) {
            Scrim {
                Card {
                    Text("Need a hint?", fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = AL.Ink)
                    Text(
                        "You have used this level's hint. Watch a short video to get one more.",
                        Modifier.padding(vertical = 14.dp), textAlign = TextAlign.Center,
                        fontFamily = DmSans, fontSize = 15.sp, lineHeight = 22.sp, color = AL.Muted,
                    )
                    PillButton("Watch ad: +1 hint", vm::watchAdForHint, tag = "hintAd")
                    Spacer(Modifier.height(6.dp))
                    TextButtonAl("Not now", vm::closeHintAd)
                }
            }
        }

        // settings bottom sheet
        AnimatedVisibility(g.showSheet, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize().background(AL.Ink.copy(alpha = 0.3f))
                    .clickable(remember { MutableInteractionSource() }, null) { vm.closeSheet() },
            )
        }
        AnimatedVisibility(
            g.showSheet, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(280)) { it }, exit = slideOutVertically(tween(220)) { it },
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp)
                    .testTag("sheet"),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(44.dp, 5.dp).background(AL.Pale2, CircleShape))
                Spacer(Modifier.height(8.dp))
                SwitchRow("Sound effects", vm.settings.sound, vm::setSound)
                SwitchRow("Vibration", vm.settings.vibration, vm::setVibration)
                SwitchRow("Music", vm.settings.music, vm::setMusic)
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Restart",
                        Modifier.weight(1f).background(AL.Pale, CircleShape).pressable(vm::restart).padding(vertical = 14.dp),
                        textAlign = TextAlign.Center, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AL.Ink,
                    )
                    Text(
                        "Resume",
                        Modifier.weight(1f).background(PillGradient, CircleShape)
                            .pressable(vm::closeSheet).padding(vertical = 14.dp),
                        textAlign = TextAlign.Center, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun Scrim(content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(250, easing = FastOutSlowInEasing)) }
    Box(
        Modifier.fillMaxSize().background(AL.Ink.copy(alpha = 0.38f * a.value))
            .clickable(remember { MutableInteractionSource() }, null) {}
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier.widthIn(max = 360.dp).fillMaxWidth()
            .shadow(24.dp, RoundedCornerShape(28.dp))
            .background(Color.White, RoundedCornerShape(28.dp))
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun Chip(text: String, danger: Boolean = false) {
    Text(
        text, Modifier.background(if (danger) AL.Danger else AL.Pale, CircleShape).padding(horizontal = 11.dp, vertical = 5.dp),
        fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (danger) Color.White else AL.Deep,
    )
}
