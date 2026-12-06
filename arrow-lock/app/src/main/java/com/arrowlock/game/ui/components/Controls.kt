package com.arrowlock.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.DmSans
import com.arrowlock.game.ui.theme.Sora

/** Clickable with a press-scale effect and no ripple. */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed && enabled) 0.95f else 1f, tween(120), label = "press")
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = role, onClick = onClick)
}

val PillGradient = Brush.verticalGradient(listOf(AL.PillTop, AL.Blue, AL.Deep))

/** The big rounded blue gradient button with a soft blue shadow. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sub: String? = null,
    big: Boolean = false,
    tag: String? = null,
) {
    Column(
        modifier
            .shadow(14.dp, CircleShape, ambientColor = AL.Blue, spotColor = AL.Blue)
            .background(PillGradient, CircleShape)
            .pressable(onClick)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .defaultMinSize(minWidth = if (big) 240.dp else 190.dp)
            .padding(horizontal = if (big) 36.dp else 28.dp, vertical = if (big) 14.dp else 13.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = if (big) 22.sp else 17.sp, color = Color.White)
        if (sub != null) {
            Text(sub, fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun TextButtonAl(text: String, onClick: () -> Unit, color: Color = AL.Muted, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.pressable(onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = color,
    )
}

@Composable
fun IconCircleButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = AL.Ink) {
    Box(
        modifier.size(44.dp).clip(CircleShape).pressable(onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/** Top bar: back arrow, centred title, optional trailing icon. */
@Composable
fun TopBar(title: String, onBack: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircleButton(AlIcons.Back, "Back", onBack)
        Text(
            title, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
            fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = AL.Ink,
        )
        if (trailing != null) trailing() else Spacer(Modifier.width(44.dp))
    }
}

/** iOS-style switch. */
@Composable
fun Toggle(on: Boolean, label: String, onChange: (Boolean) -> Unit) {
    val x by animateFloatAsState(if (on) 20f else 0f, tween(180), label = "toggle")
    Box(
        Modifier
            .size(50.dp, 30.dp)
            .clip(CircleShape)
            .background(if (on) AL.Blue else Color(0xFFCFD7E4))
            .clickable(role = Role.Switch) { onChange(!on) }
            .semantics { contentDescription = label }
            .testTag("toggle_$label"),
    ) {
        Box(
            Modifier.offset(x = (3 + x).dp, y = 3.dp).size(24.dp)
                .shadow(2.dp, CircleShape).background(Color.White, CircleShape),
        )
    }
}

@Composable
fun SwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = AL.Ink)
        Toggle(on, label, onChange)
    }
}

/** Pale rounded pill used in the status row. */
@Composable
fun StatusChip(modifier: Modifier = Modifier, color: Color = AL.Pale, content: @Composable () -> Unit) {
    Row(
        modifier.defaultMinSize(minWidth = 74.dp).background(color, CircleShape).padding(horizontal = 13.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

// ---------------- painted icons ----------------

private const val HEART_D = "M15 26.5 C6 20 1.5 14.6 1.5 9.2 1.5 5 4.6 1.8 8.6 1.8 c2.7 0 4.8 1.4 6.4 3.6 1.6-2.2 3.7-3.6 6.4-3.6 4 0 7.1 3.2 7.1 7.4 0 5.4-4.5 10.8-13.5 17.3z"
private const val STAR_D = "M12 1.8l3.1 6.5 7.1.9-5.2 4.9 1.3 7-6.3-3.4-6.3 3.4 1.3-7L1.8 9.2l7.1-.9z"

/** Draws an SVG path designed in a (vw x vh) box, scaled to the canvas. */
fun DrawScope.drawSvg(path: Path, vw: Float, vh: Float, block: DrawScope.(Path) -> Unit) {
    val s = minOf(size.width / vw, size.height / vh)
    translate((size.width - vw * s) / 2, (size.height - vh * s) / 2) {
        scale(s, s, pivot = Offset.Zero) { block(path) }
    }
}

/** Glossy red heart. */
@Composable
fun GlossyHeart(lost: Boolean, modifier: Modifier = Modifier) {
    val p = remember { svgPath(HEART_D) }
    Canvas(modifier.size(30.dp, 28.dp)) {
        drawSvg(p, 30f, 28f) { path ->
            if (lost) {
                drawPath(path, Color(0xFFD6DCE6))
            } else {
                drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFF7676), AL.Red, Color(0xFFC81E1E)), 0f, 28f))
                rotate(-30f, Offset(9f, 8f)) {
                    drawOval(Color.White.copy(alpha = 0.55f), Offset(5.4f, 5.6f), Size(7.2f, 4.8f))
                }
            }
        }
    }
}

/** Three hearts; the one just lost pops, and the row shakes on every crash. */
@Composable
fun HeartsRow(hearts: Int, shakeKey: Int, reduced: Boolean) {
    val shake = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(shakeKey) {
        if (shakeKey == 0 || reduced) return@LaunchedEffect
        pop.snapTo(1f)
        pop.animateTo(1.45f, tween(150))
        pop.animateTo(1f, tween(250))
    }
    LaunchedEffect(shakeKey) {
        if (shakeKey == 0 || reduced) return@LaunchedEffect
        for (x in listOf(-6f, 6f, -4f, 3f, 0f)) shake.animateTo(x, tween(70))
    }
    Row(
        Modifier.offset(x = shake.value.dp).testTag("hearts").semantics { contentDescription = if (hearts == 1) "1 heart" else "$hearts hearts" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (i in 0 until 3) {
            GlossyHeart(lost = i >= hearts, modifier = if (i == hearts) Modifier.scale(pop.value) else Modifier)
        }
    }
}

/** Gold star used on the win screen. */
@Composable
fun GoldStar(earned: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val p = remember { svgPath(STAR_D) }
    Canvas(modifier.size(size)) {
        drawSvg(p, 24f, 24f) { path ->
            val a = if (earned) 1f else 0.3f
            drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFE48A), AL.Gold, Color(0xFFF29B00)), 0f, 24f), alpha = a)
            drawPath(path, Color.White, alpha = a, style = Stroke(1.2f, join = StrokeJoin.Round))
        }
    }
}

/** Gold coin for the daily counter. */
@Composable
fun GoldCoin(modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val r = size.minDimension / 2
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFE28A), AL.Gold, Color(0xFFE09A00)), Offset(r * 0.7f, r * 0.7f), r * 1.3f),
            r,
        )
        drawCircle(Color(0xFFF3B21F), r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
    }
}

/** Original silver trophy illustration. */
@Composable
fun Trophy(modifier: Modifier = Modifier) {
    val paths = remember {
        listOf(
            svgPath("M30 20 C8 20 8 54 34 58"),
            svgPath("M90 20 C112 20 112 54 86 58"),
            svgPath("M26 10 H94 V30 C94 54 78 70 60 72 C42 70 26 54 26 30 Z"),
            svgPath("M36 16 V30 C36 44 42 54 50 60"),
            svgPath("M60 22 l4.4 9 9.9 1.3-7.2 6.9 1.8 9.8L60 44.3 51.1 49l1.8-9.8-7.2-6.9 9.9-1.3z"),
            svgPath("M40 88 H80 L84 102 H36 Z"),
        )
    }
    val silver = Brush.linearGradient(
        listOf(Color.White, Color(0xFFD9E2EE), Color(0xFFAEBBD0), Color(0xFFEEF3F9)),
        Offset(26f, 10f), Offset(94f, 110f),
    )
    val dark = Brush.verticalGradient(listOf(Color(0xFFE9EFF7), Color(0xFF9FB0C8)))
    Canvas(modifier) {
        val s = minOf(size.width / 120f, size.height / 124f)
        translate((size.width - 120 * s) / 2, (size.height - 124 * s) / 2) {
            scale(s, s, pivot = Offset.Zero) {
                drawPath(paths[0], dark, style = Stroke(7f, cap = StrokeCap.Round))
                drawPath(paths[1], dark, style = Stroke(7f, cap = StrokeCap.Round))
                drawPath(paths[2], silver)
                drawPath(paths[2], Color.White, style = Stroke(2f))
                drawPath(paths[3], Color.White.copy(alpha = 0.8f), style = Stroke(4f, cap = StrokeCap.Round))
                drawPath(paths[4], Color.White.copy(alpha = 0.9f))
                drawRect(dark, Offset(53f, 70f), Size(14f, 18f))
                drawPath(paths[5], silver)
                drawPath(paths[5], Color.White, style = Stroke(1.5f))
                drawRoundRect(dark, Offset(30f, 102f), Size(60f, 12f), CornerRadius(4f))
            }
        }
    }
}

/** Broken heart for the Out of Hearts dialog. */
@Composable
fun BrokenHeart(modifier: Modifier = Modifier) {
    val left = remember { svgPath("M40 74 L10 44 C-2 31 4 8 22 8 C30 8 36 13 40 19 L34 34 L44 44 L36 58 Z") }
    val right = remember { svgPath("M44 74 L74 44 C86 31 80 8 62 8 C54 8 48 13 44 19 L38 34 L48 44 L40 58 Z") }
    val brush = Brush.verticalGradient(listOf(Color(0xFFFF7A7A), Color(0xFFE02C2C)), 0f, 80f)
    Canvas(modifier.size(84.dp, 80.dp)) {
        val s = minOf(size.width / 84f, size.height / 80f)
        scale(s, s, pivot = Offset.Zero) {
            translate(-3f, 0f) { rotate(-6f, Offset(40f, 40f)) { drawPath(left, brush) } }
            translate(4f, 2f) { rotate(7f, Offset(44f, 40f)) { drawPath(right, brush) } }
        }
    }
}

/** Round white dock button with an optional blue badge. */
@Composable
fun DockButton(icon: ImageVector, label: String, onClick: () -> Unit, active: Boolean = false, badge: String? = null, badgeColor: Color = AL.Blue) {
    Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(62.dp)
                .shadow(8.dp, CircleShape, spotColor = if (active) AL.Blue else AL.Ink)
                .background(Color.White, CircleShape)
                .border(if (active) 2.dp else 1.dp, if (active) AL.Blue else AL.Pale2, CircleShape)
                .pressable(onClick)
                .semantics { contentDescription = label }
                .testTag(label),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (active) AL.Blue else AL.Navy, modifier = Modifier.size(28.dp))
        }
        if (badge != null) {
            Box(
                Modifier.align(Alignment.TopEnd).defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                    .background(Color.White, CircleShape).padding(2.dp)
                    .background(badgeColor, CircleShape).padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(badge, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
            }
        }
    }
}

/** A tappable pale card row with an icon, used on Profile and Settings. */
@Composable
fun NavRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AL.Pale)
            .pressable(onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).background(Color.White, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = AL.Blue, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(label, Modifier.weight(1f), fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AL.Ink)
        Icon(AlIcons.ChevronRight, contentDescription = null, tint = AL.Muted, modifier = Modifier.size(18.dp))
    }
}
