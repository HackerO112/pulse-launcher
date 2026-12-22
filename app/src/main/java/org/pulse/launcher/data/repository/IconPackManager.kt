package org.pulse.launcher.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class IconPackInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null
)

class IconPackManager(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    private val appFilterMap = ConcurrentHashMap<String, String>()
    @Volatile
    private var currentIconPackPackage: String? = null
    @Volatile
    private var iconPackResources: Resources? = null

    companion object {
        const val ICON_PACK_SYSTEM = ""
        const val ICON_PACK_MONOCHROME = "pulse.monochrome"

        private val ICON_PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK",
            "com.anddoes.launcher.THEME"
        )
    }

    private fun getAppInfoCompat(pkg: String) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
    } else {
        @Suppress("DEPRECATION")
        pm.getApplicationInfo(pkg, 0)
    }

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val iconPacks = mutableMapOf<String, IconPackInfo>()

        for (action in ICON_PACK_ACTIONS) {
            val intent = Intent(action)
            val resolveInfos = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, 0)
                }
            } catch (_: Exception) {
                emptyList()
            }

            for (ri in resolveInfos) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (!iconPacks.containsKey(pkg)) {
                    val label = try {
                        ri.loadLabel(pm).toString()
                    } catch (_: Exception) {
                        pkg
                    }
                    val icon = try {
                        ri.loadIcon(pm)
                    } catch (_: Exception) {
                        null
                    }
                    iconPacks[pkg] = IconPackInfo(packageName = pkg, label = label, icon = icon)
                }
            }
        }

        val commonPacks = listOf(
            "app.lawnchair.lawnicons",
            "com.google.android.apps.nexuslauncher.lawnicons",
            "com.whicons.iconpack",
            "com.monochrome.iconpack"
        )
        for (pkg in commonPacks) {
            if (!iconPacks.containsKey(pkg)) {
                try {
                    val appInfo = getAppInfoCompat(pkg)
                    val label = pm.getApplicationLabel(appInfo).toString()
                    val icon = pm.getApplicationIcon(appInfo)
                    iconPacks[pkg] = IconPackInfo(pkg, label, icon)
                } catch (_: PackageManager.NameNotFoundException) {}
            }
        }

        iconPacks.values.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    // Dynamic resource name lookup is required for external third-party icon pack APKs
    @SuppressLint("DiscouragedApi")
    suspend fun loadIconPack(packageName: String) = withContext(Dispatchers.IO) {
        if (packageName == ICON_PACK_SYSTEM || packageName == ICON_PACK_MONOCHROME || packageName.isBlank()) {
            currentIconPackPackage = null
            iconPackResources = null
            appFilterMap.clear()
            return@withContext
        }

        if (currentIconPackPackage == packageName && appFilterMap.isNotEmpty()) {
            return@withContext
        }

        try {
            val appInfo = getAppInfoCompat(packageName)
            iconPackResources = pm.getResourcesForApplication(appInfo)
            currentIconPackPackage = packageName
            appFilterMap.clear()

            var stream: InputStream? = null
            try {
                val packContext = context.createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
                stream = packContext.assets.open("appfilter.xml")
            } catch (_: Exception) {}

            if (stream != null) {
                stream.use { parseAppFilterXml(it) }
            } else {
                val resId = iconPackResources?.getIdentifier("appfilter", "xml", packageName) ?: 0
                if (resId != 0) {
                    iconPackResources?.getXml(resId)?.let { parseXmlPullParser(it) }
                }
            }
        } catch (_: Exception) {
            currentIconPackPackage = null
            iconPackResources = null
            appFilterMap.clear()
        }
    }

    private fun parseAppFilterXml(stream: InputStream) {
        try {
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(stream, "UTF-8")
            parseXmlPullParser(parser)
        } catch (_: Exception) {}
    }

    private fun parseXmlPullParser(parser: XmlPullParser) {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name.equals("item", ignoreCase = true)) {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    val cleanKey = cleanComponentKey(component)
                    appFilterMap[cleanKey] = drawable
                    val pkgOnly = cleanKey.substringBefore('/')
                    if (pkgOnly.isNotBlank()) {
                        appFilterMap.putIfAbsent(pkgOnly, drawable)
                    }
                }
            }
            eventType = parser.next()
        }
    }

    private fun cleanComponentKey(raw: String): String {
        var str = raw.trim()
        if (str.startsWith("ComponentInfo{") && str.endsWith("}")) {
            str = str.substring("ComponentInfo{".length, str.length - 1)
        }
        return str
    }

    fun getCurrentPackPackage(): String? = currentIconPackPackage

    @SuppressLint("DiscouragedApi")
    fun getDrawableByName(packPackage: String, drawableName: String): Drawable? {
        val targetPkg = if (packPackage.isNotBlank()) packPackage else currentIconPackPackage ?: return null
        val resources = if (targetPkg == currentIconPackPackage && iconPackResources != null) {
            iconPackResources
        } else {
            try {
                pm.getResourcesForApplication(getAppInfoCompat(targetPkg))
            } catch (_: Exception) {
                null
            }
        } ?: return null

        val resId = resources.getIdentifier(drawableName, "drawable", targetPkg)
        if (resId == 0) return null

        return try {
            ResourcesCompat.getDrawable(resources, resId, null)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getAvailableIconsForPack(packPackage: String): List<String> = withContext(Dispatchers.IO) {
        val targetPkg = if (packPackage.isNotBlank()) packPackage else currentIconPackPackage ?: return@withContext emptyList()
        if (targetPkg == currentIconPackPackage && appFilterMap.isNotEmpty()) {
            return@withContext appFilterMap.values.distinct().sorted()
        }
        val list = mutableSetOf<String>()
        try {
            val packContext = context.createPackageContext(targetPkg, Context.CONTEXT_IGNORE_SECURITY)
            packContext.assets.open("appfilter.xml").use { stream ->
                val factory = XmlPullParserFactory.newInstance()
                val parser = factory.newPullParser()
                parser.setInput(stream, "UTF-8")
                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    if (eventType == XmlPullParser.START_TAG && parser.name.equals("item", ignoreCase = true)) {
                        val drawable = parser.getAttributeValue(null, "drawable")
                        if (!drawable.isNullOrBlank()) {
                            list.add(drawable)
                        }
                    }
                    eventType = parser.next()
                }
            }
        } catch (_: Exception) {}
        list.sorted()
    }

    @SuppressLint("DiscouragedApi")
    fun getIcon(packageName: String, activityName: String): Drawable? {
        val packPkg = currentIconPackPackage ?: return null
        val resources = iconPackResources ?: return null

        val exactKey = if (activityName.isNotEmpty()) "$packageName/$activityName" else packageName
        val drawableName = appFilterMap[exactKey] ?: appFilterMap[packageName] ?: return null

        val resId = resources.getIdentifier(drawableName, "drawable", packPkg)
        if (resId == 0) return null

        return try {
            ResourcesCompat.getDrawable(resources, resId, null)
        } catch (_: Exception) {
            null
        }
    }
}
