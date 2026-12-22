package org.pulse.launcher.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_apps")
data class FavoriteAppEntity(
    @PrimaryKey val packageName: String,
    val activityName: String = "",
    val pinnedOrder: Int = 0
)

@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(
    @PrimaryKey val packageName: String,
    val hiddenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_apps")
data class RecentAppEntity(
    @PrimaryKey val packageName: String,
    val activityName: String = "",
    val launchCount: Int = 1,
    val lastLaunchedTime: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_shortcuts",
    indices = [
        Index(value = ["packageName"]),
        Index(value = ["isDock", "slotIndex"])
    ]
)
data class CustomShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val activityName: String,
    val label: String,
    val slotIndex: Int,
    val isDock: Boolean = true
)

@Entity(tableName = "app_customizations")
data class AppCustomizationEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    val customIconDrawableName: String? = null,
    val customIconPackPackage: String? = null,
    val customShape: String? = null
)
