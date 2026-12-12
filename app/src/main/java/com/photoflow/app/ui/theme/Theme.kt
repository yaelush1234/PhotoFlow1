package com.photoflow.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = PastelPurple,
    onPrimary = InkDark,
    secondary = PastelPink,
    onSecondary = InkDark,
    tertiary = PastelMint,
    onTertiary = InkDark,
    primaryContainer = PastelSky,
    onPrimaryContainer = InkDark,
    background = Cream,
    onBackground = InkDark,
    surface = Color.White,
    onSurface = InkDark
)

@Composable
fun PhotoFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
