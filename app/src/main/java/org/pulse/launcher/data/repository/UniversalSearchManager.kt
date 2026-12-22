package org.pulse.launcher.data.repository

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.pulse.launcher.data.model.AppItem

data class ContactResult(
    val id: Long,
    val name: String,
    val phoneNumber: String
)

data class FileResult(
    val id: Long,
    val name: String,
    val uri: Uri,
    val size: Long,
    val mimeType: String?
)

data class SettingShortcut(
    val title: String,
    val description: String,
    val intentAction: String,
    val keywords: List<String>
)

data class UniversalSearchResults(
    val apps: List<AppItem> = emptyList(),
    val contacts: List<ContactResult> = emptyList(),
    val files: List<FileResult> = emptyList(),
    val settings: List<SettingShortcut> = emptyList(),
    val hasContactsPermission: Boolean = false,
    val hasStoragePermission: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val isEmpty: Boolean get() = apps.isEmpty() && contacts.isEmpty() && files.isEmpty() && settings.isEmpty()
}

class UniversalSearchManager(private val context: Context) {

    private val systemSettingsIndex = listOf(
        SettingShortcut(
            title = "Wi-Fi Settings",
            description = "Manage wireless network connections",
            intentAction = Settings.ACTION_WIFI_SETTINGS,
            keywords = listOf("wifi", "wi-fi", "wireless", "internet", "network", "wlan")
        ),
        SettingShortcut(
            title = "Bluetooth Settings",
            description = "Pair and connect wireless devices",
            intentAction = Settings.ACTION_BLUETOOTH_SETTINGS,
            keywords = listOf("bluetooth", "bt", "pair", "headphones", "wireless")
        ),
        SettingShortcut(
            title = "Display & Brightness",
            description = "Screen timeout, dark theme, and brightness",
            intentAction = Settings.ACTION_DISPLAY_SETTINGS,
            keywords = listOf("display", "brightness", "screen", "theme", "night light", "timeout")
        ),
        SettingShortcut(
            title = "Sound & Vibration",
            description = "Volume, ringtone, and silent mode",
            intentAction = Settings.ACTION_SOUND_SETTINGS,
            keywords = listOf("sound", "volume", "vibration", "ringtone", "audio", "silent")
        ),
        SettingShortcut(
            title = "Battery Saver & Usage",
            description = "Battery optimization and percentage",
            intentAction = Settings.ACTION_BATTERY_SAVER_SETTINGS,
            keywords = listOf("battery", "power", "charge", "energy", "saver", "percentage")
        ),
        SettingShortcut(
            title = "Storage Settings",
            description = "Internal storage and SD card manager",
            intentAction = Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
            keywords = listOf("storage", "space", "memory", "sd card", "clean", "disk")
        ),
        SettingShortcut(
            title = "Applications & Permissions",
            description = "Manage installed apps and app permissions",
            intentAction = Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS,
            keywords = listOf("apps", "applications", "permissions", "uninstall", "manage")
        ),
        SettingShortcut(
            title = "Date & Time",
            description = "Clock format, time zone, and calendar",
            intentAction = Settings.ACTION_DATE_SETTINGS,
            keywords = listOf("date", "time", "clock", "timezone", "format", "hours")
        ),
        SettingShortcut(
            title = "Accessibility Settings",
            description = "Screen reader, screen lock service, and shortcuts",
            intentAction = Settings.ACTION_ACCESSIBILITY_SETTINGS,
            keywords = listOf("accessibility", "lock", "screen lock", "talkback", "assist")
        ),
        SettingShortcut(
            title = "Default Applications",
            description = "Set default home, browser, and phone apps",
            intentAction = Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
            keywords = listOf("default", "home", "launcher", "browser", "default apps")
        ),
        SettingShortcut(
            title = "Device Wallpaper",
            description = "Set home and lock screen wallpaper",
            intentAction = Intent.ACTION_SET_WALLPAPER,
            keywords = listOf("wallpaper", "background", "photo", "image")
        ),
        SettingShortcut(
            title = "Network & Mobile Data",
            description = "SIM cards, cellular data, and hotspot",
            intentAction = Settings.ACTION_WIRELESS_SETTINGS,
            keywords = listOf("network", "mobile data", "cellular", "sim", "hotspot", "apn")
        )
    )

    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun searchSettings(query: String): List<SettingShortcut> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return systemSettingsIndex.filter { setting ->
            setting.title.lowercase().contains(q) ||
                setting.description.lowercase().contains(q) ||
                setting.keywords.any { it.contains(q) }
        }.take(5)
    }

    suspend fun searchUniversal(
        query: String,
        allApps: List<AppItem>,
        includeContacts: Boolean = true,
        includeFiles: Boolean = true
    ): UniversalSearchResults = coroutineScope {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@coroutineScope UniversalSearchResults(
                hasContactsPermission = includeContacts && hasContactsPermission(),
                hasStoragePermission = includeFiles && hasStoragePermission()
            )
        }

        val hasContacts = includeContacts && hasContactsPermission()
        val hasStorage = includeFiles && hasStoragePermission()

        val appsDeferred = async(Dispatchers.Default) {
            AppSearchMatcher.filterAndSort(allApps, trimmed).take(8)
        }
        val settingsDeferred = async(Dispatchers.Default) {
            searchSettings(trimmed)
        }
        val contactsDeferred = async(Dispatchers.IO) {
            if (hasContacts) searchContacts(trimmed) else Result.success(emptyList())
        }
        val filesDeferred = async(Dispatchers.IO) {
            if (hasStorage) searchFiles(trimmed) else Result.success(emptyList())
        }

        val contactRes = contactsDeferred.await()
        val fileRes = filesDeferred.await()
        val err = contactRes.exceptionOrNull()?.localizedMessage ?: fileRes.exceptionOrNull()?.localizedMessage

        UniversalSearchResults(
            apps = appsDeferred.await(),
            contacts = contactRes.getOrDefault(emptyList()),
            files = fileRes.getOrDefault(emptyList()),
            settings = settingsDeferred.await(),
            hasContactsPermission = hasContacts,
            hasStoragePermission = hasStorage,
            isLoading = false,
            errorMessage = err
        )
    }

    /**
     * Android 11-16 compliant Bundle query (avoids IllegalArgumentException on LIMIT in sortOrder).
     */
    private fun searchContacts(query: String): Result<List<ContactResult>> = runCatching {
        val results = mutableListOf<ContactResult>()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val queryArgs = Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
            )
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf("%$query%", "%$query%"))
            putStringArray(
                ContentResolver.QUERY_ARG_SORT_COLUMNS,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            )
            putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_ASCENDING)
            putInt(ContentResolver.QUERY_ARG_LIMIT, 6)
        }

        context.contentResolver.query(uri, projection, queryArgs, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            val seenNumbers = mutableSetOf<String>()
            while (cursor.moveToNext() && results.size < 6) {
                val id = if (idIdx >= 0) cursor.getLong(idIdx) else 0L
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "Contact" else "Contact"
                val number = if (numberIdx >= 0) cursor.getString(numberIdx) ?: "" else ""

                val cleanNum = number.replace(Regex("[^0-9+]"), "")
                if (cleanNum.isNotEmpty() && seenNumbers.add(cleanNum)) {
                    results.add(ContactResult(id, name, number))
                }
            }
        }
        results
    }

    /**
     * Android 11-16 compliant MediaStore Bundle query using QUERY_ARG_LIMIT.
     */
    private fun searchFiles(query: String): Result<List<FileResult>> = runCatching {
        val results = mutableListOf<FileResult>()
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.MIME_TYPE
        )

        val queryArgs = Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
            )
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf("%$query%"))
            putStringArray(
                ContentResolver.QUERY_ARG_SORT_COLUMNS,
                arrayOf(MediaStore.Files.FileColumns.DATE_MODIFIED)
            )
            putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
            putInt(ContentResolver.QUERY_ARG_LIMIT, 6)
        }

        context.contentResolver.query(uri, projection, queryArgs, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
            val nameIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
            val mimeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)

            while (cursor.moveToNext() && results.size < 6) {
                val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "File" else "File"
                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                val fileUri = ContentUris.withAppendedId(uri, id)
                results.add(FileResult(id, name, fileUri, size, mime))
            }
        }
        results
    }

    fun openContact(phoneNumber: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun messageContact(phoneNumber: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phoneNumber")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openFile(fileUri: Uri, mimeType: String?): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, mimeType ?: "*/*")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(fileUri, "*/*")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(fallbackIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openSetting(action: String): Boolean {
        return try {
            val intent = Intent(action).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun searchWeb(query: String): Boolean {
        return try {
            val url = "https://www.google.com/search?q=" + Uri.encode(query)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
