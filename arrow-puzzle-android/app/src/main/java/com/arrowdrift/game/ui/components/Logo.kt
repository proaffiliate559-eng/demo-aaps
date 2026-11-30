package com.arrowdrift.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Brand colours taken from the supplied logo. */
object LogoColors {
    val Navy = Color(0xFF13213C)
    val Cream = Color(0xFFF3F1EA)
    val Gold = Color(0xFFFFB703)
}

/**
 * The Arrow Drift logo: an arrow-shaped shackle unlocking a gold padlock.
 * Every part can be animated for the splash screen; the defaults draw the finished logo.
 *
 * @param tile draw the navy rounded-square app tile behind the lock
 * @param shackleDraw 0..1 how much of the shackle line is drawn (draw-on effect)
 * @param shackleLift how far the shackle has lifted open, in logo units (unlock)
 * @param headScale scale of the shackle's arrow head
 * @param bodyScale scale of the gold lock body
 * @param innerArrowLift upward nudge of the navy arrow inside the lock, in logo units
 */
@Composable
fun LogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    tile: Boolean = true,
    shackleDraw: Float = 1f,
    shackleLift: Float = 0f,
    headScale: Float = 1f,
    bodyScale: Float = 1f,
    innerArrowLift: Float = 0f,
) {
    Canvas(modifier.size(size)) {
        drawLogo(tile, shackleDraw, shackleLift, headScale, bodyScale, innerArrowLift)
    }
}

// The PDF artwork lives in a 1092-unit square; the tile spans 163..928.
private const val TILE_MIN = 163f
private const val TILE_SIZE = 765f

fun DrawScope.drawLogo(
    tile: Boolean = true,
    shackleDraw: Float = 1f,
    shackleLift: Float = 0f,
    headScale: Float = 1f,
    bodyScale: Float = 1f,
    innerArrowLift: Float = 0f,
) {
    val k = size.minDimension / TILE_SIZE
    scale(k, k, pivot = Offset.Zero) {
        translate(-TILE_MIN, -TILE_MIN) {
            if (tile) {
                drawRoundRect(LogoColors.Navy, Offset(TILE_MIN, TILE_MIN), Size(TILE_SIZE, TILE_SIZE), CornerRadius(166f))
            }
            // Shackle: drawn on as a line, then lifted when the lock opens.
            translate(0f, -shackleLift) {
                if (shackleDraw > 0f) {
                    val full = Path().apply {
                        moveTo(456f, 516f)
                        lineTo(456f, 430f)
                        arcTo(Rect(Offset(545.5f, 430f), 89.5f), 180f, 180f, false)
                        lineTo(635f, 470f)
                    }
                    val m = PathMeasure().apply { setPath(full, false) }
                    val seg = Path()
                    m.getSegment(0f, m.length * shackleDraw.coerceIn(0f, 1f), seg, true)
                    drawPath(seg, LogoColors.Cream, style = Stroke(width = 54f, cap = StrokeCap.Butt))
                }
                if (headScale > 0f) {
                    scale(headScale, headScale, pivot = Offset(635f, 480f)) {
                        drawPath(Path().apply { moveTo(593f, 462f); lineTo(677f, 462f); lineTo(635f, 522f); close() }, LogoColors.Cream)
                    }
                }
            }
            if (bodyScale > 0f) {
                scale(bodyScale, bodyScale, pivot = Offset(545.5f, 650f)) {
                    drawRoundRect(LogoColors.Gold, Offset(366f, 516f), Size(359f, 269f), CornerRadius(53f))
                    translate(0f, -innerArrowLift) {
                        drawPath(
                            Path().apply {
                                moveTo(545.5f, 575f); lineTo(605f, 647f); lineTo(569f, 647f); lineTo(569f, 712f)
                                lineTo(522f, 712f); lineTo(522f, 647f); lineTo(485f, 647f); close()
                            },
                            LogoColors.Navy,
                        )
                    }
                }
            }
        }
    }
}
