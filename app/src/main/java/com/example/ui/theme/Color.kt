package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Luminous accent palette (Periwinkle / Indigo-Violet inspired by Fitness & Aave references)
val PeriwinkleLight = Color(0xFFA29BFF)
val PeriwinkleMain = Color(0xFF7B70FF)
val PeriwinkleDeep = Color(0xFF5D50EE)
val LavenderWash = Color(0xFFE7E5FF)
val LavenderSoft = Color(0xFFEFEEFF)

// Semantic Fintech Accents
val EmeraldMain = Color(0xFF00C88F)
val EmeraldDeep = Color(0xFF059E72)
val EmeraldSoft = Color(0xFFD9F7EE)
val RoseMain = Color(0xFFF0556A)
val RoseSoft = Color(0xFFFDE4E8)
val AmberMain = Color(0xFFF5A023)
val AmberSoft = Color(0xFFFFF1D9)
val CyanGlow = Color(0xFF28B5F4)
val PinkGlow = Color(0xFFF462B8)

// Light Neumorphic Base (Cool Ice-Mist canvas so BOTH pure white top-left highlight & slate shadow read clearly)
val LightNeuCanvas = Color(0xFFE6ECF3)
val LightNeuSurface = Color(0xFFE8EEF5)
val LightNeuSurfaceAlt = Color(0xFFEDF2F8)
val LightNeuInset = Color(0xFFDCE4EE)
val LightNeuHighlight = Color(0xFFFFFFFF)
val LightNeuShadow = Color(0xFFBECADA)
val LightNeuRim = Color(0xFFF8FBFF)
val LightInk = Color(0xFF1A2232)
val LightInkSecondary = Color(0xFF607089)
val LightInkTertiary = Color(0xFF8C9BB0)

// Dark Neumorphic Base (Sculpted Matte Obsidian-Slate inspired by Sports & Cybertruck references)
val DarkNeuCanvas = Color(0xFF1D2028)
val DarkNeuSurface = Color(0xFF21252E)
val DarkNeuSurfaceAlt = Color(0xFF262B36)
val DarkNeuInset = Color(0xFF161920)
val DarkNeuHighlight = Color(0xFF2E3442)
val DarkNeuShadow = Color(0xFF0D0F14)
val DarkNeuRim = Color(0xFF343B4A)
val DarkInk = Color(0xFFF2F5FA)
val DarkInkSecondary = Color(0xFF96A1B5)
val DarkInkTertiary = Color(0xFF636D82)

// Legacy aliases kept for any references
val LightCanvas = LightNeuCanvas
val LightSurface = LightNeuSurface
val LightSurfaceMuted = LightNeuInset
val LightBorder = LightNeuShadow.copy(alpha = 0.35f)
val DarkCanvas = DarkNeuCanvas
val DarkSurface = DarkNeuSurface
val DarkSurfaceMuted = DarkNeuInset
val DarkBorder = DarkNeuHighlight.copy(alpha = 0.45f)

data class PaletteSpec(
    val key: String,
    val label: String,
    val accent: Color,
    val accentDeep: Color,
    val darkBg: Color,
    val darkCard: Color,
    val lightBg: Color,
    val lightShadow: Color
)

val THEME_PALETTES = listOf(
    PaletteSpec(
        key = "monolith",
        label = "Glacier",
        accent = Color(0xFF7B70FF),
        accentDeep = Color(0xFF5D50EE),
        darkBg = Color(0xFF1D2028),
        darkCard = Color(0xFF21252E),
        lightBg = Color(0xFFE6ECF3),
        lightShadow = Color(0xFFBECADA)
    ),
    PaletteSpec(
        key = "emerald",
        label = "Mint",
        accent = Color(0xFF00C88F),
        accentDeep = Color(0xFF059E72),
        darkBg = Color(0xFF161C1B),
        darkCard = Color(0xFF1B2322),
        lightBg = Color(0xFFE5EFEC),
        lightShadow = Color(0xFFBAD0C9)
    ),
    PaletteSpec(
        key = "midnight",
        label = "Electric",
        accent = Color(0xFF1E90FF),
        accentDeep = Color(0xFF0066DD),
        darkBg = Color(0xFF1A1E26),
        darkCard = Color(0xFF20252F),
        lightBg = Color(0xFFE4ECF6),
        lightShadow = Color(0xFFB9C8DC)
    ),
    PaletteSpec(
        key = "coral",
        label = "Pulse",
        accent = Color(0xFFFF5E6D),
        accentDeep = Color(0xFFE03E4E),
        darkBg = Color(0xFF201D21),
        darkCard = Color(0xFF272328),
        lightBg = Color(0xFFEFEAEF),
        lightShadow = Color(0xFFCFC2CF)
    ),
    PaletteSpec(
        key = "espresso",
        label = "Amber",
        accent = Color(0xFFF59E0B),
        accentDeep = Color(0xFFD97706),
        darkBg = Color(0xFF1E1B18),
        darkCard = Color(0xFF25211D),
        lightBg = Color(0xFFEDEBE6),
        lightShadow = Color(0xFFCBC6BC)
    ),
    PaletteSpec(
        key = "obsidian",
        label = "Slate",
        accent = Color(0xFF6B7B93),
        accentDeep = Color(0xFF475569),
        darkBg = Color(0xFF191B20),
        darkCard = Color(0xFF1F2228),
        lightBg = Color(0xFFE7EAEE),
        lightShadow = Color(0xFFC2C8D0)
    )
)
