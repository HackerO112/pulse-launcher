package org.pulse.launcher.ui.search

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.data.repository.AppSearchMatcher
import org.pulse.launcher.data.repository.UniversalSearchManager
import org.pulse.launcher.data.repository.UniversalSearchResults
import org.pulse.launcher.ui.components.AppIconView
import org.pulse.launcher.ui.components.MonochromeDivider
import org.pulse.launcher.ui.components.PulseButton
import org.pulse.launcher.ui.components.PulseButtonVariant
import org.pulse.launcher.ui.components.PulseChip
import org.pulse.launcher.ui.components.PulseEmptyState
import org.pulse.launcher.ui.components.PulseErrorState
import org.pulse.launcher.ui.components.PulseIconButton
import org.pulse.launcher.ui.components.PulseSkeletonRows
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.LocalPulseSettings
import org.pulse.launcher.ui.theme.PulseResponsiveMetrics
import org.pulse.launcher.ui.theme.PulseTokens
import java.util.Locale

enum class SearchFilter(
    val label: String,
    val includesContacts: Boolean = false,
    val includesFiles: Boolean = false
) {
    ALL("All", includesContacts = true, includesFiles = true),
    APPS("Apps"),
    CONTACTS("Contacts", includesContacts = true),
    FILES("Files", includesFiles = true),
    SETTINGS("Settings")
}

private fun getSettingIcon(intentAction: String): ImageVector {
    return when (intentAction) {
        Settings.ACTION_WIFI_SETTINGS -> Icons.Outlined.Wifi
        Settings.ACTION_BLUETOOTH_SETTINGS -> Icons.Outlined.Bluetooth
        Settings.ACTION_DISPLAY_SETTINGS -> Icons.Outlined.BrightnessMedium
        Settings.ACTION_SOUND_SETTINGS -> Icons.AutoMirrored.Outlined.VolumeUp
        Settings.ACTION_BATTERY_SAVER_SETTINGS -> Icons.Outlined.BatteryChargingFull
        Settings.ACTION_INTERNAL_STORAGE_SETTINGS -> Icons.Outlined.SdStorage
        Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS -> Icons.Outlined.Apps
        Settings.ACTION_DATE_SETTINGS -> Icons.Outlined.Schedule
        Settings.ACTION_ACCESSIBILITY_SETTINGS -> Icons.Outlined.AccessibilityNew
        Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
        Settings.ACTION_HOME_SETTINGS -> Icons.Outlined.Home
        Intent.ACTION_SET_WALLPAPER -> Icons.Outlined.Wallpaper
        Settings.ACTION_WIRELESS_SETTINGS -> Icons.Outlined.SignalCellularAlt
        else -> Icons.Outlined.Settings
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SearchOverlay(
    allApps: List<AppItem>,
    iconCache: AppIconCache,
    searchManager: UniversalSearchManager,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalPulseColors.current
    val settings = LocalPulseSettings.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(SearchFilter.ALL) }
    var searchResults by remember { mutableStateOf(UniversalSearchResults()) }
    var retryNonce by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    BackHandler {
        onClose()
    }

    val contactPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            scope.launch {
                searchResults = searchManager.searchUniversal(
                    query,
                    allApps,
                    includeContacts = selectedFilter.includesContacts,
                    includeFiles = selectedFilter.includesFiles
                )
            }
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) {
            scope.launch {
                searchResults = searchManager.searchUniversal(
                    query,
                    allApps,
                    includeContacts = selectedFilter.includesContacts,
                    includeFiles = selectedFilter.includesFiles
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(query, allApps, retryNonce, selectedFilter) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            searchResults = UniversalSearchResults(
                hasContactsPermission = selectedFilter.includesContacts && searchManager.hasContactsPermission(),
                hasStoragePermission = selectedFilter.includesFiles && searchManager.hasStoragePermission(),
                isLoading = false
            )
        } else {
            val includesApps = selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.APPS
            val includesSettings = selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.SETTINGS
            val hasContactsPermission = selectedFilter.includesContacts && searchManager.hasContactsPermission()
            val hasStoragePermission = selectedFilter.includesFiles && searchManager.hasStoragePermission()
            val instantApps = if (includesApps) {
                AppSearchMatcher.filterAndSort(allApps, trimmed).take(8)
            } else {
                emptyList()
            }
            val instantSettings = if (includesSettings) searchManager.searchSettings(trimmed) else emptyList()
            searchResults = searchResults.copy(
                apps = instantApps,
                contacts = emptyList(),
                files = emptyList(),
                settings = instantSettings,
                hasContactsPermission = hasContactsPermission,
                hasStoragePermission = hasStoragePermission,
                isLoading = hasContactsPermission || hasStoragePermission,
                errorMessage = null
            )

            if (hasContactsPermission || hasStoragePermission) {
                delay(160)
                searchResults = searchManager.searchUniversal(
                    query,
                    allApps,
                    includeContacts = selectedFilter.includesContacts,
                    includeFiles = selectedFilter.includesFiles
                )
            } else {
                searchResults = searchResults.copy(isLoading = false)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.overlayBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val responsive = PulseResponsiveMetrics.fromWidth(maxWidth)

        Column(
            modifier = Modifier
                .widthIn(max = responsive.contentMaxWidth)
                .fillMaxSize()
                .padding(horizontal = responsive.horizontalPadding)
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var dismissed = false
                        detectVerticalDragGestures(
                            onDragStart = { dismissed = false },
                            onVerticalDrag = { _, dragAmount ->
                                if (!dismissed && dragAmount < -24f) {
                                    dismissed = true
                                    onClose()
                                }
                            }
                        )
                    }
                    .padding(top = PulseTokens.Space.xs, bottom = PulseTokens.Space.xs),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(PulseTokens.Space.xxs)
                        .clip(RoundedCornerShape(PulseTokens.Space.xxs))
                        .background(colors.divider)
                )
            }

            // Search Bar Input Row (>=44dp target for clear / close actions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                    .clip(RoundedCornerShape(PulseTokens.Radius.control))
                    .background(colors.surface)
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
                            text = "Find apps, contacts, files, settings...",
                            color = colors.textSecondary,
                            fontSize = PulseTokens.Type.body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = PulseTokens.Type.body,
                            fontWeight = FontWeight.Medium
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(colors.textPrimary)
                    )
                }

                PulseIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = if (query.isNotEmpty()) "Clear search" else "Close search",
                    onClick = { if (query.isNotEmpty()) query = "" else onClose() },
                    shape = CircleShape
                )
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))

            // Filter Chips Row (>= 44dp height)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(SearchFilter.entries) { filter ->
                    PulseChip(
                        label = filter.label,
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter }
                    )
                }
            }

            Spacer(modifier = Modifier.height(PulseTokens.Space.sm))
            MonochromeDivider()

            when {
                query.isBlank() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        PulseEmptyState(
                            icon = Icons.Outlined.Search,
                            message = "Type to search apps, contacts, files & settings.",
                            ctaLabel = "Close Search",
                            onCtaClick = onClose
                        )
                    }
                }
                searchResults.isLoading && searchResults.isEmpty -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .padding(top = PulseTokens.Space.md)
                    ) {
                        PulseSkeletonRows(rowCount = 4)
                    }
                }
                searchResults.errorMessage != null && searchResults.isEmpty -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        PulseErrorState(
                            message = searchResults.errorMessage ?: "Search query failed.",
                            retryLabel = "Retry Search",
                            onRetry = { retryNonce++ }
                        )
                    }
                }
                searchResults.isEmpty -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        PulseEmptyState(
                            icon = Icons.Outlined.SearchOff,
                            message = "No results found for \"$query\".",
                            ctaLabel = "Search Web",
                            onCtaClick = { searchManager.searchWeb(query) }
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = PulseTokens.Space.sm),
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
                    ) {
                        if (!searchResults.errorMessage.isNullOrBlank()) {
                            item {
                                PulseErrorState(
                                    message = "Some results could not load: ${searchResults.errorMessage}",
                                    retryLabel = "Retry",
                                    onRetry = { retryNonce++ }
                                )
                            }
                        }

                        // 1. APPS
                        if ((selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.APPS) && searchResults.apps.isNotEmpty()) {
                            item { SectionHeader(title = "Apps") }
                            itemsIndexed(searchResults.apps, key = { idx, app -> "app_${app.key}_$idx" }) { _, app ->
                                val shape = RoundedCornerShape(PulseTokens.Radius.card)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                                        .clip(shape)
                                        .background(colors.surface)
                                        .border(1.dp, colors.divider, shape)
                                        .combinedClickable(
                                            onClick = { onAppClick(app) },
                                            onLongClick = { onAppLongClick(app) }
                                        )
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
                                    }
                                    if (app.isFavorite) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = "Favorite",
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 2. CONTACTS
                        if (selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.CONTACTS) {
                            if (!searchResults.hasContactsPermission) {
                                item {
                                    PermissionBanner(
                                        title = "Contacts Search Disabled",
                                        description = "Grant Contacts access to call or message directly.",
                                        buttonText = "Allow",
                                        onRequest = {
                                            contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                        }
                                    )
                                }
                            } else if (searchResults.isLoading && selectedFilter == SearchFilter.CONTACTS) {
                                item { PulseSkeletonRows(rowCount = 2) }
                            } else if (searchResults.contacts.isNotEmpty()) {
                                item { SectionHeader(title = "Contacts") }
                                itemsIndexed(searchResults.contacts, key = { idx, contact -> "contact_${contact.id}_${contact.phoneNumber}_$idx" }) { _, contact ->
                                    val shape = RoundedCornerShape(PulseTokens.Radius.card)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                                            .clip(shape)
                                            .background(colors.surface)
                                            .border(1.dp, colors.divider, shape)
                                            .padding(horizontal = PulseTokens.Space.sm, vertical = PulseTokens.Space.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(colors.elevated)
                                                .border(1.dp, colors.divider, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val firstChar = contact.name.trim().firstOrNull()?.uppercaseChar()
                                            if (firstChar != null) {
                                                Text(
                                                    text = firstChar.toString(),
                                                    color = colors.textPrimary,
                                                    fontSize = PulseTokens.Type.body,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.Person,
                                                    contentDescription = "Contact",
                                                    tint = colors.textPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = contact.name,
                                                color = colors.textPrimary,
                                                fontSize = PulseTokens.Type.body,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = contact.phoneNumber,
                                                color = colors.textSecondary,
                                                fontSize = PulseTokens.Type.caption,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }

                                        PulseIconButton(
                                            icon = Icons.Outlined.Call,
                                            contentDescription = "Call ${contact.name}",
                                            onClick = { searchManager.openContact(contact.phoneNumber) },
                                            shape = CircleShape
                                        )

                                        PulseIconButton(
                                            icon = Icons.AutoMirrored.Outlined.Chat,
                                            contentDescription = "Message ${contact.name}",
                                            onClick = { searchManager.messageContact(contact.phoneNumber) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                            }
                        }

                        // 3. FILES
                        if (selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.FILES) {
                            if (!searchResults.hasStoragePermission) {
                                item {
                                    PermissionBanner(
                                        title = "Files Search Disabled",
                                        description = "Allow media access to index documents and downloads.",
                                        buttonText = "Allow",
                                        onRequest = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                                storagePermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.READ_MEDIA_IMAGES,
                                                        Manifest.permission.READ_MEDIA_VIDEO,
                                                        Manifest.permission.READ_MEDIA_AUDIO,
                                                        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                                                    )
                                                )
                                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                storagePermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.READ_MEDIA_IMAGES,
                                                        Manifest.permission.READ_MEDIA_VIDEO,
                                                        Manifest.permission.READ_MEDIA_AUDIO
                                                    )
                                                )
                                            } else {
                                                storagePermissionLauncher.launch(
                                                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                                                )
                                            }
                                        }
                                    )
                                }
                            } else if (searchResults.isLoading && selectedFilter == SearchFilter.FILES) {
                                item { PulseSkeletonRows(rowCount = 2) }
                            } else if (searchResults.files.isNotEmpty()) {
                                item { SectionHeader(title = "Files") }
                                itemsIndexed(searchResults.files, key = { idx, file -> "file_${file.id}_$idx" }) { _, file ->
                                    val shape = RoundedCornerShape(PulseTokens.Radius.card)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                                            .clip(shape)
                                            .background(colors.surface)
                                            .border(1.dp, colors.divider, shape)
                                            .clickable { searchManager.openFile(file.uri, file.mimeType) }
                                            .padding(horizontal = PulseTokens.Space.sm, vertical = PulseTokens.Space.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
                                    ) {
                                        val fileIcon = when {
                                            file.mimeType?.startsWith("image/") == true -> Icons.Outlined.Image
                                            file.mimeType?.startsWith("video/") == true -> Icons.Outlined.Videocam
                                            file.mimeType?.startsWith("audio/") == true -> Icons.Outlined.Audiotrack
                                            file.mimeType?.contains("pdf") == true -> Icons.Outlined.PictureAsPdf
                                            file.mimeType?.contains("zip") == true || file.name.endsWith(".zip") -> Icons.Outlined.FolderZip
                                            else -> Icons.Outlined.Description
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(PulseTokens.Radius.control))
                                                .background(colors.elevated)
                                                .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = fileIcon,
                                                contentDescription = null,
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.name,
                                                color = colors.textPrimary,
                                                fontSize = PulseTokens.Type.body,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatFileSize(file.size),
                                                color = colors.textSecondary,
                                                fontSize = PulseTokens.Type.caption,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. SETTINGS SHORTCUTS
                        if ((selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.SETTINGS) && searchResults.settings.isNotEmpty()) {
                            item { SectionHeader(title = "Settings") }
                            itemsIndexed(searchResults.settings, key = { idx, setting -> "setting_${setting.intentAction}_$idx" }) { _, setting ->
                                val shape = RoundedCornerShape(PulseTokens.Radius.card)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                                        .clip(shape)
                                        .background(colors.surface)
                                        .border(1.dp, colors.divider, shape)
                                        .clickable { searchManager.openSetting(setting.intentAction) }
                                        .padding(horizontal = PulseTokens.Space.sm, vertical = PulseTokens.Space.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(PulseTokens.Radius.control))
                                            .background(colors.elevated)
                                            .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = getSettingIcon(setting.intentAction),
                                            contentDescription = setting.title,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = setting.title,
                                            color = colors.textPrimary,
                                            fontSize = PulseTokens.Type.body,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = setting.description,
                                            color = colors.textSecondary,
                                            fontSize = PulseTokens.Type.caption,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // 5. WEB SEARCH ACTION BUTTON (Tactile CTA)
                        item {
                            PulseButton(
                                text = "Search Web for \"$query\"",
                                leadingIcon = Icons.Outlined.Language,
                                variant = PulseButtonVariant.SECONDARY,
                                onClick = { searchManager.searchWeb(query) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val colors = LocalPulseColors.current
    Column(
        modifier = Modifier.padding(top = PulseTokens.Space.xs, bottom = PulseTokens.Space.xxs),
        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
    ) {
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = PulseTokens.Type.title,
            fontWeight = PulseTokens.Type.titleWeight
        )
        MonochromeDivider()
    }
}

@Composable
private fun PermissionBanner(
    title: String,
    description: String,
    buttonText: String,
    onRequest: () -> Unit
) {
    val colors = LocalPulseColors.current
    val shape = RoundedCornerShape(PulseTokens.Radius.card)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider, shape)
            .padding(PulseTokens.Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.body,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = description,
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption
            )
        }
        PulseButton(
            text = buttonText,
            variant = PulseButtonVariant.PRIMARY,
            onClick = onRequest
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.ROOT, "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.ROOT, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.ROOT, "%.1f KB", kb)
        else -> "$bytes B"
    }
}
