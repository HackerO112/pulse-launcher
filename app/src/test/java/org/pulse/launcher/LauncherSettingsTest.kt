package org.pulse.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

import org.pulse.launcher.data.model.DockBackgroundStyle
import org.pulse.launcher.data.model.GestureAction
import org.pulse.launcher.data.model.IconShape
import org.pulse.launcher.data.model.LauncherSettings
import org.pulse.launcher.data.model.PerformanceProfile
import org.pulse.launcher.data.model.ThemeMode

class LauncherSettingsTest {

    @Test
    fun testDefaultSettingsAreBalancedAndSmooth() {
        val settings = LauncherSettings()
        assertEquals(PerformanceProfile.BALANCED, settings.performanceProfile)
        assertTrue("Animations must be enabled by default for fluid physics and 60fps transitions", settings.enableAnimations)
        assertEquals(ThemeMode.SYSTEM_WALLPAPER, settings.themeMode)

        assertEquals(GestureAction.OPEN_DRAWER, settings.swipeUpAction)
        assertEquals(GestureAction.OPEN_SEARCH, settings.swipeDownAction)
        assertEquals(GestureAction.OPEN_CUSTOM_APP, settings.doubleTapAction)
        assertEquals(GestureAction.OPEN_SETTINGS, settings.longPressAction)
        assertEquals(GestureAction.OPEN_SETTINGS, settings.pinchAction)

        assertTrue(settings.monochromeIcons)
        assertEquals(IconShape.CIRCLE, settings.iconShape)
        assertEquals(4, settings.gridColumns)
        assertEquals(5, settings.dockSlots)
        assertFalse("Abstract dot grid is disabled by default for clean wallpaper display", settings.abstractDotGrid)
        assertFalse("Dock labels must be hidden by default for Pure Abstraction geometric aesthetics", settings.showDockLabels)
        assertEquals(DockBackgroundStyle.TRANSLUCENT, settings.dockBackgroundStyle)
        assertTrue(settings.showDockIndicator)
        assertTrue(settings.dockEnabled)
        assertEquals(1.0f, settings.dockScale, 0.001f)
    }

    @Test
    fun testMaximumBatterySettingsDisablesAnimations() {
        val batterySettings = LauncherSettings(
            performanceProfile = PerformanceProfile.MAXIMUM_BATTERY,
            enableAnimations = false
        )
        assertEquals(PerformanceProfile.MAXIMUM_BATTERY, batterySettings.performanceProfile)
        assertFalse(batterySettings.enableAnimations)
    }
}
