package com.arrowdrift.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.BuildConfig
import com.arrowdrift.game.core.Tier
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.HINTS_PER_LEVEL
import com.arrowdrift.game.game.MAX_LIVES
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.ui.components.BackButton
import com.arrowdrift.game.ui.components.TabBar
import com.arrowdrift.game.ui.theme.Palette

/** Shared page frame for the screens reached from Profile: back button, title, scrolling body, tab bar. */
@Composable
private fun SubPage(vm: GameViewModel, title: String, back: Screen, content: @Composable ColumnScope.() -> Unit) {
    BackHandler { vm.navigate(back) }
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.weight(1f).fillMaxWidth().statusBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, end = 20.dp, top = 6.dp, bottom = 6.dp)) {
                BackButton(onClick = { vm.navigate(back) })
                Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
        }
        TabBar(homeSelected = false, onHome = { vm.navigate(Screen.HOME) }, onProfile = { vm.navigate(Screen.PROFILE) })
    }
}

@Composable
fun NavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null, onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).background(Color.White, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Palette.Blue, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
            Text(subtitle, fontSize = 12.sp, color = Palette.Muted)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Palette.Muted, modifier = Modifier.size(24.dp))
    }
}

// ---------------------------------------------------------------------------------------
// Settings hub: the three options reached from Profile.
// ---------------------------------------------------------------------------------------
@Composable
fun SettingsHubScreen(vm: GameViewModel) {
    SubPage(vm, "Settings", back = Screen.PROFILE) {
        SettingsCard {
            NavRow(Icons.Outlined.Tune, "Game settings", "Sound, vibration, music and progress") { vm.navigate(Screen.GAME_SETTINGS) }
            NavRow(Icons.AutoMirrored.Outlined.HelpOutline, "How to play", "Goal, controls and the rules of the game") { vm.navigate(Screen.HOW_TO_PLAY) }
            NavRow(Icons.Outlined.PrivacyTip, "Privacy policy", "No permissions asked, no data collected") { vm.navigate(Screen.PRIVACY) }
        }
        Text("Arrow Lock · version ${BuildConfig.VERSION_NAME}", fontSize = 12.sp, color = Palette.Muted, modifier = Modifier.padding(start = 4.dp))
    }
}

// ---------------------------------------------------------------------------------------
// 1. Game settings
// ---------------------------------------------------------------------------------------
@Composable
fun GameSettingsScreen(vm: GameViewModel) {
    var confirmReset by remember { mutableStateOf(false) }
    SubPage(vm, "Game settings", back = Screen.SETTINGS) {
        SectionLabel("SOUND & FEEL")
        SettingsCard {
            SettingRow(Icons.AutoMirrored.Outlined.VolumeUp, "Sound effects", "Taps, arrows, hints and wins", vm.soundOn, vm::toggleSound)
            SettingRow(Icons.Outlined.Vibration, "Vibration", "Buzz on crashes and removals", vm.hapticsOn, vm::toggleHaptics)
            SettingRow(Icons.Outlined.MusicNote, "Music", "Calm background tune", vm.musicOn, vm::toggleMusic)
        }
        SectionLabel("PROGRESS")
        SettingsCard {
            SettingRow(Icons.Rounded.Refresh, "Reset progress", "Start again from level 1", null, { confirmReset = true }, danger = true)
            if (confirmReset) {
                Text(
                    "This clears your unlocked levels and stars. It cannot be undone.",
                    fontSize = 13.sp, color = Palette.Muted, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                )
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConfirmButton("Cancel", Color.White, Palette.Ink, Modifier.weight(1f)) { confirmReset = false }
                    ConfirmButton("Reset", Palette.Error, Color.White, Modifier.weight(1f)) { vm.resetProgress(); confirmReset = false }
                }
            }
        }
    }
}

@Composable
private fun ConfirmButton(text: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(40.dp).background(bg, RoundedCornerShape(12.dp)).clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = fg, fontWeight = FontWeight.Bold) }
}

// ---------------------------------------------------------------------------------------
// 2. How to play (about the game + rules)
// ---------------------------------------------------------------------------------------
@Composable
fun HowToPlayScreen(vm: GameViewModel) {
    SubPage(vm, "How to play", back = Screen.SETTINGS) {
        Text(
            "Arrow Lock is a calm logic puzzle. Every board is a picture made of snake-shaped arrows. Your job is to unlock the picture by sending every arrow off the board.",
            fontSize = 15.sp, lineHeight = 22.sp, color = Palette.Ink,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RuleDiagram("Free: the path to the edge is clear", free = true, modifier = Modifier.weight(1f))
            RuleDiagram("Blocked: another arrow is in the way", free = false, modifier = Modifier.weight(1f))
        }
        SectionLabel("HOW TO PLAY")
        Steps(
            "Tap an arrow. It slides forward along its own path and out of the board.",
            "An arrow can only leave if nothing stands between its head and the edge, in the direction it points.",
            "Clear the free arrows first. Each one you remove opens the way for others.",
            "Remove every arrow to finish the picture and complete the level.",
        )
        SectionLabel("RULES")
        Steps(
            "You have $MAX_LIVES hearts per level. Tapping a blocked arrow makes it crash and costs one heart.",
            "Lose all $MAX_LIVES hearts and the level starts again.",
            "You get $HINTS_PER_LEVEL hints on every level. A hint lights up an arrow that can leave right now. Hints do not carry over.",
            "Stars show how many hearts you kept: 3 hearts left means 3 stars.",
            "Clear a level to unlock the next one. Your progress saves automatically.",
        )
        SectionLabel("TOOLS")
        Steps(
            "Hint (light bulb): shows a safe arrow to tap.",
            "Grid (#): shows the rows and columns so you can see which arrows line up.",
            "Settings (gear): sound, vibration, music and restart.",
        )
        SectionLabel("LEVELS")
        Steps(
            "Easy: levels ${Tier.EASY.firstLevel}–${Tier.EASY.lastLevel}. The first five teach the basics.",
            "Hard: levels ${Tier.HARD.firstLevel}–${Tier.HARD.lastLevel}. Bigger pictures, longer arrows.",
            "Expert: levels ${Tier.EXPERT.firstLevel}–${Tier.EXPERT.lastLevel}. The largest, densest boards.",
            "Every level can be solved. A computer check proves it for all 1500.",
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Steps(vararg lines: String) {
    Column(Modifier.fillMaxWidth().background(Palette.Pale, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        lines.forEachIndexed { i, line ->
            Row {
                Box(Modifier.size(24.dp).background(Palette.Blue, CircleShape), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(line, fontSize = 14.sp, lineHeight = 20.sp, color = Palette.Ink, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
            }
        }
    }
}

/** Tiny board showing an arrow whose lane is clear (blue) or blocked (red). */
@Composable
private fun RuleDiagram(caption: String, free: Boolean, modifier: Modifier) {
    Column(modifier.background(Palette.Pale, RoundedCornerShape(18.dp)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth().height(90.dp)) {
            val c = size.width / 5f
            val top = (size.height - c * 3) / 2
            for (x in 0 until 5) for (y in 0 until 3) drawCircle(Palette.Dot, c * 0.06f, Offset(c * (x + 0.5f), top + c * (y + 0.5f)))
            val main = if (free) Palette.Blue else Palette.Error
            arrow(listOf(Offset(c * 0.5f, top + c * 2.5f), Offset(c * 0.5f, top + c * 1.5f), Offset(c * 2.5f, top + c * 1.5f)), main, c)
            if (!free) arrow(listOf(Offset(c * 3.5f, top + c * 2.5f), Offset(c * 3.5f, top + c * 0.5f)), Palette.ArrowNavy, c)
            // Exit lane hint.
            drawLine(main.copy(alpha = 0.35f), Offset(c * 2.9f, top + c * 1.5f), Offset(size.width, top + c * 1.5f), c * 0.06f, StrokeCap.Round,
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(c * 0.15f, c * 0.15f)))
        }
        Text(caption, fontSize = 12.sp, color = Palette.Muted, lineHeight = 16.sp)
    }
}

private fun DrawScope.arrow(points: List<Offset>, color: Color, c: Float) {
    val p = Path().apply { moveTo(points[0].x, points[0].y); points.drop(1).forEach { lineTo(it.x, it.y) } }
    drawPath(p, color, style = Stroke(c * 0.13f, cap = StrokeCap.Round))
    val a = points[points.size - 2]
    val b = points.last()
    val dx = Math.signum(b.x - a.x)
    val dy = Math.signum(b.y - a.y)
    val tip = Offset(b.x + dx * c * 0.25f, b.y + dy * c * 0.25f)
    val base = Offset(b.x - dx * c * 0.15f, b.y - dy * c * 0.15f)
    val h = c * 0.22f
    drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(base.x - dy * h, base.y + dx * h); lineTo(base.x + dy * h, base.y - dx * h); close() }, color)
}

// ---------------------------------------------------------------------------------------
// 3. Privacy policy
// ---------------------------------------------------------------------------------------
@Composable
fun PrivacyPolicyScreen(vm: GameViewModel) {
    SubPage(vm, "Privacy policy", back = Screen.SETTINGS) {
        Box(Modifier.fillMaxWidth().background(Palette.TabActive, RoundedCornerShape(20.dp)).padding(16.dp)) {
            Text(
                "Arrow Lock does not ask you for any permissions and does not collect any information about you.",
                fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = Palette.Blue,
            )
        }
        Text("Last updated: 30 November 2026", fontSize = 12.sp, color = Palette.Muted)
        PolicySection(
            "Permissions",
            "The app never shows a permission request. It does not use your camera, microphone, contacts, location, photos, files, phone or messages.\n\n" +
                "The only system feature it uses is vibration, for small buzzes when you remove or crash an arrow. Android allows this automatically without asking, and it gives the app no access to any of your information. You can turn vibration off in Game settings.",
        )
        PolicySection(
            "Internet",
            "The app has no internet access. It works completely offline and sends nothing anywhere.",
        )
        PolicySection(
            "Information we collect",
            "None. There is no account or sign-in, and no ads, analytics or tracking.",
        )
        PolicySection(
            "What is saved on your phone",
            "Only your game progress and choices: unlocked levels, stars, the board you are playing, and your sound, vibration, music and grid settings. This stays on your device. It is removed when you use Reset progress or uninstall the app.",
        )
        PolicySection(
            "Children",
            "The game is suitable for all ages. Because it collects no information, it collects none from children either.",
        )
        PolicySection(
            "Changes",
            "If this policy ever changes, the new version will be shown here with a new date.",
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    Column(Modifier.fillMaxWidth().background(Palette.Pale, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
        Text(body, fontSize = 14.sp, lineHeight = 21.sp, color = Palette.Ink)
    }
}
