package com.arrowlock.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.random.Random

private class Piece(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var r: Float, val vr: Float, val w: Float, val h: Float, val color: Color,
)

private val COLORS = listOf(
    Color(0xFFFFC23D), Color.White, Color(0xFF5FB4FF), Color(0xFFFF6B9A), Color(0xFF6EE7B7), Color(0xFFFFE08A),
)

/** Confetti bursting from both bottom corners and falling from the top for a few seconds. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val unit = with(LocalDensity.current) { 1.dp.toPx() }
        val pieces = remember { ArrayList<Piece>() }
        var tick by remember { mutableLongStateOf(0L) }
        LaunchedEffect(w, h) {
            val rnd = Random(System.nanoTime())
            fun add(x: Float, y: Float, vx: Float, vy: Float) {
                pieces.add(
                    Piece(
                        x, y, vx * unit, vy * unit, rnd.nextFloat() * 6.28f, (rnd.nextFloat() - 0.5f) * 0.3f,
                        (6 + rnd.nextFloat() * 6) * unit, (4 + rnd.nextFloat() * 4) * unit, COLORS[rnd.nextInt(COLORS.size)],
                    ),
                )
            }
            repeat(70) {
                add(0f, h, 3 + rnd.nextFloat() * 7, -(9 + rnd.nextFloat() * 9))
                add(w, h, -(3 + rnd.nextFloat() * 7), -(9 + rnd.nextFloat() * 9))
            }
            var start = -1L
            var last = -1L
            while (pieces.isNotEmpty()) {
                withFrameMillis { t ->
                    if (start < 0) { start = t; last = t }
                    val steps = ((t - last) / 16f).coerceIn(0.5f, 3f)
                    last = t
                    if (t - start < 3500 && rnd.nextFloat() < 0.7f) {
                        add(rnd.nextFloat() * w, -10f, (rnd.nextFloat() - 0.5f) * 2, 1 + rnd.nextFloat() * 2)
                    }
                    for (p in pieces) {
                        p.vy = minOf(p.vy + 0.25f * unit * steps, 5.5f * unit)
                        p.vx *= 0.99f
                        p.x += p.vx * steps
                        p.y += p.vy * steps
                        p.r += p.vr * steps
                    }
                    pieces.removeAll { it.y > h + 30 * unit }
                    tick = t
                }
            }
            tick = -1
        }
        Canvas(Modifier.fillMaxSize()) {
            if (tick == -2L) return@Canvas // reading tick redraws every frame
            for (p in pieces) {
                val squash = abs(cos(p.r * 2))
                rotate(Math.toDegrees(p.r.toDouble()).toFloat(), Offset(p.x, p.y)) {
                    drawRect(p.color, Offset(p.x - p.w / 2, p.y - p.h * squash / 2), Size(p.w, p.h * squash))
                }
            }
        }
    }
}
