package com.arrowlock.game.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.ui.components.ArrowLockLogo
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.DmSans
import com.arrowlock.game.ui.theme.LocalReducedMotion
import com.arrowlock.game.ui.theme.Sora
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Overshoot = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)

/**
 * About 2.4 s, tap to skip: the gold body pops in, the cream arrow shackle draws itself, its
 * arrowhead pops on, the shackle lifts open with an unlock chime, then the title and tagline rise in.
 */
@Composable
fun SplashScreen(onUnlockSound: () -> Unit, onDone: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val body = remember { Animatable(0f) }
    val shackle = remember { Animatable(0f) }
    val head = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (reduced) {
            listOf(body, shackle, head, lift, title, tagline).forEach { it.snapTo(1f) }
            delay(600)
            onDone()
            return@LaunchedEffect
        }
        launch { delay(100); body.animateTo(1f, tween(450, easing = Overshoot)) }
        launch { delay(450); shackle.animateTo(1f, tween(550, easing = LinearOutSlowInEasing)) }
        launch { delay(950); head.animateTo(1f, tween(300, easing = Overshoot)) }
        launch { delay(1200); onUnlockSound(); lift.animateTo(1f, tween(400, easing = FastOutSlowInEasing)) }
        launch { delay(1450); title.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        launch { delay(1650); tagline.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        delay(2400)
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(AL.LogoNavy)
            .testTag("splash")
            .clickable(remember { MutableInteractionSource() }, indication = null) { onDone() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(360.dp).offset(y = (-40).dp)) {
            drawCircle(
                Brush.radialGradient(
                    listOf(AL.LogoGold.copy(alpha = 0.28f), AL.LogoGold.copy(alpha = 0f)),
                    Offset(size.width / 2, size.height / 2), size.minDimension * 0.33f,
                ),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ArrowLockLogo(
                Modifier.size(150.dp), background = false,
                body = body.value, shackle = shackle.value, head = head.value, lift = lift.value,
            )
            Spacer(Modifier.height(22.dp))
            Text(
                "Arrow Lock",
                Modifier.alpha(title.value).offset(y = (16 * (1 - title.value)).dp),
                fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 34.sp, color = AL.Cream,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "UNLOCK EVERY ARROW",
                Modifier.alpha(tagline.value).offset(y = (16 * (1 - tagline.value)).dp),
                fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 3.sp,
                color = AL.LogoGold,
            )
        }
    }
}
