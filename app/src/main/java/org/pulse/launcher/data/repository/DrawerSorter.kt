package org.pulse.launcher.data.repository

import org.pulse.launcher.data.model.AppItem
import java.text.Collator
import java.util.Locale

enum class DrawerSortMode(val label: String) {
    ALPHABETICAL("A–Z"),
    MOST_USED("Most used"),
    RECENT("Recent")
}

object DrawerSorter {

    private val alphabeticalCollator: Collator =
        Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }

    fun sort(apps: List<AppItem>, mode: DrawerSortMode): List<AppItem> {
        val visible = apps.filter { !it.isHidden }
        return when (mode) {
            DrawerSortMode.ALPHABETICAL -> {
                val collator = alphabeticalCollator
                visible.sortedWith { a, b ->
                    val byLabel = collator.compare(a.displayLabel, b.displayLabel)
                    if (byLabel != 0) byLabel else a.key.compareTo(b.key)
                }
            }
            DrawerSortMode.MOST_USED -> visible.sortedWith(
                compareByDescending<AppItem> { it.launchCount }
                    .thenByDescending { it.lastLaunchedTime }
                    .thenBy { it.displayLabel.lowercase(Locale.ROOT) }
            )
            DrawerSortMode.RECENT -> visible.sortedWith(
                compareByDescending<AppItem> { it.lastLaunchedTime }
                    .thenByDescending { it.launchCount }
                    .thenBy { it.displayLabel.lowercase(Locale.ROOT) }
            )
        }
    }
}
