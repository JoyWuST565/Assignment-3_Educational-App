package edu.jcu.strata.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal val TraceMint = Color(0xFF8CE5C6)
internal val TracePaper = Color(0xFFF0F8EE)
internal val TraceInk = Color(0xFF142F32)

private val LightColors = lightColorScheme(
    primary = Color(0xFF176555), onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EEE4), onPrimaryContainer = Color(0xFF123E34),
    secondary = Color(0xFF884019), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE6D3), onSecondaryContainer = Color(0xFF663317),
    tertiary = Color(0xFF4C5773), onTertiary = Color.White,
    background = Color(0xFFF7F6F1), onBackground = Color(0xFF192A2B),
    surface = Color(0xFFFFFEFA), onSurface = Color(0xFF192A2B),
    surfaceVariant = Color(0xFFEBEEE6), onSurfaceVariant = Color(0xFF475957),
    outline = Color(0xFF75807B), outlineVariant = Color(0xFFD1D9D1),
    error = Color(0xFF9A382C), errorContainer = Color(0xFFFFE4DD),
    onErrorContainer = Color(0xFF67251B)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF96DCC2), onPrimary = Color(0xFF08382D),
    primaryContainer = Color(0xFF254B42), onPrimaryContainer = Color(0xFFBEECD7),
    secondary = Color(0xFFF6B082), onSecondary = Color(0xFF4F270D),
    secondaryContainer = Color(0xFF593C2C), onSecondaryContainer = Color(0xFFFFDBBE),
    background = Color(0xFF101C1D), onBackground = Color(0xFFE5ECE5),
    surface = Color(0xFF1A292A), onSurface = Color(0xFFE5ECE5),
    surfaceVariant = Color(0xFF263737), onSurfaceVariant = Color(0xFFB6C8C0),
    outline = Color(0xFF879990), outlineVariant = Color(0xFF3B504A),
    error = Color(0xFFFFB9AB), errorContainer = Color(0xFF593128),
    onErrorContainer = Color(0xFFFFDDCF)
)

private val StrataTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, fontSize = 40.sp, lineHeight = 45.sp, letterSpacing = (-1.2).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, fontSize = 33.sp, lineHeight = 38.sp, letterSpacing = (-0.7).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.35.sp)
)

@Composable
fun StrataTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = StrataTypography,
        content = content
    )
}
