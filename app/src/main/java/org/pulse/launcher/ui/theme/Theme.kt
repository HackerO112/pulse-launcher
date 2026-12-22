package org.pulse.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import org.pulse.launcher.data.model.LauncherSettings
import org.pulse.launcher.data.model.ThemeMode

val LocalPulseColors = staticCompositionLocalOf {
    getPulseColors(ThemeMode.AMOLED_BLACK)
}

val LocalPulseSettings = staticCompositionLocalOf {
    LauncherSettings()
}

private val PulseShapes = Shapes(
    small = RoundedCornerShape(PulseTokens.Radius.control),
    medium = RoundedCornerShape(PulseTokens.Radius.card),
    large = RoundedCornerShape(PulseTokens.Radius.sheetTop)
)

@Composable
fun PulseTheme(
    settings: LauncherSettings = LauncherSettings(),
    content: @Composable () -> Unit
) {
    val colors = remember(settings.themeMode) { getPulseColors(settings.themeMode) }

    val colorScheme = remember(colors) {
        darkColorScheme(
            primary = colors.textPrimary,
            onPrimary = colors.overlayBackground,
            secondary = colors.accent,
            onSecondary = colors.overlayBackground,
            background = colors.overlayBackground,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.elevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.divider,
            error = colors.error,
            onError = PulseTokens.ColorPalette.black
        )
    }

    CompositionLocalProvider(
        LocalPulseColors provides colors,
        LocalPulseSettings provides settings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = PulseShapes,
            typography = PulseTypography,
            content = content
        )
    }
}
