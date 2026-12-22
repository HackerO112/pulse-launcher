package org.pulse.launcher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Strict, single-source Design Token registry for PULSE Launcher.
 *
 * Spacing Scale: 4, 8, 12, 16, 24, 32 dp ONLY
 * Radius Scale:  12 dp primary container/control radius (24 dp bottom sheet top corners)
 * Type Scale:    13, 14, 20, 28 sp ONLY
 * Touch Target:  Minimum 44 x 44 dp for all interactive controls
 */
object PulseTokens {

    object Space {
        val xxs: Dp = 4.dp
        val xs: Dp = 8.dp
        val sm: Dp = 12.dp
        val md: Dp = 16.dp
        val lg: Dp = 24.dp
        val xl: Dp = 32.dp

        val allowedDp: List<Int> = listOf(4, 8, 12, 16, 24, 32)
    }

    object Radius {
        val card: Dp = 12.dp
        val control: Dp = 12.dp
        val chip: Dp = 12.dp
        val button: Dp = 12.dp
        val sheetTop: Dp = 24.dp
    }

    object Type {
        val caption: TextUnit = 13.sp
        val body: TextUnit = 14.sp
        val title: TextUnit = 20.sp
        val display: TextUnit = 28.sp

        val titleWeight: FontWeight = FontWeight.Medium // 500

        val allowedSp: List<Int> = listOf(13, 14, 20, 28)
    }

    object TapTarget {
        val min: Dp = 44.dp
        val minWidth: Dp = 44.dp
        val minHeight: Dp = 44.dp
    }

    object ColorPalette {
        val black = Color(0xFF000000)
        val gray950 = Color(0xFF0A0A0C)
        val gray900 = Color(0xFF121216)
        val gray850 = Color(0xFF1A1A20)
        val gray700 = Color(0xFF34343E)
        // Accessible Gray 600 tuned for >= 4.5:1 WCAG AA contrast on dark AMOLED & surface cards
        val gray600 = Color(0xFF94949E)
        val gray400 = Color(0xFFC4C4CC)
        val white = Color(0xFFFFFFFF)

        val disabledSurface = Color(0xFF141418)
        val disabledContent = Color(0xFF6B6B74)
        val success = Color(0xFF4ADE80)
        val error = Color(0xFFF87171)
        val errorContainer = Color(0xFF2D1216)
    }

    /**
     * Computes relative luminance and WCAG 2.1 contrast ratio between two sRGB Colors.
     */
    fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble().coerceIn(0.0, 1.0)
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}

enum class PulseBreakpoint {
    COMPACT,  // < 360 dp
    MEDIUM,   // 360 .. 599 dp (Redmi A3x, most phones)
    EXPANDED  // >= 600 dp (tablets / landscape foldables)
}

data class PulseResponsiveMetrics(
    val breakpoint: PulseBreakpoint,
    val horizontalPadding: Dp,
    val contentMaxWidth: Dp,
    val adaptiveExtraColumns: Int
) {
    companion object {
        fun fromWidth(availableWidth: Dp): PulseResponsiveMetrics {
            return when {
                availableWidth < 360.dp -> PulseResponsiveMetrics(
                    breakpoint = PulseBreakpoint.COMPACT,
                    horizontalPadding = PulseTokens.Space.sm,
                    contentMaxWidth = availableWidth,
                    adaptiveExtraColumns = 0
                )
                availableWidth < 600.dp -> PulseResponsiveMetrics(
                    breakpoint = PulseBreakpoint.MEDIUM,
                    horizontalPadding = PulseTokens.Space.md,
                    contentMaxWidth = availableWidth,
                    adaptiveExtraColumns = 0
                )
                else -> PulseResponsiveMetrics(
                    breakpoint = PulseBreakpoint.EXPANDED,
                    horizontalPadding = PulseTokens.Space.lg,
                    contentMaxWidth = 640.dp,
                    adaptiveExtraColumns = 1
                )
            }
        }
    }
}
