package org.pulse.launcher.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

import org.pulse.launcher.data.model.DockBackgroundStyle
import org.pulse.launcher.data.model.GestureAction
import org.pulse.launcher.data.model.IconShape
import org.pulse.launcher.data.model.LauncherSettings
import org.pulse.launcher.data.model.PerformanceProfile
import org.pulse.launcher.data.model.ThemeMode
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pulse_settings")

class PulsePreferencesRepository(private val context: Context) {

    private object PreferencesKeys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PERFORMANCE_PROFILE = stringPreferencesKey("performance_profile")
        val ENABLE_ANIMATIONS = booleanPreferencesKey("enable_animations")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val DOCK_SLOTS = intPreferencesKey("dock_slots")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val DOUBLE_TAP_APP_PACKAGE = stringPreferencesKey("double_tap_app_package")
        val DOUBLE_TAP_APP_NAME = stringPreferencesKey("double_tap_app_name")
        val LONG_PRESS_ACTION = stringPreferencesKey("long_press_action")
        val PINCH_ACTION = stringPreferencesKey("pinch_action")
        val AUTO_FOCUS_SEARCH = booleanPreferencesKey("auto_focus_search")
        val SELECTED_ICON_PACK = stringPreferencesKey("selected_icon_pack")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ABSTRACT_DOT_GRID = booleanPreferencesKey("abstract_dot_grid")
        val SOLID_BLACK_BACKDROP = booleanPreferencesKey("solid_black_backdrop")
        val SHOW_DOCK_LABELS = booleanPreferencesKey("show_dock_labels")
        val DOCK_BACKGROUND_STYLE = stringPreferencesKey("dock_background_style")
        val SHOW_DOCK_INDICATOR = booleanPreferencesKey("show_dock_indicator")
        val DOCK_ENABLED = booleanPreferencesKey("dock_enabled")
        val DOCK_SCALE = floatPreferencesKey("dock_scale")
    }

    val settingsFlow: Flow<LauncherSettings> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val themeModeStr = preferences[PreferencesKeys.THEME_MODE] ?: ThemeMode.SYSTEM_WALLPAPER.name
            val themeMode = runCatching { ThemeMode.valueOf(themeModeStr) }.getOrDefault(ThemeMode.SYSTEM_WALLPAPER)

            val profileStr = preferences[PreferencesKeys.PERFORMANCE_PROFILE] ?: PerformanceProfile.BALANCED.name
            val profile = runCatching { PerformanceProfile.valueOf(profileStr) }.getOrDefault(PerformanceProfile.BALANCED)


            val swipeUpStr = preferences[PreferencesKeys.SWIPE_UP_ACTION] ?: GestureAction.OPEN_DRAWER.name
            val swipeUp = runCatching { GestureAction.valueOf(swipeUpStr) }.getOrDefault(GestureAction.OPEN_DRAWER)

            val swipeDownStr = preferences[PreferencesKeys.SWIPE_DOWN_ACTION] ?: GestureAction.OPEN_SEARCH.name
            val swipeDown = runCatching { GestureAction.valueOf(swipeDownStr) }.getOrDefault(GestureAction.OPEN_SEARCH)

            val doubleTapStr = preferences[PreferencesKeys.DOUBLE_TAP_ACTION] ?: GestureAction.OPEN_CUSTOM_APP.name
            val doubleTap = runCatching { GestureAction.valueOf(doubleTapStr) }.getOrDefault(GestureAction.OPEN_CUSTOM_APP)

            val doubleTapPackage = preferences[PreferencesKeys.DOUBLE_TAP_APP_PACKAGE] ?: ""
            val doubleTapName = preferences[PreferencesKeys.DOUBLE_TAP_APP_NAME] ?: ""

            val longPressStr = preferences[PreferencesKeys.LONG_PRESS_ACTION] ?: GestureAction.OPEN_SETTINGS.name
            val longPress = runCatching { GestureAction.valueOf(longPressStr) }.getOrDefault(GestureAction.OPEN_SETTINGS)

            val pinchStr = preferences[PreferencesKeys.PINCH_ACTION] ?: GestureAction.OPEN_SETTINGS.name
            val pinch = runCatching { GestureAction.valueOf(pinchStr) }.getOrDefault(GestureAction.OPEN_SETTINGS)

            // In Maximum Battery mode, animations are forced off
            val animationsEnabled = when (profile) {
                PerformanceProfile.MAXIMUM_BATTERY -> false
                PerformanceProfile.BALANCED -> true
                PerformanceProfile.CUSTOM -> preferences[PreferencesKeys.ENABLE_ANIMATIONS] ?: true
            }

            val iconShapeStr = preferences[PreferencesKeys.ICON_SHAPE] ?: IconShape.CIRCLE.name
            val iconShape = runCatching { IconShape.valueOf(iconShapeStr) }.getOrDefault(IconShape.CIRCLE)

            val dockBgStr = preferences[PreferencesKeys.DOCK_BACKGROUND_STYLE] ?: DockBackgroundStyle.TRANSLUCENT.name
            val dockBackgroundStyle = runCatching { DockBackgroundStyle.valueOf(dockBgStr) }.getOrDefault(DockBackgroundStyle.TRANSLUCENT)

            LauncherSettings(
                themeMode = themeMode,
                performanceProfile = profile,
                enableAnimations = animationsEnabled,
                monochromeIcons = preferences[PreferencesKeys.MONOCHROME_ICONS] ?: true,
                iconShape = iconShape,
                gridColumns = preferences[PreferencesKeys.GRID_COLUMNS] ?: 4,
                dockSlots = preferences[PreferencesKeys.DOCK_SLOTS] ?: 5,
                showDockLabels = preferences[PreferencesKeys.SHOW_DOCK_LABELS] ?: false,
                dockBackgroundStyle = dockBackgroundStyle,
                showDockIndicator = preferences[PreferencesKeys.SHOW_DOCK_INDICATOR] ?: true,
                dockEnabled = preferences[PreferencesKeys.DOCK_ENABLED] ?: true,
                dockScale = preferences[PreferencesKeys.DOCK_SCALE] ?: 1.0f,
                iconScale = preferences[PreferencesKeys.ICON_SCALE] ?: 1.0f,
                swipeUpAction = swipeUp,
                swipeDownAction = swipeDown,
                doubleTapAction = doubleTap,
                doubleTapAppPackage = doubleTapPackage,
                doubleTapAppName = doubleTapName,
                longPressAction = longPress,
                pinchAction = pinch,
                autoFocusSearch = preferences[PreferencesKeys.AUTO_FOCUS_SEARCH] ?: false,
                selectedIconPack = preferences[PreferencesKeys.SELECTED_ICON_PACK] ?: "pulse.monochrome",
                abstractDotGrid = preferences[PreferencesKeys.ABSTRACT_DOT_GRID] ?: false,
                solidBlackBackdrop = preferences[PreferencesKeys.SOLID_BLACK_BACKDROP] ?: false
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[PreferencesKeys.THEME_MODE] = mode.name }
    }

    suspend fun setSolidBlackBackdrop(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.SOLID_BLACK_BACKDROP] = enabled }
    }

    suspend fun setPerformanceProfile(profile: PerformanceProfile) {
        context.dataStore.edit {
            it[PreferencesKeys.PERFORMANCE_PROFILE] = profile.name
            if (profile == PerformanceProfile.MAXIMUM_BATTERY) {
                it[PreferencesKeys.ENABLE_ANIMATIONS] = false
            } else if (profile == PerformanceProfile.BALANCED) {
                it[PreferencesKeys.ENABLE_ANIMATIONS] = true
            }
        }
    }

    suspend fun setMonochromeIcons(monochrome: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.MONOCHROME_ICONS] = monochrome }
    }

    suspend fun setGridColumns(columns: Int) {
        context.dataStore.edit { it[PreferencesKeys.GRID_COLUMNS] = columns.coerceIn(3, 6) }
    }

    suspend fun setDockSlots(slots: Int) {
        context.dataStore.edit { it[PreferencesKeys.DOCK_SLOTS] = slots.coerceIn(3, 6) }
    }

    suspend fun setIconScale(scale: Float) {
        context.dataStore.edit { it[PreferencesKeys.ICON_SCALE] = scale.coerceIn(0.8f, 1.3f) }
    }


    suspend fun setSwipeUpAction(action: GestureAction) {
        context.dataStore.edit { it[PreferencesKeys.SWIPE_UP_ACTION] = action.name }
    }

    suspend fun setSwipeDownAction(action: GestureAction) {
        context.dataStore.edit { it[PreferencesKeys.SWIPE_DOWN_ACTION] = action.name }
    }

    suspend fun setDoubleTapAction(action: GestureAction) {
        context.dataStore.edit { it[PreferencesKeys.DOUBLE_TAP_ACTION] = action.name }
    }

    suspend fun setDoubleTapCustomApp(packageName: String, appName: String) {
        context.dataStore.edit {
            it[PreferencesKeys.DOUBLE_TAP_APP_PACKAGE] = packageName
            it[PreferencesKeys.DOUBLE_TAP_APP_NAME] = appName
            it[PreferencesKeys.DOUBLE_TAP_ACTION] = GestureAction.OPEN_CUSTOM_APP.name
        }
    }

    suspend fun setLongPressAction(action: GestureAction) {
        context.dataStore.edit { it[PreferencesKeys.LONG_PRESS_ACTION] = action.name }
    }

    suspend fun setPinchAction(action: GestureAction) {
        context.dataStore.edit { it[PreferencesKeys.PINCH_ACTION] = action.name }
    }

    suspend fun setSelectedIconPack(pack: String) {
        context.dataStore.edit { it[PreferencesKeys.SELECTED_ICON_PACK] = pack }
    }

    suspend fun setIconShape(shape: IconShape) {
        context.dataStore.edit { it[PreferencesKeys.ICON_SHAPE] = shape.name }
    }

    suspend fun setAbstractDotGrid(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.ABSTRACT_DOT_GRID] = enabled }
    }

    suspend fun setShowDockLabels(show: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.SHOW_DOCK_LABELS] = show }
    }

    suspend fun setDockBackgroundStyle(style: DockBackgroundStyle) {
        context.dataStore.edit { it[PreferencesKeys.DOCK_BACKGROUND_STYLE] = style.name }
    }

    suspend fun setShowDockIndicator(show: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.SHOW_DOCK_INDICATOR] = show }
    }

    suspend fun setDockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.DOCK_ENABLED] = enabled }
    }

    suspend fun setDockScale(scale: Float) {
        context.dataStore.edit { it[PreferencesKeys.DOCK_SCALE] = scale.coerceIn(0.8f, 1.25f) }
    }

    suspend fun resetDefaults() {
        context.dataStore.edit { it.clear() }
    }
}
