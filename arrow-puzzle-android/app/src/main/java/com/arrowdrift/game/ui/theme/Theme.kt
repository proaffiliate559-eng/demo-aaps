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
import com.arrowdrift.game.core.Tier

object Palette {
    val Navy = Color(0xFF0E1B48)
    val Ink = Color(0xFF1B2A5C)
    val Blue = Color(0xFF2563EB)
    val BlueDeep = Color(0xFF1D4ED8)
    val Royal = Color(0xFF1E3A8A)
    val Sky = Color(0xFF38BDF8)
    val Ice = Color(0xFFE8F0FF)
    val Mist = Color(0xFFF5F8FF)
    val Line = Color(0xFFD5E1FA)
    val Dot = Color(0xFFBCCDF2)
    val Muted = Color(0xFF6B7A99)
    val Error = Color(0xFFEF4444)
    val ErrorSoft = Color(0xFFFFE4E4)
    val Gold = Color(0xFFFFC23D)
    val GoldDeep = Color(0xFFF59E0B)
    val White = Color.White

    /** Arrow body colours: a family of blues so every arrow is distinct yet on-theme. */
    val arrowColors = listOf(
        Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF3B5BDB),
        Color(0xFF0F2C78), Color(0xFF2F6FED), Color(0xFF234BB5), Color(0xFF1C5FD6),
    )

    val background = Brush.verticalGradient(listOf(Color(0xFFFBFCFF), Color(0xFFEAF1FF), Color(0xFFDCE8FF)))
    val primaryButton = Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))

    fun tier(t: Tier): Color = when (t) {
        Tier.EASY -> Color(0xFF0EA5E9)
        Tier.NORMAL -> Color(0xFF2563EB)
        Tier.HARD -> Color(0xFF4F46E5)
        Tier.EXPERT -> Color(0xFF1E1B7A)
    }
}

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 0.6.sp),
)

@Composable
fun ArrowDriftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Palette.Blue,
            onPrimary = Palette.White,
            secondary = Palette.Sky,
            background = Palette.Mist,
            surface = Palette.White,
            onSurface = Palette.Navy,
            onBackground = Palette.Navy,
            error = Palette.Error,
        ),
        typography = AppTypography,
        content = content,
    )
}
