package org.pulse.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.outlined.Launch
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.content.pm.ShortcutInfo
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.LocalPulseSettings
import org.pulse.launcher.ui.theme.PulseTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenu(
    app: AppItem,
    iconCache: AppIconCache,
    dockApps: List<AppItem> = emptyList(),
    maxDockSlots: Int = 5,
    shortcuts: List<ShortcutInfo> = emptyList(),
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleHide: () -> Unit,
    onAddToDock: (Int) -> Unit,
    onRemoveFromDock: () -> Unit,
    onEditApp: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onLaunchShortcut: (String) -> Unit
) {
    val colors = LocalPulseColors.current
    val settings = LocalPulseSettings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSlotChooser by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = PulseTokens.Radius.sheetTop, topEnd = PulseTokens.Radius.sheetTop),
        scrimColor = colors.overlayBackground.copy(alpha = 0.72f),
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PulseTokens.Space.lg, vertical = PulseTokens.Space.sm)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
        ) {
            // App Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.md),
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIconView(
                    packageName = app.packageName,
                    activityName = app.activityName,
                    label = app.displayLabel,
                    iconCache = iconCache,
                    size = 52.dp,
                    monochrome = settings.monochromeIcons,
                    iconShape = app.customShape ?: settings.iconShape,
                    customDrawableName = app.customIconDrawableName,
                    customPackPackage = app.customIconPackPackage
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.displayLabel,
                        color = colors.textPrimary,
                        fontSize = PulseTokens.Type.title,
                        fontWeight = PulseTokens.Type.titleWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (app.isSystemApp) "System app" else "App",
                        color = colors.textSecondary,
                        fontSize = PulseTokens.Type.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            MonochromeDivider()

            if (shortcuts.isNotEmpty()) {
                Text(
                    text = "Quick actions",
                    color = colors.textSecondary,
                    fontSize = PulseTokens.Type.caption,
                    fontWeight = FontWeight.Medium
                )
                shortcuts.forEach { shortcut ->
                    MenuActionItem(
                        icon = Icons.AutoMirrored.Outlined.Launch,
                        title = shortcut.shortLabel.toString(),
                        subtitle = "Open directly",
                        onClick = {
                            onDismiss()
                            onLaunchShortcut(shortcut.id)
                        }
                    )
                }
                MonochromeDivider()
            }

            MenuActionItem(
                icon = Icons.Outlined.Edit,
                title = "Customize",
                subtitle = "Change name, shape, or icon",
                onClick = {
                    onDismiss()
                    onEditApp()
                }
            )

            MenuActionItem(
                icon = if (app.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                title = if (app.isFavorite) "Remove Favorite" else "Add to Favorites",
                subtitle = "Show at the top of drawer",
                onClick = {
                    onToggleFavorite()
                    onDismiss()
                }
            )

            if (app.isDock) {
                MenuActionItem(
                    icon = Icons.Outlined.RemoveCircleOutline,
                    title = "Remove from Dock",
                    subtitle = "Unpin from slot ${app.dockSlot + 1}",
                    onClick = {
                        onRemoveFromDock()
                        onDismiss()
                    }
                )
            } else {
                val emptySlot = (0 until maxDockSlots).firstOrNull { slot -> dockApps.none { it.dockSlot == slot } }
                MenuActionItem(
                    icon = Icons.Outlined.AddCircleOutline,
                    title = "Add to Dock",
                    subtitle = if (emptySlot != null) "Pin to slot ${emptySlot + 1}" else "Choose a slot to replace",
                    onClick = {
                        if (emptySlot != null) {
                            onAddToDock(emptySlot)
                            onDismiss()
                        } else {
                            showSlotChooser = !showSlotChooser
                        }
                    }
                )

                if (showSlotChooser) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(PulseTokens.Radius.card))
                            .background(colors.overlayBackground)
                            .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.card))
                            .padding(PulseTokens.Space.sm),
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        Text(
                            text = "Choose a slot",
                            color = colors.textSecondary,
                            fontSize = PulseTokens.Type.caption,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                        ) {
                            for (slot in 0 until maxDockSlots) {
                                val currentApp = dockApps.find { it.dockSlot == slot }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(
                                            minWidth = PulseTokens.TapTarget.minWidth,
                                            minHeight = PulseTokens.TapTarget.minHeight
                                        )
                                        .clip(RoundedCornerShape(PulseTokens.Radius.control))
                                        .background(colors.elevated)
                                        .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control))
                                        .clickable {
                                            onAddToDock(slot)
                                            onDismiss()
                                        }
                                        .padding(PulseTokens.Space.xs),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${slot + 1}",
                                            color = colors.textPrimary,
                                            fontSize = PulseTokens.Type.body,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = currentApp?.displayLabel?.take(4) ?: "Empty",
                                            color = colors.textSecondary,
                                            fontSize = PulseTokens.Type.caption,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MenuActionItem(
                icon = Icons.Outlined.Info,
                title = "App Info",
                subtitle = "Permissions & storage",
                onClick = {
                    onOpenAppInfo()
                    onDismiss()
                }
            )

            MenuActionItem(
                icon = if (app.isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                title = if (app.isHidden) "Unhide App" else "Hide App",
                subtitle = "Show or hide in drawer",
                onClick = {
                    onToggleHide()
                    onDismiss()
                }
            )

            MenuActionItem(
                icon = Icons.Outlined.Delete,
                title = if (app.isSystemApp) "Manage App" else "Uninstall",
                subtitle = if (app.isSystemApp) "Open system settings" else "Remove from device",
                isDestructive = !app.isSystemApp,
                onClick = {
                    onUninstall()
                    onDismiss()
                }
            )

            Spacer(modifier = Modifier.height(PulseTokens.Space.md))
        }
    }
}

@Composable
private fun MenuActionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalPulseColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(PulseTokens.Radius.card)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
            .graphicsLayer {
                val s = if (isPressed) 0.98f else 1f
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(
                when {
                    isPressed -> colors.elevated
                    isDestructive -> colors.errorContainer.copy(alpha = 0.55f)
                    else -> colors.overlayBackground
                }
            )
            .border(
                1.dp,
                when {
                    isPressed -> colors.textPrimary
                    isDestructive -> colors.error.copy(alpha = 0.45f)
                    else -> colors.divider
                },
                shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.md)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (isDestructive) colors.error else colors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isDestructive) colors.error else colors.textPrimary,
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
