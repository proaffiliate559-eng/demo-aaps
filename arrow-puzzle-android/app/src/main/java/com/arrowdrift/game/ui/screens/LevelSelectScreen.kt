package com.arrowdrift.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.audio.Sfx
import com.arrowdrift.game.core.Level
import com.arrowdrift.game.core.Tier
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.ui.components.BackButton
import com.arrowdrift.game.ui.components.StarsRow
import com.arrowdrift.game.ui.components.TabBar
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
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.weight(1f).fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)) {
                BackButton(onClick = { vm.navigate(Screen.HOME) })
                Column {
                    Text("All Levels", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
                    Text("${vm.stars.count { it > 0 }} of ${Level.TOTAL_LEVELS} cleared", fontSize = 13.sp, color = Palette.Muted)
                }
            }
            Row(Modifier.fillMaxWidth().background(Palette.Pale, RoundedCornerShape(16.dp)).padding(4.dp)) {
                Tier.entries.forEach { t ->
                    val selected = t == tier
                    val bg by animateColorAsState(if (selected) Color.White else Color.Transparent, label = "tab")
                    Box(
                        Modifier.weight(1f).height(40.dp)
                            .then(if (selected) Modifier.shadow(4.dp, RoundedCornerShape(12.dp)) else Modifier)
                            .background(bg, RoundedCornerShape(12.dp))
                            .clickable(remember { MutableInteractionSource() }, null) {
                                if (tier != t) { tier = t; vm.sound.play(Sfx.CLICK) }
                            },
                        contentAlignment = Alignment.Center,
                    ) { Text(t.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (selected) Palette.Ink else Palette.Muted) }
                }
            }
            Text(
                "LEVELS ${tier.firstLevel}–${tier.lastLevel}",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Palette.Muted,
                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(60.dp), state = gridState,
                contentPadding = PaddingValues(bottom = 18.dp, top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items((tier.firstLevel..tier.lastLevel).toList(), key = { it }) { n ->
                    LevelTile(n, vm.stars[n - 1], locked = n > vm.unlockedLevel, current = n == vm.currentLevel) { vm.openLevel(n) }
                }
            }
        }
        TabBar(homeSelected = true, onHome = { vm.navigate(Screen.HOME) }, onProfile = { vm.navigate(Screen.PROFILE) })
    }
}

@Composable
private fun LevelTile(number: Int, stars: Int, locked: Boolean, current: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .pressScale(interaction)
            .aspectRatio(0.94f)
            .then(if (current) Modifier.shadow(10.dp, shape, ambientColor = Palette.Blue, spotColor = Palette.Blue) else Modifier)
            .background(if (current) Palette.Blue else if (locked) Color(0xFFF6F8FB) else Palette.Pale, shape)
            .clickable(interaction, null, enabled = !locked, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (locked) Icon(Icons.Outlined.Lock, "Locked", tint = Color(0xFFC7CFDC), modifier = Modifier.size(20.dp))
        else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$number", fontSize = if (number >= 1000) 15.sp else 16.sp, fontWeight = FontWeight.Bold, color = if (current) Color.White else Palette.Ink)
            Spacer(Modifier.height(3.dp))
            StarsRow(stars, size = 10.dp, emptyColor = if (current) Color(0xFF5D9BFF) else Color(0xFFD7DEEA))
        }
    }
}
