package com.arrowdrift.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Tokens from the Figma style guide ("Research & Style Guide" board). */
object Palette {
    val Ink = Color(0xFF141C3D)
    val ArrowNavy = Color(0xFF18214A)
    val Title = Color(0xFF3B4466)
    val Blue = Color(0xFF1F7AFF)
    val BlueDeep = Color(0xFF0B5FE0)
    val Sky = Color(0xFF5FB4FF)
    val Pale = Color(0xFFF1F5FB)
    val Pale2 = Color(0xFFE6EDF7)
    val TabActive = Color(0xFFE3EFFF)
    val Silhouette = Color(0xFFEEF4FD)
    val SilhouetteStrong = Color(0xFFDCEAFF)
    val Dot = Color(0xFFC3CCDA)
    val Muted = Color(0xFF6B7690)
    val Error = Color(0xFFEF4444)
    val ErrorSoft = Color(0xFFFFE8E8)
    val Gold = Color(0xFFFFC23D)
    val GoldDeep = Color(0xFFF59E0B)
    val SwitchOff = Color(0xFFCFD7E4)
    val White = Color.White

    val primaryButton = Brush.verticalGradient(listOf(Color(0xFF3D8DFF), BlueDeep))
    val winBackground = Brush.verticalGradient(listOf(Color(0xFF2EA0FF), Color(0xFF1F7AFF), Color(0xFF1A6CF0)))
    val avatar = Brush.linearGradient(listOf(Color(0xFF3D8DFF), BlueDeep))
}

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 17.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp),
)

@Composable
fun ArrowDriftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Palette.Blue, onPrimary = Palette.White, secondary = Palette.Sky,
            background = Palette.White, surface = Palette.White, onSurface = Palette.Ink, onBackground = Palette.Ink,
            error = Palette.Error,
        ),
        typography = AppTypography,
        content = content,
    )
}
