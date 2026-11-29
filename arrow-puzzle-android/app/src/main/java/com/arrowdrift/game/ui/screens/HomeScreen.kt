package com.arrowdrift.game.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MobileOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.core.Level
import com.arrowdrift.game.core.Tier
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.ui.components.Chip
import com.arrowdrift.game.ui.components.Emblem
import com.arrowdrift.game.ui.components.PrimaryButton
import com.arrowdrift.game.ui.components.ProgressBar
import com.arrowdrift.game.ui.components.RoundIconButton
import com.arrowdrift.game.ui.components.SecondaryButton
import com.arrowdrift.game.ui.components.Star
import com.arrowdrift.game.ui.theme.Palette

@Composable
fun HomeScreen(vm: GameViewModel) {
    val float by rememberInfiniteTransition(label = "float").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "f",
    )
    val tier = Tier.forLevel(vm.currentLevel)
    val completed = vm.stars.count { it > 0 }
    val totalStars = vm.stars.sum()
    val tierDone = (tier.firstLevel..tier.lastLevel).count { vm.stars[it - 1] > 0 }

    Box(Modifier.fillMaxSize().background(Palette.background)) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .shadow(5.dp, RoundedCornerShape(50), ambientColor = Palette.Blue.copy(alpha = 0.3f), spotColor = Palette.Blue.copy(alpha = 0.3f))
                        .background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Star(true, size = 20.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("$totalStars", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                }
                Spacer(Modifier.weight(1f))
                RoundIconButton(
                    if (vm.hapticsOn) Icons.Rounded.Vibration else Icons.Rounded.MobileOff,
                    "Vibration", onClick = vm::toggleHaptics,
                    tint = if (vm.hapticsOn) Palette.Blue else Palette.Muted,
                )
                Spacer(Modifier.width(10.dp))
                RoundIconButton(
                    if (vm.soundOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    "Sound", onClick = vm::toggleSound,
                    tint = if (vm.soundOn) Palette.Blue else Palette.Muted,
                )
            }

            Spacer(Modifier.weight(0.8f))
            Emblem(
                Modifier
                    .graphicsLayer { translationY = -10.dp.toPx() * float; rotationZ = -3f + 6f * float }
                    .shadow(24.dp, RoundedCornerShape(34.dp), ambientColor = Palette.Blue, spotColor = Palette.Blue),
                size = 128.dp,
            )
            Spacer(Modifier.height(26.dp))
            Text("Arrow Drift", style = MaterialTheme.typography.displaySmall, color = Palette.Navy)
            Spacer(Modifier.height(6.dp))
            Text(
                "Tap each arrow to send it gliding away.\nClear the board without a crash.",
                style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(1f))

            // Progress card.
            Column(
                Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = Palette.Blue.copy(alpha = 0.35f), spotColor = Palette.Blue.copy(alpha = 0.35f))
                    .background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(28.dp))
                    .border(1.dp, Palette.Line, RoundedCornerShape(28.dp))
                    .padding(22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("NEXT UP", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
                        Text("Level ${vm.currentLevel}", style = MaterialTheme.typography.headlineMedium, color = Palette.Navy)
                    }
                    Chip(tier.label, Palette.tier(tier))
                }
                Spacer(Modifier.height(14.dp))
                ProgressBar(tierDone / tier.count.toFloat(), Palette.tier(tier))
                Spacer(Modifier.height(8.dp))
                Row {
                    Text("${tier.label} · $tierDone / ${tier.count}", style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
                    Spacer(Modifier.weight(1f))
                    Text("$completed / ${Level.TOTAL_LEVELS} cleared", style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    if (completed == 0) "Play" else "Continue",
                    onClick = vm::playCurrent,
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    "All Levels", onClick = { vm.navigate(Screen.LEVELS) },
                    icon = Icons.Rounded.GridView, modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Tier.entries.forEach { t ->
                    Box(Modifier.size(8.dp).background(Palette.tier(t), RoundedCornerShape(50)))
                    Text(t.label, fontSize = 12.sp, color = Palette.Muted)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
