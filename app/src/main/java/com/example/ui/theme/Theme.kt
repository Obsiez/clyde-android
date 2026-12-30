package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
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
    // Neumorphic core tokens
    val neuCanvas: Color,
    val neuSurface: Color,
    val neuSurfaceAlt: Color,
    val neuInset: Color,
    val neuHighlight: Color,
    val neuShadow: Color,
    val neuRim: Color,
    val isDark: Boolean,
    val monoNumbers: Boolean,
    val displayFont: FontFamily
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
        mutedPill = LightNeuInset,
        border = LightNeuShadow.copy(alpha = 0.25f),
        inkTertiary = LightInkTertiary,
        neuCanvas = LightNeuCanvas,
        neuSurface = LightNeuSurface,
        neuSurfaceAlt = LightNeuSurfaceAlt,
        neuInset = LightNeuInset,
        neuHighlight = LightNeuHighlight,
        neuShadow = LightNeuShadow,
        neuRim = LightNeuRim,
        isDark = false,
        monoNumbers = false,
        displayFont = BricolageGrotesqueFamily
    )
}

private val ClydeShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun ClydeTheme(
    prefs: AppPreferences = AppPreferences(),
    content: @Composable () -> Unit
) {
    val palette = THEME_PALETTES.firstOrNull { it.key == prefs.paletteKey } ?: THEME_PALETTES.first()
    val intensity = prefs.themeIntensity.coerceIn(0.45f, 1.0f)
    val accent = lerp(if (prefs.darkMode) Color(0xFF9EA5B8) else Color(0xFF64748B), palette.accent, intensity)
    val accentDeep = lerp(accent, palette.accentDeep, 0.72f)

    val neuCanvas = if (prefs.darkMode) palette.darkBg else palette.lightBg
    val neuSurface = if (prefs.darkMode) palette.darkCard else lerp(palette.lightBg, Color.White, 0.22f)
    val neuSurfaceAlt = if (prefs.darkMode) lerp(palette.darkCard, Color.White, 0.038f) else lerp(palette.lightBg, Color.White, 0.40f)
    val neuInset = if (prefs.darkMode) lerp(palette.darkBg, Color.Black, 0.24f) else lerp(palette.lightBg, palette.lightShadow, 0.28f)
    // Soft plush dark-mode highlights with zero harsh white glow
    val neuHighlight = if (prefs.darkMode) lerp(palette.darkCard, Color.White, 0.045f).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.88f)
    val neuShadow = if (prefs.darkMode) Color.Black.copy(alpha = 0.46f) else palette.lightShadow.copy(alpha = 0.56f)
    val neuRim = if (prefs.darkMode) Color.White.copy(alpha = 0.032f) else Color.White.copy(alpha = 0.72f)

    val colorScheme = if (prefs.darkMode) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.20f),
            onPrimaryContainer = Color.White,
            secondary = EmeraldMain,
            onSecondary = Color.White,
            background = neuCanvas,
            onBackground = DarkInk,
            surface = neuSurface,
            onSurface = DarkInk,
            surfaceVariant = neuInset,
            onSurfaceVariant = DarkInkSecondary,
            outline = neuHighlight.copy(alpha = 0.55f),
            error = RoseMain,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = accentDeep,
            secondary = EmeraldMain,
            onSecondary = Color.White,
            background = neuCanvas,
            onBackground = LightInk,
            surface = neuSurface,
            onSurface = LightInk,
            surfaceVariant = neuInset,
            onSurfaceVariant = LightInkSecondary,
            outline = neuShadow.copy(alpha = 0.4f),
            error = RoseMain,
            onError = Color.White
        )
    }

    val extended = ClydeExtendedColors(
        accent = accent,
        accentDeep = accentDeep,
        accentSoft = accent.copy(alpha = if (prefs.darkMode) 0.20f else 0.13f),
        positive = EmeraldMain,
        positiveSoft = if (prefs.darkMode) EmeraldMain.copy(alpha = 0.18f) else EmeraldSoft,
        danger = RoseMain,
        dangerSoft = if (prefs.darkMode) RoseMain.copy(alpha = 0.18f) else RoseSoft,
        warning = AmberMain,
        warningSoft = if (prefs.darkMode) AmberMain.copy(alpha = 0.18f) else AmberSoft,
        mutedPill = neuInset,
        border = if (prefs.darkMode) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.6f),
        inkTertiary = if (prefs.darkMode) DarkInkTertiary else LightInkTertiary,
        neuCanvas = neuCanvas,
        neuSurface = neuSurface,
        neuSurfaceAlt = neuSurfaceAlt,
        neuInset = neuInset,
        neuHighlight = neuHighlight,
        neuShadow = neuShadow,
        neuRim = neuRim,
        isDark = prefs.darkMode,
        monoNumbers = false,
        displayFont = displayFontForPairing(prefs.fontPairing)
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

    CompositionLocalProvider(
        LocalClydeColors provides extended,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildClydeTypography(prefs.fontPairing),
            shapes = ClydeShapes,
            content = content
        )
    }
}
