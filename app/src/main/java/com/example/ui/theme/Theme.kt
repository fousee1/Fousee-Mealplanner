package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = WarmSurface,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = TerracottaSecondary,
    onSecondary = WarmSurface,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = GoldenStar,
    onTertiary = WarmSurface,
    tertiaryContainer = GoldenContainer,
    onTertiaryContainer = OnGoldenContainer,
    background = LinenBackground,
    onBackground = EspressoText,
    surface = WarmSurface,
    onSurface = EspressoText,
    surfaceVariant = SoftCream,
    onSurfaceVariant = StoneMuted,
    outline = SoftBorder,
    outlineVariant = SoftBorder,
    error = TerracottaSecondary,
    onError = WarmSurface
)

private val ColorDarkOnPrimary = androidx.compose.ui.graphics.Color(0xFF10241B)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSagePrimary,
    onPrimary = ColorDarkOnPrimary,
    primaryContainer = DarkSageContainer,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkTerracotta,
    onSecondary = ColorDarkOnPrimary,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = GoldenStar,
    onTertiary = ColorDarkOnPrimary,
    tertiaryContainer = OnGoldenContainer,
    onTertiaryContainer = GoldenContainer,
    background = DarkCharcoalBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkTerracotta,
    onError = ColorDarkOnPrimary
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MealPlannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
