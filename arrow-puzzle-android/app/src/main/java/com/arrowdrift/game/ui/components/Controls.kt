package com.arrowdrift.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 60.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction)
            .height(height)
            .shadow(14.dp, RoundedCornerShape(height / 2), ambientColor = Palette.Blue, spotColor = Palette.Blue)
            .background(Palette.primaryButton, RoundedCornerShape(height / 2))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(height / 2))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontSize = 19.sp))
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 54.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction)
            .height(height)
            .shadow(6.dp, RoundedCornerShape(height / 2), ambientColor = Palette.Blue.copy(alpha = 0.4f), spotColor = Palette.Blue.copy(alpha = 0.4f))
            .background(Color.White, RoundedCornerShape(height / 2))
            .border(1.5.dp, Palette.Line, RoundedCornerShape(height / 2))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Palette.Blue, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = Palette.Ink, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Round white icon button used in top bars. */
@Composable
fun RoundIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Palette.Ink) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction)
            .size(46.dp)
            .shadow(5.dp, CircleShape, ambientColor = Palette.Blue.copy(alpha = 0.3f), spotColor = Palette.Blue.copy(alpha = 0.3f))
            .background(Color.White, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/** Large bottom-bar action (Hint / Grid) with an optional counter badge and active state. */
@Composable
fun ActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val bg = if (active) Palette.primaryButton else Brush.verticalGradient(listOf(Color.White, Color.White))
    val fg = if (active) Color.White else if (enabled) Palette.Blue else Palette.Muted
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box {
            Box(
                modifier = Modifier
                    .pressScale(interaction)
                    .size(68.dp)
                    .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = Palette.Blue.copy(alpha = 0.5f), spotColor = Palette.Blue.copy(alpha = 0.5f))
                    .background(bg, RoundedCornerShape(24.dp))
                    .border(1.5.dp, if (active) Color.Transparent else Palette.Line, RoundedCornerShape(24.dp))
                    .clickable(interactionSource = interaction, indication = null, onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, label, tint = fg, modifier = Modifier.size(30.dp))
            }
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 0.dp)
                        .graphicsLayer { translationX = 6.dp.toPx(); translationY = (-6).dp.toPx() }
                        .size(26.dp)
                        .background(if (enabled) Palette.Gold else Palette.Muted, CircleShape)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(badge, color = if (enabled) Palette.Navy else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.Ink)
    }
}

/** Heart drawn as a path so it can crack and fade when a life is lost. */
@Composable
fun Heart(filled: Boolean, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    val fill by animateFloatAsState(if (filled) 1f else 0f, tween(380), label = "heart")
    val pop = remember { Animatable(1f) }
    LaunchedEffect(filled) {
        if (!filled) {
            pop.animateTo(1.45f, tween(110))
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    Canvas(modifier.size(size).scale(pop.value)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.5f, h * 0.88f)
            cubicTo(w * 0.08f, h * 0.60f, w * 0.0f, h * 0.30f, w * 0.18f, h * 0.15f)
            cubicTo(w * 0.32f, h * 0.03f, w * 0.46f, h * 0.10f, w * 0.5f, h * 0.24f)
            cubicTo(w * 0.54f, h * 0.10f, w * 0.68f, h * 0.03f, w * 0.82f, h * 0.15f)
            cubicTo(w * 1.0f, h * 0.30f, w * 0.92f, h * 0.60f, w * 0.5f, h * 0.88f)
            close()
        }
        drawPath(p, Palette.Line, style = Stroke(width = w * 0.08f))
        if (fill > 0.01f) {
            drawPath(p, Brush.verticalGradient(listOf(Color(0xFFFF6B81), Color(0xFFE11D48))), alpha = fill)
            drawCircle(Color.White.copy(alpha = 0.45f * fill), w * 0.08f, Offset(w * 0.3f, h * 0.3f))
        }
    }
}

/** Five-point star used for level ratings. */
@Composable
fun Star(filled: Boolean, modifier: Modifier = Modifier, size: Dp = 16.dp) {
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
            drawPath(p, Brush.verticalGradient(listOf(Palette.Gold, Palette.GoldDeep)))
        } else {
            drawPath(p, Palette.Line)
        }
    }
}

@Composable
fun StarsRow(count: Int, modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        repeat(3) { Star(it < count, size = size) }
    }
}

@Composable
fun Chip(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(text.uppercase(), color = color, style = MaterialTheme.typography.labelMedium)
    }
}

/** The game emblem: two interlocking snake arrows, drawn in code. */
@Composable
fun Emblem(modifier: Modifier = Modifier, size: Dp = 120.dp) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        drawRoundRect(
            Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A)), Offset.Zero, Offset(s, s)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.26f),
        )
        val stroke = Stroke(width = s * 0.085f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        fun arrow(points: List<Offset>, color: Color) {
            val p = Path().apply {
                moveTo(points[0].x * s, points[0].y * s)
                points.drop(1).forEach { lineTo(it.x * s, it.y * s) }
            }
            drawPath(p, color, style = stroke)
            val a = points[points.size - 2]
            val b = points.last()
            val dx = (b.x - a.x).let { if (it > 0) 1f else if (it < 0) -1f else 0f }
            val dy = (b.y - a.y).let { if (it > 0) 1f else if (it < 0) -1f else 0f }
            val tip = Offset(b.x * s + dx * s * 0.11f, b.y * s + dy * s * 0.11f)
            val base = Offset(b.x * s - dx * s * 0.03f, b.y * s - dy * s * 0.03f)
            val hw = s * 0.09f
            val tri = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(base.x - dy * hw, base.y + dx * hw)
                lineTo(base.x + dy * hw, base.y - dx * hw)
                close()
            }
            drawPath(tri, color)
        }
        arrow(listOf(Offset(0.24f, 0.74f), Offset(0.24f, 0.46f), Offset(0.52f, 0.46f), Offset(0.52f, 0.26f), Offset(0.70f, 0.26f)), Color.White)
        arrow(listOf(Offset(0.78f, 0.48f), Offset(0.78f, 0.74f), Offset(0.50f, 0.74f)), Color(0xFF7DD3FC))
    }
}

@Composable
fun ProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(600), label = "progress")
    Box(modifier.height(8.dp).fillMaxWidth().background(Palette.Ice, RoundedCornerShape(50))) {
        Box(
            Modifier
                .fillMaxWidth(p)
                .height(8.dp)
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)), RoundedCornerShape(50)),
        )
    }
}
