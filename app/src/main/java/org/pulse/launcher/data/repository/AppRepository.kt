package org.pulse.launcher.data.repository

import android.content.ActivityNotFoundException
import android.content.ComponentCallbacks2
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pulse.launcher.data.local.AppCustomizationEntity
import org.pulse.launcher.data.local.CustomShortcutEntity
import org.pulse.launcher.data.local.FavoriteAppEntity
import org.pulse.launcher.data.local.HiddenAppEntity
import org.pulse.launcher.data.local.LauncherDao
import org.pulse.launcher.data.local.RecentAppEntity
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.model.IconShape
import java.text.Collator
import java.util.Locale

class AppRepository(
    private val context: Context,
    private val launcherDao: LauncherDao,
    val iconCache: AppIconCache
) {
    // Bound concurrent IO workers so we never thrash the Unisoc T603 little Cortex-A55 cores
    private val boundedIoDispatcher = Dispatchers.IO.limitedParallelism(2)
    private val repositoryScope = CoroutineScope(boundedIoDispatcher + SupervisorJob())

    @Volatile
    private var collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }

    @Volatile
    private var preloadMonochrome: Boolean = true

    @Volatile
    private var preloadIconShape: IconShape = IconShape.CIRCLE

    @Volatile
    private var preloadJob: kotlinx.coroutines.Job? = null

    private val _rawInstalledApps = MutableStateFlow<List<AppItem>>(emptyList())
    private val _isAppsLoaded = MutableStateFlow(false)
    val isAppsLoaded: StateFlow<Boolean> = _isAppsLoaded

    // Core catalog excludes high-frequency launch recents so opening an app never re-sorts the entire drawer
    private val catalogApps: StateFlow<List<AppItem>> = combine(
        _rawInstalledApps,
        launcherDao.getAllFavorites(),
        launcherDao.getAllHidden(),
        launcherDao.getDockShortcuts(),
        launcherDao.getAllCustomizations()
    ) { installed, favorites, hidden, dockShortcuts, customizations ->
        val favSet = favorites.map { it.packageName }.toSet()
        val hiddenSet = hidden.map { it.packageName }.toSet()
        val dockMap = dockShortcuts.associateBy { it.packageName }
        val customMap = customizations.associateBy { it.packageName }

        installed.map { app ->
            val dock = dockMap[app.packageName]
            val custom = customMap[app.packageName]

            app.copy(
                isFavorite = favSet.contains(app.packageName),
                isHidden = hiddenSet.contains(app.packageName),
                isDock = dock != null,
                dockSlot = dock?.slotIndex ?: -1,
                customLabel = custom?.customLabel,
                customIconDrawableName = custom?.customIconDrawableName,
                customIconPackPackage = custom?.customIconPackPackage,
                customShape = custom?.customShape?.let { name -> runCatching { IconShape.valueOf(name) }.getOrNull() }
            )
        }
    }.distinctUntilChanged().stateIn(repositoryScope, SharingStarted.Eagerly, emptyList())

    // All installed apps merged with latest recents metadata (for search & picker)
    val allApps: StateFlow<List<AppItem>> = combine(
        catalogApps,
        launcherDao.getRecentApps(20)
    ) { apps, recents ->
        val recentMap = recents.associateBy { it.packageName }
        if (recentMap.isEmpty()) apps
        else apps.map { app ->
            val rec = recentMap[app.packageName]
            if (rec == null) app
            else app.copy(launchCount = rec.launchCount, lastLaunchedTime = rec.lastLaunchedTime)
        }
    }.distinctUntilChanged().stateIn(repositoryScope, SharingStarted.Eagerly, emptyList())

    // Drawer apps: only recomputes when visibility/customization/installed packages change
    val drawerApps: StateFlow<List<AppItem>> = catalogApps.map { apps ->
        apps.filter { !it.isHidden }
            .sortedWith { a, b -> collator.compare(a.displayLabel, b.displayLabel) }
    }.distinctUntilChanged().stateIn(repositoryScope, SharingStarted.Eagerly, emptyList())

    val favoriteApps: StateFlow<List<AppItem>> = catalogApps.map { apps ->
        apps.filter { it.isFavorite && !it.isHidden }
            .sortedWith { a, b -> collator.compare(a.displayLabel, b.displayLabel) }
    }.distinctUntilChanged().stateIn(repositoryScope, SharingStarted.Eagerly, emptyList())

    val recentApps: StateFlow<List<AppItem>> = allApps.map { apps ->
        apps.filter { !it.isHidden && it.launchCount > 0 }
            .sortedByDescending { it.lastLaunchedTime }
            .take(6)
    }.distinctUntilChanged().stateIn(repositoryScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenApps: StateFlow<List<AppItem>> = catalogApps.map { apps ->
        apps.filter { it.isHidden }
            .sortedWith { a, b -> collator.compare(a.displayLabel, b.displayLabel) }
    }.distinctUntilChanged().stateIn(repositoryScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dockApps: StateFlow<List<AppItem>> = combine(
        catalogApps,
        launcherDao.getDockShortcuts()
    ) { apps, dockShortcuts ->
        val appMap = apps.associateBy { it.packageName }
        dockShortcuts.sortedBy { it.slotIndex }.mapNotNull { shortcut ->
            appMap[shortcut.packageName]?.copy(
                dockSlot = shortcut.slotIndex,
                isDock = true
            )
        }
    }.distinctUntilChanged().stateIn(repositoryScope, SharingStarted.Eagerly, emptyList())

    init {
        refreshApps()
    }

    fun updateLocale() {
        collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
    }

    fun updateIconRenderConfig(monochrome: Boolean, iconShape: IconShape) {
        if (preloadMonochrome == monochrome && preloadIconShape == iconShape) return
        preloadMonochrome = monochrome
        preloadIconShape = iconShape
        scheduleIconWarmup(_rawInstalledApps.value)
    }

    private fun scheduleIconWarmup(installed: List<AppItem>) {
        if (installed.isEmpty()) return
        preloadJob?.cancel()
        preloadJob = repositoryScope.launch {
            val density = context.resources.displayMetrics.density
            val iconPx = AppIconCache.canonicalSizePx((48 * density).toInt())
            val mono = preloadMonochrome
            val shape = preloadIconShape

            val pinnedDock = dockApps.value
            if (pinnedDock.isNotEmpty()) {
                iconCache.preloadIcons(pinnedDock, iconPx, mono, shape, maxCount = 6)
            }

            delay(250)
            iconCache.preloadIcons(installed, iconPx, mono, shape, maxCount = 48)
        }
    }

    fun refreshApps() {
        repositoryScope.launch {
            loadInstalledApps()
            ensureDefaultDockShortcuts()
        }
    }

    fun handlePackageRemoved(packageName: String, isReplacing: Boolean) {
        repositoryScope.launch {
            iconCache.evictPackage(packageName)
            if (!isReplacing) {
                launcherDao.cleanupUninstalledPackage(packageName)
            }
            loadInstalledApps()
        }
    }

    private suspend fun loadInstalledApps() = withContext(boundedIoDispatcher) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos: List<ResolveInfo> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    mainIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            }
        } catch (_: Exception) {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val ownPackage = context.packageName
        val items = ArrayList<AppItem>(resolveInfos.size)

        for (info in resolveInfos) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName
            if (pkg == ownPackage) continue

            val activityName = activityInfo.name
            val label = try {
                info.loadLabel(pm).toString().trim()
            } catch (_: Exception) {
                activityName.substringAfterLast('.')
            }

            val isSystem = ((activityInfo.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) != 0

            items.add(
                AppItem(
                    packageName = pkg,
                    activityName = activityName,
                    label = if (label.isNotBlank()) label else pkg,
                    isSystemApp = isSystem
                )
            )
        }

        val uniqueItems = items
            .distinctBy { "${it.packageName}/${it.activityName}" }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
        _rawInstalledApps.value = uniqueItems
        _isAppsLoaded.value = true

        // Priority 1: Preload visible dock icons immediately; defer drawer warmup until after first Home frame
        scheduleIconWarmup(uniqueItems)
    }

    private suspend fun ensureDefaultDockShortcuts() = withContext(boundedIoDispatcher) {
        val pm = context.packageManager
        val installed = _rawInstalledApps.value
        if (installed.isEmpty()) return@withContext

        val existing = launcherDao.getDockShortcuts().first()
        if (existing.isNotEmpty()) return@withContext

        val targetPackages = mutableListOf<String>()

        fun resolvePkg(intent: Intent) {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, 0)
            }
            info?.activityInfo?.packageName?.let { pkg ->
                if (!targetPackages.contains(pkg)) targetPackages.add(pkg)
            }
        }

        resolvePkg(Intent(Intent.ACTION_DIAL))
        resolvePkg(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))
        resolvePkg(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")))
        resolvePkg(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
        resolvePkg(Intent(Settings.ACTION_SETTINGS))

        val installedMap = installed.associateBy { it.packageName }
        var slot = 0
        for (pkg in targetPackages) {
            val app = installedMap[pkg]
            if (app != null && slot < 5) {
                launcherDao.insertShortcut(
                    CustomShortcutEntity(
                        packageName = app.packageName,
                        activityName = app.activityName,
                        label = app.label,
                        slotIndex = slot,
                        isDock = true
                    )
                )
                slot++
            }
        }
    }

    fun getAppShortcuts(packageName: String): List<ShortcutInfo> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(packageName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )

        return try {
            launcherApps.getShortcuts(query, Process.myUserHandle())
                .orEmpty()
                .asSequence()
                .filter { it.isEnabled && !it.shortLabel.isNullOrBlank() }
                .distinctBy { it.id }
                .take(3)
                .toList()
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    fun launchAppShortcut(packageName: String, shortcutId: String): Boolean {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return false
        return try {
            launcherApps.startShortcut(packageName, shortcutId, null, null, Process.myUserHandle())
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun launchApp(context: Context, app: AppItem): Boolean {
        return try {
            val pm = context.packageManager
            var intent = pm.getLaunchIntentForPackage(app.packageName)
            if (intent == null && app.activityName.isNotBlank()) {
                intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(app.packageName, app.activityName)
                }
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                context.startActivity(intent)
                recordLaunch(app.packageName, app.activityName)
                true
            } else {
                Toast.makeText(context, "Cannot launch ${app.displayLabel}", Toast.LENGTH_SHORT).show()
                false
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open ${app.displayLabel}: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun recordLaunch(packageName: String, activityName: String) {
        repositoryScope.launch {
            val existing = launcherDao.getRecent(packageName)
            val newCount = (existing?.launchCount ?: 0) + 1
            launcherDao.insertOrUpdateRecent(
                RecentAppEntity(
                    packageName = packageName,
                    activityName = activityName,
                    launchCount = newCount,
                    lastLaunchedTime = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleFavorite(app: AppItem) {
        repositoryScope.launch {
            if (app.isFavorite) {
                launcherDao.deleteFavorite(app.packageName)
            } else {
                launcherDao.insertFavorite(
                    FavoriteAppEntity(
                        packageName = app.packageName,
                        activityName = app.activityName
                    )
                )
            }
        }
    }

    fun toggleHide(app: AppItem) {
        repositoryScope.launch {
            if (app.isHidden) {
                launcherDao.deleteHidden(app.packageName)
            } else {
                launcherDao.insertHidden(HiddenAppEntity(packageName = app.packageName))
                if (app.isDock) {
                    launcherDao.deleteDockShortcut(app.dockSlot)
                }
            }
        }
    }

    fun setDockShortcut(slotIndex: Int, app: AppItem) {
        repositoryScope.launch {
            launcherDao.deleteDockShortcut(slotIndex)
            launcherDao.deleteShortcutsForPackage(app.packageName)
            launcherDao.insertShortcut(
                CustomShortcutEntity(
                    packageName = app.packageName,
                    activityName = app.activityName,
                    label = app.displayLabel,
                    slotIndex = slotIndex,
                    isDock = true
                )
            )
        }
    }

    fun updateAppCustomization(
        packageName: String,
        customLabel: String?,
        customIconDrawableName: String?,
        customIconPackPackage: String?,
        customShape: String? = null
    ) {
        repositoryScope.launch {
            val trimmedLabel = customLabel?.trim()
            if (trimmedLabel.isNullOrBlank() && customIconDrawableName.isNullOrBlank() && customShape.isNullOrBlank()) {
                launcherDao.deleteCustomization(packageName)
            } else {
                launcherDao.insertCustomization(
                    AppCustomizationEntity(
                        packageName = packageName,
                        customLabel = trimmedLabel.takeIf { !it.isNullOrBlank() },
                        customIconDrawableName = customIconDrawableName.takeIf { !it.isNullOrBlank() },
                        customIconPackPackage = customIconPackPackage.takeIf { !it.isNullOrBlank() },
                        customShape = customShape.takeIf { !it.isNullOrBlank() }
                    )
                )
            }
            iconCache.evictPackage(packageName)
        }
    }

    fun removeDockShortcut(slotIndex: Int) {
        repositoryScope.launch {
            launcherDao.deleteDockShortcut(slotIndex)
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "App info unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestUninstall(context: Context, packageName: String) {
        if (packageName == context.packageName) {
            Toast.makeText(context, "Cannot uninstall current home app", Toast.LENGTH_SHORT).show()
            return
        }

        val isSystem = try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(packageName, 0)
            }
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        } catch (_: Exception) {
            false
        }

        if (isSystem) {
            Toast.makeText(context, "System app: opening Settings to manage or disable", Toast.LENGTH_SHORT).show()
            openAppInfo(context, packageName)
            return
        }

        try {
            val deleteIntent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                putExtra(Intent.EXTRA_RETURN_RESULT, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(deleteIntent)
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                val uninstallIntent = Intent(Intent.ACTION_UNINSTALL_PACKAGE).apply {
                    data = Uri.parse("package:$packageName")
                    putExtra(Intent.EXTRA_RETURN_RESULT, true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(uninstallIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "Opening App Info to uninstall", Toast.LENGTH_SHORT).show()
                openAppInfo(context, packageName)
            }
        }
    }

    fun clearRecentApps() {
        repositoryScope.launch {
            launcherDao.clearRecents()
        }
    }

    fun trimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            preloadJob?.cancel()
            preloadJob = null
        }
        iconCache.trimOnMemoryLevel(level)
    }

    fun manualTrimCache() {
        iconCache.trimToSize(256)
    }

    fun getCacheStats(): IconCacheStats = iconCache.getStats()

    fun getIcon(packageName: String) = iconCache.getIcon(packageName)
}
