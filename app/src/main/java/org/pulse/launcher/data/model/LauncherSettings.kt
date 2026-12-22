package org.pulse.launcher.data.model

import androidx.compose.runtime.Immutable


enum class PerformanceProfile(val label: String, val description: String) {
    MAXIMUM_BATTERY("Max Battery Saving", "Animations disabled, 0 background wakes, instant launch"),
    BALANCED("Balanced Visuals", "Subtle transitions, dot pulse effects, optimized refreshes"),
    CUSTOM("Custom", "User defined animation and refresh rates")
}

enum class GestureAction(val label: String) {
    NONE("None"),
    OPEN_DRAWER("Open App Drawer"),
    OPEN_SEARCH("Open Search"),
    LOCK_SCREEN("Lock Screen"),
    OPEN_SETTINGS("Settings & Wallpaper"),
    OPEN_CUSTOM_APP("Open Custom App"),
    SET_WALLPAPER("Set Wallpaper"),
    HOME_OVERVIEW("Home Overview")
}

enum class ThemeMode(val label: String) {
    SYSTEM_WALLPAPER("System Wallpaper"),
    AMOLED_BLACK("AMOLED Pure Black"),
    WARM_MONOCHROME("Warm Monochrome"),
    COOL_MONOCHROME("Cool Slate Monochrome")
}

enum class IconShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded Square"),
    TEARDROP("Teardrop"),
    HEXAGON("Hexagon"),
    OCTAGON("Octagon"),
    DIAMOND("Diamond"),
    FREEFORM("System Freeform")
}

enum class DockBackgroundStyle(val label: String) {
    TRANSLUCENT("Translucent Glass"),
    TRANSPARENT("Transparent Floating"),
    SOLID("Solid Dark"),
    OUTLINE("Minimalist Outline")
}

@Immutable
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM_WALLPAPER,
    val performanceProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val enableAnimations: Boolean = true,
    val monochromeIcons: Boolean = true,
    val iconShape: IconShape = IconShape.CIRCLE,
    val gridColumns: Int = 4,
    val dockSlots: Int = 5,
    val showDockLabels: Boolean = false,
    val dockBackgroundStyle: DockBackgroundStyle = DockBackgroundStyle.TRANSLUCENT,
    val showDockIndicator: Boolean = true,
    val dockEnabled: Boolean = true,
    val dockScale: Float = 1.0f,
    val iconScale: Float = 1.0f,
    val swipeUpAction: GestureAction = GestureAction.OPEN_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.OPEN_SEARCH,
    val doubleTapAction: GestureAction = GestureAction.OPEN_CUSTOM_APP,
    val doubleTapAppPackage: String = "",
    val doubleTapAppName: String = "",
    val longPressAction: GestureAction = GestureAction.OPEN_SETTINGS,
    val pinchAction: GestureAction = GestureAction.OPEN_SETTINGS,
    val autoFocusSearch: Boolean = false,
    val selectedIconPack: String = "pulse.monochrome",
    val abstractDotGrid: Boolean = false,
    val solidBlackBackdrop: Boolean = false
)
