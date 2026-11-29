package com.arrowdrift.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import com.arrowdrift.game.core.Arrow
import com.arrowdrift.game.core.Level
import com.arrowdrift.game.game.BoardEvent
import com.arrowdrift.game.ui.theme.Palette
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min

private class Ripple(val pos: Offset, val t: Animatable<Float, *>)

private class Geometry(val cell: Float, val ox: Float, val oy: Float) {
    fun center(x: Int, y: Int) = Offset(ox + (x + 0.5f) * cell, oy + (y + 0.5f) * cell)
}

private fun geometry(size: Size, level: Level): Geometry {
    val cell = min(size.width / level.width, size.height / level.height)
    return Geometry(cell, (size.width - cell * level.width) / 2f, (size.height - cell * level.height) / 2f)
}

/**
 * Interactive puzzle board. Draws every arrow as a rounded snake with an arrow head and
 * animates the three gameplay moments: gliding out (success), bumping into a blocker
 * (mistake) and the pulsing hint highlight.
 */
@Composable
fun Board(
    level: Level,
    removed: Set<Int>,
    hintArrow: Int?,
    gridOn: Boolean,
    events: SharedFlow<BoardEvent>,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val exits = remember(level) { mutableStateMapOf<Int, Pair<Animatable<Float, *>, Float>>() }
    val bumps = remember(level) { mutableStateMapOf<Int, Pair<Animatable<Float, *>, Float>>() }
    val flashes = remember(level) { mutableStateMapOf<Int, Animatable<Float, *>>() }
    val ripples = remember { mutableStateListOf<Ripple>() }
    val intro = remember(level) { Animatable(0f) }
    val currentRemoved by rememberUpdatedState(removed)
    val currentOnTap by rememberUpdatedState(onTap)

    val pulse by rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    LaunchedEffect(level) {
        intro.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(level) {
        events.collect { e ->
            when (e) {
                is BoardEvent.Exit -> {
                    val arrow = level.arrows[e.arrowId]
                    val dist = e.freeCells + arrow.length + 3f
                    val anim = Animatable(0f)
                    exits[e.arrowId] = anim to dist
                    launch {
                        anim.animateTo(
                            dist,
                            tween((170 + dist * 26).toInt().coerceAtMost(720), easing = CubicBezierEasing(0.32f, 0.05f, 0.8f, 0.6f)),
                        )
                        exits.remove(e.arrowId)
                    }
                }
                is BoardEvent.Bump -> {
                    val reach = e.freeCells + 0.2f
                    val anim = Animatable(0f)
                    bumps[e.arrowId] = anim to reach
                    launch {
                        anim.animateTo(reach, tween((90 + e.freeCells * 40).coerceAtMost(260), easing = CubicBezierEasing(0.5f, 0f, 1f, 1f)))
                        anim.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
                        bumps.remove(e.arrowId)
                    }
                    if (e.blockerId >= 0) {
                        val f = Animatable(1f)
                        flashes[e.blockerId] = f
                        launch {
                            f.animateTo(0f, tween(650, delayMillis = 120, easing = LinearEasing))
                            flashes.remove(e.blockerId)
                        }
                    }
                }
            }
        }
    }

    Canvas(
        modifier = modifier.pointerInput(level) {
            detectTapGestures(
                onPress = { pos ->
                    val r = Ripple(pos, Animatable(0f))
                    ripples += r
                    scope.launch {
                        r.t.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                        ripples.remove(r)
                    }
                },
                onTap = { pos ->
                    val g = geometry(Size(size.width.toFloat(), size.height.toFloat()), level)
                    hitTest(level, currentRemoved, g, pos)?.let { currentOnTap(it) }
                },
            )
        },
    ) {
        val g = geometry(size, level)
        val cell = g.cell

        // ---- backdrop: silhouette tiles / dots / grid --------------------------------
        val introA = intro.value
        if (gridOn) {
            val lineColor = Palette.Line.copy(alpha = 0.9f * introA)
            for (x in 0..level.width) {
                drawLine(lineColor, Offset(g.ox + x * cell, g.oy), Offset(g.ox + x * cell, g.oy + level.height * cell), strokeWidth = 1.2f)
            }
            for (y in 0..level.height) {
                drawLine(lineColor, Offset(g.ox, g.oy + y * cell), Offset(g.ox + level.width * cell, g.oy + y * cell), strokeWidth = 1.2f)
            }
            for (a in level.arrows) for (c in a.cells) {
                drawRoundRect(
                    Palette.Ice.copy(alpha = 0.85f * introA),
                    topLeft = Offset(g.ox + c.x * cell + cell * 0.07f, g.oy + c.y * cell + cell * 0.07f),
                    size = Size(cell * 0.86f, cell * 0.86f),
                    cornerRadius = CornerRadius(cell * 0.2f),
                )
            }
        }
        val dotR = cell * 0.055f
        for (a in level.arrows) for (c in a.cells) {
            drawCircle(Palette.Dot.copy(alpha = introA), dotR, g.center(c.x, c.y))
        }

        // ---- arrows -------------------------------------------------------------------
        val n = level.arrows.size
        for (a in level.arrows) {
            if (a.id in removed) continue
            val appear = ((introA * 1.5f) - (a.id.toFloat() / n) * 0.5f).coerceIn(0f, 1f)
            val bump = bumps[a.id]
            val travel = bump?.first?.value ?: 0f
            val bumpRatio = bump?.let { (it.first.value / it.second.coerceAtLeast(0.01f)).coerceIn(0f, 1f) } ?: 0f
            val flash = flashes[a.id]?.value ?: 0f
            var color = Palette.arrowColors[a.id % Palette.arrowColors.size]
            if (bump != null) color = lerp(color, Palette.Error, (0.55f + bumpRatio * 0.45f))
            if (flash > 0f) color = lerp(color, Palette.Error, flash * 0.8f)
            val isHint = a.id == hintArrow
            if (isHint) {
                drawArrow(a, g, travel, Palette.Sky.copy(alpha = 0.25f + 0.35f * pulse), widthScale = 2.6f + pulse * 0.8f, headScale = 1.35f)
                color = lerp(color, Palette.Sky, 0.35f + 0.4f * pulse)
            }
            drawArrow(a, g, travel, color.copy(alpha = appear), widthScale = 1f, headScale = 1f)
        }
        for ((id, pair) in exits) {
            val a = level.arrows[id]
            val s = pair.first.value
            val dist = pair.second
            val fadeStart = dist * 0.45f
            val alpha = if (s < fadeStart) 1f else (1f - (s - fadeStart) / (dist - fadeStart)).coerceIn(0f, 1f)
            // Soft speed trail behind the gliding arrow.
            drawArrow(a, g, (s - 0.6f).coerceAtLeast(0f), Palette.Sky.copy(alpha = 0.18f * alpha), widthScale = 2.2f, headScale = 1.1f)
            drawArrow(a, g, s, Palette.arrowColors[id % Palette.arrowColors.size].copy(alpha = alpha), 1f, 1f)
        }

        // ---- touch ripples -----------------------------------------------------------
        for (r in ripples) {
            val t = r.t.value
            drawCircle(
                Palette.Sky.copy(alpha = (1f - t) * 0.45f),
                radius = cell * (0.25f + 0.75f * t),
                center = r.pos,
                style = Stroke(width = cell * 0.08f * (1f - t) + 1f),
            )
            drawCircle(Palette.Blue.copy(alpha = (1f - t) * 0.10f), radius = cell * (0.2f + 0.5f * t), center = r.pos)
        }
    }
}

private fun hitTest(level: Level, removed: Set<Int>, g: Geometry, pos: Offset): Int? {
    var best: Int? = null
    var bestD = g.cell * 0.8f
    for (a in level.arrows) {
        if (a.id in removed) continue
        for (c in a.cells) {
            val ctr = g.center(c.x, c.y)
            val d = hypot(ctr.x - pos.x, ctr.y - pos.y)
            if (d < bestD) {
                bestD = d
                best = a.id
            }
        }
    }
    return best
}

/** Point along the arrow's travel line: its own body, then straight on past the head. */
private fun pointAt(a: Arrow, g: Geometry, u: Float): Offset {
    val k = a.cells.size - 1
    if (u >= k) {
        val h = g.center(a.head.x, a.head.y)
        val e = (u - k) * g.cell
        return Offset(h.x + a.dir.dx * e, h.y + a.dir.dy * e)
    }
    val i = floor(u).toInt().coerceIn(0, k - 1)
    val f = u - i
    val p = g.center(a.cells[i].x, a.cells[i].y)
    val q = g.center(a.cells[i + 1].x, a.cells[i + 1].y)
    return Offset(p.x + (q.x - p.x) * f, p.y + (q.y - p.y) * f)
}

private fun DrawScope.drawArrow(a: Arrow, g: Geometry, travel: Float, color: Color, widthScale: Float, headScale: Float) {
    if (color.alpha <= 0.01f) return
    val k = a.cells.size - 1
    val start = travel
    val end = travel + k
    val path = Path()
    val p0 = pointAt(a, g, start)
    path.moveTo(p0.x, p0.y)
    var i = ceil(start).toInt()
    if (i.toFloat() == start) i++
    while (i < end && i <= k) {
        val p = pointAt(a, g, i.toFloat())
        path.lineTo(p.x, p.y)
        i++
    }
    val head = pointAt(a, g, end)
    path.lineTo(head.x, head.y)
    val cell = g.cell
    drawPath(
        path, color,
        style = Stroke(width = cell * 0.17f * widthScale, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Arrow head.
    val dx = a.dir.dx.toFloat()
    val dy = a.dir.dy.toFloat()
    val tipLen = cell * 0.32f * headScale
    val back = cell * 0.10f * headScale
    val half = cell * 0.25f * headScale
    val tip = Offset(head.x + dx * tipLen, head.y + dy * tipLen)
    val base = Offset(head.x - dx * back, head.y - dy * back)
    val left = Offset(base.x - dy * half, base.y + dx * half)
    val right = Offset(base.x + dy * half, base.y - dx * half)
    val tri = Path().apply {
        moveTo(tip.x, tip.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close()
    }
    drawPath(tri, color, style = Fill)
    drawPath(tri, color, style = Stroke(width = cell * 0.06f * headScale, join = StrokeJoin.Round, pathEffect = PathEffect.cornerPathEffect(cell * 0.05f)))
}
