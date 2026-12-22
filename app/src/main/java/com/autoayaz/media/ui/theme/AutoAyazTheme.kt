package com.autoayaz.media.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AutoAyazColors {
    val Background = Color(0xFF090D16)
    val Surface = Color(0xFF111827)
    val SurfaceElevated = Color(0xFF1E293B)
    val SurfaceBorder = Color(0xFF283548)
    val Primary = Color(0xFF38BDF8)       // Ayaz Buz Mavisi
    val PrimaryDark = Color(0xFF0284C7)
    val Secondary = Color(0xFFF59E0B)     // Kehribar Vurgu
    val LiveGreen = Color(0xFF34D399)     // Canlı Yayın
    val Danger = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val CockpitColorScheme = darkColorScheme(
    primary = AutoAyazColors.Primary,
    onPrimary = Color(0xFF061523),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = AutoAyazColors.Secondary,
    onSecondary = Color(0xFF1F1300),
    secondaryContainer = Color(0xFF452C00),
    onSecondaryContainer = Color(0xFFFEF3C7),
    background = AutoAyazColors.Background,
    onBackground = AutoAyazColors.TextPrimary,
    surface = AutoAyazColors.Surface,
    onSurface = AutoAyazColors.TextPrimary,
    surfaceVariant = AutoAyazColors.SurfaceElevated,
    onSurfaceVariant = AutoAyazColors.TextSecondary,
    outline = AutoAyazColors.SurfaceBorder,
    error = AutoAyazColors.Danger,
    onError = Color.White
)

private val AutoAyazTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun AutoAyazTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CockpitColorScheme,
        typography = AutoAyazTypography,
        content = content
    )
}
