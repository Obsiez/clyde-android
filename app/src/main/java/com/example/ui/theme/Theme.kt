package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.view.WindowCompat
import com.example.data.AppPreferences

data class ClydeExtendedColors(
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val positive: Color,
    val positiveSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val mutedPill: Color,
    val border: Color,
    val inkTertiary: Color,
    val isDark: Boolean,
    val monoNumbers: Boolean
)

val LocalClydeColors = staticCompositionLocalOf {
    ClydeExtendedColors(
        accent = PeriwinkleMain,
        accentDeep = PeriwinkleDeep,
        accentSoft = LavenderWash,
        positive = EmeraldMain,
        positiveSoft = EmeraldSoft,
        danger = RoseMain,
        dangerSoft = RoseSoft,
        warning = AmberMain,
        warningSoft = AmberSoft,
        mutedPill = LightSurfaceMuted,
        border = LightBorder,
        inkTertiary = LightInkTertiary,
        isDark = false,
        monoNumbers = false
    )
}

private val ClydeShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ClydeTheme(
    prefs: AppPreferences = AppPreferences(),
    content: @Composable () -> Unit
) {
    val palette = THEME_PALETTES.firstOrNull { it.key == prefs.paletteKey } ?: THEME_PALETTES.first()
    val intensity = prefs.themeIntensity.coerceIn(0.4f, 1.0f)
    val accent = lerp(if (prefs.darkMode) Color(0xFF9EA5B8) else Color(0xFF6B7280), palette.accent, intensity)
    val accentDeep = lerp(accent, palette.accentDeep, 0.7f)

    val colorScheme = if (prefs.darkMode) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = Color.White,
            secondary = EmeraldMain,
            onSecondary = Color.White,
            background = palette.darkBg,
            onBackground = DarkInk,
            surface = palette.darkCard,
            onSurface = DarkInk,
            surfaceVariant = DarkSurfaceMuted,
            onSurfaceVariant = DarkInkSecondary,
            outline = DarkBorder,
            error = RoseMain,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.12f),
            onPrimaryContainer = accentDeep,
            secondary = EmeraldMain,
            onSecondary = Color.White,
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = LightSurfaceMuted,
            onSurfaceVariant = LightInkSecondary,
            outline = LightBorder,
            error = RoseMain,
            onError = Color.White
        )
    }

    val extended = ClydeExtendedColors(
        accent = accent,
        accentDeep = accentDeep,
        accentSoft = if (prefs.darkMode) accent.copy(alpha = 0.16f) else accent.copy(alpha = 0.12f),
        positive = EmeraldMain,
        positiveSoft = if (prefs.darkMode) EmeraldMain.copy(alpha = 0.16f) else EmeraldSoft,
        danger = RoseMain,
        dangerSoft = if (prefs.darkMode) RoseMain.copy(alpha = 0.16f) else RoseSoft,
        warning = AmberMain,
        warningSoft = if (prefs.darkMode) AmberMain.copy(alpha = 0.16f) else AmberSoft,
        mutedPill = if (prefs.darkMode) DarkSurfaceMuted else LightSurfaceMuted,
        border = if (prefs.darkMode) DarkBorder else LightBorder,
        inkTertiary = if (prefs.darkMode) DarkInkTertiary else LightInkTertiary,
        isDark = prefs.darkMode,
        monoNumbers = prefs.monoNumbers
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !prefs.darkMode
                    isAppearanceLightNavigationBars = !prefs.darkMode
                }
            }
        }
    }

    CompositionLocalProvider(LocalClydeColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildClydeTypography(prefs.fontPairing),
            shapes = ClydeShapes,
            content = content
        )
    }
}
