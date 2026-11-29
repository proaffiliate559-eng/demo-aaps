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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import com.arrowdrift.game.core.Arrow
import com.arrowdrift.game.core.Hole
import com.arrowdrift.game.core.Level
import com.arrowdrift.game.game.BoardEvent
import com.arrowdrift.game.ui.theme.Palette
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private class Ripple(val pos: Offset, val t: Animatable<Float, *>)

class BoardGeometry(val cell: Float, val ox: Float, val oy: Float) {
    fun center(x: Int, y: Int) = Offset(ox + (x + 0.5f) * cell, oy + (y + 0.5f) * cell)
}

fun boardGeometry(size: Size, level: Level, pad: Float = 0f, maxCell: Float = Float.MAX_VALUE): BoardGeometry {
    val cell = min(min((size.width - pad * 2) / level.width, (size.height - pad * 2) / level.height), maxCell)
    return BoardGeometry(cell, (size.width - cell * level.width) / 2f, (size.height - cell * level.height) / 2f)
}

/**
 * Interactive puzzle board in the Figma line-art style: thin navy snake arrows over a
 * faint picture silhouette, grey dots where arrows have left, blue exit trails, red
 * crash bumps and a pulsing blue hint glow.
 */
@Composable
fun Board(
    level: Level,
    removed: Set<Int>,
    hintArrow: Int?,
    gridOn: Boolean,
    events: SharedFlow<BoardEvent>,
    enabled: Boolean,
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
    val currentEnabled by rememberUpdatedState(enabled)

    val pulse by rememberInfiniteTransition(label = "hint").animateFloat(
        0f, 1f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse",
    )

    LaunchedEffect(level) { intro.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }

    LaunchedEffect(level) {
        events.collect { e ->
            when (e) {
                is BoardEvent.Exit -> {
                    val dist = e.freeCells + level.arrows[e.arrowId].length + 4f
                    val anim = Animatable(0f)
                    exits[e.arrowId] = anim to dist
                    launch {
                        anim.animateTo(dist, tween((200 + dist * 22).toInt().coerceAtMost(820), easing = CubicBezierEasing(0.3f, 0.05f, 0.8f, 0.6f)))
                        exits.remove(e.arrowId)
                    }
                }
                is BoardEvent.Bump -> {
                    val reach = e.freeCells + 0.25f
                    val anim = Animatable(0f)
                    bumps[e.arrowId] = anim to reach
                    launch {
                        anim.animateTo(reach, tween((90 + e.freeCells * 30).coerceAtMost(260), easing = CubicBezierEasing(0.5f, 0f, 1f, 1f)))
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
                    if (!currentEnabled) return@detectTapGestures
                    val r = Ripple(pos, Animatable(0f))
                    ripples += r
                    scope.launch {
                        r.t.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                        ripples.remove(r)
                    }
                },
                onTap = { pos ->
                    if (!currentEnabled) return@detectTapGestures
                    val g = boardGeometry(Size(size.width.toFloat(), size.height.toFloat()), level, pad = 10.dp2px(), maxCell = 64.dp2px())
                    hitTest(level, currentRemoved, g, pos, minRadius = 14.dp2px())?.let { currentOnTap(it) }
                },
            )
        },
    ) {
        val g = boardGeometry(size, level, pad = 10 * density, maxCell = 64 * density)
        val cell = g.cell
        val introA = intro.value

        drawSilhouette(level, g, Palette.Silhouette.copy(alpha = introA))
        if (gridOn) drawGrid(level, g, Palette.Pale2.copy(alpha = introA))
        level.hole?.let { drawBunny(g, it, introA) }

        // Grey dots mark cells that arrows have already left.
        for (id in removed) {
            if (exits.containsKey(id)) continue
            for (c in level.arrows[id].cells) drawCircle(Palette.Dot, max(1.5f, cell * 0.07f), g.center(c.x, c.y))
        }

        val n = level.arrows.size
        for (a in level.arrows) {
            if (a.id in removed) continue
            val appear = ((introA * 1.6f) - (a.id.toFloat() / n) * 0.6f).coerceIn(0f, 1f)
            val bump = bumps[a.id]
            val travel = bump?.first?.value ?: 0f
            var color = Palette.ArrowNavy
            if (bump != null) color = Palette.Error
            val flash = flashes[a.id]?.value ?: 0f
            if (flash > 0f) color = lerp(Palette.ArrowNavy, Palette.Error, flash * 0.85f)
            if (a.id == hintArrow) {
                drawArrow(a, g, travel, Palette.Sky.copy(alpha = 0.22f + 0.3f * pulse), widthScale = 3.2f + pulse, headScale = 1.3f)
                color = lerp(Palette.ArrowNavy, Palette.Blue, 0.5f + 0.5f * pulse)
            }
            drawArrow(a, g, travel, color.copy(alpha = appear))
        }
        for ((id, pair) in exits) {
            val s = pair.first.value
            val dist = pair.second
            val fadeStart = dist * 0.5f
            val alpha = if (s < fadeStart) 1f else (1f - (s - fadeStart) / (dist - fadeStart)).coerceIn(0f, 1f)
            drawArrow(level.arrows[id], g, s, Palette.Blue.copy(alpha = alpha), widthScale = 1.15f, headScale = 1.1f)
        }

        for (r in ripples) {
            val t = r.t.value
            val e = 1f - (1f - t) * (1f - t) * (1f - t)
            val base = max(cell, 26 * density)
            drawCircle(Palette.Blue.copy(alpha = (1f - t) * 0.5f), base * (0.3f + 0.6f * e), r.pos, style = Stroke(base * 0.08f * (1f - t) + 1f))
            drawCircle(Palette.Blue.copy(alpha = (1f - t) * 0.3f), base * (0.15f + 0.35f * e), r.pos, style = Stroke(1.5f))
            drawCircle(Palette.Blue.copy(alpha = (1f - t) * 0.12f), base * (0.2f + 0.3f * e), r.pos)
        }
    }
}

private fun Int.dp2px(): Float = this * android.content.res.Resources.getSystem().displayMetrics.density

/** Static picture of a whole level, used for the preview card, Up-next card and win card. */
fun DrawScope.drawLevelPicture(level: Level, silhouette: Color = Palette.SilhouetteStrong) {
    val g = boardGeometry(size, level)
    drawSilhouette(level, g, silhouette)
    level.hole?.let { drawBunny(g, it, 1f) }
    for (a in level.arrows) drawArrow(a, g, 0f, Palette.ArrowNavy, widthScale = 1.15f, headScale = 1.2f)
}

private fun DrawScope.drawSilhouette(level: Level, g: BoardGeometry, color: Color) {
    val pad = g.cell * 0.04f
    for (y in 0 until level.height) {
        var x = 0
        while (x < level.width) {
            if (!level.mask[y * level.width + x]) { x++; continue }
            var e = x
            while (e < level.width && level.mask[y * level.width + e]) e++
            drawRect(color, Offset(g.ox + x * g.cell - pad, g.oy + y * g.cell - pad), Size((e - x) * g.cell + pad * 2, g.cell + pad * 2))
            x = e
        }
    }
}

private fun DrawScope.drawGrid(level: Level, g: BoardGeometry, color: Color) {
    val sw = max(1f, g.cell * 0.03f)
    for (x in 0..level.width) drawLine(color, Offset(g.ox + x * g.cell, g.oy), Offset(g.ox + x * g.cell, g.oy + level.height * g.cell), sw)
    for (y in 0..level.height) drawLine(color, Offset(g.ox, g.oy + y * g.cell), Offset(g.ox + level.width * g.cell, g.oy + y * g.cell), sw)
}

/** Original mascot: a round little bunny sitting in the window of Bunny boards. */
private fun DrawScope.drawBunny(g: BoardGeometry, hole: Hole, alpha: Float) {
    val x0 = g.ox + hole.x0 * g.cell
    val y0 = g.oy + hole.y0 * g.cell
    val w = (hole.x1 - hole.x0) * g.cell
    val h = (hole.y1 - hole.y0) * g.cell
    val s = min(w, h * 0.78f)
    val cx = x0 + w / 2
    val base = y0 + h * 0.96f
    val outline = Color(0xFFD9E2EF).copy(alpha = alpha)
    val white = Color.White.copy(alpha = alpha)
    for ((dx, rot) in listOf(-0.14f to -14f, 0.14f to 14f)) {
        val c = Offset(cx + dx * s, base - s * 0.98f)
        rotate(rot, c) {
            drawOval(white, Offset(c.x - s * 0.11f, c.y - s * 0.26f), Size(s * 0.22f, s * 0.52f))
            drawOval(outline, Offset(c.x - s * 0.11f, c.y - s * 0.26f), Size(s * 0.22f, s * 0.52f), style = Stroke(s * 0.015f))
            drawOval(Color(0xFFFFC9D6).copy(alpha = alpha), Offset(c.x - s * 0.05f, c.y - s * 0.17f), Size(s * 0.1f, s * 0.36f))
        }
    }
    for ((cyF, rx, ry) in listOf(Triple(0.2f, 0.27f, 0.22f), Triple(0.55f, 0.25f, 0.21f))) {
        val tl = Offset(cx - s * rx, base - s * cyF - s * ry)
        drawOval(white, tl, Size(s * rx * 2, s * ry * 2))
        drawOval(outline, tl, Size(s * rx * 2, s * ry * 2), style = Stroke(s * 0.015f))
    }
    for (d in listOf(-1f, 1f)) {
        drawCircle(Color(0xFF1D2547).copy(alpha = alpha), s * 0.04f, Offset(cx + d * s * 0.1f, base - s * 0.57f))
        drawCircle(white, s * 0.012f, Offset(cx + d * s * 0.1f + s * 0.012f, base - s * 0.585f))
        drawOval(Color(0xFFFFB3C4).copy(alpha = alpha), Offset(cx + d * s * 0.17f - s * 0.04f, base - s * 0.525f), Size(s * 0.08f, s * 0.05f))
    }
    val nose = Path().apply { moveTo(cx - s * 0.025f, base - s * 0.51f); lineTo(cx + s * 0.025f, base - s * 0.51f); lineTo(cx, base - s * 0.485f); close() }
    drawPath(nose, Color(0xFFF58AA3).copy(alpha = alpha))
}

private fun hitTest(level: Level, removed: Set<Int>, g: BoardGeometry, pos: Offset, minRadius: Float): Int? {
    var best: Int? = null
    var bestD = max(g.cell * 0.75f, minRadius)
    for (a in level.arrows) {
        if (a.id in removed) continue
        for (c in a.cells) {
            val ctr = g.center(c.x, c.y)
            val d = hypot(ctr.x - pos.x, ctr.y - pos.y)
            if (d < bestD) { bestD = d; best = a.id }
        }
    }
    return best
}

/** Point along the arrow's travel line: its own body, then straight on past the head. */
private fun pointAt(a: Arrow, g: BoardGeometry, u: Float): Offset {
    val k = a.cells.size - 1
    if (u >= k) {
        val hd = g.center(a.head.x, a.head.y)
        val e = (u - k) * g.cell
        return Offset(hd.x + a.dir.dx * e, hd.y + a.dir.dy * e)
    }
    val i = floor(u).toInt().coerceIn(0, k - 1)
    val f = u - i
    val p = g.center(a.cells[i].x, a.cells[i].y)
    val q = g.center(a.cells[i + 1].x, a.cells[i + 1].y)
    return Offset(p.x + (q.x - p.x) * f, p.y + (q.y - p.y) * f)
}

private fun DrawScope.drawArrow(a: Arrow, g: BoardGeometry, travel: Float, color: Color, widthScale: Float = 1f, headScale: Float = 1f) {
    if (color.alpha <= 0.01f) return
    val k = a.cells.size - 1
    val end = travel + k
    val lw = max(1.6f, g.cell * 0.13f) * widthScale
    val dx = a.dir.dx.toFloat()
    val dy = a.dir.dy.toFloat()
    val path = Path()
    val p0 = pointAt(a, g, travel)
    path.moveTo(p0.x, p0.y)
    var i = ceil(travel).toInt()
    if (i.toFloat() == travel) i++
    while (i < end && i <= k) {
        val p = pointAt(a, g, i.toFloat())
        path.lineTo(p.x, p.y)
        i++
    }
    val head = pointAt(a, g, end)
    path.lineTo(head.x - dx * lw * 0.3f, head.y - dy * lw * 0.3f)
    drawPath(path, color, style = Stroke(width = lw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val headLen = max(5f, g.cell * 0.42f) * headScale
    val half = max(3.5f, g.cell * 0.23f) * headScale
    val tip = Offset(head.x + dx * headLen * 0.55f, head.y + dy * headLen * 0.55f)
    val b = Offset(tip.x - dx * headLen, tip.y - dy * headLen)
    val tri = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(b.x - dy * half, b.y + dx * half)
        lineTo(b.x + dy * half, b.y - dx * half)
        close()
    }
    drawPath(tri, color, style = Fill)
    drawPath(tri, color, style = Stroke(width = lw * 0.35f, join = StrokeJoin.Round))
}
