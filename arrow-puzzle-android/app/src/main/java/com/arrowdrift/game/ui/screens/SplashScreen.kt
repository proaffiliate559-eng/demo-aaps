package com.arrowdrift.game.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowdrift.game.ui.components.LogoColors
import com.arrowdrift.game.ui.components.drawLogo
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animated splash: the lock springs in, the arrow-shaped shackle draws itself on,
 * its arrow head pops, then the shackle lifts open with an "unlock" chime and the
 * app name slides in. Tap anywhere to skip.
 */
@Composable
fun SplashScreen(onUnlock: () -> Unit, onFinished: () -> Unit) {
    val finish by rememberUpdatedState(onFinished)
    val unlockSound by rememberUpdatedState(onUnlock)
    val body = remember { Animatable(0f) }
    val draw = remember { Animatable(0f) }
    val head = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }
    val arrow = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    val glow = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { body.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)) }
            launch { glow.animateTo(1f, tween(900)) }
            launch { delay(250); draw.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
            launch { delay(820); head.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium)) }
            launch {
                delay(1150)
                unlockSound()
                lift.animateTo(70f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                delay(1180)
                arrow.animateTo(28f, tween(160))
                arrow.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
            }
            launch { delay(1300); title.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        }
        delay(700)
        finish()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(LogoColors.Navy)
            .clickable(remember { MutableInteractionSource() }, null) { finish() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                // Soft golden glow behind the lock.
                Canvas(Modifier.size(260.dp)) {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(LogoColors.Gold.copy(alpha = 0.22f * glow.value), Color.Transparent),
                            center = Offset(size.width / 2, size.height / 2), radius = size.minDimension / 2,
                        ),
                    )
                }
                Canvas(Modifier.size(200.dp)) {
                    drawLogo(
                        tile = false, shackleDraw = draw.value, shackleLift = lift.value, headScale = head.value,
                        bodyScale = body.value, innerArrowLift = arrow.value,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = title.value
                    translationY = (1f - title.value) * 24.dp.toPx()
                },
            ) {
                Text("Arrow Drift", color = LogoColors.Cream, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
                Spacer(Modifier.height(6.dp))
                Text("Unlock every arrow", color = LogoColors.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { i ->
                        Box(
                            Modifier.size(8.dp).graphicsLayer { alpha = (0.35f + 0.65f * ((title.value * 3 - i).coerceIn(0f, 1f))) }
                                .background(LogoColors.Cream, CircleShape),
                        )
                    }
                }
            }
        }
    }
}
