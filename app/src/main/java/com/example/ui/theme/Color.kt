package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary Aave-inspired periwinkle / lavender palette
val PeriwinkleLight = Color(0xFFA79FFF)
val PeriwinkleMain = Color(0xFF8C82FF)
val PeriwinkleDeep = Color(0xFF7065F5)
val LavenderWash = Color(0xFFEFEDFF)
val LavenderSoft = Color(0xFFF4F3FF)

// Semantic Fintech Accents
val EmeraldMain = Color(0xFF10B981)
val EmeraldSoft = Color(0xFFE6F9F2)
val RoseMain = Color(0xFFEF4444)
val RoseSoft = Color(0xFFFEECEC)
val AmberMain = Color(0xFFF59E0B)
val AmberSoft = Color(0xFFFFF6E5)

// Airy Light Surfaces
val LightCanvas = Color(0xFFF7F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceMuted = Color(0xFFF1F2F8)
val LightBorder = Color(0xFFEAEBF3)
val LightInk = Color(0xFF0D0F14)
val LightInkSecondary = Color(0xFF6B7280)
val LightInkTertiary = Color(0xFF9CA3AF)

// Rich Dark Surfaces
val DarkCanvas = Color(0xFF0F111A)
val DarkSurface = Color(0xFF181B26)
val DarkSurfaceMuted = Color(0xFF222636)
val DarkBorder = Color(0xFF2A2F42)
val DarkInk = Color(0xFFF5F6FA)
val DarkInkSecondary = Color(0xFF9CA3B8)
val DarkInkTertiary = Color(0xFF6B738A)

data class PaletteSpec(
    val key: String,
    val label: String,
    val accent: Color,
    val accentDeep: Color,
    val darkBg: Color,
    val darkCard: Color
)

val THEME_PALETTES = listOf(
    PaletteSpec("monolith", "Monolith", Color(0xFF8C82FF), Color(0xFF6F64F4), Color(0xFF0F111A), Color(0xFF181B26)),
    PaletteSpec("obsidian", "Obsidian", Color(0xFF64748B), Color(0xFF475569), Color(0xFF0D0F12), Color(0xFF161920)),
    PaletteSpec("oled", "OLED", Color(0xFF9B92FF), Color(0xFF7B70FF), Color(0xFF000000), Color(0xFF101116)),
    PaletteSpec("espresso", "Espresso", Color(0xFFD97706), Color(0xFFB45309), Color(0xFF16120F), Color(0xFF221C17)),
    PaletteSpec("forest", "Forest", Color(0xFF10B981), Color(0xFF059669), Color(0xFF0C1512), Color(0xFF14211D)),
    PaletteSpec("midnight", "Midnight", Color(0xFF3B82F6), Color(0xFF2563EB), Color(0xFF0A101E), Color(0xFF121B30))
)
