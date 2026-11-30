package com.arrowdrift.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.core.Tier
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.HINTS_PER_LEVEL
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.ui.components.DesignSwitch
import com.arrowdrift.game.ui.components.TabBar
import com.arrowdrift.game.ui.theme.Palette

@Composable
fun ProfileScreen(vm: GameViewModel) {
    BackHandler { vm.navigate(Screen.HOME) }
    var confirmReset by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                Box(Modifier.size(64.dp).background(Palette.avatar, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Person, null, tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text("Player", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
                    Text("${Tier.forLevel(vm.unlockedLevel).label} tier · Level ${vm.unlockedLevel} unlocked", fontSize = 14.sp, color = Palette.Muted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("${vm.stars.count { it > 0 }}", "Levels cleared", Modifier.weight(1f))
                StatCard("${vm.stars.sum()}", "Stars earned", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("$HINTS_PER_LEVEL", "Hints per level", Modifier.weight(1f))
                StatCard("${vm.totalMistakes}", "Total crashes", Modifier.weight(1f))
            }
            SectionLabel("SETTINGS")
            SettingsCard {
                SettingRow(Icons.AutoMirrored.Outlined.VolumeUp, "Sound effects", "Taps, arrows, hints and wins", vm.soundOn, vm::toggleSound)
                SettingRow(Icons.Outlined.Vibration, "Vibration", "Buzz on crashes and removals", vm.hapticsOn, vm::toggleHaptics)
                SettingRow(Icons.Outlined.MusicNote, "Music", "Calm background tune", vm.musicOn, vm::toggleMusic)
            }
            SectionLabel("PROGRESS")
            SettingsCard {
                SettingRow(Icons.Rounded.Refresh, "Reset progress", "Start again from level 1", null, { confirmReset = true }, danger = true)
                if (confirmReset) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallButton("Cancel", Color.White, Palette.Ink, Modifier.weight(1f)) { confirmReset = false }
                        SmallButton("Reset", Palette.Error, Color.White, Modifier.weight(1f)) { vm.resetProgress(); confirmReset = false }
                    }
                }
            }
        }
        TabBar(homeSelected = false, onHome = { vm.navigate(Screen.HOME) }, onProfile = {})
    }
}

@Composable
fun SectionLabel(text: String) = Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Palette.Muted, modifier = Modifier.padding(top = 6.dp))

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier) {
    Column(modifier.background(Palette.Pale, RoundedCornerShape(18.dp)).padding(14.dp)) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Palette.Muted)
    }
}

@Composable
fun SettingsCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Palette.Pale, RoundedCornerShape(20.dp))) { content() }
}

@Composable
fun SettingRow(icon: ImageVector, title: String, subtitle: String, on: Boolean?, onClick: () -> Unit, danger: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null, onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).background(Color.White, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (danger) Palette.Error else Palette.Blue, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (danger) Palette.Error else Palette.Ink)
            Text(subtitle, fontSize = 12.sp, color = Palette.Muted)
        }
        if (on != null) DesignSwitch(on)
    }
}

@Composable
private fun SmallButton(text: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(40.dp).background(bg, RoundedCornerShape(12.dp)).clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = fg, fontWeight = FontWeight.Bold) }
}

