package com.arrowlock.game.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.game.WinInfo
import com.arrowlock.game.ui.components.Confetti
import com.arrowlock.game.ui.components.GoldStar
import com.arrowlock.game.ui.components.LevelPicture
import com.arrowlock.game.ui.components.TextButtonAl
import com.arrowlock.game.ui.components.pressable
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.LocalReducedMotion
import com.arrowlock.game.ui.theme.Sora
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Level complete: blue gradient, rotating sunburst, confetti, stars popping in, the finished picture. */
@Composable
fun WinScreen(win: WinInfo, onStar: (Int) -> Unit, onNext: () -> Unit, onMain: () -> Unit) {
    val reduced = LocalReducedMotion.current
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(AL.Sky, AL.Blue, AL.Deep))).testTag("win"),
    ) {
        Sunburst(reduced)
        if (!reduced) Confetti()
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(win.title, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(win.line, fontSize = 15.sp, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
            Row(
                Modifier.padding(vertical = 16.dp).height(88.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                for (i in 0 until 3) {
                    val s = remember { Animatable(0f) }
                    LaunchedEffect(win) {
                        delay((if (reduced) 100L else 550L) + i * 380L)
                        if (i < win.stars) onStar(i)
                        s.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
                    }
                    GoldStar(earned = i < win.stars, size = if (i == 1) 82.dp else 62.dp, modifier = Modifier.scale(s.value))
                }
            }
            Box(
                Modifier.shadow(20.dp, RoundedCornerShape(24.dp)).background(Color.White, RoundedCornerShape(24.dp)).padding(12.dp),
            ) {
                LevelPicture(win.level, Modifier.size(200.dp, 220.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text(
                win.button,
                Modifier
                    .shadow(12.dp, CircleShape)
                    .background(Color.White, CircleShape)
                    .pressable(onNext)
                    .defaultMinSize(minWidth = 230.dp)
                    .padding(horizontal = 40.dp, vertical = 16.dp)
                    .testTag("winNext"),
                fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = AL.Deep, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            TextButtonAl("Main", onMain, color = Color.White)
        }
    }
}

@Composable
private fun Sunburst(reduced: Boolean) {
    val angle = if (reduced) 0f else {
        val t = rememberInfiniteTransition(label = "sun")
        val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(40_000, easing = LinearEasing)), label = "sunAngle")
        a
    }
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2, size.height * 0.3f)
        val r = size.maxDimension * 0.75f
        val brush = Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.16f), 0.75f to Color.White.copy(alpha = 0.05f), 1f to Color.Transparent,
            center = c, radius = r,
        )
        rotate(angle, c) {
            for (k in 0 until 18) {
                val a0 = (k * 20.0) * PI / 180
                val a1 = (k * 20.0 + 10) * PI / 180
                val p = Path().apply {
                    moveTo(c.x, c.y)
                    lineTo(c.x + (r * cos(a0)).toFloat(), c.y + (r * sin(a0)).toFloat())
                    lineTo(c.x + (r * cos(a1)).toFloat(), c.y + (r * sin(a1)).toFloat())
                    close()
                }
                drawPath(p, brush)
            }
        }
    }
}
