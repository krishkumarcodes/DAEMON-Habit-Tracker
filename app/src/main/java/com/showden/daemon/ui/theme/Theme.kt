package com.showden.daemon.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalDaemonPalette = staticCompositionLocalOf { DarkMonoPalette }

val DaemonShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

object DaemonTheme {
    val palette: DaemonPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalDaemonPalette.current
}

@Composable
fun DaemonTheme(
    themeId: DaemonThemeId = DaemonThemeId.DARK,
    fontSizeStep: FontSizeStep = FontSizeStep.STANDARD,
    content: @Composable () -> Unit
) {
    val systemIsDark = isSystemInDarkTheme()
    val palette = paletteForTheme(themeId, systemIsDark)
    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.ink,
            onPrimary = palette.bg,
            primaryContainer = palette.surface,
            onPrimaryContainer = palette.ink,
            secondary = palette.ink,
            onSecondary = palette.bg,
            tertiary = palette.dim,
            onTertiary = palette.bg,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surface,
            onSurfaceVariant = palette.dim,
            outline = palette.hairline,
            outlineVariant = palette.hairline,
            error = palette.ink,
            onError = palette.bg
        )
    } else {
        darkColorScheme(
            primary = palette.ink,
            onPrimary = palette.bg,
            primaryContainer = palette.surface,
            onPrimaryContainer = palette.ink,
            secondary = palette.ink,
            onSecondary = palette.bg,
            tertiary = palette.dim,
            onTertiary = palette.bg,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surface,
            onSurfaceVariant = palette.dim,
            outline = palette.hairline,
            outlineVariant = palette.hairline,
            error = palette.ink,
            onError = palette.bg
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = palette.isLight
                isAppearanceLightNavigationBars = palette.isLight
            }
        }
    }

    CompositionLocalProvider(LocalDaemonPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildDaemonTypography(fontSizeStep),
            shapes = DaemonShapes,
            content = content
        )
    }
}
