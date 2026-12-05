package com.arrowlock.game.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.arrowlock.game.core.Dir
import com.arrowlock.game.core.Level
import com.arrowlock.game.core.Solver
import com.arrowlock.game.game.BoardAnim
import com.arrowlock.game.game.GameSession
import com.arrowlock.game.ui.theme.AL
import kotlinx.coroutines.flow.first
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Zoom and pan of the board, hoisted so the Fit pill can read and reset it. */
@Stable
class BoardViewState {
    var zoom by mutableFloatStateOf(1f)
    var tx by mutableFloatStateOf(0f)
    var ty by mutableFloatStateOf(0f)
    var maxZoom = 3f
    internal var cw = 0f
    internal var ch = 0f
    internal var ox = 0f
    internal var oy = 0f
    internal var bw = 0f
    internal var bh = 0f

    fun zoomAt(z0: Float, focal: Offset) {
        val z = z0.coerceIn(1f, maxZoom)
        tx = focal.x - (focal.x - tx) * z / zoom
        ty = focal.y - (focal.y - ty) * z / zoom
        zoom = z
        if (z == 1f) { tx = 0f; ty = 0f }
        clamp()
    }

    fun panBy(d: Offset) {
        tx += d.x
        ty += d.y
        clamp()
    }

    fun reset() { zoom = 1f; tx = 0f; ty = 0f }

    internal fun clamp() {
        val w = bw * zoom
        val h = bh * zoom
        val left = ox * zoom + tx
        val top = oy * zoom + ty
        if (w <= cw) tx += (cw - w) / 2 - left
        else {
            if (left > 10) tx -= left - 10
            if (left + w < cw - 10) tx += cw - 10 - (left + w)
        }
        if (h <= ch) ty += (ch - h) / 2 - top
        else {
            if (top > 10) ty -= top - 10
            if (top + h < ch - 10) ty += ch - 10 - (top + h)
        }
    }
}

/** Point list of an arrow's track: its own cells, then its lane straight off the board. */
fun buildTrack(level: Level, i: Int): Array<Offset> {
    val c = level.arrows[i]
    val w = level.width
    val pts = ArrayList<Offset>()
    for (k in c) pts.add(Offset(k % w + 0.5f, k / w + 0.5f))
    val d = Solver.dirOf(c, w)
    val h = pts.last()
    val extra = max(level.width, level.height) + c.size + 2
    for (k in 1..extra) pts.add(Offset(h.x + Dir.DX[d] * k, h.y + Dir.DY[d] * k))
    return pts.toTypedArray()
}

private fun pointAt(tr: Array<Offset>, t: Float): Offset {
    if (t <= 0f) return tr[0]
    val i = min(floor(t).toInt(), tr.size - 2)
    val f = t - i
    return Offset(tr[i].x + (tr[i + 1].x - tr[i].x) * f, tr[i].y + (tr[i + 1].y - tr[i].y) * f)
}

/**
 * Draws an arrow as a thin rounded polyline with a compact triangular head, positioned `s` cells
 * along its track (0 = resting place). Coordinates are in cells, scaled by `cell`.
 */
fun DrawScope.drawSnake(
    tr: Array<Offset>, s: Float, len: Int, color: Color, cell: Float,
    alpha: Float = 1f, width: Float = 0.15f,
) {
    val t0 = s
    val t1 = s + len - 1
    val path = Path()
    val p0 = pointAt(tr, t0)
    path.moveTo(p0.x * cell, p0.y * cell)
    var k = floor(t0).toInt() + 1
    while (k < t1) { path.lineTo(tr[k].x * cell, tr[k].y * cell); k++ }
    val head = pointAt(tr, t1)
    val hi = min(floor(t1 - 1e-4f).toInt(), tr.size - 2).coerceAtLeast(0)
    var dx = tr[hi + 1].x - tr[hi].x
    var dy = tr[hi + 1].y - tr[hi].y
    val dl = hypot(dx, dy).takeIf { it > 0f } ?: 1f
    dx /= dl; dy /= dl
    path.lineTo((head.x - dx * 0.12f) * cell, (head.y - dy * 0.12f) * cell)
    drawPath(path, color, alpha = alpha, style = Stroke(width * cell, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val bx = head.x - dx * 0.14f
    val by = head.y - dy * 0.14f
    val tri = Path().apply {
        moveTo((head.x + dx * 0.32f) * cell, (head.y + dy * 0.32f) * cell)
        lineTo((bx - dy * 0.25f) * cell, (by + dx * 0.25f) * cell)
        lineTo((bx + dy * 0.25f) * cell, (by - dx * 0.25f) * cell)
        close()
    }
    drawPath(tri, color, alpha = alpha)
    drawPath(tri, color, alpha = alpha, style = Stroke(0.05f * cell, join = StrokeJoin.Round))
}

@Composable
private fun hintPulse(): Float {
    val t = rememberInfiniteTransition(label = "hint")
    val v by t.animateFloat(0.15f, 0.7f, infiniteRepeatable(tween(570), RepeatMode.Reverse), label = "hintPulse")
    return v
}

/**
 * The game board: white background, navy arrows, grey dots where arrows have left, animations,
 * pinch zoom (two fingers), one-finger pan while zoomed, mouse-wheel zoom. Only a still
 * single-finger touch counts as a tap.
 */
@Composable
fun Board(
    session: GameSession,
    grid: Boolean,
    reduced: Boolean,
    view: BoardViewState,
    onTap: (bx: Float, by: Float, reach: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = session.level
    val tracks = remember(level) { Array(level.arrowCount) { buildTrack(level, it) } }
    var frameTime by remember { mutableLongStateOf(0L) }
    val density = LocalDensity.current
    val maxCell = with(density) { 56.dp.toPx() }
    val padPx = with(density) { 14.dp.toPx() }
    val tapReachPx = with(density) { 16.dp.toPx() }

    LaunchedEffect(session) {
        while (true) {
            withFrameMillis { t ->
                frameTime = t
                for (a in session.anims) if (a.start < 0) a.start = t
                session.anims.removeAll { it.start >= 0 && t - it.start > it.duration }
            }
            if (session.anims.isEmpty()) snapshotFlow { session.anims.size }.first { it > 0 }
        }
    }
    val pulse = if (session.hintArrow >= 0 && !reduced) hintPulse() else 0.5f

    BoxWithConstraints(modifier.fillMaxSize()) {
        val cw = constraints.maxWidth.toFloat()
        val chh = constraints.maxHeight.toFloat()
        val cell = minOf(maxCell, (cw - padPx * 2) / level.width, (chh - padPx * 2) / level.height)
        view.cw = cw; view.ch = chh
        view.bw = cell * level.width; view.bh = cell * level.height
        view.ox = (cw - view.bw) / 2; view.oy = (chh - view.bh) / 2
        view.maxZoom = max(3f, min(6f, max(level.width, level.height) / 5f))

        Canvas(
            Modifier
                .fillMaxSize()
                .testTag("board")
                .pointerInput(session) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var moved = false
                        var multi = false
                        var upTime = down.uptimeMillis
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                upTime = event.changes.firstOrNull()?.uptimeMillis ?: upTime
                                break
                            }
                            if (pressed.size >= 2) {
                                multi = true
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                val c = event.calculateCentroid()
                                view.panBy(pan)
                                view.zoomAt(view.zoom * zoom, c)
                                event.changes.forEach { it.consume() }
                            } else {
                                val ch = pressed[0]
                                if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                if (moved && !multi && view.zoom > 1f) {
                                    view.panBy(ch.position - ch.previousPosition)
                                    ch.consume()
                                }
                            }
                        }
                        if (!moved && !multi && upTime - down.uptimeMillis < 600) {
                            val p = down.position
                            val bx = ((p.x - view.tx) / view.zoom - view.ox) / cell
                            val by = ((p.y - view.ty) / view.zoom - view.oy) / cell
                            onTap(bx, by, max(0.85f, tapReachPx / (cell * view.zoom)))
                        }
                    }
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            if (e.type == PointerEventType.Scroll) {
                                val c = e.changes.first()
                                view.zoomAt(view.zoom * exp(-c.scrollDelta.y * 0.2f), c.position)
                                e.changes.forEach { it.consume() }
                            }
                        }
                    }
                },
        ) {
            val now = frameTime
            withTransform({
                translate(view.tx, view.ty)
                scale(view.zoom, view.zoom, pivot = Offset.Zero)
                translate(view.ox, view.oy)
            }) {
                drawBoard(session, tracks, cell, grid, now, pulse, reduced)
            }
        }
    }
}

private fun DrawScope.drawBoard(
    session: GameSession, tracks: Array<Array<Offset>>, cell: Float, grid: Boolean, now: Long, pulse: Float, reduced: Boolean,
) {
    val level = session.level
    val w = level.width
    val h = level.height
    clipRect(-cell * 0.2f, -cell * 0.2f, (w + 0.2f) * cell, (h + 0.2f) * cell) {
        if (grid) {
            val gw = max(0.5f, cell * 0.025f)
            for (x in 0..w) drawLine(AL.Pale2, Offset(x * cell, 0f), Offset(x * cell, h * cell), gw)
            for (y in 0..h) drawLine(AL.Pale2, Offset(0f, y * cell), Offset(w * cell, y * cell), gw)
        }
        val exiting = HashMap<Int, BoardAnim.Exit>()
        val bumping = HashMap<Int, BoardAnim.Bump>()
        for (a in session.anims) {
            when (a) {
                is BoardAnim.Exit -> exiting[a.arrow] = a
                is BoardAnim.Bump -> bumping[a.arrow] = a
                else -> {}
            }
        }
        // grey dots where arrows have left
        level.arrows.forEachIndexed { i, a ->
            if (!session.removed[i]) return@forEachIndexed
            for (k in a) drawCircle(AL.Dot, cell * 0.07f, Offset((k % w + 0.5f) * cell, (k / w + 0.5f) * cell))
        }
        if (grid) {
            val effect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.08f, cell * 0.2f))
            val stroke = max(0.6f, cell * 0.04f)
            level.arrows.forEachIndexed { i, a ->
                if (session.removed[i]) return@forEachIndexed
                val hd = a[a.size - 1]
                val d = Solver.dirOf(a, w)
                val hx = hd % w + 0.5f
                val hy = hd / w + 0.5f
                val ex = when (d) { 1 -> w.toFloat(); 3 -> 0f; else -> hx }
                val ey = when (d) { 2 -> h.toFloat(); 0 -> 0f; else -> hy }
                drawLine(
                    AL.Guide, Offset((hx + Dir.DX[d] * 0.45f) * cell, (hy + Dir.DY[d] * 0.45f) * cell),
                    Offset(ex * cell, ey * cell), stroke, StrokeCap.Round, effect,
                )
            }
        }
        val hi = session.hintArrow
        if (hi >= 0 && !session.removed[hi]) {
            drawSnake(tracks[hi], 0f, level.arrows[hi].size, AL.HintGlow, cell, pulse, 0.62f)
            drawSnake(tracks[hi], 0f, level.arrows[hi].size, AL.HintCore, cell, pulse * 0.8f, 0.38f)
        }
        val flashing = HashSet<Int>()
        for (b in bumping.values) {
            val el = if (b.start < 0) 0 else now - b.start
            if (el < 500 && (el / 125) % 2 == 0L) flashing.add(b.blocker)
        }
        level.arrows.forEachIndexed { i, a ->
            if (session.removed[i] || bumping.containsKey(i)) return@forEachIndexed
            drawSnake(tracks[i], 0f, a.size, if (i in flashing) AL.Red else AL.Navy, cell)
        }
        for ((i, b) in bumping) {
            val k = if (b.start < 0) 0f else ((now - b.start).toFloat() / b.duration).coerceIn(0f, 1f)
            val s = if (k < 0.28f) {
                val u = k / 0.28f
                b.distance * (1 - (1 - u).pow(3))
            } else {
                val u = (k - 0.28f) / 0.72f
                b.distance * (1 - u).pow(2) + 0.12f * sin(u * Math.PI.toFloat() * 3) * (1 - u)
            }
            drawSnake(tracks[i], max(0f, s), level.arrows[i].size, AL.Red, cell)
        }
        for ((i, e) in exiting) {
            val k = if (e.start < 0) 0f else ((now - e.start).toFloat() / e.duration).coerceIn(0f, 1f)
            val s = e.total * if (reduced) k else k.pow(1.55f)
            val alpha = if (k < 0.6f) 1f else 1 - (k - 0.6f) / 0.4f
            drawSnake(tracks[i], s, level.arrows[i].size, AL.Blue, cell, alpha.coerceIn(0f, 1f))
        }
    }
    for (a in session.anims) {
        if (a !is BoardAnim.Ripple) continue
        val k = if (a.start < 0) 0f else ((now - a.start).toFloat() / a.duration).coerceIn(0f, 1f)
        drawCircle(
            AL.Blue.copy(alpha = 0.5f * (1 - k)), cell * (0.3f + 0.9f * k), Offset(a.x * cell, a.y * cell),
            style = Stroke(cell * 0.08f),
        )
    }
}

/** The whole picture drawn small, used on the preview card and the win screen. */
@Composable
fun LevelPicture(level: Level, modifier: Modifier = Modifier) {
    val tracks = remember(level) { Array(level.arrowCount) { buildTrack(level, it) } }
    val maxCell = with(LocalDensity.current) { 34.dp.toPx() }
    Canvas(modifier.testTag("picture")) {
        val cell = minOf(size.width / level.width, size.height / level.height, maxCell)
        translate((size.width - cell * level.width) / 2, (size.height - cell * level.height) / 2) {
            for (i in 0 until level.arrowCount) drawSnake(tracks[i], 0f, level.arrows[i].size, AL.Navy, cell, 1f, 0.17f)
        }
    }
}
