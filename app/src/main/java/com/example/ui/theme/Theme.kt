package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = OceanBlue,
    onPrimary = PureWhite,
    primaryContainer = PaleSky,
    onPrimaryContainer = DeepOcean,
    secondary = SkyBlue,
    onSecondary = PureWhite,
    secondaryContainer = SoftSky,
    onSecondaryContainer = DeepOcean,
    tertiary = AquaCyan,
    onTertiary = PureWhite,
    background = IceMist,
    onBackground = DeepInk,
    surface = PureWhite,
    onSurface = DeepInk,
    surfaceVariant = SoftSky,
    onSurfaceVariant = SlateBlue,
    outline = MistBorder,
)

private val DarkColorScheme = darkColorScheme(
    primary = LightSkyPrimary,
    onPrimary = DeepNavyOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = SoftSky,
    secondary = LightAquaSecondary,
    onSecondary = DeepNavyOnPrimary,
    secondaryContainer = DarkOceanSurfaceVariant,
    onSecondaryContainer = IceText,
    tertiary = AquaCyan,
    onTertiary = DeepNavyOnPrimary,
    background = DarkOceanBg,
    onBackground = IceText,
    surface = DarkOceanSurface,
    onSurface = IceText,
    surfaceVariant = DarkOceanSurfaceVariant,
    onSurfaceVariant = MutedIceText,
    outline = DarkPrimaryContainer,
)

@Composable
fun HydroDropTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
