package com.nelocut.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val FallbackLightColorScheme = lightColorScheme(
    primary = NeloBlueLightPrimary,
    onPrimary = NeloBlueLightOnPrimary,
    primaryContainer = NeloBlueLightPrimaryContainer,
    onPrimaryContainer = NeloBlueLightOnPrimaryContainer,
    secondary = NeloSlateLightSecondary,
    onSecondary = NeloSlateLightOnSecondary,
    secondaryContainer = NeloSlateLightSecondaryContainer,
    onSecondaryContainer = NeloSlateLightOnSecondaryContainer,
    tertiary = NeloTealLightTertiary,
    onTertiary = NeloTealLightOnTertiary,
    tertiaryContainer = NeloTealLightTertiaryContainer,
    onTertiaryContainer = NeloTealLightOnTertiaryContainer,
    error = NeloErrorLight,
    onError = NeloOnErrorLight,
    errorContainer = NeloErrorContainerLight,
    onErrorContainer = NeloOnErrorContainerLight,
    background = NeloSurfaceLight,
    onBackground = NeloOnSurfaceLight,
    surface = NeloSurfaceLight,
    onSurface = NeloOnSurfaceLight,
    surfaceVariant = NeloSurfaceContainerHighLight,
    onSurfaceVariant = NeloOnSurfaceVariantLight,
    outline = NeloOutlineLight,
    outlineVariant = NeloOutlineVariantLight,
    surfaceContainerLowest = NeloSurfaceContainerLowestLight,
    surfaceContainerLow = NeloSurfaceContainerLowLight,
    surfaceContainer = NeloSurfaceContainerLight,
    surfaceContainerHigh = NeloSurfaceContainerHighLight,
    surfaceContainerHighest = NeloSurfaceContainerHighestLight
)

private val FallbackDarkColorScheme = darkColorScheme(
    primary = NeloBlueDarkPrimary,
    onPrimary = NeloBlueDarkOnPrimary,
    primaryContainer = NeloBlueDarkPrimaryContainer,
    onPrimaryContainer = NeloBlueDarkOnPrimaryContainer,
    secondary = NeloSlateDarkSecondary,
    onSecondary = NeloSlateDarkOnSecondary,
    secondaryContainer = NeloSlateDarkSecondaryContainer,
    onSecondaryContainer = NeloSlateDarkOnSecondaryContainer,
    tertiary = NeloTealDarkTertiary,
    onTertiary = NeloTealDarkOnTertiary,
    tertiaryContainer = NeloTealDarkTertiaryContainer,
    onTertiaryContainer = NeloTealDarkOnTertiaryContainer,
    error = NeloErrorDark,
    onError = NeloOnErrorDark,
    errorContainer = NeloErrorContainerDark,
    onErrorContainer = NeloOnErrorContainerDark,
    background = NeloSurfaceDark,
    onBackground = NeloOnSurfaceDark,
    surface = NeloSurfaceDark,
    onSurface = NeloOnSurfaceDark,
    surfaceVariant = NeloSurfaceContainerHighDark,
    onSurfaceVariant = NeloOnSurfaceVariantDark,
    outline = NeloOutlineDark,
    outlineVariant = NeloOutlineVariantDark,
    surfaceContainerLowest = NeloSurfaceContainerLowestDark,
    surfaceContainerLow = NeloSurfaceContainerLowDark,
    surfaceContainer = NeloSurfaceContainerDark,
    surfaceContainerHigh = NeloSurfaceContainerHighDark,
    surfaceContainerHighest = NeloSurfaceContainerHighestDark
)

@Composable
fun NeloCutTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NeloTypography,
        shapes = NeloShapes,
        content = content
    )
}
