package com.fuelpulse.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val AsphaltBg = Color(0xFF0B0D12)
val AsphaltSurface = Color(0xFF131720)
val AsphaltCard = Color(0xFF1A1F2B)
val AsphaltCardHigh = Color(0xFF232A38)
val AsphaltBorder = Color(0xFF2C3446)

val FuelAmber = Color(0xFFF59E0B)
val FuelGold = Color(0xFFFBBF24)
val SafeEmerald = Color(0xFF10B981)
val LowCaution = Color(0xFFF59E0B)
val ReserveRed = Color(0xFFEF4444)

val TextPrimary = Color(0xFFF4F6FA)
val TextSecondary = Color(0xFFA2ACC0)
val TextMuted = Color(0xFF6B7489)

private val FuelPulseScheme = darkColorScheme(
    primary = FuelAmber,
    onPrimary = Color(0xFF0B0D12),
    secondary = SafeEmerald,
    background = AsphaltBg,
    onBackground = TextPrimary,
    surface = AsphaltSurface,
    onSurface = TextPrimary,
    surfaceVariant = AsphaltCard,
    onSurfaceVariant = TextSecondary,
    outline = AsphaltBorder,
    error = ReserveRed
)

private val FuelPulseType = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun FuelPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FuelPulseScheme,
        typography = FuelPulseType,
        content = content
    )
}
