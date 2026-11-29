package com.arrowdrift.game.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.ui.theme.Palette
import kotlin.math.cos
import kotlin.math.sin

/** Press feedback shared by every button: a quick squash on touch. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "press")
    return this.scale(s)
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, height: Dp = 58.dp) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .pressScale(interaction)
            .height(height)
            .shadow(16.dp, RoundedCornerShape(height / 2), ambientColor = Palette.BlueDeep, spotColor = Palette.BlueDeep)
            .background(Palette.primaryButton, RoundedCornerShape(height / 2))
            .clickable(interaction, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp))
        }
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, height: Dp = 54.dp) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .pressScale(interaction)
            .height(height)
            .background(Palette.Pale, RoundedCornerShape(height / 2))
            .clickable(interaction, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Palette.Blue, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = Palette.Ink, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
        }
    }
}

/** Plain blue icon (Back, Settings) used in the game top bar. */
@Composable
fun BlueIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 30.dp) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier.pressScale(interaction).size(46.dp).clickable(interaction, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = Palette.Blue, modifier = Modifier.size(size)) }
}

@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) =
    BlueIconButton(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back", onClick, modifier, size = 26.dp)

@Composable
fun GearButton(onClick: () -> Unit, modifier: Modifier = Modifier) =
    BlueIconButton(Icons.Outlined.Settings, "Settings", onClick, modifier)

/** Big round white action (Hint / Grid) with optional count badge. */
@Composable
fun RoundAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, badge: String? = null, active: Boolean = false, dim: Boolean = false) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (active) Palette.Blue else Color.White, label = "bg")
    val fg = when {
        active -> Color.White
        dim -> Color(0xFFA9B3C6)
        else -> Palette.Blue
    }
    Box(modifier) {
        Box(
            Modifier
                .pressScale(interaction)
                .size(74.dp)
                .shadow(14.dp, CircleShape, ambientColor = Palette.Blue.copy(alpha = 0.5f), spotColor = Palette.Blue.copy(alpha = 0.5f))
                .background(bg, CircleShape)
                .clickable(interaction, null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = fg, modifier = Modifier.size(32.dp)) }
        if (badge != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .size(30.dp)
                    .border(3.dp, Color.White, CircleShape)
                    .padding(3.dp)
                    .background(if (dim) Color(0xFFA9B3C6) else Palette.Blue, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(badge, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun Pill(modifier: Modifier = Modifier, bg: Color = Palette.Pale, content: @Composable () -> Unit) {
    Row(
        modifier.background(bg, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
fun PillText(text: String, color: Color = Palette.Ink) = Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)

/** Paper-plane style arrow glyph used on the "arrows left" pill. */
@Composable
fun ArrowGlyph(modifier: Modifier = Modifier, color: Color = Palette.Title) {
    Canvas(modifier.size(18.dp)) {
        val w = size.width / 24f
        val p = Path().apply {
            moveTo(20 * w, 4 * w); lineTo(5.5f * w, 9.5f * w); lineTo(10.8f * w, 11.7f * w); lineTo(4 * w, 18.5f * w)
            lineTo(5.5f * w, 20 * w); lineTo(12.3f * w, 13.2f * w); lineTo(14.5f * w, 18.5f * w); close()
        }
        drawPath(p, color)
    }
}

/** Glossy heart that pops when a life is lost. */
@Composable
fun Heart(filled: Boolean, modifier: Modifier = Modifier, size: Dp = 30.dp) {
    val fill by animateFloatAsState(if (filled) 1f else 0f, tween(380), label = "heart")
    val pop = remember { Animatable(1f) }
    LaunchedEffect(filled) {
        if (!filled) {
            pop.animateTo(1.45f, tween(110))
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    Canvas(modifier.size(size).scale(pop.value)) {
        val w = this.size.width / 24f
        val p = Path().apply {
            moveTo(12 * w, 21 * w)
            cubicTo(5 * w, 16.5f * w, 2.5f * w, 12.8f * w, 2.5f * w, 9 * w)
            cubicTo(2.5f * w, 5.2f * w, 8.5f * w, 3.2f * w, 12 * w, 7.8f * w)
            cubicTo(15.5f * w, 3.2f * w, 21.5f * w, 5.2f * w, 21.5f * w, 9 * w)
            cubicTo(21.5f * w, 12.8f * w, 19 * w, 16.5f * w, 12 * w, 21 * w)
            close()
        }
        drawPath(p, Color(0xFFE6EBF3))
        if (fill > 0.01f) {
            drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFF5A6B), Color(0xFFE0182D))), alpha = fill)
            rotate(-30f, Offset(7.8f * w, 8.2f * w)) {
                drawOval(Color.White.copy(alpha = 0.5f * fill), Offset(5.8f * w, 6.9f * w), Size(4 * w, 2.6f * w))
            }
        }
    }
}

@Composable
fun Star(filled: Boolean, modifier: Modifier = Modifier, size: Dp = 16.dp, emptyColor: Color = Color(0xFFD7DEEA)) {
    Canvas(modifier.size(size)) {
        val c = Offset(this.size.width / 2, this.size.height / 2)
        val r = this.size.minDimension / 2
        val p = Path()
        for (i in 0 until 10) {
            val rr = if (i % 2 == 0) r else r * 0.45f
            val a = Math.toRadians(-90.0 + i * 36.0)
            val x = c.x + (cos(a) * rr).toFloat()
            val y = c.y + (sin(a) * rr).toFloat() + r * 0.06f
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        if (filled) {
            drawPath(p, Palette.Gold)
            drawPath(p, Palette.GoldDeep, style = Stroke(r * 0.08f, join = StrokeJoin.Round))
        } else drawPath(p, emptyColor)
    }
}

@Composable
fun StarsRow(count: Int, modifier: Modifier = Modifier, size: Dp = 10.dp, emptyColor: Color = Color(0xFFD7DEEA)) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(1.dp)) { repeat(3) { Star(it < count, size = size, emptyColor = emptyColor) } }
}

/** Game emblem: a little line-art board with one blue arrow escaping (matches the Figma Home). */
@Composable
fun Emblem(modifier: Modifier = Modifier, size: Dp = 150.dp) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 150f
        drawRoundRect(Palette.Pale, Offset(6 * u, 6 * u), Size(138 * u, 138 * u), androidx.compose.ui.geometry.CornerRadius(36 * u))
        val st = Stroke(5.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun poly(color: Color, vararg pts: Float) {
            val p = Path().apply { moveTo(pts[0] * u, pts[1] * u); var i = 2; while (i < pts.size) { lineTo(pts[i] * u, pts[i + 1] * u); i += 2 } }
            drawPath(p, color, style = st)
        }
        fun tri(color: Color, vararg pts: Float) {
            drawPath(Path().apply { moveTo(pts[0] * u, pts[1] * u); lineTo(pts[2] * u, pts[3] * u); lineTo(pts[4] * u, pts[5] * u); close() }, color)
        }
        val n = Palette.ArrowNavy
        poly(n, 34f, 112f, 34f, 40f, 68f, 40f); tri(n, 76f, 40f, 66f, 34f, 66f, 46f)
        poly(n, 50f, 58f, 50f, 98f, 80f, 98f, 80f, 78f); tri(n, 80f, 70f, 74f, 80f, 86f, 80f)
        poly(n, 98f, 112f, 98f, 58f, 82f, 58f); tri(n, 74f, 58f, 84f, 52f, 84f, 64f)
        poly(n, 116f, 34f, 116f, 96f); tri(n, 116f, 26f, 110f, 36f, 122f, 36f)
        poly(Palette.Blue, 66f, 128f, 96f, 128f, 96f, 116f); tri(Palette.Blue, 96f, 104f, 90f, 114f, 102f, 114f)
        for (x in listOf(34f, 50f, 116f)) drawCircle(Palette.Dot, 3 * u, Offset(x * u, 128 * u))
    }
}

/** Bottom navigation with the two tabs from the design: Home and Profile. */
@Composable
fun TabBar(homeSelected: Boolean, onHome: () -> Unit, onProfile: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Pale2))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 10.dp)) {
            TabItem(Icons.Outlined.Home, "Home", homeSelected, onHome, Modifier.weight(1f))
            TabItem(Icons.Outlined.Person, "Profile", !homeSelected, onProfile, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TabItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val color = if (selected) Palette.Blue else Palette.Muted
    val pillW by animateDpAsState(if (selected) 56.dp else 40.dp, label = "pill")
    Column(modifier.clickable(interaction, null, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.width(pillW).height(30.dp).background(if (selected) Palette.TabActive else Color.Transparent, RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = color, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.height(3.dp))
        Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** iOS-style switch drawn to the design spec (blue on, grey off). */
@Composable
fun DesignSwitch(on: Boolean, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(if (on) Palette.Blue else Palette.SwitchOff, label = "sw")
    val x by animateDpAsState(if (on) 23.dp else 3.dp, spring(dampingRatio = 0.6f), label = "knob")
    Box(modifier.width(50.dp).height(30.dp).background(bg, RoundedCornerShape(15.dp))) {
        Box(Modifier.offset(x = x, y = 3.dp).size(24.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape))
    }
}

@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(600), label = "progress")
    Box(modifier.height(6.dp).fillMaxWidth().background(Palette.Pale2, RoundedCornerShape(3.dp))) {
        Box(Modifier.fillMaxWidth(p).height(6.dp).background(Palette.Blue, RoundedCornerShape(3.dp)))
    }
}
