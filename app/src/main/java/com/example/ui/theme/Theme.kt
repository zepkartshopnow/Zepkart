package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ZepCobalt,
    onPrimary = Color.White,
    primaryContainer = ZepCobaltContainer,
    onPrimaryContainer = ZepCobaltOnContainer,
    secondary = ZepSaffron,
    onSecondary = Color(0xFF1F1300),
    secondaryContainer = ZepSaffronContainer,
    onSecondaryContainer = ZepSaffronOnContainer,
    tertiary = ZepEmerald,
    onTertiary = Color.White,
    tertiaryContainer = ZepEmeraldContainer,
    onTertiaryContainer = ZepEmeraldOnContainer,
    background = ZepBgLight,
    onBackground = ZepTextPrimaryLight,
    surface = ZepSurfaceLight,
    onSurface = ZepTextPrimaryLight,
    surfaceVariant = ZepSurfaceVariantLight,
    onSurfaceVariant = ZepTextSecondaryLight,
    outline = ZepOutlineLight,
    error = ZepError,
    onError = Color.White,
    errorContainer = ZepErrorContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF93B4FF),
    onPrimary = Color(0xFF002469),
    primaryContainer = ZepCobaltDark,
    onPrimaryContainer = ZepCobaltContainer,
    secondary = Color(0xFFFFB94A),
    onSecondary = Color(0xFF3E2300),
    secondaryContainer = Color(0xFF5D3A00),
    onSecondaryContainer = ZepSaffronContainer,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF003825),
    tertiaryContainer = Color(0xFF065F46),
    onTertiaryContainer = ZepEmeraldContainer,
    background = ZepBgDark,
    onBackground = ZepTextPrimaryDark,
    surface = ZepSurfaceDark,
    onSurface = ZepTextPrimaryDark,
    surfaceVariant = ZepSurfaceVariantDark,
    onSurfaceVariant = ZepTextSecondaryDark,
    outline = ZepOutlineDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = ZepErrorContainer
)

private val ZepkartShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ZepkartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZepkartTypography,
        shapes = ZepkartShapes,
        content = content
    )
}
