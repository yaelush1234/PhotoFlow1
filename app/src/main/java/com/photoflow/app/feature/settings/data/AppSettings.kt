package com.photoflow.app.feature.settings.data

import androidx.compose.ui.graphics.Color
import com.photoflow.app.ui.theme.Cream
import com.photoflow.app.ui.theme.PastelMint
import com.photoflow.app.ui.theme.PastelPink
import com.photoflow.app.ui.theme.PastelPurple
import com.photoflow.app.ui.theme.PastelSky

enum class ThemeMode { System, Light, Dark }

enum class GridSize(val minCellDp: Int) {
    Small(80), Medium(110), Large(160)
}

enum class AppPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val container: Color,
    val lightBackground: Color
) {
    Classic(PastelPurple, PastelPink, PastelMint, PastelSky, Cream),
    Rose(Color(0xFFF4A6C4), PastelPurple, PastelSky, Color(0xFFFFD9E8), Color(0xFFFFF1F6)),
    Lavender(Color(0xFFB79CF0), PastelPink, PastelMint, Color(0xFFE5D9FB), Color(0xFFF7F2FF)),
    Ocean(Color(0xFF8CC8F5), PastelPurple, PastelMint, Color(0xFFD6ECFD), Color(0xFFF1F8FF)),
    Mint(Color(0xFF8FE3CF), PastelSky, PastelPink, Color(0xFFD3F7EF), Color(0xFFF0FFFA))
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val palette: AppPalette = AppPalette.Classic,
    val gridSize: GridSize = GridSize.Medium,
    val roundedCorners: Boolean = true
)
