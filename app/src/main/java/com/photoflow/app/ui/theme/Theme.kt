package com.photoflow.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.photoflow.app.feature.settings.data.AppSettings
import com.photoflow.app.feature.settings.data.ThemeMode

val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

@Composable
fun AppSettings.isDark(): Boolean = when (themeMode) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

@Composable
fun PhotoFlowTheme(settings: AppSettings = AppSettings(), content: @Composable () -> Unit) {
    val p = settings.palette
    val colorScheme = if (settings.isDark()) {
        darkColorScheme(
            primary = p.primary,
            onPrimary = InkDark,
            secondary = p.secondary,
            onSecondary = InkDark,
            tertiary = p.tertiary,
            onTertiary = InkDark,
            primaryContainer = Color(0xFF3B3350),
            onPrimaryContainer = Color(0xFFF3EEF9),
            background = Color(0xFF1E1A26),
            onBackground = Color(0xFFF3EEF9),
            surface = Color(0xFF2A2535),
            onSurface = Color(0xFFF3EEF9)
        )
    } else {
        lightColorScheme(
            primary = p.primary,
            onPrimary = InkDark,
            secondary = p.secondary,
            onSecondary = InkDark,
            tertiary = p.tertiary,
            onTertiary = InkDark,
            primaryContainer = p.container,
            onPrimaryContainer = InkDark,
            background = p.lightBackground,
            onBackground = InkDark,
            surface = Color.White,
            onSurface = InkDark
        )
    }
    CompositionLocalProvider(LocalAppSettings provides settings) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
