package com.arrowdrift.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.core.Level
import com.arrowdrift.game.core.Tier
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.MAX_LIVES
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.game.Status
import com.arrowdrift.game.ui.components.ArrowGlyph
import com.arrowdrift.game.ui.components.BackButton
import com.arrowdrift.game.ui.components.Board
import com.arrowdrift.game.ui.components.Confetti
import com.arrowdrift.game.ui.components.GearButton
import com.arrowdrift.game.ui.components.GhostButton
import com.arrowdrift.game.ui.components.Heart
import com.arrowdrift.game.ui.components.Pill
import com.arrowdrift.game.ui.components.PillText
import com.arrowdrift.game.ui.components.PrimaryButton
import com.arrowdrift.game.ui.components.RoundAction
import com.arrowdrift.game.ui.components.Star
import com.arrowdrift.game.ui.components.drawLevelPicture
import com.arrowdrift.game.ui.components.pressScale
import com.arrowdrift.game.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameScreen(vm: GameViewModel) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    BackHandler {
        if (showSettings) showSettings = false else vm.navigate(Screen.HOME)
    }
    val level = vm.level?.takeIf { it.number == vm.levelNumber }
    val tier = Tier.forLevel(vm.levelNumber)

    val shake = remember { Animatable(0f) }
    LaunchedEffect(vm.lifeLostTick) {
        if (vm.lifeLostTick > 0) for (x in listOf(10f, -8f, 6f, -4f, 2f, 0f)) shake.animateTo(x, tween(45))
    }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = { vm.navigate(Screen.HOME) })
                Text("Level ${vm.levelNumber}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Palette.Ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                GearButton(onClick = { vm.sound.play(com.arrowdrift.game.audio.Sfx.CLICK); showSettings = true })
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Pill { ArrowGlyph(); PillText("${(level?.arrows?.size ?: 0) - vm.removed.size}") }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer { translationX = shake.value.dp.toPx() },
                ) { repeat(MAX_LIVES) { Heart(filled = it < vm.lives) } }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { Pill { PillText(tier.label) } }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp).graphicsLayer { translationX = shake.value.dp.toPx() * 0.6f },
                contentAlignment = Alignment.Center,
            ) {
                if (level != null) {
                    Board(
                        level = level, removed = vm.removed, hintArrow = vm.hintArrow, gridOn = vm.gridOn,
                        events = vm.events, enabled = vm.status == Status.PLAYING, onTap = vm::tapArrow,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (vm.status == Status.LOADING) CircularProgressIndicator(color = Palette.Blue, strokeWidth = 4.dp)
            }
            Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                val t = vm.toast
                var last by remember { mutableStateOf(t) }
                if (t != null) last = t
                androidx.compose.animation.AnimatedVisibility(t != null, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut()) {
                    val shown = last
                    if (shown != null) {
                        Box(
                            Modifier.background(if (shown.error) Palette.ErrorSoft else Palette.TabActive, RoundedCornerShape(99.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                        ) { Text(shown.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (shown.error) Palette.Error else Palette.Blue) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(52.dp, Alignment.CenterHorizontally)) {
                RoundAction(
                    Icons.Outlined.Lightbulb, "Hint", onClick = vm::useHint, badge = "${vm.hints}",
                    active = vm.hintArrow != null, dim = vm.hints <= 0 && vm.hintArrow == null,
                )
                RoundAction(Icons.Rounded.Tag, "Grid", onClick = vm::toggleGrid, active = vm.gridOn)
            }
        }

        // ---- overlays ----
        AnimatedVisibility(vm.status == Status.INTRO && level != null, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
            if (level != null) PreviewDialog(level, tier) { vm.startLevel() }
        }
        AnimatedVisibility(showSettings, enter = fadeIn(), exit = fadeOut()) {
            SettingsSheet(vm, onClose = { showSettings = false }, onRestart = { showSettings = false; vm.restart() })
        }
        AnimatedVisibility(vm.status == Status.LOST, enter = fadeIn(tween(300, delayMillis = 500)), exit = fadeOut()) { OutOfHearts(vm) }
        AnimatedVisibility(vm.status == Status.WON && level != null, enter = fadeIn(tween(350, delayMillis = 600)), exit = fadeOut()) {
            if (level != null) LevelCompleted(vm, level)
        }
    }
}

@Composable
private fun Scrim(onDismiss: (() -> Unit)? = null, bottom: Boolean = false, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Palette.Ink.copy(alpha = 0.42f))
            .clickable(remember { MutableInteractionSource() }, null) { onDismiss?.invoke() },
        contentAlignment = if (bottom) Alignment.BottomCenter else Alignment.Center,
    ) { content() }
}

@Composable
private fun DialogCard(content: @Composable () -> Unit) {
    val appear = remember { Animatable(0.75f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }
    Column(
        Modifier.padding(20.dp).widthIn(max = 400.dp).fillMaxWidth().scale(appear.value)
            .shadow(30.dp, RoundedCornerShape(30.dp), ambientColor = Palette.Ink, spotColor = Palette.Ink)
            .background(Color.White, RoundedCornerShape(30.dp))
            .clickable(remember { MutableInteractionSource() }, null) { }
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

@Composable
private fun Chip(text: String, highlight: Boolean) {
    Box(Modifier.background(if (highlight) Palette.TabActive else Palette.Pale, RoundedCornerShape(99.dp)).padding(horizontal = 11.dp, vertical = 5.dp)) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (highlight) Palette.Blue else Palette.Ink)
    }
}

/** Shows the whole picture, its name, difficulty and size before play starts. */
@Composable
private fun PreviewDialog(level: Level, tier: Tier, onStart: () -> Unit) {
    Scrim {
        DialogCard {
            Text("Level ${level.number}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip(level.name, true); Chip(tier.label, false); Chip("${level.arrows.size} arrows", false)
            }
            Box(
                Modifier.fillMaxWidth().aspectRatio(1.05f).border(1.dp, Palette.Pale2, RoundedCornerShape(22.dp)).padding(14.dp),
            ) { Canvas(Modifier.fillMaxSize()) { drawLevelPicture(level) } }
            Text(
                "Clear every arrow to finish the ${level.name.lowercase()} picture.",
                fontSize = 14.sp, color = Palette.Muted, textAlign = TextAlign.Center,
            )
            PrimaryButton("Start", onClick = onStart, icon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SettingsSheet(vm: GameViewModel, onClose: () -> Unit, onRestart: () -> Unit) {
    Scrim(onDismiss = onClose, bottom = true) {
        val offset = remember { Animatable(300f) }
        LaunchedEffect(Unit) { offset.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) }
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().graphicsLayer { translationY = offset.value.dp.toPx() }
                .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(remember { MutableInteractionSource() }, null) { }
                .navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 40.dp, height = 5.dp).background(Palette.Pale2, RoundedCornerShape(3.dp)))
            Text("Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
            SettingsCard {
                SettingRow(Icons.AutoMirrored.Outlined.VolumeUp, "Sound effects", "Taps, arrows, hints and wins", vm.soundOn, vm::toggleSound)
                SettingRow(Icons.Outlined.Vibration, "Vibration", "Buzz on crashes and removals", vm.hapticsOn, vm::toggleHaptics)
                SettingRow(Icons.Outlined.MusicNote, "Music", "Calm background tune", vm.musicOn, vm::toggleMusic)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                GhostButton("Restart", onClick = onRestart, icon = Icons.Rounded.Refresh, modifier = Modifier.weight(1f))
                PrimaryButton("Resume", onClick = onClose, modifier = Modifier.weight(1f), height = 54.dp)
            }
        }
    }
}

@Composable
private fun OutOfHearts(vm: GameViewModel) {
    Scrim {
        DialogCard {
            Box(Modifier.size(80.dp).background(Palette.ErrorSoft, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.HeartBroken, null, tint = Palette.Error, modifier = Modifier.size(42.dp))
            }
            Text("Out of Hearts", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
            Text(
                "Three crashes reset the board. Look down each arrow’s path before you tap.",
                fontSize = 14.sp, color = Palette.Muted, textAlign = TextAlign.Center,
            )
            PrimaryButton("Try Again", onClick = vm::restart, modifier = Modifier.fillMaxWidth())
            GhostButton("Main", onClick = { vm.navigate(Screen.HOME) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Full-screen celebration: blue sunburst, confetti, stars and the finished picture. */
@Composable
private fun LevelCompleted(vm: GameViewModel, level: Level) {
    val earned = vm.lives.coerceIn(1, 3)
    val isLast = vm.levelNumber >= Level.TOTAL_LEVELS
    val spin by rememberInfiniteTransition(label = "rays").animateFloat(0f, 360f, infiniteRepeatable(tween(40000, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    Box(
        Modifier.fillMaxSize().background(Palette.winBackground).clickable(remember { MutableInteractionSource() }, null) { },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * 0.58f)
            val r = size.maxDimension * 1.5f
            for (i in 0 until 16) {
                val a0 = Math.toRadians((i * 22.5 + spin).toDouble())
                val a1 = a0 + Math.toRadians(9.0)
                val p = Path().apply {
                    moveTo(c.x, c.y)
                    lineTo(c.x + (cos(a0) * r).toFloat(), c.y + (sin(a0) * r).toFloat())
                    lineTo(c.x + (cos(a1) * r).toFloat(), c.y + (sin(a1) * r).toFloat())
                    close()
                }
                drawPath(p, Color.White.copy(alpha = 0.09f))
            }
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Text(if (isLast) "All 1500 Cleared!" else "Level Completed!", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
            Text(
                "Level ${level.number} · ${level.arrows.size} arrows · ${vm.mistakes} ${if (vm.mistakes == 1) "crash" else "crashes"}",
                fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.9f),
            )
            Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                repeat(3) { i -> PopStar(i, i < earned, if (i == 1) 56 else 42, vm) }
            }
            Box(
                Modifier.weight(1f, fill = false).widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f)
                    .shadow(24.dp, RoundedCornerShape(28.dp), ambientColor = Color(0xFF001E64), spotColor = Color(0xFF001E64))
                    .background(Color.White, RoundedCornerShape(28.dp)).padding(22.dp),
            ) { Canvas(Modifier.fillMaxSize()) { drawLevelPicture(level) } }
            Spacer(Modifier.weight(0.01f))
            Spacer(Modifier.height(20.dp))
            if (!isLast) {
                val interaction = remember { MutableInteractionSource() }
                Box(
                    Modifier.pressScale(interaction).widthIn(max = 420.dp).fillMaxWidth().height(62.dp)
                        .shadow(14.dp, RoundedCornerShape(31.dp), ambientColor = Color(0xFF001E64), spotColor = Color(0xFF001E64))
                        .background(Color.White, RoundedCornerShape(31.dp))
                        .clickable(interaction, null, onClick = vm::nextLevel),
                    contentAlignment = Alignment.Center,
                ) { Text("New Game", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Palette.Blue) }
            }
            Box(
                Modifier.padding(top = 6.dp).height(48.dp).clickable(remember { MutableInteractionSource() }, null) { vm.navigate(Screen.HOME) }.padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Main", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        }
        Confetti(Modifier.fillMaxSize(), seed = vm.levelNumber)
    }
}

@Composable
private fun PopStar(index: Int, filled: Boolean, sizeDp: Int, vm: GameViewModel) {
    val s = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(650L + index * 260L)
        if (filled) vm.playStarSound(index)
        s.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
    }
    Box(Modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
        Star(false, size = sizeDp.dp, emptyColor = Color.White.copy(alpha = 0.3f))
        if (filled) Star(true, Modifier.scale(s.value).graphicsLayer { rotationZ = (1f - s.value) * -40f }, size = sizeDp.dp)
    }
}
