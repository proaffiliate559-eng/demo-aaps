package com.arrowlock.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.arrowlock.game.ui.theme.AL

/**
 * The Arrow Lock logo (original design): a rounded navy square, a gold padlock body with a navy
 * up-arrow cut into it, and a thick cream shackle that ends in an arrowhead.
 * The parameters drive the splash animation; defaults draw the finished logo.
 */
@Composable
fun ArrowLockLogo(
    modifier: Modifier = Modifier,
    background: Boolean = true,
    body: Float = 1f,
    shackle: Float = 1f,
    head: Float = 1f,
    lift: Float = 0f,
) {
    val shacklePath = remember {
        Path().apply {
            moveTo(36f, 52f)
            lineTo(36f, 36f)
            arcTo(Rect(36f, 22f, 64f, 50f), 180f, 180f, false)
            lineTo(64f, 40f)
        }
    }
    val headPath = remember { svgPath("M55.5 38 H72.5 L64 49 Z") }
    val cut = remember { svgPath("M50 56 L60 67 H54 V80 H46 V67 H40 Z") }
    val measure = remember { PathMeasure() }
    Canvas(modifier) {
        val s = minOf(size.width, size.height) / 100f
        translate((size.width - 100 * s) / 2, (size.height - 100 * s) / 2) {
            scale(s, s, pivot = Offset.Zero) {
                if (background) drawRoundRect(AL.LogoNavy, Offset.Zero, Size(100f, 100f), CornerRadius(24f))
                translate(0f, -7f * lift) {
                    if (shackle > 0f) {
                        val seg = if (shackle >= 1f) shacklePath else Path().also {
                            measure.setPath(shacklePath, false)
                            measure.getSegment(0f, measure.length * shackle, it, true)
                        }
                        drawPath(seg, AL.Cream, style = Stroke(7.5f, cap = StrokeCap.Round))
                    }
                    if (head > 0f) {
                        scale(head, head, pivot = Offset(64f, 42f)) {
                            drawPath(headPath, AL.Cream)
                            drawPath(headPath, AL.Cream, style = Stroke(2f, join = StrokeJoin.Round))
                        }
                    }
                }
                if (body > 0f) {
                    scale(body, body, pivot = Offset(50f, 66f)) {
                        drawRoundRect(AL.LogoGold, Offset(24f, 49f), Size(52f, 38f), CornerRadius(9f))
                        drawPath(cut, AL.LogoNavy)
                    }
                }
            }
        }
    }
}
