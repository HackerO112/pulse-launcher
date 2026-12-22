package org.pulse.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.data.repository.AppSearchMatcher
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.LocalPulseSettings
import org.pulse.launcher.ui.theme.PulseTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DockSlotPickerSheet(
    slotIndex: Int = 0,
    title: String = "Choose App",
    subtitle: String? = null,
    allApps: List<AppItem>,
    isLoading: Boolean = false,
    iconCache: AppIconCache,
    onAppSelected: (AppItem) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalPulseColors.current
    val settings = LocalPulseSettings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filteredApps = remember(allApps, query) {
        if (query.isBlank()) {
            allApps.filter { !it.isHidden }
        } else {
            AppSearchMatcher.filterAndSort(allApps, query)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = PulseTokens.Radius.sheetTop, topEnd = PulseTokens.Radius.sheetTop),
        scrimColor = colors.overlayBackground.copy(alpha = 0.75f),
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
                .fillMaxHeight(0.85f)
                .padding(horizontal = PulseTokens.Space.md)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = PulseTokens.Space.sm)) {
                    Text(
                        text = title,
                        color = colors.textPrimary,
                        fontSize = PulseTokens.Type.title,
                        fontWeight = PulseTokens.Type.titleWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle ?: "Selecting application for dock slot ${slotIndex + 1}",
                        color = colors.textSecondary,
                        fontSize = PulseTokens.Type.body,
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

            Spacer(modifier = Modifier.height(PulseTokens.Space.md))

            // Search filter input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                    .clip(RoundedCornerShape(PulseTokens.Radius.control))
                    .background(colors.overlayBackground)
                    .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control))
                    .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search app to pin...",
                            color = colors.textSecondary,
                            fontSize = PulseTokens.Type.body
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = PulseTokens.Type.body,
                            fontFamily = FontFamily.SansSerif
                        ),
                        cursorBrush = SolidColor(colors.textPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    PulseIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Clear query",
                        onClick = { query = "" },
                        shape = CircleShape
                    )
                }
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            Text(
                text = "${filteredApps.size} apps",
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(PulseTokens.Space.xs))
            MonochromeDivider()
            Spacer(modifier = Modifier.height(PulseTokens.Space.xs))

            when {
                isLoading && allApps.isEmpty() -> {
                    PulseSkeletonRows(rowCount = 5, modifier = Modifier.weight(1f))
                }
                filteredApps.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        PulseEmptyState(
                            icon = Icons.Outlined.SearchOff,
                            message = if (query.isBlank()) "No launchable apps detected yet." else "No apps matched \"$query\".",
                            ctaLabel = "Clear Filter",
                            onCtaClick = { query = "" }
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        items(filteredApps, key = { it.key }) { app ->
                            val rowShape = RoundedCornerShape(PulseTokens.Radius.card)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                                    .clip(rowShape)
                                    .background(colors.overlayBackground)
                                    .border(1.dp, colors.divider, rowShape)
                                    .clickable { onAppSelected(app) }
                                    .padding(horizontal = PulseTokens.Space.sm, vertical = PulseTokens.Space.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
                            ) {
                                AppIconView(
                                    packageName = app.packageName,
                                    activityName = app.activityName,
                                    label = app.displayLabel,
                                    iconCache = iconCache,
                                    size = 44.dp,
                                    monochrome = settings.monochromeIcons,
                                    iconShape = app.customShape ?: settings.iconShape,
                                    customDrawableName = app.customIconDrawableName,
                                    customPackPackage = app.customIconPackPackage
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.displayLabel,
                                        color = colors.textPrimary,
                                        fontSize = PulseTokens.Type.body,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (app.isDock) {
                                        Text(
                                            text = "Slot ${app.dockSlot + 1}",
                                            color = colors.textSecondary,
                                            fontSize = PulseTokens.Type.caption,
                                            maxLines = 1
                                        )
                                    }
                                }

                                PulseButton(
                                    text = "Select",
                                    variant = PulseButtonVariant.PRIMARY,
                                    onClick = { onAppSelected(app) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
