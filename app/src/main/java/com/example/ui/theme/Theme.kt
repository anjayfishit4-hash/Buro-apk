package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val VyroDarkColorScheme = darkColorScheme(
    primary = VyroNeonPurple,
    onPrimary = Color.White,
    primaryContainer = VyroNeonPurpleDeep,
    onPrimaryContainer = VyroNeonPurpleSoft,
    secondary = VyroNeonPurpleBright,
    onSecondary = VyroObsidian,
    secondaryContainer = VyroObsidianElevated,
    onSecondaryContainer = VyroNeonPurpleSoft,
    tertiary = VyroVerifiedBlue,
    onTertiary = VyroObsidian,
    background = VyroObsidian,
    onBackground = Color.White,
    surface = VyroObsidianSurface,
    onSurface = Color.White,
    surfaceVariant = VyroObsidianCard,
    onSurfaceVariant = VyroDarkMuted,
    outline = VyroObsidianBorder,
    outlineVariant = VyroObsidianElevated,
    error = VyroCrimson,
    onError = Color.White
)

private val VyroLightColorScheme = lightColorScheme(
    primary = VyroElectricViolet,
    onPrimary = Color.White,
    primaryContainer = VyroNeonPurpleSoft,
    onPrimaryContainer = VyroNeonPurpleDeep,
    secondary = VyroNeonPurple,
    onSecondary = Color.White,
    secondaryContainer = VyroLightCard,
    onSecondaryContainer = VyroInkDark,
    tertiary = VyroVerifiedBlue,
    onTertiary = Color.White,
    background = VyroLightBg,
    onBackground = VyroInkDark,
    surface = VyroLightSurface,
    onSurface = VyroInkDark,
    surfaceVariant = VyroLightCard,
    onSurfaceVariant = VyroInkMuted,
    outline = VyroLightBorder,
    outlineVariant = VyroLightCard,
    error = VyroCrimson,
    onError = Color.White
)

val VyroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VyroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VyroDarkColorScheme else VyroLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VyroTypography,
        shapes = VyroShapes,
        content = content
    )
}
