package com.arrowdrift.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Piece(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var rot: Float, val spin: Float, val w: Float, val h: Float,
    val color: Color, val round: Boolean, val wobble: Float,
)

private val confettiColors = listOf(
    Color(0xFF2563EB), Color(0xFF38BDF8), Color(0xFF1E3A8A), Color(0xFFFFC23D),
    Color(0xFF93C5FD), Color(0xFFFFFFFF), Color(0xFF60A5FA), Color(0xFFF59E0B),
)

/** Physics-based confetti: two side cannons plus a gentle rain from the top. */
@Composable
fun Confetti(modifier: Modifier = Modifier, seed: Int = 0) {
    val pieces = remember(seed) { ArrayList<Piece>() }
    var frame by remember { mutableLongStateOf(0L) }
    var spawned by remember(seed) { mutableLongStateOf(0L) }

    LaunchedEffect(seed) {
        var last = 0L
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceAtMost(0.033f)
                last = now
                val elapsed = (now - start) / 1e9f
                spawned = (elapsed * 1000).toLong()
                for (p in pieces) {
                    p.vy += 1500f * dt
                    p.vx *= (1f - 1.6f * dt)
                    p.vy *= (1f - 0.9f * dt)
                    p.x += (p.vx + sin(elapsed * 6f + p.wobble) * 40f) * dt
                    p.y += p.vy * dt
                    p.rot += p.spin * dt
                }
                pieces.removeAll { it.y > 4000f }
                frame = now
            }
            if (spawned > 7000 && pieces.isEmpty()) break
        }
    }

    Canvas(modifier) {
        @Suppress("UNUSED_EXPRESSION") frame
        val rnd = Random(frame xor seed.toLong())
        val sc = density / 2.6f
        if (pieces.isEmpty() && spawned < 200) {
            // Initial bursts from both bottom corners plus a top curtain.
            repeat(70) { pieces += cannon(rnd, size, left = true, sc) }
            repeat(70) { pieces += cannon(rnd, size, left = false, sc) }
            repeat(60) {
                pieces += newPiece(rnd, rnd.nextFloat() * size.width, -rnd.nextFloat() * size.height * 0.5f, (rnd.nextFloat() - 0.5f) * 120f, rnd.nextFloat() * 80f, sc)
            }
        } else if (spawned in 200..2600 && rnd.nextFloat() < 0.5f) {
            pieces += newPiece(rnd, rnd.nextFloat() * size.width, -20f, (rnd.nextFloat() - 0.5f) * 80f, 60f + rnd.nextFloat() * 60f, sc)
        }
        for (p in pieces) {
            if (p.y > size.height + 40f) continue
            val flip = cos(p.rot * 0.05f + p.wobble)
            rotate(p.rot, Offset(p.x, p.y)) {
                if (p.round) {
                    drawCircle(p.color, p.w * 0.45f, Offset(p.x, p.y))
                } else {
                    drawRect(
                        p.color,
                        topLeft = Offset(p.x - p.w / 2, p.y - p.h * flip / 2),
                        size = Size(p.w, (p.h * flip).let { if (it < 0) -it else it }.coerceAtLeast(1.5f)),
                    )
                }
            }
        }
    }
}

private fun cannon(rnd: Random, size: Size, left: Boolean, sc: Float): Piece {
    val angle = Math.toRadians((if (left) -65.0 else -115.0) + (rnd.nextDouble() - 0.5) * 40)
    val speed = size.height * (0.9f + rnd.nextFloat() * 0.8f)
    return newPiece(
        rnd,
        if (left) -10f else size.width + 10f,
        size.height * 0.85f,
        (cos(angle) * speed).toFloat(),
        (sin(angle) * speed).toFloat(),
        sc,
    )
}

private fun newPiece(rnd: Random, x: Float, y: Float, vx: Float, vy: Float, sc: Float) = Piece(
    x = x, y = y, vx = vx, vy = vy,
    rot = rnd.nextFloat() * 360f,
    spin = (rnd.nextFloat() - 0.5f) * 720f,
    w = (14f + rnd.nextFloat() * 12f) * sc,
    h = (22f + rnd.nextFloat() * 14f) * sc,
    color = confettiColors[rnd.nextInt(confettiColors.size)],
    round = rnd.nextFloat() < 0.22f,
    wobble = rnd.nextFloat() * 6.28f,
)
