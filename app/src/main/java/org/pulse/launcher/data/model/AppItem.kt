package org.pulse.launcher.data.model

import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable

/**
 * Lightweight immutable representation of an installed launcher application.
 */
@Immutable
data class AppItem(
    val packageName: String,
    val activityName: String = "",
    val label: String,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isSystemApp: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedTime: Long = 0L,
    val isDock: Boolean = false,
    val dockSlot: Int = -1,
    val customLabel: String? = null,
    val customIconDrawableName: String? = null,
    val customIconPackPackage: String? = null,
    val customShape: IconShape? = null
) {
    val displayLabel: String get() = customLabel?.takeIf { it.isNotBlank() } ?: label
    val key: String get() = "$packageName/$activityName"
}
