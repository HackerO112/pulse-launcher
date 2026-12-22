package org.pulse.launcher.ui.home

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.model.DockBackgroundStyle
import org.pulse.launcher.data.model.GestureAction
import org.pulse.launcher.data.model.LauncherSettings

import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.service.PulseAccessibilityLockService
import org.pulse.launcher.ui.components.AppIconView
import org.pulse.launcher.ui.components.PulseButton
import org.pulse.launcher.ui.components.PulseButtonVariant
import org.pulse.launcher.ui.components.PulseModalDialog
import org.pulse.launcher.ui.components.getIconShapeClip
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.LocalPulseSettings
import org.pulse.launcher.ui.theme.PulseResponsiveMetrics
import org.pulse.launcher.ui.theme.PulseTokens
import kotlin.math.abs
import kotlin.math.hypot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    dockApps: List<AppItem>,
    iconCache: AppIconCache,
    isDefaultHome: Boolean = true,
    onRequestSetDefaultHome: () -> Unit = {},
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddAppToSlot: (Int) -> Unit = {},
    onSetWallpaper: () -> Unit = {}
) {
    val colors = LocalPulseColors.current
    val settings = LocalPulseSettings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    var showLockPermissionDialog by remember { mutableStateOf(false) }
    var showHomeLongPressSheet by remember { mutableStateOf(false) }

    val latestSettings by rememberUpdatedState(settings)

    fun executeGesture(action: GestureAction) {
        when (action) {
            GestureAction.OPEN_DRAWER -> onOpenDrawer()
            GestureAction.OPEN_SEARCH -> onOpenSearch()
            GestureAction.OPEN_SETTINGS -> onOpenSettings()
            GestureAction.LOCK_SCREEN -> {
                if (PulseAccessibilityLockService.isEnabled()) {
                    PulseAccessibilityLockService.lockScreen()
                } else {
                    showLockPermissionDialog = true
                }
            }
            GestureAction.OPEN_CUSTOM_APP -> {
                val pkg = latestSettings.doubleTapAppPackage
                if (pkg.isNotBlank()) {
                    try {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchIntent)
                        } else {
                            Toast.makeText(
                                context,
                                "App not found (${latestSettings.doubleTapAppName}). Choose in Settings.",
                                Toast.LENGTH_SHORT
                            ).show()
                            onOpenSettings()
                        }
                    } catch (_: Throwable) {
                        Toast.makeText(
                            context,
                            "Unable to launch ${latestSettings.doubleTapAppName}",
                            Toast.LENGTH_SHORT
                        ).show()
                        onOpenSettings()
                    }
                } else {
                    Toast.makeText(
                        context,
                        "Select a double-tap target app in Customization Studio.",
                        Toast.LENGTH_SHORT
                    ).show()
                    onOpenSettings()
                }
            }
            GestureAction.SET_WALLPAPER -> {
                onSetWallpaper()
                try {
                    val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(Intent.createChooser(intent, "Set Wallpaper with..."))
                } catch (_: Exception) {
                    Toast.makeText(context, "No wallpaper app available", Toast.LENGTH_SHORT).show()
                }
            }
            GestureAction.HOME_OVERVIEW -> onOpenSettings()
            GestureAction.NONE -> {}
        }
    }

    if (showLockPermissionDialog) {
        PulseModalDialog(
            title = "Screen Lock Setup",
            message = "To lock your screen on double tap, enable the PULSE Screen Lock service in Android Accessibility Settings. It consumes 0% background CPU.",
            confirmLabel = "Open Settings",
            onConfirm = {
                showLockPermissionDialog = false
                PulseAccessibilityLockService.openAccessibilitySettings(context)
            },
            dismissLabel = "Cancel",
            onDismiss = { showLockPermissionDialog = false }
        )
    }

    val rootModifier = if (settings.solidBlackBackdrop) {
        Modifier.fillMaxSize().background(Color.Black)
    } else {
        Modifier.fillMaxSize()
    }

    BoxWithConstraints(
        modifier = rootModifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .pointerInput(Unit) {
                val dragThresholdPx = (viewConfig.touchSlop * 2.2f).coerceAtLeast(36f)
                awaitEachGesture {
                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                    var totalX = 0f
                    var totalY = 0f
                    var hadMultiTouch = false
                    var pinchTriggered = false
                    var initialPinchSpan = -1f

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val pressedChanges = event.changes.filter { it.pressed }
                        if (pressedChanges.isEmpty()) break

                        if (pressedChanges.size >= 2) {
                            hadMultiTouch = true
                            val p0 = pressedChanges[0].position
                            val p1 = pressedChanges[1].position
                            val span = hypot(p1.x - p0.x, p1.y - p0.y)
                            if (initialPinchSpan < 0f) {
                                initialPinchSpan = span
                            } else if (!pinchTriggered &&
                                initialPinchSpan > 60f &&
                                (initialPinchSpan - span) > 48f &&
                                span < initialPinchSpan * 0.82f
                            ) {
                                pinchTriggered = true
                                event.changes.forEach { it.consume() }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                when (latestSettings.pinchAction) {
                                    GestureAction.OPEN_SETTINGS,
                                    GestureAction.HOME_OVERVIEW -> showHomeLongPressSheet = true
                                    else -> executeGesture(latestSettings.pinchAction)
                                }
                            }
                            continue
                        }

                        if (!hadMultiTouch) {
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            totalX += change.position.x - change.previousPosition.x
                            totalY += change.position.y - change.previousPosition.y
                        }
                    }

                    if (!hadMultiTouch && abs(totalY) > dragThresholdPx && abs(totalY) > abs(totalX) * 1.25f) {
                        if (totalY < 0f) {
                            executeGesture(latestSettings.swipeUpAction)
                        } else {
                            executeGesture(latestSettings.swipeDownAction)
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { executeGesture(latestSettings.doubleTapAction) },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        when (latestSettings.longPressAction) {
                            GestureAction.OPEN_SETTINGS,
                            GestureAction.HOME_OVERVIEW -> showHomeLongPressSheet = true
                            else -> executeGesture(latestSettings.longPressAction)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val responsive = PulseResponsiveMetrics.fromWidth(maxWidth)

        // Batched GPU point grid rendered in 1 single draw call (replaces 1100+ drawCircle calls)
        if (settings.abstractDotGrid) {
            AbstractDotGridCanvas(
                modifier = Modifier.fillMaxSize(),
                dotColor = colors.textPrimary.copy(alpha = 0.08f)
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = responsive.contentMaxWidth)
                .fillMaxSize()
                .padding(horizontal = responsive.horizontalPadding, vertical = PulseTokens.Space.sm),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
            ) {
                if (!isDefaultHome) {
                    SetDefaultLauncherBanner(onClick = onRequestSetDefaultHome)
                }
            }

            if (settings.dockEnabled) {
                HomeBottomDock(
                    dockApps = dockApps,
                    maxSlots = settings.dockSlots,
                    iconCache = iconCache,
                    settings = settings,
                    onAppClick = onAppClick,
                    onAppLongClick = onAppLongClick,
                    onOpenDrawer = onOpenDrawer,
                    onAddAppToSlot = onAddAppToSlot
                )
            }
        }

        // Home Long-Press Bottom Sheet
        if (showHomeLongPressSheet) {
            ModalBottomSheet(
                onDismissRequest = { showHomeLongPressSheet = false },
                containerColor = colors.surface,
                shape = RoundedCornerShape(
                    topStart = PulseTokens.Radius.sheetTop,
                    topEnd = PulseTokens.Radius.sheetTop
                ),
                scrimColor = Color.Black.copy(alpha = 0.55f),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = PulseTokens.Space.sm)
                            .width(36.dp)
                            .height(PulseTokens.Space.xxs)
                            .background(colors.divider, RoundedCornerShape(PulseTokens.Space.xxs))
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PulseTokens.Space.lg, vertical = PulseTokens.Space.sm)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
                ) {
                    Text(
                        text = "Home",
                        color = colors.textPrimary,
                        fontSize = PulseTokens.Type.title,
                        fontWeight = PulseTokens.Type.titleWeight
                    )

                    HomeSheetOptionRow(
                        icon = Icons.Outlined.Settings,
                        title = "Settings",
                        subtitle = "Style, dock, controls & system",
                        onClick = {
                            showHomeLongPressSheet = false
                            onOpenSettings()
                        }
                    )

                    HomeSheetOptionRow(
                        icon = Icons.Outlined.Wallpaper,
                        title = "Wallpaper",
                        subtitle = "Choose from Photos or Gallery",
                        onClick = {
                            showHomeLongPressSheet = false
                            onSetWallpaper()
                            try {
                                val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(Intent.createChooser(intent, "Set Wallpaper with..."))
                            } catch (_: Exception) {
                                Toast.makeText(context, "No wallpaper app found", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(PulseTokens.Space.md))
                }
            }
        }
    }
}

@Composable
private fun HomeSheetOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalPulseColors.current
    val shape = RoundedCornerShape(PulseTokens.Radius.card)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
            .clip(shape)
            .background(colors.elevated)
            .border(1.dp, colors.divider, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.md)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = colors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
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
                fontSize = PulseTokens.Type.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun SetDefaultLauncherBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPulseColors.current
    val shape = RoundedCornerShape(PulseTokens.Radius.card)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider, shape)
            .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.sm),
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Set PULSE as Home",
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.body,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Stay pinned even after clearing RAM",
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption
            )
        }
        PulseButton(
            text = "Set Default",
            variant = PulseButtonVariant.PRIMARY,
            onClick = onClick
        )
    }
}

/**
 * Hardware-accelerated procedural coordinate grid using drawWithCache + 1 batched drawPoints call.
 */
@Composable
fun AbstractDotGridCanvas(
    modifier: Modifier = Modifier,
    dotColor: Color
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val stepPx = PulseTokens.Space.xl.toPx()
            val dotDiameter = 2.dp.toPx()
            val cols = (size.width / stepPx).toInt().coerceAtLeast(1)
            val rows = (size.height / stepPx).toInt().coerceAtLeast(1)
            val points = ArrayList<Offset>(cols * rows)

            var x = stepPx / 2f
            while (x < size.width) {
                var y = stepPx / 2f
                while (y < size.height) {
                    points.add(Offset(x, y))
                    y += stepPx
                }
                x += stepPx
            }

            onDrawBehind {
                if (points.isNotEmpty()) {
                    drawPoints(
                        points = points,
                        pointMode = PointMode.Points,
                        color = dotColor,
                        strokeWidth = dotDiameter,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HomeBottomDock(
    dockApps: List<AppItem>,
    maxSlots: Int,
    iconCache: AppIconCache,
    settings: LauncherSettings,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onOpenDrawer: () -> Unit,
    onAddAppToSlot: (Int) -> Unit
) {
    val colors = LocalPulseColors.current
    val dockSize = maxSlots.coerceIn(3, 6)
    val dockShape = RoundedCornerShape(PulseTokens.Radius.card)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (settings.showDockIndicator) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = PulseTokens.TapTarget.minWidth, minHeight = PulseTokens.TapTarget.minHeight)
                    .clip(RoundedCornerShape(PulseTokens.Radius.card))
                    .clickable { onOpenDrawer() }
                    .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.sm),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(PulseTokens.Space.xxs)
                                .clip(CircleShape)
                                .background(colors.textSecondary.copy(alpha = 0.7f))
                        )
                    }
                }
            }
        }

        // Borderless clean backdrop matching explicit user preference (no white outline on home dock)
        val dockBgModifier = when (settings.dockBackgroundStyle) {
            DockBackgroundStyle.TRANSLUCENT ->
                Modifier
                    .clip(dockShape)
                    .background(colors.surface.copy(alpha = 0.45f))
            DockBackgroundStyle.TRANSPARENT ->
                Modifier
            DockBackgroundStyle.SOLID ->
                Modifier
                    .clip(dockShape)
                    .background(colors.surface)
            DockBackgroundStyle.OUTLINE ->
                Modifier
                    .clip(dockShape)
                    .border(1.dp, colors.divider.copy(alpha = 0.45f), dockShape)
        }

        val effectiveIconSize = (44 * settings.iconScale * settings.dockScale).dp

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(dockBgModifier)
                .padding(horizontal = PulseTokens.Space.xs, vertical = PulseTokens.Space.sm),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until dockSize) {
                val app = dockApps.find { it.dockSlot == i }
                if (app != null) {
                    val interactionSource = remember(app.key) { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .defaultMinSize(minWidth = PulseTokens.TapTarget.minWidth, minHeight = PulseTokens.TapTarget.minHeight)
                            .graphicsLayer {
                                val s = if (isPressed) 0.90f else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(PulseTokens.Radius.card))
                            .background(if (isPressed) colors.textPrimary.copy(alpha = 0.14f) else Color.Transparent)
                            .combinedClickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                            .padding(PulseTokens.Space.xxs)
                    ) {
                        AppIconView(
                            packageName = app.packageName,
                            activityName = app.activityName,
                            label = app.displayLabel,
                            iconCache = iconCache,
                            size = effectiveIconSize,
                            monochrome = settings.monochromeIcons,
                            iconShape = app.customShape ?: settings.iconShape,
                            customDrawableName = app.customIconDrawableName,
                            customPackPackage = app.customIconPackPackage
                        )
                        if (settings.showDockLabels) {
                            Spacer(modifier = Modifier.height(PulseTokens.Space.xxs))
                            Text(
                                text = app.displayLabel.take(7),
                                color = colors.textPrimary,
                                fontSize = PulseTokens.Type.caption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    val slotShape = getIconShapeClip(settings.iconShape, effectiveIconSize)
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = PulseTokens.TapTarget.minWidth, minHeight = PulseTokens.TapTarget.minHeight)
                            .size(effectiveIconSize)
                            .clip(slotShape)
                            .background(colors.elevated.copy(alpha = 0.45f))
                            .clickable { onAddAppToSlot(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            color = colors.textSecondary,
                            fontSize = PulseTokens.Type.title,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
