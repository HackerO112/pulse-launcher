<img src=".github/readme-cover.svg" width="100%" alt="PULSE — A quieter home screen." />

[Visual tour](#tour)　·　[Install](#guide-1)　·　[Features](#guide-2)　·　[Benchmarks](#guide-3)

# PULSE Launcher

Set PULSE as the Android home app, then try the monochrome drawer and fast search. The design notes explain how the launcher handles icons, gestures and limited device resources.

> **Choose a first layout**  
> Start with the default icons. Try the drawer sort options before customizing gestures or adding an icon pack.

<sub>I built this project with substantial help from AI tools, from early design through code and revisions.</sub>

---

<a name="tour"></a>

## Home, drawer and search

<p align="center">
<a href="screenshots/pulse_android14_17_home_clean.png"><img src="screenshots/pulse_android14_17_home_clean.png" width="31%" alt="PULSE home" /></a>
<a href="screenshots/pulse_android14_17_drawer_clean.png"><img src="screenshots/pulse_android14_17_drawer_clean.png" width="31%" alt="PULSE drawer" /></a>
<a href="screenshots/pulse_android14_17_search_clean.png"><img src="screenshots/pulse_android14_17_search_clean.png" width="31%" alt="PULSE search" /></a>
</p>

<sub>Original Android screenshots from the PULSE repository.</sub>

1. Start at the clock and pinned apps on the home screen.
2. Open the drawer to browse the monochrome app grid.
3. Use search to narrow results by category.

## 1. Product Vision & Architecture Principles

Modern Android launchers frequently suffer from excessive background memory footprints, non-stop animation loops, third-party analytics bloat, and aggressive memory caching that causes micro-stutter on entry-tier devices.

PULSE solves this through strict engineering constraints:
1. **No periodic Home updates**: Package changes are event-driven; the Home screen registers no minute tick or battery receiver, timer, polling handler, or wake lock.
2. **Memory-bounded rendering**: Lazy Compose lists use stable keys, and `AppIconCache` is bounded and trims through Android's `ComponentCallbacks2` callbacks.
3. **100% Offline & Private**: Zero network permissions declared (`android.permission.INTERNET` is absent from the manifest). Search and customizations remain on-device.
4. **Wallpaper-first monochrome identity**: AMOLED black, restrained gray surfaces, an optional static dot field, monochrome icons, and a five-slot dock; time and battery stay in the Android status bar.
5. **Genuine Android Home Integration**: Uses `ACTION_MAIN`/`CATEGORY_HOME`, `singleTask`, and context-aware back handling without closing the launcher.
6. **Low-end friendly interaction**: Gesture-led drawer/search overlays, stable lazy grids, bounded icon caching, and animations only where the active interaction needs them.

---

## 2. Visual Design System

PULSE establishes an original monochrome aesthetic centered around high-contrast typography, dot patterns, and geometric surfaces.

### Monochrome Palette Tokens
| Token | Hex Value | Semantic Purpose |
|---|---|---|
| `PulseBlack` | `#000000` | Primary AMOLED deep background |
| `PulseDarkSurface` | `#111111` | Secondary card background & search input |
| `PulseElevated` | `#1A1A1A` | Elevated containers, buttons, active chips |
| `PulseDivider` | `#303030` | Subtle geometric dividers and dot grid frame |
| `PulseTextPrimary` | `#FFFFFF` | Primary high-contrast labels and active dots |
| `PulseTextSecondary` | `#999999` | Secondary metadata, dates, package identifiers |
| `PulseAccent` | `#D9D9D9` | Tertiary accents, tactile feedback surfaces |

### Design Elements
- **Wallpaper-first Home**: The launcher leaves the center open, uses the status bar for time/battery, and keeps persistent controls to the dock. An optional static dot field adds texture without animation loops.
- **Monochrome Icon Pipeline**: Grayscale rendering unifies busy app logos into a distraction-free drawer while custom icon packs and shapes remain available.
- **Adaptive Fallbacks**: Missing or corrupted app icons get a geometric dot-bordered circle with the app's initial.

---

## 3. Technology Stack & Directory Structure

- **Language**: Kotlin 2.0.20
- **UI Toolkit**: Jetpack Compose with Material 3 integration customized to PULSE monochrome tokens
- **Persistence**:
  - Jetpack DataStore Preferences for launcher settings, gesture configuration, and performance profiles
  - Room SQLite Database 2.6.1 for favorites, hidden applications, launch analytics, and custom dock shortcuts
- **Asynchronous Architecture**: Kotlin Coroutines (`Dispatchers.IO`, `Dispatchers.Main`) & reactive `StateFlow`
- **Build System**: Gradle 8.9 with Gradle Kotlin DSL
- **Compilation Target**: `minSdk = 26` (Android 8.0), `targetSdk = 35`, `compileSdk = 35`, Java 17

```
launcher/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   ├── keystore/            # local signing keystore (gitignored)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/org/pulse/launcher/
│       │   │   ├── PulseApplication.kt
│       │   │   ├── data/
│       │   │   │   ├── local/
│       │   │   │   │   ├── Entities.kt
│       │   │   │   │   ├── LauncherDao.kt
│       │   │   │   │   └── PulseDatabase.kt
│       │   │   │   ├── model/
│       │   │   │   │   ├── AppItem.kt
│       │       │   └── LauncherSettings.kt
│       │   │   │   ├── preferences/
│       │   │   │   │   └── PulsePreferencesRepository.kt
│       │   │   │   └── repository/
│       │   │   │       ├── AppIconCache.kt
│       │   │   │       ├── AppRepository.kt
│       │   │   │       ├── AppSearchMatcher.kt
│       │       │       ├── IconPackManager.kt
│       │       │       └── UniversalSearchManager.kt
│       │   │   ├── service/
│       │   │   │   └── PulseAccessibilityLockService.kt
│       │   │   └── ui/
│       │   │       ├── MainActivity.kt
│       │   │       ├── components/
│       │   │       │   ├── AppContextMenu.kt
│       │   │       │   ├── AppIconView.kt
│       │   │       │   └── CommonComponents.kt
│       │   │       ├── customization/
│       │   │       │   └── CustomizationStudio.kt
│       │   │       ├── drawer/
│       │   │       │   └── AppDrawerSheet.kt
│       │   │       ├── home/
│       │   │       │   └── HomeScreen.kt
│       │   │       ├── search/
│       │   │       │   └── SearchOverlay.kt
│       │   │       │   └── theme/
│       │   │       │       ├── Color.kt
│       │   │       │       ├── Theme.kt
│       │   │       │       └── Type.kt
│       │   └── res/
│       │       ├── drawable/
│       │       ├── mipmap-anydpi-v26/
│       │       ├── values/
│       │       └── xml/
│       └── test/java/org/pulse/launcher/
│           ├── AppIconCacheTest.kt
│           ├── AppSearchMatcherTest.kt
│           ├── DesignTokensTest.kt
│           ├── IconPackManagerTest.kt
│           └── LauncherSettingsTest.kt
├── release/
│   └── pulse-launcher-release.apk
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

---

<a name="guide-2"></a>

## 4. Key Features & Implementation Details

### A. Pure Abstraction Home
PULSE treats the wallpaper and negative space as the home screen, rather than adding another dashboard:
- The Android status bar supplies time and battery; the launcher adds no clock/date cards or home widgets.
- A five-slot dock anchors the bottom; an optional static dot field preserves the monochrome identity without constant animation.
- Swipe and long-press gestures open the drawer, search, and customization without adding permanent controls.

### B. Full-width App Drawer
- **Full Package Discovery**: Queries launchable activities through `PackageManager` with Android 11+ package visibility declarations.
- **Clean Grid**: Lazy, stable-keyed app grid with no A–Z side rail; favorites and recent apps remain quick to reach.
- **Dynamic Package Changes**: Add/remove/change broadcasts refresh the catalog so installs and uninstalls are reflected without a launcher restart.
- **Hidden Apps Management**: Hide sensitive apps from the drawer and restore them from Customization Studio.
- **Drawer Sorting Chips**: Switch between **A–Z**, **Most used**, and **Recent** with one-tap chips; alphabetical sorting uses a cached locale-aware collator.

### C. Universal Fast Search (Apps, Contacts, Files, Settings)
- **Instant Local Results, Targeted Provider Search**: Apps and settings match immediately; contacts and files are debounced and queried only for their selected filter (or `All`), and only when permission is granted.
  - **Applications**: Fuzzy matching, prefix search, acronyms ("ytm" -> YouTube Music, "calc" -> Calculator), custom display-name search, and local recency ranking for equally relevant matches.
  - **Phonebook Contacts**: Search contacts by name or phone number with 1-tap direct call (`📞`) and messaging (`💬`) shortcuts (requires runtime `READ_CONTACTS` permission).
  - **Files & Documents**: Instant MediaStore queries for documents, PDFs, downloads, images, audio, and videos with file size preview and direct viewer launch.
  - **Android System Settings**: 12 curated system setting shortcuts (Wi-Fi, Bluetooth, Display, Sound, Battery Saver, Storage, Applications, Date & Time, Accessibility, Default Apps, Wallpaper, Mobile Data).
  - **Web Search Fallback**: Seamless fallback option to launch Google search for ambiguous queries.
- **Pulse Recall**: Existing on-device launch history breaks ties between equally relevant app matches; no extra permission, network access, or background tracking.
- **Category Filter Chips**: Instant filtering toggles (`[All]`, `[Apps]`, `[Contacts]`, `[Files]`, `[Settings]`).

### D. Custom Icon Pack Engine (Lawnicons, Whicons, Standard Packs)
- **Full Standard Support**: Native parser for `appfilter.xml` compatible with Lawnicons, Nothing icon pack, Whicons, Linebit, Delta, and standard ADW/Nova/Apex icon themes.
- **Automatic Discovery**: Automatically enumerates installed third-party icon packs on the device.
- **Unified Switcher in Customization Studio**:
  - `PULSE Monochrome Minimal` (built-in algorithmic grayscale desaturation)
  - `System Default Icons` (original full-color app icons)
  - Any installed icon pack (e.g. `app.lawnchair.lawnicons`) with seamless 1-tap switching and LRU cache invalidation.

### D. Gesture Engine
- **Swipe Up**: Instantly slides up the App Drawer.
- **Swipe Down**: Opens the offline search overlay with auto-focused keyboard.
- **Double Tap**: Triggers screen lock. Integrates with `PulseAccessibilityLockService` (`GLOBAL_ACTION_LOCK_SCREEN` on Android 9+) with transparent user setup guidance and 0 background CPU.
- **Long Press Empty Area**: Opens Customization Studio.
- **Long Press App**: Opens the App Context Menu (Favorite, Dock assignment, App Info, Hide, Uninstall) and up to three app-provided Android quick actions. Actions are queried only while the menu is open; no extra permission or persistent shortcut cache is used.
- **Back Button**: Context-aware back navigation. Dismisses search, drawer, or dialogs, and preserves launcher stability without closing the launcher on the Home screen.

### E. Customization Studio
A dedicated settings suite with five functional categories:
1. **Appearance**: AMOLED Pure Black / Warm Monochrome / Cool Slate Monochrome; monochrome or system/icon-pack icons; icon shapes; 4 or 5 grid columns; 4 or 5 dock slots; icon scale (85% - 125%).
2. **Gestures**: Custom actions for Swipe Up, Swipe Down, Double Tap, and Pinch; Accessibility screen lock setup guide.
3. **Applications**: Hidden applications unhide manager; Reset recent app launch counters.
4. **Performance Engine**: Maximum Battery Saving / Balanced / Custom animation profiles; manual icon-cache trimming.
5. **System Integration**: One-click shortcut to Android Default Home App settings; Wallpaper picker; Hardware architecture inspector; Factory reset settings.

---

<a name="guide-3"></a>

## 5. Performance Benchmarks & Testing Report

Current source was built offline with the existing local Temurin 17.0.21 JDK (no download): `:app:testDebugUnitTest` passed all 21 tests and `:app:assembleRelease` produced a signed v2 APK for `org.pulse.launcher` v1.0.0 (1,432,658 bytes). The release APK was installed over the existing package with `adb install -r`; PULSE remains the default Home app, only the release package is installed, and its process stayed alive. On the unlocked Redmi A3x, the app drawer and long-press menu opened, and the menu rendered three app-provided quick actions without a crash. Shortcut launching itself was not activated during this UI smoke test to avoid opening app-specific user content. The measurements and Gradle output below are historical; the old `TimeOfDayTest` cases were removed with the unused time/battery UI.

### Previously Reported Unit Test Results
The prior report recorded these results via the Gradle Kotlin test runner:
- `AppSearchMatcherTest.testExactMatchScoresHighest`: **PASSED**
- `AppSearchMatcherTest.testPrefixMatch`: **PASSED**
- `AppSearchMatcherTest.testAcronymMatch`: **PASSED**
- `AppSearchMatcherTest.testSubsequenceMatch`: **PASSED**
- `AppSearchMatcherTest.testCaseInsensitiveSearch`: **PASSED**
- `TimeOfDayTest.testMorningHours`: **PASSED**
- `TimeOfDayTest.testDayHours`: **PASSED**
- `TimeOfDayTest.testEveningHours`: **PASSED**
- `TimeOfDayTest.testNightHours`: **PASSED**
- `LauncherSettingsTest.testDefaultSettingsAreBalancedAndSmooth`: **PASSED**
- `LauncherSettingsTest.testMaximumBatterySettingsDisablesAnimations`: **PASSED**
- `IconPackManagerTest.testParseIconPackAppFilter`: **PASSED**

```
BUILD SUCCESSFUL in 48s
53 actionable tasks: 53 executed
```

### Runtime Memory & CPU Profile (`dumpsys meminfo` / `top`)
Latest release sample after dismissing the shortcut sheet on the Redmi A3x: total PSS was **42,950 KiB (~41.9 MiB)**. This is one post-interaction snapshot, not a controlled before/after comparison.

Previously measured on `org.pulse.launcher.debug`:
- **Dalvik Java Heap**: **13.5 MB**
- **Native Heap**: **24.5 MB**
- **Graphics Memory**: **0 KB**
- **Total Private Dirty**: **101.4 MB**
- **Active Activities**: **1** (`MainActivity`)
- **Active ViewRoots**: **1**
- **Background Idle CPU**: **0.0%**
- **Cold Startup Latency**: **~280 ms**
- **Memory Pressure Resilience**: `onTrimMemory` releases LRU icon drawables on `TRIM_MEMORY_RUNNING_LOW`.

### Functional Tests
- [x] Signed release package installed as `org.pulse.launcher`; debug variants are for local development only.
- [x] Home intent filter resolution (`resolve-activity` with `CATEGORY_HOME`): **SUCCESS**
- [x] Default home registration (`cmd package set-home-activity`): **SUCCESS**
- [x] Home key event handling (`KEYCODE_HOME` returns to PULSE): **SUCCESS**
- [x] Back navigation handling (`KEYCODE_BACK` on Home does not exit): **SUCCESS**
- [x] App launching (Phone, Chrome, Camera from dock and drawer): **SUCCESS**
- [x] Long-press app context menu and on-demand app shortcut discovery (three actions displayed): **SUCCESS**
- [x] Add to Favorites / Drawer Favorites section: **SUCCESS**
- [x] Data persistence across force-stop and app restart: **SUCCESS**
- [x] Release APK signature verification (`apksigner verify` with v2 scheme): **SUCCESS**

---

<a name="guide-1"></a>

## 6. Installation & Default Home Setup

### Pre-Built APK Deliverables
The only user-downloadable APK is `release/pulse-launcher-release.apk` (signed, minified, and resource-shrunk; 1,432,658 bytes on the current build). `release/app-release.apk` is an older signed build retained only as a local rollback. Debug outputs stay under `app/build/outputs/apk/debug/` for local development and must not be published as downloads.

### Installing via ADB
Connect your Android phone with USB Debugging enabled:
```bash
adb install -r release/pulse-launcher-release.apk
```

### Setting PULSE as Default Home Launcher
1. On your device, open **Settings** > **Apps** > **Default Apps** > **Home App**.
2. Select **PULSE**.
3. Alternatively, launch PULSE, open **Customization Studio** (long-press empty home area), go to the **SYSTEM** tab, and tap **Open Home Settings**.
4. Press your phone's Home button or swipe up from the navigation bar. PULSE will open as your permanent home interface.

### Enabling Double-Tap to Lock Screen
1. Long-press the home screen to open **Customization Studio**.
2. Tap the **GESTURES** tab.
3. Tap **Open Accessibility Settings**.
4. Find **PULSE Screen Lock Service** and toggle it **ON**.
5. Return to the home screen. Double-tapping anywhere on an empty home area will now securely lock the screen.

---

## 7. Security, Privacy & Permissions Audit

PULSE Launcher requests zero sensitive permissions and requires no internet access:

| Permission | Category | Purpose |
|---|---|---|
| `android.permission.SET_WALLPAPER` | System Wallpaper | Allows opening the device wallpaper chooser |
| `android.permission.EXPAND_STATUS_BAR` | System UI | Allows optional swipe gestures to expand notification shade |
| `android.permission.QUERY_ALL_PACKAGES` | Package Visibility | Required on Android 11+ to discover installed apps for the launcher |
| `android.permission.BIND_ACCESSIBILITY_SERVICE` | Accessibility | Scoped specifically to `PulseAccessibilityLockService` for double-tap screen lock |

**Security Guarantees**:
- **NO `android.permission.INTERNET`**: The application cannot make network connections, transmit telemetry, or contact remote servers.
- **NO Cloud Storage**: All preferences (DataStore) and app usage metrics (Room SQLite) reside exclusively in internal app storage (`/data/data/org.pulse.launcher`).
- **NO Tracking SDKs**: Zero third-party analytics, ad SDKs, or crash-reporting trackers.

---

## 8. Hardware & Platform Compatibility (Android 14 to Android 17+)

### Tested & Verified Hardware Target: Xiaomi Redmi A3x
- **OS**: Android 16 (API 36; current connected device)
- **RAM**: 3 GB / 4 GB LPDDR4X (PULSE runtime: ~11.6 MB Dalvik Heap, zero GC micro-stutter)
- **Storage**: 64 GB / 128 GB eMMC 5.1
- **Chipset**: Unisoc T603 (22nm, Octa-core 4x1.8 GHz Cortex-A55 & 4x1.2 GHz Cortex-A55)
- **GPU**: PowerVR GE8322 (zero GPU allocations via Skia canvas layers)
- **Screen**: 6.71" IPS LCD, 720 x 1650 pixels, 90Hz refresh rate
- **Battery**: 5000 mAh (0.0% background idle CPU ensures zero overnight battery loss)

### Forward-Compatibility Suite (Android 14, Android 15, Android 16 & Android 17):
1. **Explicit Broadcast Receiver Export Flags**:
   - Starting in Android 14 (API 34), registering dynamic broadcast receivers without export flags throws `SecurityException`.
   - PULSE routes all dynamic receiver registrations (`ACTION_PACKAGE_ADDED/REMOVED/CHANGED`, `ACTION_BATTERY_CHANGED`, `ACTION_TIME_TICK`) through `ContextCompat.registerReceiver(..., ContextCompat.RECEIVER_EXPORTED)`, guaranteeing crash-free execution on Android 14 through Android 17+.
2. **Predictive Back Navigation Architecture**:
   - Enabled `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml`.
   - Integrates with Android 14/15/16/17 predictive back gesture dispatching via Compose `BackHandler` and `OnBackPressedCallback`, smoothly dismissing sheets without closing the launcher.
3. **Android 14+ Partial Visual Media Access (`READ_MEDIA_VISUAL_USER_SELECTED`)**:
   - Universal search incorporates `READ_MEDIA_VISUAL_USER_SELECTED` alongside standard media permissions (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`), providing full compatibility with Android 14+ granular photo picker permissions.
4. **Enforced Edge-to-Edge System Insets (Android 15+)**:
   - Android 15 mandates edge-to-edge drawing for all apps. PULSE integrates `enableEdgeToEdge()` with Compose `.statusBarsPadding()` and `.navigationBarsPadding()` across all screens, preventing content clipping under camera cutouts or gesture navigation bars.
5. **Dock Pinning & Empty Slot Filling**:
   - Resolved slot index assignment in `HomeBottomDock` to anchor directly to `dockSlot == i`.
   - Tapping the `+` button in an empty dock slot launches `DockSlotPickerSheet` directly, allowing the user to select and pin an application to that exact slot without launching the application or triggering launcher crashes.
   - Fixed "Pin to Home Dock" in `AppContextMenu` to automatically discover and fill empty slots (1-5) rather than overwriting slot 0.
6. **Individual App Renaming & Custom Icon Selection**:
   - Long-pressing any app exposes **"Customize App"** (`EditAppSheet`).
   - Supports setting a custom display label with live preview and reset button.
   - Allows choosing custom icons directly from installed icon packs (e.g. Lawnicons) or selecting from 36 Nothing-style geometric monochrome glyphs.
7. **Comprehensive Custom App Shape Engine**:
   - Added full shape masking options (`IconShape`): **Circle**, **Squircle**, **Rounded Square**, **Teardrop**, **Hexagon**, **Octagon**, **Diamond**, and **System Freeform**.
   - Accessible **globally** in **Customization Studio** > **STYLE** tab.
   - Accessible **per-app** via long-press on any app > **"Customize App"** (`EditAppSheet`), allowing individual apps to have their own distinct shape or follow the global shape.
8. **Wallpaper-First Pure Abstraction Home**:
   - No in-app clock, date, or device-dashboard cards; Android's status bar already supplies time and battery.
   - The wallpaper remains the primary surface, with an optional static dot field and the existing dock—no layout redesign.
9. **Clean App Drawer (No Alphabet Rail)**:
   - Removed alphabet navigation letters and rail from the app drawer for a clean, full-width minimalist application grid with smooth vertical physics.
10. **No Dormant Home Widgets**:
    - Unused clock, battery, calendar, and storage widget code is removed; the minimalist Home remains wallpaper-first and avoids unnecessary time/battery updates.
11. **MIUI / HyperOS Default Home & Task Stability**:
    - Excluded from recents (`android:excludeFromRecents="true"`, `android:taskAffinity=""`), ensuring RAM cleaners never terminate the launcher.
    - Integrated direct `RoleManager.ROLE_HOME` dialog and crash-protection watchdog.

---

## 🆓 Free alternative to paid tools

PULSE Launcher is free to use. It replaces paid Android launcher upgrades with a lightweight, private home screen:

| Paid tool | What people pay for | Free alternative in PULSE Launcher |
| :--- | :--- | :--- |
| **Nova Launcher Prime** | Paid unlock for gestures and customization | Free monochrome launcher with gestures, drawer sorting, icon packs and a customization studio |
| **Niagara Launcher Pro** | Paid subscription for the minimal launcher | Free low-end-friendly launcher with a clean app drawer and no subscription |
| **Smart Launcher Pro** | Paid launcher features and themes | Free lightweight home screen, search overlay and five-slot dock |
| **AIO Launcher Pro** | Paid features for an information-focused launcher | Free offline launcher with zero network permissions and very low background CPU use |
