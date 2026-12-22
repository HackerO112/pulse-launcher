package org.pulse.launcher.ui.customization

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Pinch
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pulse.launcher.BuildConfig
import org.pulse.launcher.PulseApplication
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.model.DockBackgroundStyle
import org.pulse.launcher.data.model.GestureAction
import org.pulse.launcher.data.model.IconShape
import org.pulse.launcher.data.model.LauncherSettings
import org.pulse.launcher.data.model.PerformanceProfile
import org.pulse.launcher.data.model.ThemeMode
import org.pulse.launcher.data.preferences.PulsePreferencesRepository
import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.data.repository.AppRepository
import org.pulse.launcher.data.repository.IconPackInfo
import org.pulse.launcher.data.repository.IconPackManager
import org.pulse.launcher.service.PulseAccessibilityLockService
import org.pulse.launcher.ui.components.AppIconView
import org.pulse.launcher.ui.components.DockSlotPickerSheet
import org.pulse.launcher.ui.components.MonochromeDivider
import org.pulse.launcher.ui.components.PulseAccordion
import org.pulse.launcher.ui.components.PulseButton
import org.pulse.launcher.ui.components.PulseButtonVariant
import org.pulse.launcher.ui.components.PulseEmptyState
import org.pulse.launcher.ui.components.PulseModalDialog
import org.pulse.launcher.ui.components.PulseSegmentedControl
import org.pulse.launcher.ui.components.PulseStepper
import org.pulse.launcher.ui.components.getIconShapeClip
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.PulseResponsiveMetrics
import org.pulse.launcher.ui.theme.PulseTokens
import org.pulse.launcher.ui.theme.getPulseColors
import java.util.Locale
import kotlin.math.abs

private enum class SettingsTab(val label: String, val icon: ImageVector) {
    STYLE("Style", Icons.Outlined.Palette),
    DOCK("Dock", Icons.Outlined.Dashboard),
    CONTROLS("Controls", Icons.Outlined.TouchApp),
    SYSTEM("System", Icons.Outlined.Tune)
}

private data class StylePreset(
    val id: String,
    val title: String,
    val themeMode: ThemeMode,
    val dotGrid: Boolean,
    val solidBlack: Boolean,
    val monochrome: Boolean,
    val iconShape: IconShape,
    val dockStyle: DockBackgroundStyle,
    val profile: PerformanceProfile,
    val showDockLabels: Boolean
)

private val STYLE_PRESETS = listOf(
    StylePreset(
        id = "wallpaper",
        title = "Wallpaper",
        themeMode = ThemeMode.SYSTEM_WALLPAPER,
        dotGrid = false,
        solidBlack = false,
        monochrome = false,
        iconShape = IconShape.CIRCLE,
        dockStyle = DockBackgroundStyle.TRANSPARENT,
        profile = PerformanceProfile.BALANCED,
        showDockLabels = false
    ),
    StylePreset(
        id = "black",
        title = "Pure Black",
        themeMode = ThemeMode.AMOLED_BLACK,
        dotGrid = true,
        solidBlack = true,
        monochrome = true,
        iconShape = IconShape.OCTAGON,
        dockStyle = DockBackgroundStyle.TRANSPARENT,
        profile = PerformanceProfile.MAXIMUM_BATTERY,
        showDockLabels = false
    ),
    StylePreset(
        id = "light",
        title = "Ultra Light",
        themeMode = ThemeMode.AMOLED_BLACK,
        dotGrid = false,
        solidBlack = true,
        monochrome = true,
        iconShape = IconShape.SQUIRCLE,
        dockStyle = DockBackgroundStyle.SOLID,
        profile = PerformanceProfile.MAXIMUM_BATTERY,
        showDockLabels = false
    ),
    StylePreset(
        id = "warm",
        title = "Warm Dark",
        themeMode = ThemeMode.WARM_MONOCHROME,
        dotGrid = false,
        solidBlack = false,
        monochrome = false,
        iconShape = IconShape.ROUNDED_SQUARE,
        dockStyle = DockBackgroundStyle.TRANSLUCENT,
        profile = PerformanceProfile.BALANCED,
        showDockLabels = true
    )
)

private fun presetMatches(p: StylePreset, s: LauncherSettings): Boolean =
    s.themeMode == p.themeMode &&
        s.abstractDotGrid == p.dotGrid &&
        s.solidBlackBackdrop == p.solidBlack &&
        s.monochromeIcons == p.monochrome &&
        s.iconShape == p.iconShape &&
        s.dockBackgroundStyle == p.dockStyle &&
        s.performanceProfile == p.profile &&
        s.showDockLabels == p.showDockLabels

private fun ThemeMode.displayName(): String = when (this) {
    ThemeMode.SYSTEM_WALLPAPER -> "Wallpaper"
    ThemeMode.AMOLED_BLACK -> "Pure Black"
    ThemeMode.WARM_MONOCHROME -> "Warm Dark"
    ThemeMode.COOL_MONOCHROME -> "Cool Dark"
}

private fun DockBackgroundStyle.displayName(): String = when (this) {
    DockBackgroundStyle.TRANSLUCENT -> "Glass"
    DockBackgroundStyle.TRANSPARENT -> "Clear"
    DockBackgroundStyle.SOLID -> "Solid"
    DockBackgroundStyle.OUTLINE -> "Outline"
}

private fun IconShape.displayName(): String = when (this) {
    IconShape.ROUNDED_SQUARE -> "Round"
    IconShape.FREEFORM -> "Original"
    else -> label
}

private fun PerformanceProfile.displayName(): String = when (this) {
    PerformanceProfile.MAXIMUM_BATTERY -> "Battery Saver"
    PerformanceProfile.BALANCED -> "Balanced"
    PerformanceProfile.CUSTOM -> "Custom"
}

private fun PerformanceProfile.shortDesc(): String = when (this) {
    PerformanceProfile.MAXIMUM_BATTERY -> "No animations, lowest memory use"
    PerformanceProfile.BALANCED -> "Smooth transitions, light memory use"
    PerformanceProfile.CUSTOM -> "Use custom motion settings"
}

private fun formatMbToGb(mb: Int): String {
    return if (mb >= 1024) String.format(Locale.ROOT, "%.1f GB", mb / 1024f) else "$mb MB"
}

private fun formatKb(kb: Int): String {
    return if (kb >= 1024) String.format(Locale.ROOT, "%.1f MB", kb / 1024f) else "$kb KB"
}

private fun isDefaultHomeRoleHeld(context: Context): Boolean = try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val rm = context.getSystemService(RoleManager::class.java)
        rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && rm.isRoleHeld(RoleManager.ROLE_HOME)
    } else {
        false
    }
} catch (_: Throwable) {
    false
}

@Composable
fun CustomizationStudio(
    settings: LauncherSettings,
    preferencesRepo: PulsePreferencesRepository,
    appRepo: AppRepository,
    iconPackManager: IconPackManager,
    iconCache: AppIconCache,
    onShowMessage: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalPulseColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(SettingsTab.STYLE) }
    val listState = rememberLazyListState()
    LaunchedEffect(selectedTab) {
        listState.scrollToItem(0)
    }

    val dockApps by appRepo.dockApps.collectAsState(initial = emptyList())
    val allApps by appRepo.allApps.collectAsState(initial = emptyList())
    val hiddenApps by appRepo.hiddenApps.collectAsState(initial = emptyList())

    val installedPacks by produceState<List<IconPackInfo>>(initialValue = emptyList()) {
        value = withContext(Dispatchers.IO) { iconPackManager.getInstalledIconPacks() }
    }

    var choosingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var slotActionApp by remember { mutableStateOf<Pair<Int, AppItem>?>(null) }
    var showAppPickerForDoubleTap by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    BackHandler { onClose() }

    if (showResetConfirmDialog) {
        PulseModalDialog(
            title = "Reset Settings",
            message = "All appearance, dock, and gesture settings will return to defaults.",
            confirmLabel = "Reset",
            confirmVariant = PulseButtonVariant.DESTRUCTIVE,
            onConfirm = {
                showResetConfirmDialog = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                    preferencesRepo.resetDefaults()
                    onShowMessage("Settings reset")
                }
            },
            dismissLabel = "Cancel",
            onDismiss = { showResetConfirmDialog = false }
        )
    }

    choosingSlotIndex?.let { slot ->
        DockSlotPickerSheet(
            slotIndex = slot,
            title = "Choose App",
            subtitle = "Slot ${slot + 1}",
            allApps = allApps,
            iconCache = iconCache,
            onAppSelected = { app ->
                appRepo.setDockShortcut(slot, app)
                choosingSlotIndex = null
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onShowMessage("Added ${app.displayLabel}")
            },
            onDismiss = { choosingSlotIndex = null }
        )
    }

    slotActionApp?.let { (slot, app) ->
        AlertDialog(
            onDismissRequest = { slotActionApp = null },
            containerColor = colors.surface,
            shape = RoundedCornerShape(PulseTokens.Radius.card),
            title = {
                Text(
                    text = app.displayLabel,
                    color = colors.textPrimary,
                    fontSize = PulseTokens.Type.title,
                    fontWeight = PulseTokens.Type.titleWeight
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)) {
                    Text(
                        text = "Slot ${slot + 1}",
                        color = colors.textSecondary,
                        fontSize = PulseTokens.Type.body
                    )
                    PulseButton(
                        text = "Replace App",
                        variant = PulseButtonVariant.PRIMARY,
                        onClick = {
                            val target = slot
                            slotActionApp = null
                            choosingSlotIndex = target
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    PulseButton(
                        text = "Remove",
                        variant = PulseButtonVariant.DESTRUCTIVE,
                        onClick = {
                            appRepo.removeDockShortcut(slot)
                            slotActionApp = null
                            onShowMessage("Removed ${app.displayLabel}")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                PulseButton(text = "Cancel", onClick = { slotActionApp = null })
            }
        )
    }

    if (showAppPickerForDoubleTap) {
        DockSlotPickerSheet(
            slotIndex = 0,
            title = "Double Tap App",
            subtitle = "Opens on double tap",
            allApps = allApps,
            iconCache = iconCache,
            onAppSelected = { app ->
                showAppPickerForDoubleTap = false
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    preferencesRepo.setDoubleTapCustomApp(app.packageName, app.displayLabel)
                }
            },
            onDismiss = { showAppPickerForDoubleTap = false }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.overlayBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val responsive = PulseResponsiveMetrics.fromWidth(maxWidth)

        Column(
            modifier = Modifier
                .widthIn(max = responsive.contentMaxWidth)
                .fillMaxSize()
        ) {
            // Clean single-action header (matches iOS Settings sheets — zero duplicate close buttons)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = responsive.horizontalPadding, vertical = PulseTokens.Space.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    color = colors.textPrimary,
                    fontSize = PulseTokens.Type.display,
                    fontWeight = FontWeight.Medium
                )
                PulseButton(
                    text = "Done",
                    variant = PulseButtonVariant.PRIMARY,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClose()
                    }
                )
            }

            // All 4 tabs fit on screen at once — zero hidden off-screen tabs
            SettingsTabBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    if (selectedTab != tab) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedTab = tab
                    }
                },
                modifier = Modifier.padding(horizontal = responsive.horizontalPadding)
            )

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = responsive.horizontalPadding),
                contentPadding = PaddingValues(top = PulseTokens.Space.xs, bottom = PulseTokens.Space.xl),
                verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.md)
            ) {
                when (selectedTab) {
                    SettingsTab.STYLE -> styleItems(
                        settings = settings,
                        dockApps = dockApps,
                        iconCache = iconCache,
                        installedPacks = installedPacks,
                        preferencesRepo = preferencesRepo,
                        context = context,
                        haptic = haptic,
                        onShowMessage = onShowMessage,
                        scope = scope
                    )
                    SettingsTab.DOCK -> dockItems(
                        settings = settings,
                        dockApps = dockApps,
                        iconCache = iconCache,
                        preferencesRepo = preferencesRepo,
                        haptic = haptic,
                        onSlotFilled = { slot, app -> slotActionApp = Pair(slot, app) },
                        onSlotEmpty = { slot -> choosingSlotIndex = slot },
                        scope = scope
                    )
                    SettingsTab.CONTROLS -> controlsItems(
                        settings = settings,
                        hiddenApps = hiddenApps,
                        appRepo = appRepo,
                        iconCache = iconCache,
                        preferencesRepo = preferencesRepo,
                        context = context,
                        haptic = haptic,
                        onPickDoubleTapApp = { showAppPickerForDoubleTap = true },
                        onOpenDrawer = onOpenDrawer,
                        onShowMessage = onShowMessage,
                        scope = scope
                    )
                    SettingsTab.SYSTEM -> systemItems(
                        settings = settings,
                        appRepo = appRepo,
                        preferencesRepo = preferencesRepo,
                        context = context,
                        haptic = haptic,
                        onRequestReset = { showResetConfirmDialog = true },
                        onShowMessage = onShowMessage,
                        scope = scope
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsTabBar(
    selectedTab: SettingsTab,
    onTabSelected: (SettingsTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPulseColors.current
    val outerShape = RoundedCornerShape(PulseTokens.Radius.control)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(colors.surface)
            .padding(PulseTokens.Space.xxs),
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xxs)
    ) {
        SettingsTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val fg = if (selected) colors.overlayBackground else colors.textSecondary
            val pillShape = RoundedCornerShape(PulseTokens.Radius.control)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(pillShape)
                    .background(if (selected) colors.textPrimary else Color.Transparent)
                    .clickable(role = Role.Tab) { onTabSelected(tab) }
                    .padding(vertical = PulseTokens.Space.xs, horizontal = PulseTokens.Space.xxs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xxs)
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = tab.label,
                    color = fg,
                    fontSize = PulseTokens.Type.caption,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun LazyListScope.styleItems(
    settings: LauncherSettings,
    dockApps: List<AppItem>,
    iconCache: AppIconCache,
    installedPacks: List<IconPackInfo>,
    preferencesRepo: PulsePreferencesRepository,
    context: Context,
    haptic: HapticFeedback,
    onShowMessage: (String) -> Unit,
    scope: CoroutineScope
) {
    item(key = "style_preview") {
        HomePreviewCard(
            settings = settings,
            dockApps = dockApps,
            iconCache = iconCache,
            onClick = { openWallpaperPicker(context, preferencesRepo, scope, onShowMessage) }
        )
    }

    item(key = "style_presets_title") { SectionTitle("Presets") }
    item(key = "style_presets_grid") {
        PresetGrid(
            settings = settings,
            onSelect = { preset ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    preferencesRepo.setThemeMode(preset.themeMode)
                    preferencesRepo.setSolidBlackBackdrop(preset.solidBlack)
                    preferencesRepo.setAbstractDotGrid(preset.dotGrid)
                    preferencesRepo.setMonochromeIcons(preset.monochrome)
                    preferencesRepo.setIconShape(preset.iconShape)
                    preferencesRepo.setDockBackgroundStyle(preset.dockStyle)
                    preferencesRepo.setShowDockLabels(preset.showDockLabels)
                    preferencesRepo.setPerformanceProfile(preset.profile)
                    onShowMessage("${preset.title} applied")
                }
            }
        )
    }

    item(key = "style_appearance_title") { SectionTitle("Appearance") }
    item(key = "style_appearance_group") {
        InsetGroup {
            SettingsActionRow(
                icon = Icons.Outlined.Wallpaper,
                title = "Wallpaper",
                subtitle = "Photos or Gallery",
                actionLabel = "Choose",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    openWallpaperPicker(context, preferencesRepo, scope, onShowMessage)
                }
            )
            InsetDivider()
            SettingsSwitchRow(
                icon = Icons.Outlined.Contrast,
                title = "Black Background",
                subtitle = "Hide wallpaper with pure black",
                checked = settings.solidBlackBackdrop,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setSolidBlackBackdrop(it) }
                }
            )
            InsetDivider()
            SettingsSwitchRow(
                icon = Icons.Outlined.GridView,
                title = "Dot Grid",
                subtitle = "Subtle dots on Home",
                checked = settings.abstractDotGrid,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setAbstractDotGrid(it) }
                }
            )
            InsetDivider()
            PaletteGrid(
                selectedMode = settings.themeMode,
                onSelected = { mode ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setThemeMode(mode) }
                }
            )
        }
    }

    item(key = "style_icons_title") { SectionTitle("Icons") }
    item(key = "style_icons_group") {
        InsetGroup {
            IconShapeGrid(
                selectedShape = settings.iconShape,
                onSelected = { shape ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setIconShape(shape) }
                }
            )
            InsetDivider()
            SettingsSwitchRow(
                icon = Icons.Outlined.Palette,
                title = "Monochrome Icons",
                subtitle = "Black and white app icons",
                checked = settings.monochromeIcons,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setMonochromeIcons(it) }
                }
            )
            InsetDivider()
            PulseStepper(
                title = "Apps Per Row",
                subtitle = "App drawer columns",
                valueText = "${settings.gridColumns}",
                canDecrement = settings.gridColumns > 3,
                canIncrement = settings.gridColumns < 6,
                onDecrement = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setGridColumns(settings.gridColumns - 1) }
                },
                onIncrement = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setGridColumns(settings.gridColumns + 1) }
                }
            )
            InsetDivider()
            PulseStepper(
                title = "Icon Size",
                subtitle = "Scale app icons",
                valueText = "${(settings.iconScale * 100).toInt()}%",
                canDecrement = settings.iconScale > 0.86f,
                canIncrement = settings.iconScale < 1.24f,
                onDecrement = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setIconScale(settings.iconScale - 0.05f) }
                },
                onIncrement = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setIconScale(settings.iconScale + 0.05f) }
                }
            )
        }
    }

    item(key = "style_pack_title") { SectionTitle("Icon Pack") }
    item(key = "style_pack_group") {
        InsetGroup {
            SettingsRadioRow(
                title = "Built-in Monochrome",
                subtitle = "Simple grayscale style",
                selected = settings.selectedIconPack == "pulse.monochrome",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setSelectedIconPack("pulse.monochrome") }
                }
            )
            InsetDivider()
            SettingsRadioRow(
                title = "Original Icons",
                subtitle = "Default app icons",
                selected = settings.selectedIconPack == "",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setSelectedIconPack("") }
                }
            )
            installedPacks.forEach { pack ->
                InsetDivider()
                SettingsRadioRow(
                    title = pack.label,
                    subtitle = "",
                    selected = settings.selectedIconPack == pack.packageName,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch { preferencesRepo.setSelectedIconPack(pack.packageName) }
                    }
                )
            }
        }
    }
}

private fun LazyListScope.dockItems(
    settings: LauncherSettings,
    dockApps: List<AppItem>,
    iconCache: AppIconCache,
    preferencesRepo: PulsePreferencesRepository,
    haptic: HapticFeedback,
    onSlotFilled: (Int, AppItem) -> Unit,
    onSlotEmpty: (Int) -> Unit,
    scope: CoroutineScope
) {
    item(key = "dock_preview") {
        HomePreviewCard(settings = settings, dockApps = dockApps, iconCache = iconCache, onClick = null)
    }

    item(key = "dock_apps_title") { SectionTitle("Dock Apps") }
    item(key = "dock_apps_group") {
        val colors = LocalPulseColors.current
        InsetGroup {
            SettingsSwitchRow(
                icon = Icons.Outlined.Dashboard,
                title = "Show Dock",
                subtitle = "Bottom row on Home",
                checked = settings.dockEnabled,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setDockEnabled(it) }
                }
            )
            InsetDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = PulseTokens.Space.xs),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val maxSlots = settings.dockSlots.coerceIn(3, 6)
                for (i in 0 until maxSlots) {
                    val pinned = dockApps.find { it.dockSlot == i }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                            .clip(RoundedCornerShape(PulseTokens.Radius.control))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (pinned != null) onSlotFilled(i, pinned) else onSlotEmpty(i)
                            }
                            .padding(PulseTokens.Space.xxs)
                    ) {
                        if (pinned != null) {
                            AppIconView(
                                packageName = pinned.packageName,
                                activityName = pinned.activityName,
                                label = pinned.displayLabel,
                                iconCache = iconCache,
                                size = 44.dp,
                                monochrome = settings.monochromeIcons,
                                iconShape = pinned.customShape ?: settings.iconShape,
                                customDrawableName = pinned.customIconDrawableName,
                                customPackPackage = pinned.customIconPackPackage
                            )
                            Spacer(modifier = Modifier.height(PulseTokens.Space.xxs))
                            Text(
                                text = pinned.displayLabel,
                                color = colors.textPrimary,
                                fontSize = PulseTokens.Type.caption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            val clip = getIconShapeClip(settings.iconShape, 44.dp)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(clip)
                                    .background(colors.elevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+",
                                    color = colors.textPrimary,
                                    fontSize = PulseTokens.Type.title,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.height(PulseTokens.Space.xxs))
                            Text(
                                text = "Add",
                                color = colors.textSecondary,
                                fontSize = PulseTokens.Type.caption
                            )
                        }
                    }
                }
            }
            InsetDivider()
            PulseStepper(
                title = "Dock Slots",
                subtitle = "Number of apps",
                valueText = "${settings.dockSlots}",
                canDecrement = settings.dockSlots > 3,
                canIncrement = settings.dockSlots < 6,
                onDecrement = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setDockSlots(settings.dockSlots - 1) }
                },
                onIncrement = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setDockSlots(settings.dockSlots + 1) }
                }
            )
        }
    }

    item(key = "dock_style_title") { SectionTitle("Style") }
    item(key = "dock_style_group") {
        InsetGroup {
            DockStyleGrid(
                selectedStyle = settings.dockBackgroundStyle,
                onSelected = { style ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setDockBackgroundStyle(style) }
                }
            )
            InsetDivider()
            val sizes = listOf(Pair("Small", 0.85f), Pair("Default", 1.0f), Pair("Large", 1.15f))
            val current = sizes.minByOrNull { abs(it.second - settings.dockScale) } ?: sizes[1]
            PulseSegmentedControl(
                options = sizes,
                selectedOption = current,
                labelProvider = { it.first },
                onOptionSelected = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setDockScale(it.second) }
                }
            )
            InsetDivider()
            SettingsSwitchRow(
                icon = Icons.Outlined.TextFields,
                title = "App Labels",
                subtitle = "Show names under dock icons",
                checked = settings.showDockLabels,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setShowDockLabels(it) }
                }
            )
            InsetDivider()
            SettingsSwitchRow(
                icon = Icons.Outlined.KeyboardArrowUp,
                title = "Swipe Indicator",
                subtitle = "Small dots above the dock",
                checked = settings.showDockIndicator,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { preferencesRepo.setShowDockIndicator(it) }
                }
            )
        }
    }
}

private fun LazyListScope.controlsItems(
    settings: LauncherSettings,
    hiddenApps: List<AppItem>,
    appRepo: AppRepository,
    iconCache: AppIconCache,
    preferencesRepo: PulsePreferencesRepository,
    context: Context,
    haptic: HapticFeedback,
    onPickDoubleTapApp: () -> Unit,
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    scope: CoroutineScope
) {
    if (settings.doubleTapAction == GestureAction.OPEN_CUSTOM_APP) {
        item(key = "ctrl_dt_app") {
            InsetGroup {
                SettingsActionRow(
                    icon = Icons.Outlined.TouchApp,
                    title = "Double Tap App",
                    subtitle = settings.doubleTapAppName.ifBlank { "None selected" },
                    actionLabel = if (settings.doubleTapAppPackage.isNotBlank()) "Change" else "Choose",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPickDoubleTapApp()
                    }
                )
            }
        }
    }

    if (settings.doubleTapAction == GestureAction.LOCK_SCREEN) {
        val active = PulseAccessibilityLockService.isEnabled()
        item(key = "ctrl_lock") {
            InsetGroup {
                SettingsActionRow(
                    icon = Icons.Outlined.Lock,
                    title = "Screen Lock",
                    subtitle = if (active) "Ready to use" else "Turn on in Accessibility",
                    actionLabel = if (active) "Manage" else "Turn On",
                    onClick = { PulseAccessibilityLockService.openAccessibilitySettings(context) }
                )
            }
        }
    }

    item(key = "ctrl_gestures_title") { SectionTitle("Gestures") }
    item(key = "ctrl_lp") {
        GesturePickerCard(
            title = "Long Press",
            icon = Icons.Outlined.PanTool,
            current = settings.longPressAction,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch { preferencesRepo.setLongPressAction(it) }
            }
        )
    }
    item(key = "ctrl_pinch") {
        GesturePickerCard(
            title = "Pinch",
            icon = Icons.Outlined.Pinch,
            current = settings.pinchAction,
            initiallyExpanded = false,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch { preferencesRepo.setPinchAction(it) }
            }
        )
    }
    item(key = "ctrl_dt") {
        GesturePickerCard(
            title = "Double Tap",
            icon = Icons.Outlined.TouchApp,
            current = settings.doubleTapAction,
            initiallyExpanded = true,
            onSelect = { action ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    preferencesRepo.setDoubleTapAction(action)
                    if (action == GestureAction.OPEN_CUSTOM_APP && settings.doubleTapAppPackage.isBlank()) {
                        onPickDoubleTapApp()
                    }
                }
            }
        )
    }
    item(key = "ctrl_up") {
        GesturePickerCard(
            title = "Swipe Up",
            icon = Icons.Outlined.KeyboardArrowUp,
            current = settings.swipeUpAction,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch { preferencesRepo.setSwipeUpAction(it) }
            }
        )
    }
    item(key = "ctrl_down") {
        GesturePickerCard(
            title = "Swipe Down",
            icon = Icons.Outlined.KeyboardArrowDown,
            current = settings.swipeDownAction,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch { preferencesRepo.setSwipeDownAction(it) }
            }
        )
    }

    item(key = "ctrl_hidden_title") { SectionTitle("Hidden Apps") }
    if (hiddenApps.isEmpty()) {
        item(key = "ctrl_hidden_empty") {
            PulseEmptyState(
                icon = Icons.Outlined.VisibilityOff,
                message = "No hidden apps.",
                ctaLabel = "Open Drawer",
                onCtaClick = onOpenDrawer
            )
        }
    } else {
        item(key = "ctrl_hidden_list") {
            val colors = LocalPulseColors.current
            InsetGroup {
                hiddenApps.forEachIndexed { idx, app ->
                    if (idx > 0) InsetDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = PulseTokens.Space.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
                        ) {
                            AppIconView(
                                packageName = app.packageName,
                                activityName = app.activityName,
                                label = app.displayLabel,
                                iconCache = iconCache,
                                size = 40.dp,
                                monochrome = settings.monochromeIcons,
                                iconShape = app.customShape ?: settings.iconShape,
                                customDrawableName = app.customIconDrawableName,
                                customPackPackage = app.customIconPackPackage
                            )
                            Text(
                                text = app.displayLabel,
                                color = colors.textPrimary,
                                fontSize = PulseTokens.Type.body,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        PulseButton(
                            text = "Show",
                            variant = PulseButtonVariant.SECONDARY,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                appRepo.toggleHide(app)
                                onShowMessage("Shown ${app.displayLabel}")
                            }
                        )
                    }
                }
            }
        }
    }

    item(key = "ctrl_recent_group") {
        InsetGroup {
            SettingsActionRow(
                icon = Icons.Outlined.DeleteOutline,
                title = "Clear Recent Apps",
                subtitle = "Reset recent app row",
                actionLabel = "Clear",
                variant = PulseButtonVariant.SECONDARY,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    appRepo.clearRecentApps()
                    onShowMessage("Recent apps cleared")
                }
            )
        }
    }
}

private fun LazyListScope.systemItems(
    settings: LauncherSettings,
    appRepo: AppRepository,
    preferencesRepo: PulsePreferencesRepository,
    context: Context,
    haptic: HapticFeedback,
    onRequestReset: () -> Unit,
    onShowMessage: (String) -> Unit,
    scope: CoroutineScope
) {
    item(key = "sys_memory_title") { SectionTitle("Memory") }
    item(key = "sys_memory_card") {
        MemoryCard(context = context, appRepo = appRepo, haptic = haptic, onShowMessage = onShowMessage)
    }

    item(key = "sys_speed_title") { SectionTitle("Speed & Battery") }
    item(key = "sys_speed_group") {
        InsetGroup {
            PerformanceProfile.entries.forEachIndexed { idx, profile ->
                if (idx > 0) InsetDivider()
                SettingsRadioRow(
                    title = profile.displayName(),
                    subtitle = profile.shortDesc(),
                    selected = settings.performanceProfile == profile,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch { preferencesRepo.setPerformanceProfile(profile) }
                    }
                )
            }

        }
    }

    item(key = "sys_home_title") { SectionTitle("Home & Health") }
    item(key = "sys_home_group") {
        val isHeld = remember(context) { isDefaultHomeRoleHeld(context) }
        InsetGroup {
            SettingsActionRow(
                icon = Icons.Outlined.Home,
                title = "Default Launcher",
                subtitle = if (isHeld) "PULSE is your Home app" else "Not set as default",
                actionLabel = if (isHeld) "Manage" else "Set",
                variant = if (isHeld) PulseButtonVariant.SECONDARY else PulseButtonVariant.PRIMARY,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    openHomeRoleSettings(context, onShowMessage)
                }
            )
            InsetDivider()
            AppHealthRow(context = context, haptic = haptic, onShowMessage = onShowMessage)
        }
    }

    item(key = "sys_about_title") { SectionTitle("About") }
    item(key = "sys_about_group") {
        InsetGroup {
            InfoRow("Version", BuildConfig.VERSION_NAME)
            InsetDivider()
            InfoRow("Android", Build.VERSION.RELEASE)
            InsetDivider()
            InfoRow("Privacy", "Offline only")
            InsetDivider()
            SettingsActionRow(
                icon = Icons.Outlined.RestartAlt,
                title = "Reset Settings",
                subtitle = "Restore all defaults",
                actionLabel = "Reset",
                variant = PulseButtonVariant.DESTRUCTIVE,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRequestReset()
                }
            )
        }
    }
}

@Composable
private fun HomePreviewCard(
    settings: LauncherSettings,
    dockApps: List<AppItem>,
    iconCache: AppIconCache,
    onClick: (() -> Unit)?
) {
    val outer = LocalPulseColors.current
    val preview = getPulseColors(settings.themeMode)
    val shape = RoundedCornerShape(PulseTokens.Radius.card)
    val bgColor = when {
        settings.solidBlackBackdrop -> Color.Black
        settings.themeMode == ThemeMode.SYSTEM_WALLPAPER -> Color(0xFF141820)
        else -> preview.background
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(outer.surface)
            .padding(PulseTokens.Space.md),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(shape)
                .background(
                    if (!settings.solidBlackBackdrop && settings.themeMode == ThemeMode.SYSTEM_WALLPAPER) {
                        Brush.verticalGradient(listOf(Color(0xFF1F2735), Color(0xFF12161E), Color(0xFF0A0C10)))
                    } else {
                        Brush.verticalGradient(listOf(bgColor, bgColor))
                    }
                )
                .border(1.dp, preview.divider.copy(alpha = 0.65f), shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(PulseTokens.Space.sm)
        ) {
            if (settings.abstractDotGrid) {
                MiniDotGrid(
                    dotColor = preview.textPrimary.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (settings.dockEnabled) {
                val miniDockShape = RoundedCornerShape(PulseTokens.Radius.card)
                val dockMod = when (settings.dockBackgroundStyle) {
                    DockBackgroundStyle.TRANSLUCENT ->
                        Modifier.clip(miniDockShape).background(preview.surface.copy(alpha = 0.58f))
                    DockBackgroundStyle.TRANSPARENT -> Modifier
                    DockBackgroundStyle.SOLID ->
                        Modifier.clip(miniDockShape).background(preview.surface)
                    DockBackgroundStyle.OUTLINE ->
                        Modifier.clip(miniDockShape).border(1.dp, preview.divider.copy(alpha = 0.6f), miniDockShape)
                }
                val slots = settings.dockSlots.coerceIn(3, 6)
                val iconDp = (30 * settings.dockScale).coerceIn(24f, 36f).dp

                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xxs)
                ) {
                    if (settings.showDockIndicator) {
                        Row(horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xxs)) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .size(3.dp)
                                        .clip(CircleShape)
                                        .background(preview.textSecondary.copy(alpha = 0.7f))
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(dockMod)
                            .padding(horizontal = PulseTokens.Space.xs, vertical = PulseTokens.Space.xs),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until slots) {
                            val app = dockApps.find { it.dockSlot == i }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xxs),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (app != null) {
                                    AppIconView(
                                        packageName = app.packageName,
                                        activityName = app.activityName,
                                        label = app.displayLabel,
                                        iconCache = iconCache,
                                        size = iconDp,
                                        monochrome = settings.monochromeIcons,
                                        iconShape = app.customShape ?: settings.iconShape,
                                        customDrawableName = app.customIconDrawableName,
                                        customPackPackage = app.customIconPackPackage
                                    )
                                } else {
                                    val clip = getIconShapeClip(settings.iconShape, iconDp)
                                    Box(
                                        modifier = Modifier
                                            .size(iconDp)
                                            .clip(clip)
                                            .background(preview.elevated.copy(alpha = 0.6f))
                                    )
                                }
                                if (settings.showDockLabels && app != null) {
                                    Text(
                                        text = app.displayLabel,
                                        color = preview.textPrimary,
                                        fontSize = PulseTokens.Type.caption,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniDotGrid(dotColor: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val stepPx = 14.dp.toPx()
            val dotPx = 1.6.dp.toPx()
            val pts = ArrayList<Offset>()
            var x = stepPx / 2f
            while (x < size.width) {
                var y = stepPx / 2f
                while (y < size.height) {
                    pts.add(Offset(x, y))
                    y += stepPx
                }
                x += stepPx
            }
            onDrawBehind {
                if (pts.isNotEmpty()) {
                    drawPoints(
                        points = pts,
                        pointMode = PointMode.Points,
                        color = dotColor,
                        strokeWidth = dotPx,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    )
}

@Composable
private fun PresetGrid(
    settings: LauncherSettings,
    onSelect: (StylePreset) -> Unit
) {
    val colors = LocalPulseColors.current
    Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)) {
        STYLE_PRESETS.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
            ) {
                pair.forEach { preset ->
                    val active = presetMatches(preset, settings)
                    val palette = getPulseColors(preset.themeMode)
                    val cardShape = RoundedCornerShape(PulseTokens.Radius.card)
                    val thumbBg = if (preset.solidBlack) Color.Black else palette.background

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                            .clip(cardShape)
                            .background(colors.surface)
                            .then(
                                if (active) Modifier.border(1.5.dp, colors.textPrimary, cardShape)
                                else Modifier
                            )
                            .clickable { onSelect(preset) }
                            .padding(PulseTokens.Space.sm),
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(PulseTokens.Radius.control))
                                .background(thumbBg)
                                .padding(PulseTokens.Space.xs)
                        ) {
                            if (preset.dotGrid) {
                                MiniDotGrid(
                                    dotColor = palette.textPrimary.copy(alpha = 0.22f),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                val mini = getIconShapeClip(preset.iconShape, 16.dp)
                                repeat(4) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(mini)
                                            .background(
                                                if (preset.monochrome) palette.textPrimary.copy(alpha = 0.85f)
                                                else Color(0xFF94A3B8)
                                            )
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.title,
                                color = colors.textPrimary,
                                fontSize = PulseTokens.Type.body,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (active) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteGrid(
    selectedMode: ThemeMode,
    onSelected: (ThemeMode) -> Unit
) {
    val outer = LocalPulseColors.current
    Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)) {
        ThemeMode.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
            ) {
                pair.forEach { mode ->
                    val p = getPulseColors(mode)
                    val selected = selectedMode == mode
                    val shape = RoundedCornerShape(PulseTokens.Radius.control)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                            .clip(shape)
                            .background(if (selected) outer.elevated else outer.overlayBackground)
                            .then(
                                if (selected) Modifier.border(1.dp, outer.textPrimary, shape)
                                else Modifier
                            )
                            .clickable { onSelected(mode) }
                            .padding(horizontal = PulseTokens.Space.sm, vertical = PulseTokens.Space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(p.background)
                                .border(1.dp, p.textSecondary.copy(alpha = 0.5f), CircleShape)
                        )
                        Text(
                            text = mode.displayName(),
                            color = outer.textPrimary,
                            fontSize = PulseTokens.Type.caption,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = outer.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconShapeGrid(
    selectedShape: IconShape,
    onSelected: (IconShape) -> Unit
) {
    val colors = LocalPulseColors.current
    Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)) {
        IconShape.entries.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
            ) {
                row.forEach { shape ->
                    val selected = selectedShape == shape
                    val tile = RoundedCornerShape(PulseTokens.Radius.control)
                    val interaction = remember(shape) { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                            .graphicsLayer {
                                val s = if (pressed) 0.94f else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(tile)
                            .background(if (selected) colors.textPrimary else colors.overlayBackground)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelected(shape) }
                            )
                            .padding(vertical = PulseTokens.Space.xs, horizontal = PulseTokens.Space.xxs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xxs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(getIconShapeClip(shape, 22.dp))
                                .background(if (selected) colors.overlayBackground else colors.textPrimary)
                        )
                        Text(
                            text = shape.displayName(),
                            color = if (selected) colors.overlayBackground else colors.textPrimary,
                            fontSize = PulseTokens.Type.caption,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockStyleGrid(
    selectedStyle: DockBackgroundStyle,
    onSelected: (DockBackgroundStyle) -> Unit
) {
    val colors = LocalPulseColors.current
    Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)) {
        DockBackgroundStyle.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
            ) {
                pair.forEach { style ->
                    val selected = selectedStyle == style
                    val tile = RoundedCornerShape(PulseTokens.Radius.control)
                    val barShape = RoundedCornerShape(PulseTokens.Radius.control)
                    val barMod = when (style) {
                        DockBackgroundStyle.TRANSLUCENT ->
                            Modifier.clip(barShape).background(colors.surface.copy(alpha = 0.72f))
                        DockBackgroundStyle.TRANSPARENT -> Modifier
                        DockBackgroundStyle.SOLID ->
                            Modifier.clip(barShape).background(colors.surface)
                        DockBackgroundStyle.OUTLINE ->
                            Modifier.clip(barShape).border(1.dp, colors.divider, barShape)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                            .clip(tile)
                            .background(if (selected) colors.elevated else colors.overlayBackground)
                            .then(
                                if (selected) Modifier.border(1.dp, colors.textPrimary, tile)
                                else Modifier
                            )
                            .clickable { onSelected(style) }
                            .padding(PulseTokens.Space.sm),
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(PulseTokens.Radius.control))
                                .background(Color(0xFF1A2029))
                                .padding(PulseTokens.Space.xxs),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(barMod)
                                    .padding(horizontal = PulseTokens.Space.xs, vertical = PulseTokens.Space.xxs),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                repeat(4) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.textPrimary)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = style.displayName(),
                                color = colors.textPrimary,
                                fontSize = PulseTokens.Type.caption,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryCard(
    context: Context,
    appRepo: AppRepository,
    haptic: HapticFeedback,
    onShowMessage: (String) -> Unit
) {
    val colors = LocalPulseColors.current
    var tick by remember { mutableIntStateOf(0) }
    val snap = remember(tick) { (context.applicationContext as? PulseApplication)?.getHardwareSnapshot() }
    val cache = remember(tick) { appRepo.getCacheStats() }

    InsetGroup {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
        ) {
            IconTile(Icons.Outlined.Memory)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Device Memory",
                    color = colors.textPrimary,
                    fontSize = PulseTokens.Type.body,
                    fontWeight = FontWeight.Medium
                )
                if (snap != null) {
                    Text(
                        text = "${formatMbToGb(snap.availableRamMb)} free of ${formatMbToGb(snap.totalRamMb)}",
                        color = colors.textSecondary,
                        fontSize = PulseTokens.Type.caption
                    )
                }
            }
            PulseButton(
                text = "Clear Cache",
                variant = PulseButtonVariant.SECONDARY,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    appRepo.manualTrimCache()
                    tick++
                    onShowMessage("Cache cleared")
                }
            )
        }

        if (snap != null && snap.totalRamMb > 0) {
            val used = (snap.totalRamMb - snap.availableRamMb).coerceAtLeast(0)
            UsageBar(
                label = "Memory Used",
                value = "${((used * 100f) / snap.totalRamMb).toInt()}%",
                progress = used.toFloat() / snap.totalRamMb.toFloat()
            )
        }

        val cacheRatio = if (cache.budgetKb > 0) cache.usedKb.toFloat() / cache.budgetKb.toFloat() else 0f
        UsageBar(
            label = "Icon Cache",
            value = "${formatKb(cache.usedKb)} of ${formatKb(cache.budgetKb)}",
            progress = cacheRatio
        )
    }
}

@Composable
private fun UsageBar(label: String, value: String, progress: Float) {
    val colors = LocalPulseColors.current
    Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = colors.textSecondary, fontSize = PulseTokens.Type.caption)
            Text(text = value, color = colors.textPrimary, fontSize = PulseTokens.Type.caption, fontWeight = FontWeight.Medium)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(PulseTokens.Radius.chip))
        ) {
            drawRect(color = colors.elevated)
            drawRect(color = colors.textPrimary, size = size.copy(width = size.width * progress.coerceIn(0.02f, 1f)))
        }
    }
}

@Composable
private fun AppHealthRow(
    context: Context,
    haptic: HapticFeedback,
    onShowMessage: (String) -> Unit
) {
    val colors = LocalPulseColors.current
    val clipboard = LocalClipboardManager.current
    val app = context.applicationContext as? PulseApplication
    var refresh by remember { mutableIntStateOf(0) }
    val crashLog = remember(refresh) { app?.readLastCrashLog() }

    Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
        ) {
            IconTile(if (crashLog == null) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "App Health",
                    color = colors.textPrimary,
                    fontSize = PulseTokens.Type.body,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (crashLog == null) "No recent issues" else "Previous issue recorded",
                    color = if (crashLog == null) colors.success else colors.textSecondary,
                    fontSize = PulseTokens.Type.caption
                )
            }
        }

        if (crashLog != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(PulseTokens.Radius.control))
                    .background(colors.errorContainer)
                    .padding(PulseTokens.Space.sm)
            ) {
                Text(
                    text = crashLog.take(800),
                    color = colors.textPrimary,
                    fontSize = PulseTokens.Type.caption,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
            ) {
                PulseButton(
                    text = "Copy",
                    leadingIcon = Icons.Outlined.ContentCopy,
                    variant = PulseButtonVariant.SECONDARY,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        clipboard.setText(AnnotatedString(crashLog))
                        onShowMessage("Details copied")
                    }
                )
                PulseButton(
                    text = "Clear",
                    variant = PulseButtonVariant.PRIMARY,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        app?.clearLastCrashLog()
                        refresh++
                        onShowMessage("Cleared")
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = LocalPulseColors.current.textSecondary,
        fontSize = PulseTokens.Type.caption,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = PulseTokens.Space.xxs, top = PulseTokens.Space.xs)
    )
}

@Composable
private fun InsetGroup(content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalPulseColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PulseTokens.Radius.card))
            .background(colors.surface)
            .padding(PulseTokens.Space.md),
        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm),
        content = content
    )
}

@Composable
private fun InsetDivider() {
    MonochromeDivider(color = LocalPulseColors.current.divider.copy(alpha = 0.55f))
}

@Composable
private fun IconTile(icon: ImageVector) {
    val colors = LocalPulseColors.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(PulseTokens.Radius.control))
            .background(colors.elevated),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    variant: PulseButtonVariant = PulseButtonVariant.SECONDARY,
    onClick: () -> Unit
) {
    val colors = LocalPulseColors.current
    Row(
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
    ) {
        IconTile(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.body,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        PulseButton(text = actionLabel, variant = variant, onClick = onClick)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalPulseColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
            .clip(RoundedCornerShape(PulseTokens.Radius.control))
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
    ) {
        IconTile(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.body,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.overlayBackground,
                checkedTrackColor = colors.textPrimary,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.overlayBackground
            )
        )
    }
}

@Composable
private fun SettingsRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalPulseColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
            .clip(RoundedCornerShape(PulseTokens.Radius.control))
            .clickable(onClick = onClick)
            .padding(vertical = PulseTokens.Space.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = PulseTokens.Space.sm)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.body,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontSize = PulseTokens.Type.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Selected",
                    tint = colors.overlayBackground,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun GesturePickerCard(
    title: String,
    icon: ImageVector,
    current: GestureAction,
    initiallyExpanded: Boolean = false,
    onSelect: (GestureAction) -> Unit
) {
    PulseAccordion(
        title = title,
        summary = current.label,
        initiallyExpanded = initiallyExpanded
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LocalPulseColors.current.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Choose an action",
                color = LocalPulseColors.current.textSecondary,
                fontSize = PulseTokens.Type.caption
            )
        }
        Column {
            GestureAction.entries.forEachIndexed { idx, action ->
                if (idx > 0) InsetDivider()
                SettingsRadioRow(
                    title = action.label,
                    subtitle = "",
                    selected = current == action,
                    onClick = { onSelect(action) }
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = LocalPulseColors.current
    Row(
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = colors.textPrimary, fontSize = PulseTokens.Type.body)
        Text(text = value, color = colors.textSecondary, fontSize = PulseTokens.Type.body)
    }
}

private fun openWallpaperPicker(
    context: Context,
    preferencesRepo: PulsePreferencesRepository,
    scope: CoroutineScope,
    onShowMessage: (String) -> Unit
) {
    scope.launch {
        preferencesRepo.setSolidBlackBackdrop(false)
        preferencesRepo.setThemeMode(ThemeMode.SYSTEM_WALLPAPER)
    }
    try {
        val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(Intent.createChooser(intent, "Choose Wallpaper"))
    } catch (_: Throwable) {
        onShowMessage("No wallpaper app found")
    }
}

private fun openHomeRoleSettings(
    context: Context,
    onShowMessage: (String) -> Unit
) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                val intent = rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
                return
            }
        }
    } catch (_: Throwable) {}

    try {
        context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        })
    } catch (_: Throwable) {
        try {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            })
        } catch (_: Throwable) {
            onShowMessage("Open Settings to choose default Home")
        }
    }
}
