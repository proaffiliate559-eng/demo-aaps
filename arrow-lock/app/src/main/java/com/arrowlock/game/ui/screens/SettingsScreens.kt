package com.arrowlock.game.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.data.Settings
import com.arrowlock.game.ui.components.AlIcons
import com.arrowlock.game.ui.components.NavRow
import com.arrowlock.game.ui.components.SwitchRow
import com.arrowlock.game.ui.components.TopBar
import com.arrowlock.game.ui.components.pressable
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.DmSans
import com.arrowlock.game.ui.theme.Sora

/** Settings: game settings (switches + reset progress), How to play, Privacy policy, ad privacy choices. */
@Composable
fun SettingsScreen(
    settings: Settings,
    resetConfirm: Boolean,
    onBack: () -> Unit,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    onMusic: (Boolean) -> Unit,
    onRequestReset: () -> Unit,
    onCancelReset: () -> Unit,
    onConfirmReset: () -> Unit,
    onHowTo: () -> Unit,
    onPrivacy: () -> Unit,
    onPrivacyChoices: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Settings", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
                    .background(AL.Pale, RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text("Game settings", Modifier.padding(top = 10.dp, bottom = 2.dp), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AL.Ink)
                SwitchRow("Sound effects", settings.sound, onSound)
                SwitchRow("Vibration", settings.vibration, onVibration)
                SwitchRow("Music", settings.music, onMusic)
                Text(
                    "Reset progress",
                    Modifier.fillMaxWidth().pressable(onRequestReset).padding(vertical = 13.dp).testTag("reset"),
                    fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AL.Red,
                )
                if (resetConfirm) {
                    Column(
                        Modifier.padding(bottom = 12.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(14.dp)).padding(12.dp),
                    ) {
                        Text(
                            "This clears your unlocked levels and stars. It cannot be undone.",
                            fontFamily = DmSans, fontSize = 14.sp, color = AL.Muted,
                        )
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End) {
                            Text(
                                "Cancel",
                                Modifier.background(AL.Pale2, CircleShape).pressable(onCancelReset).padding(horizontal = 16.dp, vertical = 8.dp),
                                fontFamily = DmSans, fontWeight = FontWeight.Bold, color = AL.Ink,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Reset",
                                Modifier.background(AL.Red, CircleShape).pressable(onConfirmReset).padding(horizontal = 16.dp, vertical = 8.dp).testTag("confirmReset"),
                                fontFamily = DmSans, fontWeight = FontWeight.Bold, color = Color.White,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            NavRow(AlIcons.Bulb, "How to play", onHowTo)
            NavRow(AlIcons.Shield, "Privacy policy", onPrivacy)
            if (onPrivacyChoices != null) NavRow(AlIcons.Shield, "Ad privacy choices", onPrivacyChoices)
        }
    }
}

@Composable
private fun DocPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 30.dp),
            content = content,
        )
    }
}

@Composable
private fun H(text: String) = Text(
    text, Modifier.padding(top = 20.dp, bottom = 6.dp),
    fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = AL.Ink,
)

@Composable
private fun P(text: String) = Text(text, Modifier.padding(vertical = 3.dp), fontFamily = DmSans, fontSize = 15.sp, lineHeight = 23.sp, color = Color(0xFF3A4361))

@Composable
private fun Li(mark: String, text: String, bold: String? = null) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(mark, Modifier.width(22.dp), fontFamily = DmSans, fontSize = 15.sp, lineHeight = 23.sp, color = Color(0xFF3A4361))
        Text(
            buildAnnotatedString {
                if (bold != null) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = AL.Ink)) { append(bold) }
                append(text)
            },
            fontFamily = DmSans, fontSize = 15.sp, lineHeight = 23.sp, color = Color(0xFF3A4361),
        )
    }
}

private fun DrawScope.miniArrow(points: List<Offset>, color: Color, u: Float) {
    val p = Path()
    points.forEachIndexed { i, o -> if (i == 0) p.moveTo(o.x * u, o.y * u) else p.lineTo(o.x * u, o.y * u) }
    drawPath(p, color, style = Stroke(4 * u, cap = StrokeCap.Round))
}

private fun DrawScope.head(tip: Offset, dx: Float, dy: Float, color: Color, u: Float) {
    val bx = tip.x - dx * 12
    val by = tip.y - dy * 12
    val p = Path().apply {
        moveTo(tip.x * u, tip.y * u)
        lineTo((bx - dy * 7) * u, (by + dx * 7) * u)
        lineTo((bx + dy * 7) * u, (by - dx * 7) * u)
        close()
    }
    drawPath(p, color)
}

@Composable
fun HowToPlayScreen(onBack: () -> Unit) {
    DocPage("How to play", onBack) {
        P("Every board is a picture made of arrows. Each arrow can only move forward, along its own path, in the direction its head points.")
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Diagram("Free: path clear", AL.Blue, Modifier.weight(1f)) { u ->
                drawLine(AL.Blue, Offset(70 * u, 35 * u), Offset(114 * u, 35 * u), 2.5f * u, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(3 * u, 5 * u)))
                miniArrow(listOf(Offset(14f, 55f), Offset(14f, 35f), Offset(58f, 35f)), AL.Navy, u)
                head(Offset(70f, 35f), 1f, 0f, AL.Navy, u)
            }
            Diagram("Blocked: path stopped", AL.Red, Modifier.weight(1f)) { u ->
                miniArrow(listOf(Offset(10f, 35f), Offset(46f, 35f)), AL.Red, u)
                head(Offset(58f, 35f), 1f, 0f, AL.Red, u)
                miniArrow(listOf(Offset(74f, 60f), Offset(74f, 14f)), AL.Navy, u)
                head(Offset(74f, 2f), 0f, -1f, AL.Navy, u)
            }
        }
        H("How to play")
        Li("1.", "Look at where an arrow points and follow its path to the edge of the board.")
        Li("2.", "If nothing is in the way, tap it. It slides out along its own path.")
        Li("3.", "If another arrow is in the way, tapping it causes a crash and costs a heart.")
        Li("4.", "Clear every arrow to finish the picture.")
        H("Rules")
        Li("•", "You have 3 hearts on each level. Three crashes reset the board.")
        Li("•", "You get 3 hints on levels 1 to 5, then only 1 hint per level.")
        Li("•", "Stars = hearts left when you finish.")
        Li("•", "Your progress saves automatically on this device.")
        H("Tools")
        Li("•", " lights up a good arrow to tap next.", "Hint")
        Li("•", " shows grid lines and a guide from each arrow head to the edge.", "Grid")
        Li("•", " (the gear) turns sound, vibration and music on or off and lets you restart.", "Settings")
        H("Levels")
        P("Play one level at a time. Finish a level to unlock the next one. Levels get harder as you go: bigger pictures and more arrows. Every level can be solved.")
        P("Levels 1 to 5 teach the basics. From level 6 boards have 28 or more long arrows in long chains: most arrows are blocked until others leave. Every 5th level from 10 on is a red Danger level with 30% more arrows.")
    }
}

@Composable
private fun Diagram(caption: String, color: Color, modifier: Modifier, draw: DrawScope.(Float) -> Unit) {
    Column(
        modifier.background(AL.Pale, RoundedCornerShape(16.dp)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(120f / 70f)) { draw(size.width / 120f) }
        Text(caption, Modifier.padding(top = 6.dp), fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color, textAlign = TextAlign.Center)
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    DocPage("Privacy policy", onBack) {
        Text(
            "Arrow Lock has no account and keeps your game progress on your device. It shows banner ads from Google AdMob, which uses some device information to show and measure ads.",
            Modifier.padding(top = 4.dp).fillMaxWidth().background(Color(0xFFE8F1FF), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
            fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp, color = AL.Deep,
        )
        H("Ads")
        P("The game shows banner ads served by Google AdMob. To show, limit and measure ads and to prevent fraud, Google may collect your device's advertising ID, IP address, approximate location derived from it, device and app information, and how you interact with ads. Google handles this data under its own policy: policies.google.com/technologies/partner-sites.")
        H("Your choices")
        P("If you are in a region that requires it (such as the EEA, the UK or Switzerland), the game asks for your consent before showing personalised ads. You can change your choice any time in Settings > Ad privacy choices. You can also reset or delete your advertising ID in your device's Google settings.")
        H("Permissions")
        P("The game uses internet access to load ads and vibration for short haptic feedback. Neither needs your approval. You can turn vibration off in Settings.")
        H("What is saved on your device")
        P("Your unlocked level, stars, the board you are playing, hints left, daily challenge results and your sound, vibration, music and grid settings. This stays on your device, is never sent to us, and is removed when you use Reset progress or uninstall the game.")
        H("Information we collect")
        P("We, the developers, do not collect or receive any personal information. There is no account, sign-in or analytics of our own.")
        H("Children")
        P("Arrow Lock is not directed at children under 13.")
        H("Changes")
        P("If this policy changes, the new version will be shown here in the game.")
    }
}
