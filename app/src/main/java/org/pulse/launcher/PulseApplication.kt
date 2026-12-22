package org.pulse.launcher

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.pulse.launcher.data.local.PulseDatabase
import org.pulse.launcher.data.preferences.PulsePreferencesRepository
import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.data.repository.AppRepository
import org.pulse.launcher.data.repository.IconPackManager

import org.pulse.launcher.data.repository.UniversalSearchManager
import org.pulse.launcher.ui.MainActivity
import java.io.File
import java.util.Date

data class DeviceHardwareSnapshot(
    val totalRamMb: Int,
    val availableRamMb: Int,
    val isLowRamDevice: Boolean,
    val heapClassMb: Int,
    val iconCacheUsedKb: Int,
    val iconCacheBudgetKb: Int
)

class PulseApplication : Application(), ComponentCallbacks2 {

    private val applicationScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    lateinit var database: PulseDatabase
        private set

    lateinit var iconCache: AppIconCache
        private set

    lateinit var iconPackManager: IconPackManager
        private set

    lateinit var preferencesRepository: PulsePreferencesRepository
        private set

    lateinit var appRepository: AppRepository
        private set

    lateinit var universalSearchManager: UniversalSearchManager
        private set


    override fun onCreate() {
        super.onCreate()

        // Crash protection with anti-restart-loop circuit breaker (preserves Android 16 HOME role)
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                Log.e("PulseLauncher", "Uncaught in ${thread.name}: ${throwable.message}", throwable)
                File(filesDir, "last_crash.log").writeText(
                    "${Date()}: Uncaught in ${thread.name}\n${throwable.stackTraceToString()}\n"
                )
            } catch (_: Throwable) {}

            // Never take down the process for stray non-UI background exceptions
            if (thread != Looper.getMainLooper().thread) {
                return@setDefaultUncaughtExceptionHandler
            }

            try {
                val prefs = getSharedPreferences("pulse_crash_guard", Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val lastCrashMs = prefs.getLong("last_crash_ms", 0L)
                // Must flush synchronously before killProcess terminates the VM
                @SuppressLint("ApplySharedPref")
                prefs.edit().putLong("last_crash_ms", now).commit()

                if (now - lastCrashMs > 5_000L) {
                    val intent = Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    }
                    startActivity(intent)
                    android.os.Process.killProcess(android.os.Process.myPid())
                    kotlin.system.exitProcess(10)
                } else {
                    // Rapid loop detected: delegate safely to platform handler rather than triggering system role revocation
                    defaultHandler?.uncaughtException(thread, throwable)
                }
            } catch (_: Throwable) {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }

        database = PulseDatabase.getInstance(this)
        iconCache = AppIconCache(this)
        iconPackManager = IconPackManager(this)
        iconCache.setIconPackManager(iconPackManager)

        preferencesRepository = PulsePreferencesRepository(this)
        appRepository = AppRepository(this, database.launcherDao(), iconCache)
        universalSearchManager = UniversalSearchManager(this)


        applicationScope.launch {
            preferencesRepository.settingsFlow
                .map { it.selectedIconPack }
                .distinctUntilChanged()
                .collect { packPkg ->
                    iconPackManager.loadIconPack(packPkg)
                    iconCache.clearCache()
                }
        }
    }

    fun readLastCrashLog(maxChars: Int = 4000): String? {
        return try {
            val file = File(filesDir, "last_crash.log")
            if (!file.exists() || file.length() == 0L) return null
            val content = file.readText()
            if (content.isBlank()) null
            else if (content.length > maxChars) content.take(maxChars) + "\n..."
            else content
        } catch (_: Throwable) {
            null
        }
    }

    fun clearLastCrashLog(): Boolean {
        return try {
            val file = File(filesDir, "last_crash.log")
            if (file.exists()) file.delete() else true
        } catch (_: Throwable) {
            false
        }
    }

    fun getHardwareSnapshot(): DeviceHardwareSnapshot {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).toInt()
        val availMb = (memInfo.availMem / (1024L * 1024L)).toInt()
        val stats = iconCache.getStats()
        return DeviceHardwareSnapshot(
            totalRamMb = totalMb,
            availableRamMb = availMb,
            isLowRamDevice = am?.isLowRamDevice == true || totalMb in 1..3200,
            heapClassMb = am?.memoryClass ?: 192,
            iconCacheUsedKb = stats.usedKb,
            iconCacheBudgetKb = stats.budgetKb
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        try {
            appRepository.trimMemory(level)
        } catch (_: Throwable) {}
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        try {
            appRepository.updateLocale()
        } catch (_: Throwable) {}
    }
}
