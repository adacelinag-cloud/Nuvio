package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val NuvioLightColorScheme = lightColorScheme(
    primary = NuvioBlack,
    onPrimary = NuvioWhite,
    primaryContainer = NuvioSurfaceMuted,
    onPrimaryContainer = NuvioTextPrimary,
    secondary = NuvioInk,
    onSecondary = NuvioWhite,
    secondaryContainer = NuvioSurfaceSoft,
    onSecondaryContainer = NuvioTextPrimary,
    background = NuvioWhite,
    onBackground = NuvioTextPrimary,
    surface = NuvioWhite,
    onSurface = NuvioTextPrimary,
    surfaceVariant = NuvioSurfaceSoft,
    onSurfaceVariant = NuvioTextSecondary,
    surfaceContainerLowest = NuvioWhite,
    surfaceContainerLow = NuvioSurfaceElevated,
    surfaceContainer = NuvioSurfaceSoft,
    surfaceContainerHigh = NuvioSurfaceMuted,
    surfaceContainerHighest = NuvioOutline,
    outline = NuvioOutlineStrong,
    outlineVariant = NuvioOutline,
    error = NuvioDanger,
    onError = NuvioWhite,
    errorContainer = NuvioDangerContainer,
    onErrorContainer = NuvioDanger
)

private val NuvioDarkColorScheme = darkColorScheme(
    primary = NuvioWhite,
    onPrimary = NuvioBlack,
    primaryContainer = NuvioDarkSurfaceHigh,
    onPrimaryContainer = NuvioDarkTextPrimary,
    secondary = NuvioDarkTextPrimary,
    onSecondary = NuvioBlack,
    secondaryContainer = NuvioDarkSurface,
    onSecondaryContainer = NuvioDarkTextPrimary,
    background = NuvioDarkBg,
    onBackground = NuvioDarkTextPrimary,
    surface = NuvioDarkBg,
    onSurface = NuvioDarkTextPrimary,
    surfaceVariant = NuvioDarkSurface,
    onSurfaceVariant = NuvioDarkTextSecondary,
    surfaceContainerLowest = NuvioDarkBg,
    surfaceContainerLow = NuvioDarkSurface,
    surfaceContainer = NuvioDarkSurface,
    surfaceContainerHigh = NuvioDarkSurfaceHigh,
    surfaceContainerHighest = NuvioDarkOutline,
    outline = NuvioDarkOutline,
    outlineVariant = NuvioDarkOutline,
    error = NuvioDanger,
    onError = NuvioWhite,
    errorContainer = NuvioDarkSurfaceHigh,
    onErrorContainer = NuvioDanger
)

val NuvioShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NuvioTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NuvioDarkColorScheme else NuvioLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NuvioTypography,
        shapes = NuvioShapes,
        content = content
    )
}
