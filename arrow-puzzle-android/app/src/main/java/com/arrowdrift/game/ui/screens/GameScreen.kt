package com.arrowdrift.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.core.Level
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.MAX_LIVES
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.game.Status
import com.arrowdrift.game.ui.components.ActionButton
import com.arrowdrift.game.ui.components.Board
import com.arrowdrift.game.ui.components.Chip
import com.arrowdrift.game.ui.components.Confetti
import com.arrowdrift.game.ui.components.Heart
import com.arrowdrift.game.ui.components.PrimaryButton
import com.arrowdrift.game.ui.components.RoundIconButton
import com.arrowdrift.game.ui.components.SecondaryButton
import com.arrowdrift.game.ui.components.Star
import com.arrowdrift.game.ui.theme.Palette
import kotlinx.coroutines.delay

@Composable
fun GameScreen(vm: GameViewModel) {
    BackHandler { vm.navigate(Screen.HOME) }
    val level = vm.level
    val tier = com.arrowdrift.game.core.Tier.forLevel(vm.levelNumber)

    // Screen shake when a life is lost.
    val shake = remember { Animatable(0f) }
    LaunchedEffect(vm.lifeLostTick) {
        if (vm.lifeLostTick > 0) {
            for (x in listOf(10f, -8f, 6f, -4f, 2f, 0f)) shake.animateTo(x, tween(45))
        }
    }

    Box(Modifier.fillMaxSize().background(Palette.background)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            // ---- top bar ----
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(Icons.Rounded.Home, "Home", onClick = { vm.navigate(Screen.HOME) })
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Level ${vm.levelNumber}", style = MaterialTheme.typography.titleLarge, color = Palette.Navy)
                    Spacer(Modifier.height(4.dp))
                    Chip(tier.label, Palette.tier(tier))
                }
                RoundIconButton(Icons.Rounded.Refresh, "Restart", onClick = vm::restart)
            }

            // ---- lives & remaining ----
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .graphicsLayer { translationX = shake.value.dp.toPx() }
                        .background(Color.White, RoundedCornerShape(50))
                        .border(1.dp, Palette.Line, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(MAX_LIVES) { i -> Heart(filled = i < vm.lives, size = 24.dp) }
                }
                Spacer(Modifier.weight(1f))
                if (level != null) {
                    val left = level.arrows.size - vm.removed.size
                    Text(
                        "$left ${if (left == 1) "arrow" else "arrows"} left",
                        style = MaterialTheme.typography.titleMedium, color = Palette.Muted,
                    )
                }
            }

            // ---- board ----
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .graphicsLayer { translationX = shake.value.dp.toPx() * 0.6f },
                contentAlignment = Alignment.Center,
            ) {
                if (level != null && level.number == vm.levelNumber) {
                    Board(
                        level = level,
                        removed = vm.removed,
                        hintArrow = vm.hintArrow,
                        gridOn = vm.gridOn,
                        events = vm.events,
                        onTap = vm::tapArrow,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (vm.status == Status.LOADING) {
                    CircularProgressIndicator(color = Palette.Blue, strokeWidth = 4.dp)
                }
            }

            // ---- bottom bar ----
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 18.dp, top = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                ActionButton(
                    Icons.Rounded.Lightbulb, "Hint", onClick = vm::useHint,
                    badge = if (vm.hints > 0) "${vm.hints}" else "0",
                    active = vm.hintArrow != null,
                    enabled = vm.hints > 0 || vm.hintArrow != null,
                )
                ActionButton(Icons.Rounded.GridOn, "Grid", onClick = vm::toggleGrid, active = vm.gridOn)
            }
        }

        // ---- overlays ----
        AnimatedVisibility(vm.status == Status.WON, enter = fadeIn(tween(300, delayMillis = 350)), exit = fadeOut()) {
            LevelCompleteOverlay(vm)
        }
        AnimatedVisibility(vm.status == Status.LOST, enter = fadeIn(tween(300, delayMillis = 500)), exit = fadeOut()) {
            OutOfLivesOverlay(vm)
        }
    }
}

@Composable
private fun Scrim(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Navy.copy(alpha = 0.45f))
            .clickable(remember { MutableInteractionSource() }, null) { /* swallow taps */ },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun DialogCard(content: @Composable () -> Unit) {
    val appear = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }
    Column(
        Modifier
            .padding(24.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .scale(appear.value)
            .shadow(30.dp, RoundedCornerShape(32.dp), ambientColor = Palette.Navy, spotColor = Palette.Navy)
            .background(Color.White, RoundedCornerShape(32.dp))
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun LevelCompleteOverlay(vm: GameViewModel) {
    val earned = vm.lives.coerceIn(1, 3)
    val isLast = vm.levelNumber >= Level.TOTAL_LEVELS
    val seconds = remember(vm.levelNumber) { vm.totalElapsed() / 1000 }
    Box(Modifier.fillMaxSize()) {
        Scrim {
            DialogCard {
                Text(
                    if (isLast) "You beat all 1500!" else "Level Complete!",
                    style = MaterialTheme.typography.headlineMedium, color = Palette.Navy, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Level ${vm.levelNumber} cleared",
                    style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                )
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { i -> PopStar(i, filled = i < earned, big = i == 1, vm = vm) }
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stat("Time", "%d:%02d".format(seconds / 60, seconds % 60), Modifier.weight(1f))
                    Stat("Mistakes", "${vm.mistakes}", Modifier.weight(1f))
                    Stat("Hints", "${vm.hints}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(24.dp))
                if (!isLast) {
                    PrimaryButton("New Game", onClick = vm::nextLevel, icon = Icons.Rounded.SkipNext, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton("Replay", onClick = vm::restart, icon = Icons.Rounded.Replay, modifier = Modifier.weight(1f))
                    SecondaryButton("Home", onClick = { vm.navigate(Screen.HOME) }, icon = Icons.Rounded.Home, modifier = Modifier.weight(1f))
                }
            }
        }
        Confetti(Modifier.fillMaxSize(), seed = vm.levelNumber)
    }
}

@Composable
private fun PopStar(index: Int, filled: Boolean, big: Boolean, vm: GameViewModel) {
    val s = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(550L + index * 260L)
        if (filled) vm.playStarSound(index)
        s.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
    }
    val size = if (big) 64.dp else 50.dp
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Star(false, size = size)
        Star(filled, Modifier.scale(s.value).graphicsLayer { rotationZ = (1f - s.value) * -40f }, size = size)
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(Palette.Mist, RoundedCornerShape(18.dp))
            .border(1.dp, Palette.Line, RoundedCornerShape(18.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Palette.Navy)
        Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
    }
}

@Composable
private fun OutOfLivesOverlay(vm: GameViewModel) {
    Scrim {
        DialogCard {
            Box(
                Modifier.size(84.dp).background(Palette.ErrorSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Heart(filled = false, size = 46.dp) }
            Spacer(Modifier.height(16.dp))
            Text("Out of Lives", style = MaterialTheme.typography.headlineMedium, color = Palette.Navy)
            Spacer(Modifier.height(6.dp))
            Text(
                "Three crashes and the board resets.\nCheck each arrow's lane before you tap.",
                style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            PrimaryButton("Try Again", onClick = vm::restart, icon = Icons.Rounded.Replay, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            SecondaryButton("Home", onClick = { vm.navigate(Screen.HOME) }, icon = Icons.Rounded.Home, modifier = Modifier.fillMaxWidth())
        }
    }
}
