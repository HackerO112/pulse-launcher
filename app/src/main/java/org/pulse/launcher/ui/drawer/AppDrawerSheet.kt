package org.pulse.launcher.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.StateFlow
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.model.IconShape
import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.data.repository.DrawerSortMode
import org.pulse.launcher.data.repository.DrawerSorter
import org.pulse.launcher.ui.components.AppIconView
import org.pulse.launcher.ui.components.MonochromeDivider
import org.pulse.launcher.ui.components.PulseCarousel
import org.pulse.launcher.ui.components.PulseChip
import org.pulse.launcher.ui.components.PulseEmptyState
import org.pulse.launcher.ui.components.PulseFab
import org.pulse.launcher.ui.components.PulseIconButton
import org.pulse.launcher.ui.components.PulseSkeletonGrid
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.LocalPulseSettings
import org.pulse.launcher.ui.theme.PulseResponsiveMetrics
import org.pulse.launcher.ui.theme.PulseTokens

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppDrawerSheet(
    drawerApps: List<AppItem>,
    allApps: List<AppItem>,
    favoriteApps: List<AppItem>,
    recentAppsFlow: StateFlow<List<AppItem>>,
    isAppsLoaded: Boolean,
    iconCache: AppIconCache,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalPulseColors.current
    val settings = LocalPulseSettings.current
    val recentApps by recentAppsFlow.collectAsState()
    val gridState = rememberLazyGridState()
    var sortMode by rememberSaveable { mutableStateOf(DrawerSortMode.ALPHABETICAL) }
    val sortedApps = remember(allApps, drawerApps, sortMode) {
        val source = if (allApps.isNotEmpty()) allApps else drawerApps
        DrawerSorter.sort(source, sortMode)
    }

    BackHandler {
        onClose()
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y > 60f && gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0) {
                    onClose()
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (available.y > 1000f && gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0) {
                    onClose()
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    // Opaque overlayBackground allows PowerVR GE8322 to cull underlying home/wallpaper layers cleanly
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.overlayBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .nestedScroll(nestedScrollConnection),
        contentAlignment = Alignment.TopCenter
    ) {
        val responsive = PulseResponsiveMetrics.fromWidth(maxWidth)
        val effectiveColumns = (settings.gridColumns + responsive.adaptiveExtraColumns).coerceIn(3, 6)

        Column(
            modifier = Modifier
                .widthIn(max = responsive.contentMaxWidth)
                .fillMaxSize()
        ) {
            // Drag Handle + Drawer Header Bar (>=44dp touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var dismissed = false
                        detectVerticalDragGestures(
                            onDragStart = { dismissed = false },
                            onVerticalDrag = { _, dragAmount ->
                                if (!dismissed && dragAmount > 28f) {
                                    dismissed = true
                                    onClose()
                                }
                            }
                        )
                    }
                    .padding(horizontal = responsive.horizontalPadding, vertical = PulseTokens.Space.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
            ) {
                PulseIconButton(
                    icon = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Close Drawer",
                    onClick = onClose
                )

                // Interactive Search Trigger Button (clear affordance, not flat text)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                        .clip(RoundedCornerShape(PulseTokens.Radius.control))
                        .background(colors.surface)
                        .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control))
                        .clickable { onOpenSearch() }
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
                    Text(
                        text = "Search apps...",
                        color = colors.textSecondary,
                        fontSize = PulseTokens.Type.body,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${drawerApps.size}",
                        color = colors.textPrimary,
                        fontSize = PulseTokens.Type.caption,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            if (sortedApps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = responsive.horizontalPadding, vertical = PulseTokens.Space.xxs),
                    horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerSortMode.entries.forEach { mode ->
                        PulseChip(
                            label = mode.label,
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.xs))

            // Main Drawer Body: Skeleton Loading -> Empty State -> Apps Grid (Zero A-Z scrubber per user request)
            when {
                !isAppsLoaded && drawerApps.isEmpty() -> {
                    PulseSkeletonGrid(columns = effectiveColumns, rows = 4)
                }
                drawerApps.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = responsive.horizontalPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        PulseEmptyState(
                            icon = Icons.Outlined.Apps,
                            message = "All applications are hidden.",
                            ctaLabel = "Manage in Studio",
                            onCtaClick = onOpenSettings
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(effectiveColumns),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = responsive.horizontalPadding),
                        contentPadding = PaddingValues(top = PulseTokens.Space.xs, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.md),
                        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        // Recent Quick-Launch Snap Carousel
                        if (recentApps.isNotEmpty()) {
                            item(span = { GridItemSpan(effectiveColumns) }, contentType = "recent_carousel") {
                                Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)) {
                                    Text(
                                        text = "Recent",
                                        color = colors.textPrimary,
                                        fontSize = PulseTokens.Type.title,
                                        fontWeight = PulseTokens.Type.titleWeight
                                    )
                                    PulseCarousel {
                                        items(
                                            items = recentApps,
                                            key = { "rec_${it.key}" },
                                            contentType = { "recent_card" }
                                        ) { app ->
                                            val cardShape = RoundedCornerShape(PulseTokens.Radius.card)
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .width(80.dp)
                                                    .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                                                    .clip(cardShape)
                                                    .background(colors.surface)
                                                    .border(1.dp, colors.divider, cardShape)
                                                    .combinedClickable(
                                                        onClick = { onAppClick(app) },
                                                        onLongClick = { onAppLongClick(app) }
                                                    )
                                                    .padding(PulseTokens.Space.xs)
                                            ) {
                                                AppIconView(
                                                    packageName = app.packageName,
                                                    activityName = app.activityName,
                                                    label = app.displayLabel,
                                                    iconCache = iconCache,
                                                    size = (44 * settings.iconScale).dp,
                                                    monochrome = settings.monochromeIcons,
                                                    iconShape = app.customShape ?: settings.iconShape,
                                                    customDrawableName = app.customIconDrawableName,
                                                    customPackPackage = app.customIconPackPackage
                                                )
                                                Spacer(modifier = Modifier.height(PulseTokens.Space.xxs))
                                                Text(
                                                    text = app.displayLabel,
                                                    color = colors.textPrimary,
                                                    fontSize = PulseTokens.Type.caption,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(PulseTokens.Space.xs))
                                    MonochromeDivider()
                                }
                            }
                        }

                        // Favorites Section
                        if (favoriteApps.isNotEmpty()) {
                            item(span = { GridItemSpan(effectiveColumns) }, contentType = "section_header") {
                                Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)) {
                                    Text(
                                        text = "Favorites",
                                        color = colors.textPrimary,
                                        fontSize = PulseTokens.Type.title,
                                        fontWeight = PulseTokens.Type.titleWeight
                                    )
                                    MonochromeDivider()
                                }
                            }

                            items(
                                items = favoriteApps,
                                key = { "fav_${it.key}" },
                                contentType = { "app_item" }
                            ) { app ->
                                DrawerAppItem(
                                    app = app,
                                    iconCache = iconCache,
                                    monochrome = settings.monochromeIcons,
                                    globalShape = settings.iconShape,
                                    iconScale = settings.iconScale,
                                    onClick = { onAppClick(app) },
                                    onLongClick = { onAppLongClick(app) }
                                )
                            }
                        }

                        // All Applications Header
                        item(span = { GridItemSpan(effectiveColumns) }, contentType = "section_header") {
                            Column(
                                modifier = Modifier.padding(top = PulseTokens.Space.xs),
                                verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                            ) {
                                Text(
                                    text = "All Apps",
                                    color = colors.textPrimary,
                                    fontSize = PulseTokens.Type.title,
                                    fontWeight = PulseTokens.Type.titleWeight
                                )
                                MonochromeDivider()
                            }
                        }

                        // Main Apps Grid
                        items(
                            items = sortedApps,
                            key = { it.key },
                            contentType = { "app_item" }
                        ) { app ->
                            DrawerAppItem(
                                app = app,
                                iconCache = iconCache,
                                monochrome = settings.monochromeIcons,
                                globalShape = settings.iconShape,
                                iconScale = settings.iconScale,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                        }
                    }
                }
            }
        }

        // Thumb-friendly Floating Action Button (Quick Search)
        PulseFab(
            icon = Icons.Outlined.Search,
            contentDescription = "Quick Search",
            onClick = onOpenSearch,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(PulseTokens.Space.md)
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppItem(
    app: AppItem,
    iconCache: AppIconCache,
    monochrome: Boolean,
    globalShape: IconShape,
    iconScale: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalPulseColors.current
    val iconSize = (48 * iconScale).dp
    val interactionSource = remember(app.key) { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .defaultMinSize(minWidth = PulseTokens.TapTarget.minWidth, minHeight = PulseTokens.TapTarget.minHeight)
            .graphicsLayer {
                val s = if (isPressed) 0.92f else 1f
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(PulseTokens.Radius.card))
            .background(if (isPressed) colors.elevated else Color.Transparent)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = PulseTokens.Space.xs, horizontal = PulseTokens.Space.xxs)
    ) {
        AppIconView(
            packageName = app.packageName,
            activityName = app.activityName,
            label = app.displayLabel,
            iconCache = iconCache,
            size = iconSize,
            monochrome = monochrome,
            iconShape = app.customShape ?: globalShape,
            customDrawableName = app.customIconDrawableName,
            customPackPackage = app.customIconPackPackage
        )

        Spacer(modifier = Modifier.height(PulseTokens.Space.xs))

        Text(
            text = app.displayLabel,
            color = colors.textPrimary,
            fontSize = PulseTokens.Type.caption,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
