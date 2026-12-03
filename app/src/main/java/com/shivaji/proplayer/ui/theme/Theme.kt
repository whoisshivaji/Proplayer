package com.shivaji.proplayer.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeMode {
    PISTA_DARK, PISTA_LIGHT, AMOLED_DARK, SYSTEM
}

private val PistaDarkScheme = darkColorScheme(
    primary = PistaPrimary,
    onPrimary = Color(0xFF092114),
    primaryContainer = Color(0xFF1E3B2B),
    onPrimaryContainer = PistaPrimary,
    secondary = PistaSoft,
    onSecondary = Color(0xFF10220A),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder
)

private val AmoledDarkScheme = PistaDarkScheme.copy(
    background = AmoledBg,
    surface = AmoledSurface,
    surfaceVariant = AmoledCard
)

private val PistaLightScheme = lightColorScheme(
    primary = PistaDarkAccent,
    onPrimary = Color.White,
    primaryContainer = LightCardElevated,
    onPrimaryContainer = LightTextPrimary,
    secondary = PistaVibrant,
    onSecondary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder
)

@Composable
fun ProPlayerTheme(
    themeMode: AppThemeMode = AppThemeMode.PISTA_DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.PISTA_DARK, AppThemeMode.AMOLED_DARK -> true
        AppThemeMode.PISTA_LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = when (themeMode) {
        AppThemeMode.PISTA_DARK -> PistaDarkScheme
        AppThemeMode.AMOLED_DARK -> AmoledDarkScheme
        AppThemeMode.PISTA_LIGHT -> PistaLightScheme
        AppThemeMode.SYSTEM -> if (systemDark) PistaDarkScheme else PistaLightScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
