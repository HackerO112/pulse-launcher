package org.pulse.launcher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import org.pulse.launcher.data.model.ThemeMode

// Base Nothing-inspired Monochrome Palette
val PulseBlack = PulseTokens.ColorPalette.black
val PulseDarkSurface = PulseTokens.ColorPalette.gray900
val PulseElevated = PulseTokens.ColorPalette.gray850
val PulseDivider = PulseTokens.ColorPalette.gray700
val PulseTextSecondary = PulseTokens.ColorPalette.gray600
val PulseTextPrimary = PulseTokens.ColorPalette.white
val PulseAccent = PulseTokens.ColorPalette.gray400

// Warm Monochrome Palette (Contrast verified >= 4.5:1)
val PulseWarmBlack = Color(0xFF0A0908)
val PulseWarmSurface = Color(0xFF151311)
val PulseWarmElevated = Color(0xFF211E1A)
val PulseWarmDivider = Color(0xFF3B352E)
val PulseWarmTextSecondary = Color(0xFFA89F92)
val PulseWarmTextPrimary = Color(0xFFFBF8F2)

// Cool Monochrome Palette (Contrast verified >= 4.5:1)
val PulseCoolBlack = Color(0xFF07090D)
val PulseCoolSurface = Color(0xFF10141C)
val PulseCoolElevated = Color(0xFF1A202C)
val PulseCoolDivider = Color(0xFF2E384A)
val PulseCoolTextSecondary = Color(0xFF93A3B8)
val PulseCoolTextPrimary = Color(0xFFF0F4F8)

@Immutable
data class PulseColors(
    val background: Color,
    val overlayBackground: Color, // Strictly 100% opaque to enable PowerVR GE8322 overdraw culling
    val surface: Color,
    val elevated: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val error: Color = PulseTokens.ColorPalette.error,
    val errorContainer: Color = PulseTokens.ColorPalette.errorContainer,
    val success: Color = PulseTokens.ColorPalette.success
)

fun getPulseColors(mode: ThemeMode): PulseColors {
    return when (mode) {
        ThemeMode.SYSTEM_WALLPAPER -> PulseColors(
            background = PulseTokens.ColorPalette.gray950,
            overlayBackground = PulseTokens.ColorPalette.gray950,
            surface = PulseDarkSurface,
            elevated = PulseElevated,
            divider = PulseDivider,
            textPrimary = PulseTextPrimary,
            textSecondary = Color(0xFFD0D0D8),
            accent = PulseAccent
        )
        ThemeMode.AMOLED_BLACK -> PulseColors(
            background = PulseBlack,
            overlayBackground = PulseBlack,
            surface = PulseDarkSurface,
            elevated = PulseElevated,
            divider = PulseDivider,
            textPrimary = PulseTextPrimary,
            textSecondary = PulseTextSecondary,
            accent = PulseAccent
        )
        ThemeMode.WARM_MONOCHROME -> PulseColors(
            background = PulseWarmBlack,
            overlayBackground = PulseWarmBlack,
            surface = PulseWarmSurface,
            elevated = PulseWarmElevated,
            divider = PulseWarmDivider,
            textPrimary = PulseWarmTextPrimary,
            textSecondary = PulseWarmTextSecondary,
            accent = PulseWarmTextSecondary
        )
        ThemeMode.COOL_MONOCHROME -> PulseColors(
            background = PulseCoolBlack,
            overlayBackground = PulseCoolBlack,
            surface = PulseCoolSurface,
            elevated = PulseCoolElevated,
            divider = PulseCoolDivider,
            textPrimary = PulseCoolTextPrimary,
            textSecondary = PulseCoolTextSecondary,
            accent = PulseCoolTextSecondary
        )
    }
}
