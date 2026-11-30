package com.arrowdrift.game.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.core.Tier
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.ui.components.LogoMark
import com.arrowdrift.game.ui.components.GhostButton
import com.arrowdrift.game.ui.components.PrimaryButton
import com.arrowdrift.game.ui.components.ProgressBar
import com.arrowdrift.game.ui.components.TabBar
import com.arrowdrift.game.ui.components.drawLevelPicture
import com.arrowdrift.game.ui.theme.Palette

@Composable
fun HomeScreen(vm: GameViewModel) {
    val tier = Tier.forLevel(vm.currentLevel)
    val cleared = vm.stars.count { it > 0 }
    val tierDone = (tier.firstLevel..tier.lastLevel).count { vm.stars[it - 1] > 0 }
    val next = vm.upNext?.takeIf { it.number == vm.currentLevel }

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().statusBarsPadding().padding(horizontal = 24.dp).widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                LogoMark(size = 140.dp)
                Spacer(Modifier.height(14.dp))
                Text("Arrow Drift", fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = Palette.Title, letterSpacing = (-1).sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap an arrow to slide it out along its own path. Clear the board before your hearts run out.",
                    fontSize = 15.sp, lineHeight = 21.sp, color = Palette.Muted, textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 300.dp),
                )
            }
            // Up next card with a live thumbnail of the upcoming picture.
            Row(
                Modifier.fillMaxWidth().background(Palette.Pale, RoundedCornerShape(22.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(96.dp).background(Color.White, RoundedCornerShape(16.dp)).padding(8.dp)) {
                    if (next != null) Canvas(Modifier.fillMaxSize()) { drawLevelPicture(next) }
                }
                Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("UP NEXT", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Palette.Muted)
                    Text(
                        "Level ${vm.currentLevel}" + (next?.let { " · ${it.name}" } ?: ""),
                        fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Palette.Ink,
                    )
                    Text(
                        "${tier.label}" + (next?.let { " · ${it.arrows.size} arrows" } ?: "") + " · $tierDone/${tier.count} in tier",
                        fontSize = 13.sp, color = Palette.Muted,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ProgressBar(tierDone / tier.count.toFloat())
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                (if (cleared == 0) "Play" else "Continue") + " · Level ${vm.currentLevel}",
                onClick = vm::playCurrent, icon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            GhostButton("All Levels", onClick = { vm.navigate(Screen.LEVELS) }, icon = Icons.Rounded.GridView, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
        }
        TabBar(homeSelected = true, onHome = {}, onProfile = { vm.navigate(Screen.PROFILE) })
    }
}
