package org.pulse.launcher

import org.junit.Assert.assertEquals
import org.junit.Test
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.repository.DrawerSortMode
import org.pulse.launcher.data.repository.DrawerSorter

class DrawerSorterTest {

    private val apps = listOf(
        AppItem(packageName = "p.zeta", activityName = "Main", label = "Zeta", launchCount = 2, lastLaunchedTime = 500L),
        AppItem(packageName = "p.alpha", activityName = "Main", label = "Alpha", launchCount = 9, lastLaunchedTime = 100L),
        AppItem(packageName = "p.mid", activityName = "Main", label = "Mid", launchCount = 9, lastLaunchedTime = 900L),
        AppItem(packageName = "p.hidden", activityName = "Main", label = "Hidden", isHidden = true, launchCount = 99, lastLaunchedTime = 9999L)
    )

    @Test
    fun alphabeticalSortExcludesHiddenApps() {
        val sorted = DrawerSorter.sort(apps, DrawerSortMode.ALPHABETICAL)
        assertEquals(listOf("Alpha", "Mid", "Zeta"), sorted.map { it.label })
    }

    @Test
    fun mostUsedSortBreaksTiesByRecentLaunch() {
        val sorted = DrawerSorter.sort(apps, DrawerSortMode.MOST_USED)
        assertEquals(listOf("Mid", "Alpha", "Zeta"), sorted.map { it.label })
    }

    @Test
    fun recentSortOrdersByLastLaunchedTime() {
        val sorted = DrawerSorter.sort(apps, DrawerSortMode.RECENT)
        assertEquals(listOf("Mid", "Zeta", "Alpha"), sorted.map { it.label })
    }
}
