package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }

private val AgamiLightColorScheme = lightColorScheme(
    primary = AgamiPrimary,
    onPrimary = AgamiOnPrimary,
    primaryContainer = AgamiPrimaryContainer,
    onPrimaryContainer = AgamiOnPrimaryContainer,
    secondary = AgamiSecondary,
    onSecondary = AgamiOnSecondary,
    secondaryContainer = AgamiSecondaryContainer,
    onSecondaryContainer = AgamiOnSecondaryContainer,
    tertiary = AgamiTertiary,
    onTertiary = AgamiOnTertiary,
    tertiaryContainer = AgamiTertiaryContainer,
    onTertiaryContainer = AgamiOnTertiaryContainer,
    error = AgamiError,
    onError = AgamiOnError,
    errorContainer = AgamiErrorContainer,
    onErrorContainer = AgamiOnErrorContainer,
    background = AgamiBackground,
    onBackground = AgamiOnBackground,
    surface = AgamiSurface,
    onSurface = AgamiOnSurface,
    surfaceVariant = AgamiSurfaceVariant,
    onSurfaceVariant = AgamiOnSurfaceVariant,
    surfaceContainerLowest = AgamiSurfaceContainerLowest,
    surfaceContainerLow = AgamiSurfaceContainerLow,
    surfaceContainer = AgamiSurfaceContainer,
    surfaceContainerHigh = AgamiSurfaceContainerHigh,
    surfaceContainerHighest = AgamiSurfaceContainerHighest,
    outline = AgamiOutline,
    outlineVariant = AgamiOutlineVariant,
    inverseSurface = AgamiInverseSurface,
    inverseOnSurface = AgamiInverseOnSurface,
    inversePrimary = AgamiInversePrimary
)

private val AgamiDarkColorScheme = darkColorScheme(
    primary = AgamiInversePrimary,
    onPrimary = Color(0xFF002D4C),
    primaryContainer = AgamiPrimaryContainer,
    onPrimaryContainer = AgamiOnPrimaryContainer,
    secondary = AgamiSecondaryContainer,
    onSecondary = Color(0xFF5D1309),
    secondaryContainer = AgamiSecondary,
    onSecondaryContainer = Color(0xFFFFDAD4),
    tertiary = AgamiOnTertiaryContainer,
    onTertiary = Color(0xFF3F2500),
    background = Color(0xFF0B1829),
    onBackground = AgamiInverseOnSurface,
    surface = Color(0xFF0B1829),
    onSurface = AgamiInverseOnSurface,
    surfaceVariant = Color(0xFF22344D),
    onSurfaceVariant = Color(0xFFC2CCD9),
    outline = Color(0xFF8B95A5),
    outlineVariant = Color(0xFF394B63)
)

val AgamiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AgamiTheme(
    darkTheme: Boolean = false,
    liquidGlassEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AgamiDarkColorScheme else AgamiLightColorScheme
    CompositionLocalProvider(LocalLiquidGlassEnabled provides liquidGlassEnabled) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AgamiTypography,
            shapes = AgamiShapes,
            content = content
        )
    }
}
