package com.arrowdrift.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.core.Tier
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.ui.components.RoundIconButton
import com.arrowdrift.game.ui.components.StarsRow
import com.arrowdrift.game.ui.components.pressScale
import com.arrowdrift.game.ui.theme.Palette

@Composable
fun LevelSelectScreen(vm: GameViewModel) {
    BackHandler { vm.navigate(Screen.HOME) }
    var tier by rememberSaveable { mutableStateOf(Tier.forLevel(vm.currentLevel)) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(tier) {
        val target = if (vm.currentLevel in tier.firstLevel..tier.lastLevel) vm.currentLevel - tier.firstLevel else 0
        gridState.scrollToItem((target - 10).coerceAtLeast(0))
    }

    Box(Modifier.fillMaxSize().background(Palette.background)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onClick = { vm.navigate(Screen.HOME) })
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Levels", style = MaterialTheme.typography.headlineMedium, color = Palette.Navy)
                    Text(
                        "${vm.stars.count { it > 0 }} of 1500 cleared",
                        style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                    )
                }
            }
            // Tier selector.
            Row(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(50))
                    .border(1.dp, Palette.Line, RoundedCornerShape(50))
                    .padding(4.dp),
            ) {
                Tier.entries.forEach { t ->
                    val selected = t == tier
                    val bg by animateColorAsState(if (selected) Palette.tier(t) else Color.Transparent, label = "tab")
                    Box(
                        Modifier
                            .weight(1f)
                            .height(40.dp)
                            .background(bg, RoundedCornerShape(50))
                            .clickable(remember { MutableInteractionSource() }, null) {
                                if (tier != t) {
                                    tier = t
                                    vm.sound.play(com.arrowdrift.game.audio.Sfx.CLICK)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t.label, color = if (selected) Color.White else Palette.Ink, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Levels ${tier.firstLevel}–${tier.lastLevel}",
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium, color = Palette.Muted,
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(64.dp),
                state = gridState,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items((tier.firstLevel..tier.lastLevel).toList(), key = { it }) { n ->
                    LevelTile(
                        number = n,
                        stars = vm.stars[n - 1],
                        locked = n > vm.unlockedLevel,
                        current = n == vm.currentLevel,
                        accent = Palette.tier(tier),
                        onClick = { vm.openLevel(n) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelTile(number: Int, stars: Int, locked: Boolean, current: Boolean, accent: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    val bg = when {
        current -> accent
        locked -> Color(0xFFEFF3FB)
        else -> Color.White
    }
    Box(
        Modifier
            .pressScale(interaction)
            .aspectRatio(0.9f)
            .then(if (!locked) Modifier.shadow(if (current) 10.dp else 4.dp, shape, ambientColor = accent.copy(alpha = 0.4f), spotColor = accent.copy(alpha = 0.4f)) else Modifier)
            .background(bg, shape)
            .border(1.dp, if (current) Color.Transparent else Palette.Line, shape)
            .clickable(interaction, null, enabled = !locked, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (locked) {
            Icon(Icons.Rounded.Lock, "Locked", tint = Palette.Dot, modifier = Modifier.size(20.dp))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$number",
                    color = if (current) Color.White else Palette.Navy,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (number >= 1000) 15.sp else 17.sp,
                )
                Spacer(Modifier.height(4.dp))
                StarsRow(stars, size = 11.dp)
            }
        }
    }
}
