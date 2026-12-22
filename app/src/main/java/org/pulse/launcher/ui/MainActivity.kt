package org.pulse.launcher.ui

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pulse.launcher.PulseApplication
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.model.LauncherSettings
import org.pulse.launcher.data.model.ThemeMode
import org.pulse.launcher.ui.components.AppContextMenu
import org.pulse.launcher.ui.components.DockSlotPickerSheet
import org.pulse.launcher.ui.components.EditAppSheet
import org.pulse.launcher.ui.components.PulseSnackbarHost
import org.pulse.launcher.ui.customization.CustomizationStudio
import org.pulse.launcher.ui.drawer.AppDrawerSheet
import org.pulse.launcher.ui.home.HomeScreen
import org.pulse.launcher.ui.search.SearchOverlay
import org.pulse.launcher.ui.theme.PulseTheme

enum class LauncherScreen {
    HOME,
    DRAWER,
    SEARCH,
    CUSTOMIZATION
}

class MainActivity : ComponentActivity() {

    private lateinit var app: PulseApplication
    private val isDefaultHomeState = MutableStateFlow(true)
    private var resetScreenCallback: (() -> Unit)? = null

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val pkg = intent.data?.schemeSpecificPart
            val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
            if (action == Intent.ACTION_PACKAGE_REMOVED && !pkg.isNullOrBlank()) {
                app.appRepository.handlePackageRemoved(pkg, isReplacing)
            } else {
                app.appRepository.refreshApps()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.decorView.setBackgroundColor(Color.TRANSPARENT)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        app = application as PulseApplication

        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Root HOME screen never closes on Back press
            }
        })

        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            packageFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        setContent {
            val settings by app.preferencesRepository.settingsFlow.collectAsState(initial = LauncherSettings())
            val allApps by app.appRepository.allApps.collectAsState()
            val drawerApps by app.appRepository.drawerApps.collectAsState()
            val favoriteApps by app.appRepository.favoriteApps.collectAsState()
            val dockApps by app.appRepository.dockApps.collectAsState()
            val isAppsLoaded by app.appRepository.isAppsLoaded.collectAsState()
            val isDefaultHome by isDefaultHomeState.collectAsState()

            // Keep background icon pre-baking synchronized with active shape & monochrome filter
            LaunchedEffect(settings.monochromeIcons, settings.iconShape) {
                app.appRepository.updateIconRenderConfig(settings.monochromeIcons, settings.iconShape)
            }

            var currentScreen by remember { mutableStateOf(LauncherScreen.HOME) }
            var menuApp by remember { mutableStateOf<AppItem?>(null) }
            var menuShortcuts by remember { mutableStateOf<Pair<String, List<ShortcutInfo>>?>(null) }
            var editingApp by remember { mutableStateOf<AppItem?>(null) }
            var pendingDockSlot by remember { mutableStateOf<Int?>(null) }
            val snackbarHostState = remember { SnackbarHostState() }
            val uiScope = rememberCoroutineScope()

            LaunchedEffect(menuApp?.packageName) {
                val packageName = menuApp?.packageName
                menuShortcuts = packageName?.let { it to emptyList() }
                if (packageName != null) {
                    val shortcuts = withContext(Dispatchers.IO) { app.appRepository.getAppShortcuts(packageName) }
                    menuShortcuts = packageName to shortcuts
                }
            }

            fun showSnackbar(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
                uiScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = message,
                        actionLabel = actionLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onAction?.invoke()
                    }
                }
            }

            val roleRequestLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                lifecycleScope.launch(Dispatchers.IO) {
                    isDefaultHomeState.value = isDefaultHomeLauncher(this@MainActivity)
                }
            }

            DisposableEffect(Unit) {
                resetScreenCallback = {
                    currentScreen = LauncherScreen.HOME
                    menuApp = null
                    editingApp = null
                    pendingDockSlot = null
                }
                onDispose {
                    resetScreenCallback = null
                }
            }

            BackHandler(enabled = menuApp != null || editingApp != null || pendingDockSlot != null) {
                menuApp = null
                editingApp = null
                pendingDockSlot = null
            }

            val isOverlayOpen = currentScreen != LauncherScreen.HOME
            // Keep as State<Float> so only graphicsLayer/drawWithContent read it per frame (zero root recomposition!)
            val homeScaleState = animateFloatAsState(
                targetValue = if (settings.enableAnimations && isOverlayOpen) 0.96f else 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "homeScale"
            )

            PulseTheme(settings = settings) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Cull Home draw completely once opaque overlay covers the viewport
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                if (!isOverlayOpen || homeScaleState.value > 0.963f) {
                                    drawContent()
                                }
                            }
                            .graphicsLayer {
                                val s = homeScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                        HomeScreen(
                            dockApps = dockApps,
                            iconCache = app.iconCache,
                            isDefaultHome = isDefaultHome,
                            onRequestSetDefaultHome = {
                                requestDefaultHomeRole(roleRequestLauncher)
                            },
                            onAppClick = { appItem ->
                                app.appRepository.launchApp(this@MainActivity, appItem)
                            },
                            onAppLongClick = { appItem ->
                                menuApp = appItem
                            },
                            onOpenDrawer = { currentScreen = LauncherScreen.DRAWER },
                            onOpenSearch = { currentScreen = LauncherScreen.SEARCH },
                            onOpenSettings = { currentScreen = LauncherScreen.CUSTOMIZATION },
                            onAddAppToSlot = { slot -> pendingDockSlot = slot },
                            onSetWallpaper = {
                                lifecycleScope.launch {
                                    app.preferencesRepository.setSolidBlackBackdrop(false)
                                    app.preferencesRepository.setThemeMode(ThemeMode.SYSTEM_WALLPAPER)
                                }
                            }
                        )
                    }

                    // App Drawer Overlay — pure vertical slide over opaque background (zero alpha FBO)
                    if (settings.enableAnimations) {
                        AnimatedVisibility(
                            visible = currentScreen == LauncherScreen.DRAWER,
                            enter = slideInVertically(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
                                initialOffsetY = { it }
                            ),
                            exit = slideOutVertically(
                                animationSpec = spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium),
                                targetOffsetY = { it }
                            )
                        ) {
                            AppDrawerSheet(
                                drawerApps = drawerApps,
                                allApps = allApps,
                                favoriteApps = favoriteApps,
                                recentAppsFlow = app.appRepository.recentApps,
                                isAppsLoaded = isAppsLoaded,
                                iconCache = app.iconCache,
                                onAppClick = { appItem ->
                                    currentScreen = LauncherScreen.HOME
                                    app.appRepository.launchApp(this@MainActivity, appItem)
                                },
                                onAppLongClick = { appItem -> menuApp = appItem },
                                onOpenSearch = { currentScreen = LauncherScreen.SEARCH },
                                onOpenSettings = { currentScreen = LauncherScreen.CUSTOMIZATION },
                                onClose = { currentScreen = LauncherScreen.HOME }
                            )
                        }
                    } else if (currentScreen == LauncherScreen.DRAWER) {
                        AppDrawerSheet(
                            drawerApps = drawerApps,
                            allApps = allApps,
                            favoriteApps = favoriteApps,
                            recentAppsFlow = app.appRepository.recentApps,
                            isAppsLoaded = isAppsLoaded,
                            iconCache = app.iconCache,
                            onAppClick = { appItem ->
                                currentScreen = LauncherScreen.HOME
                                app.appRepository.launchApp(this@MainActivity, appItem)
                            },
                            onAppLongClick = { appItem -> menuApp = appItem },
                            onOpenSearch = { currentScreen = LauncherScreen.SEARCH },
                            onOpenSettings = { currentScreen = LauncherScreen.CUSTOMIZATION },
                            onClose = { currentScreen = LauncherScreen.HOME }
                        )
                    }

                    // Instant Search Overlay — pure vertical slide (zero alpha FBO)
                    if (settings.enableAnimations) {
                        AnimatedVisibility(
                            visible = currentScreen == LauncherScreen.SEARCH,
                            enter = slideInVertically(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
                                initialOffsetY = { -it }
                            ),
                            exit = slideOutVertically(
                                animationSpec = spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium),
                                targetOffsetY = { -it }
                            )
                        ) {
                            SearchOverlay(
                                allApps = allApps,
                                iconCache = app.iconCache,
                                searchManager = app.universalSearchManager,
                                onAppClick = { appItem ->
                                    currentScreen = LauncherScreen.HOME
                                    app.appRepository.launchApp(this@MainActivity, appItem)
                                },
                                onAppLongClick = { appItem -> menuApp = appItem },
                                onClose = { currentScreen = LauncherScreen.HOME }
                            )
                        }
                    } else if (currentScreen == LauncherScreen.SEARCH) {
                        SearchOverlay(
                            allApps = allApps,
                            iconCache = app.iconCache,
                            searchManager = app.universalSearchManager,
                            onAppClick = { appItem ->
                                currentScreen = LauncherScreen.HOME
                                app.appRepository.launchApp(this@MainActivity, appItem)
                            },
                            onAppLongClick = { appItem -> menuApp = appItem },
                            onClose = { currentScreen = LauncherScreen.HOME }
                        )
                    }

                    // Customization Studio Overlay — pure vertical slide (zero alpha FBO)
                    if (settings.enableAnimations) {
                        AnimatedVisibility(
                            visible = currentScreen == LauncherScreen.CUSTOMIZATION,
                            enter = slideInVertically(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
                                initialOffsetY = { it }
                            ),
                            exit = slideOutVertically(
                                animationSpec = spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium),
                                targetOffsetY = { it }
                            )
                        ) {
                            CustomizationStudio(
                                settings = settings,
                                preferencesRepo = app.preferencesRepository,
                                appRepo = app.appRepository,
                                iconPackManager = app.iconPackManager,
                                iconCache = app.iconCache,
                                onShowMessage = { msg -> showSnackbar(msg) },
                                onOpenDrawer = { currentScreen = LauncherScreen.DRAWER },
                                onClose = { currentScreen = LauncherScreen.HOME }
                            )
                        }
                    } else if (currentScreen == LauncherScreen.CUSTOMIZATION) {
                        CustomizationStudio(
                            settings = settings,
                            preferencesRepo = app.preferencesRepository,
                            appRepo = app.appRepository,
                            iconPackManager = app.iconPackManager,
                            iconCache = app.iconCache,
                            onShowMessage = { msg -> showSnackbar(msg) },
                            onOpenDrawer = { currentScreen = LauncherScreen.DRAWER },
                            onClose = { currentScreen = LauncherScreen.HOME }
                        )
                    }

                    // App Context Menu Bottom Sheet (with Undo Snackbar support)
                    menuApp?.let { targetApp ->
                        AppContextMenu(
                            app = targetApp,
                            iconCache = app.iconCache,
                            dockApps = dockApps,
                            maxDockSlots = settings.dockSlots,
                            shortcuts = menuShortcuts?.takeIf { it.first == targetApp.packageName }?.second.orEmpty(),
                            onDismiss = { menuApp = null },
                            onToggleFavorite = {
                                val wasFav = targetApp.isFavorite
                                app.appRepository.toggleFavorite(targetApp)
                                showSnackbar(
                                    if (wasFav) "Removed ${targetApp.displayLabel} from Favorites" else "Pinned ${targetApp.displayLabel} to Favorites"
                                )
                            },
                            onToggleHide = {
                                val wasHidden = targetApp.isHidden
                                app.appRepository.toggleHide(targetApp)
                                showSnackbar(
                                    message = if (wasHidden) "Unhid ${targetApp.displayLabel}" else "Hid ${targetApp.displayLabel}",
                                    actionLabel = "Undo",
                                    onAction = { app.appRepository.toggleHide(targetApp.copy(isHidden = !wasHidden)) }
                                )
                            },
                            onAddToDock = { slot ->
                                app.appRepository.setDockShortcut(slot, targetApp)
                                showSnackbar("Pinned ${targetApp.displayLabel} to Dock Slot ${slot + 1}")
                            },
                            onRemoveFromDock = {
                                val oldSlot = targetApp.dockSlot
                                app.appRepository.removeDockShortcut(oldSlot)
                                showSnackbar(
                                    message = "Removed ${targetApp.displayLabel} from Dock",
                                    actionLabel = "Undo",
                                    onAction = { app.appRepository.setDockShortcut(oldSlot, targetApp) }
                                )
                            },
                            onEditApp = { editingApp = targetApp },
                            onOpenAppInfo = {
                                app.appRepository.openAppInfo(this@MainActivity, targetApp.packageName)
                            },
                            onUninstall = {
                                app.appRepository.requestUninstall(this@MainActivity, targetApp.packageName)
                            },
                            onLaunchShortcut = { shortcutId ->
                                if (!app.appRepository.launchAppShortcut(targetApp.packageName, shortcutId)) {
                                    showSnackbar("That app action is no longer available")
                                }
                            }
                        )
                    }

                    // Dock Slot Picker Sheet
                    pendingDockSlot?.let { slot ->
                        DockSlotPickerSheet(
                            slotIndex = slot,
                            allApps = allApps,
                            isLoading = !isAppsLoaded,
                            iconCache = app.iconCache,
                            onAppSelected = { selectedApp ->
                                app.appRepository.setDockShortcut(slot, selectedApp)
                                pendingDockSlot = null
                                showSnackbar("Pinned ${selectedApp.displayLabel} to Dock Slot ${slot + 1}")
                            },
                            onDismiss = { pendingDockSlot = null }
                        )
                    }

                    // Edit App Sheet Form
                    editingApp?.let { targetApp ->
                        EditAppSheet(
                            app = targetApp,
                            iconCache = app.iconCache,
                            iconPackManager = app.iconPackManager,
                            onSave = { customLabel, customDrawable, customPack, customShape ->
                                app.appRepository.updateAppCustomization(
                                    packageName = targetApp.packageName,
                                    customLabel = customLabel,
                                    customIconDrawableName = customDrawable,
                                    customIconPackPackage = customPack,
                                    customShape = customShape
                                )
                                editingApp = null
                                showSnackbar("Updated ${customLabel ?: targetApp.label}")
                            },
                            onDismiss = { editingApp = null }
                        )
                    }

                    // Global Snackbar Host anchored cleanly above navigation safe area
                    PulseSnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Zero UI-thread Binder blocking: check HOME role on IO thread
        lifecycleScope.launch(Dispatchers.IO) {
            isDefaultHomeState.value = isDefaultHomeLauncher(this@MainActivity)
        }

    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        try {
            if (Intent.ACTION_MAIN == intent.action && (intent.hasCategory(Intent.CATEGORY_HOME) || intent.categories == null)) {
                resetScreenCallback?.invoke()
            }
        } catch (_: Throwable) {
        }
    }

    private fun isDefaultHomeLauncher(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                }
            }
            val pm = context.packageManager
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolveInfo?.activityInfo?.packageName == context.packageName
        } catch (_: Throwable) {
            false
        }
    }

    private fun requestDefaultHomeRole(roleLauncher: androidx.activity.result.ActivityResultLauncher<Intent>) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                    roleLauncher.launch(intent)
                    return
                }
            }
            val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        } catch (_: Throwable) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                })
            } catch (_: Throwable) {
                Toast.makeText(this, "Set PULSE as default in Settings > Default Apps", Toast.LENGTH_LONG).show()
            }
        }
    }


    override fun onStop() {
        super.onStop()
        app.appRepository.trimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        app.appRepository.trimMemory(level)
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }
}
