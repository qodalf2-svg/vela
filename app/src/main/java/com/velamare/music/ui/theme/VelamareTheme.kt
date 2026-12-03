package com.velamare.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object VelamareColors {
    val ObsidianBg = Color(0xFF0E1014)
    val ObsidianCard = Color(0xFF161920)
    val ObsidianCardHover = Color(0xFF1D212B)
    val ObsidianMiniPlayer = Color(0xFF1A1E27)
    val ObsidianBorder = Color(0x17FFFFFF)
    val InkPrimary = Color(0xFFF8F9FA)
    val InkSecondary = Color(0xFF9098A6)
    val CoralAccent = Color(0xFFE8554E)
    val CoralSoft = Color(0xFFF26B64)
}

private val VelamareDarkColorScheme = darkColorScheme(
    primary = VelamareColors.CoralAccent,
    onPrimary = Color.White,
    secondary = VelamareColors.InkPrimary,
    onSecondary = VelamareColors.ObsidianBg,
    background = VelamareColors.ObsidianBg,
    onBackground = VelamareColors.InkPrimary,
    surface = VelamareColors.ObsidianCard,
    onSurface = VelamareColors.InkPrimary,
    surfaceVariant = VelamareColors.ObsidianMiniPlayer,
    onSurfaceVariant = VelamareColors.InkSecondary,
    outline = VelamareColors.ObsidianBorder,
)

private val VelamareTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
    ),
)

@Composable
fun VelamareTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VelamareDarkColorScheme,
        typography = VelamareTypography,
        content = content,
    )
}
