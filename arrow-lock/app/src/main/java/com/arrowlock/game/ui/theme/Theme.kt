package com.arrowlock.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** True when the system asks for reduced motion (animator duration scale 0). */
val LocalReducedMotion = staticCompositionLocalOf { false }

object Type {
    val title = TextStyle(fontFamily = Sora, fontWeight = FontWeight.Bold, color = AL.Ink)
    val body = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 15.sp, color = AL.Ink)
}

private val Typo = Typography(
    bodyLarge = Type.body.copy(fontSize = 16.sp),
    bodyMedium = Type.body,
    bodySmall = Type.body.copy(fontSize = 13.sp),
    titleLarge = Type.title.copy(fontSize = 22.sp),
    titleMedium = Type.title.copy(fontSize = 18.sp),
    labelLarge = Type.title.copy(fontSize = 16.sp),
)

@Composable
fun ArrowLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = AL.Blue,
            onPrimary = AL.White,
            secondary = AL.Sky,
            background = AL.White,
            onBackground = AL.Ink,
            surface = AL.White,
            onSurface = AL.Ink,
            error = AL.Red,
        ),
        typography = Typo,
        content = content,
    )
}
