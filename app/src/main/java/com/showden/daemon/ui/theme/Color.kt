package com.showden.daemon.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class DaemonPalette(
    val id: String,
    val name: String,
    val isLight: Boolean,
    val bg: Color,
    val surface: Color,
    val hairline: Color,
    val ink: Color,
    val dim: Color
)

enum class DaemonThemeId(val id: String, val label: String) {
    DARK("dark", "dark"),
    LIGHT("light", "light"),
    SYSTEM("system", "follow system");

    companion object {
        fun fromId(id: String): DaemonThemeId = when (id.lowercase()) {
            "light", "paper" -> LIGHT
            "system", "auto" -> SYSTEM
            else -> DARK
        }
    }
}

val DarkMonoPalette = DaemonPalette(
    id = "dark",
    name = "dark",
    isLight = false,
    bg = Color(0xFF000000),
    surface = Color(0xFF0C0C0C),
    hairline = Color(0xFF262626),
    ink = Color(0xFFF5F5F5),
    dim = Color(0xFF8C8C8C)
)

val LightMonoPalette = DaemonPalette(
    id = "light",
    name = "light",
    isLight = true,
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFF6F6F6),
    hairline = Color(0xFFE2E2E2),
    ink = Color(0xFF0A0A0A),
    dim = Color(0xFF6B6B6B)
)

fun paletteForTheme(themeId: DaemonThemeId, systemIsDark: Boolean): DaemonPalette =
    when (themeId) {
        DaemonThemeId.DARK -> DarkMonoPalette
        DaemonThemeId.LIGHT -> LightMonoPalette
        DaemonThemeId.SYSTEM -> if (systemIsDark) DarkMonoPalette else LightMonoPalette
    }
