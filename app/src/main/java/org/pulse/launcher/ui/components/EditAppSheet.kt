package org.pulse.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.model.IconShape
import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.data.repository.IconPackInfo
import org.pulse.launcher.data.repository.IconPackManager
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.LocalPulseSettings
import org.pulse.launcher.ui.theme.PulseTokens

private val PRESET_GLYPHS = listOf(
    "★", "✦", "▲", "▼", "◆", "●", "■", "⬡",
    "⬢", "◉", "◎", "◈", "◬", "▦", "▤", "✚",
    "✕", "⌕", "⟨", "⟩", "⟦", "⟧", "☰", "☵",
    "⚑", "⋮", "⋯", "⌁", "⎔", "⏣", "⌬", "⌖"
)

enum class IconTab(val title: String) {
    PACK_ICONS("Pack"),
    GLYPHS("Symbols"),
    DEFAULT("Original")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAppSheet(
    app: AppItem,
    iconCache: AppIconCache,
    iconPackManager: IconPackManager,
    onSave: (customLabel: String?, customDrawableName: String?, customPackPackage: String?, customShape: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalPulseColors.current
    val settings = LocalPulseSettings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var customLabelText by remember { mutableStateOf(app.displayLabel) }
    var selectedDrawableName by remember { mutableStateOf(app.customIconDrawableName) }
    var selectedPackPackage by remember { mutableStateOf(app.customIconPackPackage) }
    var selectedShape by remember { mutableStateOf<IconShape?>(app.customShape) }

    var selectedTab by remember { mutableStateOf(IconTab.PACK_ICONS) }
    var packIconsList by remember { mutableStateOf<List<String>>(emptyList()) }
    var packsLoading by remember { mutableStateOf(true) }
    var iconSearchQuery by remember { mutableStateOf("") }
    var installedPacks by remember { mutableStateOf<List<IconPackInfo>>(emptyList()) }
    var activePackForPicker by remember { mutableStateOf(iconPackManager.getCurrentPackPackage() ?: "") }

    LaunchedEffect(Unit) {
        packsLoading = true
        val packs = iconPackManager.getInstalledIconPacks()
        installedPacks = packs
        val targetPack = activePackForPicker.ifBlank { packs.firstOrNull()?.packageName ?: "" }
        if (targetPack.isNotBlank()) {
            activePackForPicker = targetPack
            packIconsList = iconPackManager.getAvailableIconsForPack(targetPack)
        } else if (selectedDrawableName?.startsWith("glyph:") == true) {
            selectedTab = IconTab.GLYPHS
        } else {
            selectedTab = IconTab.DEFAULT
        }
        packsLoading = false
    }

    LaunchedEffect(activePackForPicker) {
        if (activePackForPicker.isNotBlank()) {
            packsLoading = true
            packIconsList = iconPackManager.getAvailableIconsForPack(activePackForPicker)
            packsLoading = false
        }
    }

    val filteredPackIcons = remember(packIconsList, iconSearchQuery) {
        if (iconSearchQuery.isBlank()) {
            packIconsList.take(60)
        } else {
            packIconsList.filter { it.contains(iconSearchQuery, ignoreCase = true) }.take(60)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = PulseTokens.Radius.sheetTop, topEnd = PulseTokens.Radius.sheetTop),
        scrimColor = colors.overlayBackground.copy(alpha = 0.8f),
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
                .fillMaxHeight(0.92f)
                .padding(horizontal = PulseTokens.Space.md)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = PulseTokens.Space.sm)) {
                    Text(
                        text = "Customize",
                        color = colors.textPrimary,
                        fontSize = PulseTokens.Type.title,
                        fontWeight = PulseTokens.Type.titleWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                PulseIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close",
                    onClick = onDismiss,
                    shape = CircleShape
                )
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            // Hero Preview Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(PulseTokens.Radius.card))
                    .background(colors.overlayBackground)
                    .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.card))
                    .padding(PulseTokens.Space.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.md)
            ) {
                AppIconView(
                    packageName = app.packageName,
                    activityName = app.activityName,
                    label = customLabelText.ifBlank { app.label },
                    iconCache = iconCache,
                    size = 56.dp,
                    monochrome = settings.monochromeIcons,
                    iconShape = selectedShape ?: settings.iconShape,
                    customDrawableName = selectedDrawableName,
                    customPackPackage = selectedPackPackage
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customLabelText.ifBlank { app.label },
                        color = colors.textPrimary,
                        fontSize = PulseTokens.Type.title,
                        fontWeight = PulseTokens.Type.titleWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val iconDesc = when {
                        selectedDrawableName?.startsWith("glyph:") == true ->
                            "Glyph: ${selectedDrawableName?.removePrefix("glyph:")}"
                        !selectedDrawableName.isNullOrBlank() -> "Custom: $selectedDrawableName"
                        else -> "Original App Icon"
                    }
                    Text(
                        text = "$iconDesc • ${selectedShape?.label ?: settings.iconShape.label}",
                        color = colors.textSecondary,
                        fontSize = PulseTokens.Type.caption,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            // Label Input Field (Form control)
            Text(
                text = "Name",
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(PulseTokens.Space.xs))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                    .clip(RoundedCornerShape(PulseTokens.Radius.control))
                    .background(colors.overlayBackground)
                    .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control))
                    .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
            ) {
                BasicTextField(
                    value = customLabelText,
                    onValueChange = { customLabelText = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.textPrimary,
                        fontSize = PulseTokens.Type.body,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
                    ),
                    cursorBrush = SolidColor(colors.textPrimary),
                    modifier = Modifier.weight(1f)
                )

                if (customLabelText != app.label) {
                    PulseButton(
                        text = "Reset",
                        onClick = { customLabelText = app.label }
                    )
                }
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            // Shape Carousel Chips (>= 44dp height)
            Text(
                text = "Shape",
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(PulseTokens.Space.xs))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs),
                contentPadding = PaddingValues(horizontal = PulseTokens.Space.xxs),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    PulseChip(
                        label = "Global (${settings.iconShape.label})",
                        selected = selectedShape == null,
                        onClick = { selectedShape = null }
                    )
                }

                items(IconShape.entries.filter { it != IconShape.FREEFORM }) { shape ->
                    PulseChip(
                        label = shape.label,
                        selected = selectedShape == shape,
                        onClick = { selectedShape = shape }
                    )
                }
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            // Icon Source Segmented Control
            Text(
                text = "Icon",
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(PulseTokens.Space.xs))

            PulseSegmentedControl(
                options = IconTab.entries,
                selectedOption = selectedTab,
                labelProvider = { it.title },
                onOptionSelected = { tab ->
                    selectedTab = tab
                    if (tab == IconTab.DEFAULT) {
                        selectedDrawableName = null
                        selectedPackPackage = null
                    }
                }
            )

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            // Tab Content
            when (selectedTab) {
                IconTab.PACK_ICONS -> {
                    if (installedPacks.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                        ) {
                            items(installedPacks) { pack ->
                                PulseChip(
                                    label = pack.label,
                                    selected = activePackForPicker == pack.packageName,
                                    onClick = { activePackForPicker = pack.packageName }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(PulseTokens.Space.xs))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                            .clip(RoundedCornerShape(PulseTokens.Radius.control))
                            .background(colors.overlayBackground)
                            .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control))
                            .padding(horizontal = PulseTokens.Space.sm, vertical = PulseTokens.Space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (iconSearchQuery.isEmpty()) {
                                Text(
                                    text = "Search icons...",
                                    color = colors.textSecondary,
                                    fontSize = PulseTokens.Type.body,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = iconSearchQuery,
                                onValueChange = { iconSearchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = colors.textPrimary,
                                    fontSize = PulseTokens.Type.body,
                                    fontFamily = FontFamily.Monospace
                                ),
                                cursorBrush = SolidColor(colors.textPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (iconSearchQuery.isNotEmpty()) {
                            PulseIconButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                onClick = { iconSearchQuery = "" },
                                shape = CircleShape
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(PulseTokens.Space.xs))

                    when {
                        packsLoading -> {
                            PulseSkeletonRows(rowCount = 3, modifier = Modifier.weight(1f))
                        }
                        filteredPackIcons.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .heightIn(min = 140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PulseEmptyState(
                                    icon = Icons.Outlined.Palette,
                                    message = if (packIconsList.isEmpty()) {
                                        "No icon pack installed."
                                    } else {
                                        "No icons match \"$iconSearchQuery\"."
                                    },
                                    ctaLabel = if (packIconsList.isEmpty()) "Use Symbols" else "Clear",
                                    onCtaClick = {
                                        if (packIconsList.isEmpty()) {
                                            selectedTab = IconTab.GLYPHS
                                        } else {
                                            iconSearchQuery = ""
                                        }
                                    }
                                )
                            }
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(5),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs),
                                verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                            ) {
                                items(filteredPackIcons) { drawableName ->
                                    val isSelected = selectedDrawableName == drawableName
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(PulseTokens.Radius.control))
                                            .background(if (isSelected) colors.elevated else colors.overlayBackground)
                                            .border(
                                                1.5.dp,
                                                if (isSelected) colors.textPrimary else colors.divider,
                                                RoundedCornerShape(PulseTokens.Radius.control)
                                            )
                                            .clickable {
                                                selectedDrawableName = drawableName
                                                selectedPackPackage = activePackForPicker
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppIconView(
                                            packageName = app.packageName,
                                            activityName = app.activityName,
                                            label = app.label,
                                            iconCache = iconCache,
                                            size = 36.dp,
                                            monochrome = settings.monochromeIcons,
                                            iconShape = settings.iconShape,
                                            customDrawableName = drawableName,
                                            customPackPackage = activePackForPicker
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                IconTab.GLYPHS -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs),
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        items(PRESET_GLYPHS) { glyph ->
                            val isSelected = selectedDrawableName == "glyph:$glyph"
                            Box(
                                modifier = Modifier
                                    .size(PulseTokens.TapTarget.min)
                                    .clip(RoundedCornerShape(PulseTokens.Radius.control))
                                    .background(if (isSelected) colors.textPrimary else colors.overlayBackground)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.textPrimary else colors.divider,
                                        RoundedCornerShape(PulseTokens.Radius.control)
                                    )
                                    .clickable {
                                        selectedDrawableName = "glyph:$glyph"
                                        selectedPackPackage = ""
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = glyph,
                                    color = if (isSelected) colors.overlayBackground else colors.textPrimary,
                                    fontSize = PulseTokens.Type.title,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                IconTab.DEFAULT -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
                        ) {
                            AppIconView(
                                packageName = app.packageName,
                                activityName = app.activityName,
                                label = app.label,
                                iconCache = iconCache,
                                size = 64.dp,
                                monochrome = settings.monochromeIcons,
                                iconShape = settings.iconShape
                            )
                            Text(
                                text = "Original Application Icon",
                                color = colors.textSecondary,
                                fontSize = PulseTokens.Type.body,
                                fontFamily = FontFamily.Monospace
                            )
                            PulseButton(
                                text = "Use Original",
                                onClick = {
                                    selectedDrawableName = null
                                    selectedPackPackage = null
                                    selectedShape = null
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            // Primary / Secondary Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = PulseTokens.Space.md),
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
            ) {
                PulseButton(
                    text = "Cancel",
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                )

                PulseButton(
                    text = "Save",
                    variant = PulseButtonVariant.PRIMARY,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val finalLabel = customLabelText.trim().takeIf { it != app.label && it.isNotBlank() }
                        onSave(finalLabel, selectedDrawableName, selectedPackPackage, selectedShape?.name)
                    }
                )
            }
        }
    }
}
