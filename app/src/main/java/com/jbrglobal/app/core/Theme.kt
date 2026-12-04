package com.jbrglobal.app.core

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Palette lifted from the JBR GLOBAL interactive demo. */
object JbrColors {
    val Navy = Color(0xFF111827)
    val Navy2 = Color(0xFF1D293D)
    val Orange = Color(0xFFE56B32)
    val OrangeDark = Color(0xFFBD4C1B)
    val OrangeSoft = Color(0xFFFFF0E8)
    val Olive = Color(0xFF78864B)
    val Cream = Color(0xFFF7F5EF)
    val Muted = Color(0xFF697386)
    val Line = Color(0xFFE7E8EC)
    val Green = Color(0xFF16845B)
    val Background = Color(0xFFF2F4F7)
    val Danger = Color(0xFFC0392B)
}

private val scheme = lightColorScheme(
    primary = JbrColors.Orange,
    onPrimary = Color.White,
    primaryContainer = JbrColors.OrangeSoft,
    onPrimaryContainer = JbrColors.OrangeDark,
    secondary = JbrColors.Navy,
    onSecondary = Color.White,
    secondaryContainer = JbrColors.Navy2,
    tertiary = JbrColors.Olive,
    background = JbrColors.Background,
    onBackground = Color(0xFF202638),
    surface = Color.White,
    onSurface = Color(0xFF202638),
    surfaceVariant = JbrColors.Cream,
    onSurfaceVariant = JbrColors.Muted,
    outline = JbrColors.Line,
    error = JbrColors.Danger,
)

private val typography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun JbrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
}
