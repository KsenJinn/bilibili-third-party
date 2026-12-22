package com.bilipulse.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BiliPink = Color(0xFFFB7299)
val BiliPinkDark = Color(0xFFD9567C)
val BiliPinkContainer = Color(0xFFFFE6EE)
val BiliBlue = Color(0xFF00AEEC)
val BiliBlueContainer = Color(0xFFE0F6FF)

private val LightColors = lightColorScheme(
    primary = BiliPink,
    onPrimary = Color.White,
    primaryContainer = BiliPinkContainer,
    onPrimaryContainer = Color(0xFF5C0B27),
    secondary = BiliBlue,
    onSecondary = Color.White,
    secondaryContainer = BiliBlueContainer,
    onSecondaryContainer = Color(0xFF003B52),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF18191C),
    surface = Color.White,
    onSurface = Color(0xFF18191C),
    surfaceVariant = Color(0xFFECEEF2),
    onSurfaceVariant = Color(0xFF61666D),
    outline = Color(0xFFDCE0E5),
    outlineVariant = Color(0xFFEBECEF)
)

private val DarkColors = darkColorScheme(
    primary = BiliPink,
    onPrimary = Color(0xFF3E001A),
    primaryContainer = Color(0xFF591B31),
    onPrimaryContainer = Color(0xFFFFD9E3),
    secondary = BiliBlue,
    onSecondary = Color(0xFF002636),
    secondaryContainer = Color(0xFF004763),
    onSecondaryContainer = Color(0xFFC7EEFF),
    background = Color(0xFF0F1014),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF181A20),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF23262F),
    onSurfaceVariant = Color(0xFF9AA0A8),
    outline = Color(0xFF323640),
    outlineVariant = Color(0xFF242730)
)

private val BiliTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun BiliPulseTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = BiliTypography,
        content = content
    )
}
