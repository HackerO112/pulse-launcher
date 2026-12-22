package org.pulse.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pulse.launcher.data.model.ThemeMode
import org.pulse.launcher.ui.theme.PulseBreakpoint
import org.pulse.launcher.ui.theme.PulseResponsiveMetrics
import org.pulse.launcher.ui.theme.PulseTokens
import org.pulse.launcher.ui.theme.getPulseColors

class DesignTokensTest {

    @Test
    fun testStrictSpacingScaleTokens() {
        assertEquals(listOf(4, 8, 12, 16, 24, 32), PulseTokens.Space.allowedDp)
        assertEquals(4f, PulseTokens.Space.xxs.value, 0.01f)
        assertEquals(8f, PulseTokens.Space.xs.value, 0.01f)
        assertEquals(12f, PulseTokens.Space.sm.value, 0.01f)
        assertEquals(16f, PulseTokens.Space.md.value, 0.01f)
        assertEquals(24f, PulseTokens.Space.lg.value, 0.01f)
        assertEquals(32f, PulseTokens.Space.xl.value, 0.01f)
    }

    @Test
    fun testFixedTypeScaleAndRadiusAndTapTarget() {
        assertEquals(listOf(13, 14, 20, 28), PulseTokens.Type.allowedSp)
        assertEquals(13f, PulseTokens.Type.caption.value, 0.01f)
        assertEquals(14f, PulseTokens.Type.body.value, 0.01f)
        assertEquals(20f, PulseTokens.Type.title.value, 0.01f)
        assertEquals(28f, PulseTokens.Type.display.value, 0.01f)
        assertEquals(12f, PulseTokens.Radius.card.value, 0.01f)
        assertEquals(44f, PulseTokens.TapTarget.min.value, 0.01f)
    }

    @Test
    fun testWcagContrastMeetsAAAcrossAllThemes() {
        ThemeMode.entries.forEach { mode ->
            val palette = getPulseColors(mode)
            listOf(palette.overlayBackground, palette.surface, palette.elevated).forEach { surface ->
                val primaryContrast = PulseTokens.contrastRatio(palette.textPrimary, surface)
                val secondaryContrast = PulseTokens.contrastRatio(palette.textSecondary, surface)
                assertTrue("Primary contrast in $mode failed AA: $primaryContrast", primaryContrast >= 7.0)
                assertTrue("Secondary contrast in $mode failed AA: $secondaryContrast", secondaryContrast >= 4.5)
            }
        }
    }

    @Test
    fun testResponsiveBreakpoints() {
        val compact = PulseResponsiveMetrics.fromWidth(androidx.compose.ui.unit.Dp(320f))
        assertEquals(PulseBreakpoint.COMPACT, compact.breakpoint)
        assertEquals(0, compact.adaptiveExtraColumns)

        val medium = PulseResponsiveMetrics.fromWidth(androidx.compose.ui.unit.Dp(390f))
        assertEquals(PulseBreakpoint.MEDIUM, medium.breakpoint)
        assertEquals(16f, medium.horizontalPadding.value, 0.01f)

        val expanded = PulseResponsiveMetrics.fromWidth(androidx.compose.ui.unit.Dp(720f))
        assertEquals(PulseBreakpoint.EXPANDED, expanded.breakpoint)
        assertEquals(1, expanded.adaptiveExtraColumns)
        assertEquals(640f, expanded.contentMaxWidth.value, 0.01f)
    }
}
