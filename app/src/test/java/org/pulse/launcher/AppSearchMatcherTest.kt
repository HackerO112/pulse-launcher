package org.pulse.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.repository.AppSearchMatcher

class AppSearchMatcherTest {

    private val sampleApps = listOf(
        AppItem(packageName = "com.google.android.youtube", activityName = "MainActivity", label = "YouTube"),
        AppItem(packageName = "com.google.android.apps.youtube.music", activityName = "MainActivity", label = "YouTube Music"),
        AppItem(packageName = "com.google.android.calculator", activityName = "CalculatorActivity", label = "Calculator"),
        AppItem(packageName = "com.google.android.dialer", activityName = "DialerActivity", label = "Phone"),
        AppItem(packageName = "com.android.chrome", activityName = "Main", label = "Chrome"),
        AppItem(packageName = "com.google.android.apps.photos", activityName = "PhotosActivity", label = "Google Photos")
    )

    @Test
    fun testExactMatchScoresHighest() {
        val results = AppSearchMatcher.filterAndSort(sampleApps, "Chrome")
        assertEquals(1, results.size)
        assertEquals("Chrome", results[0].label)
    }

    @Test
    fun testPrefixMatch() {
        val results = AppSearchMatcher.filterAndSort(sampleApps, "calc")
        assertTrue(results.isNotEmpty())
        assertEquals("Calculator", results[0].label)
    }

    @Test
    fun testAcronymMatch() {
        val results = AppSearchMatcher.filterAndSort(sampleApps, "ytm")
        assertTrue(results.isNotEmpty())
        assertEquals("YouTube Music", results[0].label)
    }

    @Test
    fun testSubsequenceMatch() {
        val results = AppSearchMatcher.filterAndSort(sampleApps, "clc")
        assertTrue(results.isNotEmpty())
        assertEquals("Calculator", results[0].label)
    }

    @Test
    fun testCaseInsensitiveSearch() {
        val resultsLower = AppSearchMatcher.filterAndSort(sampleApps, "youtube")
        val resultsUpper = AppSearchMatcher.filterAndSort(sampleApps, "YOUTUBE")
        assertEquals(resultsLower.size, resultsUpper.size)
    }

    @Test
    fun customDisplayNameIsSearchable() {
        val renamed = sampleApps.first().copy(customLabel = "Daily Video")
        val results = AppSearchMatcher.filterAndSort(listOf(renamed), "daily")
        assertEquals(renamed, results.single())
    }

    @Test
    fun recentLaunchRanksAheadWhenTextMatchesEqually() {
        val frequentOlder = AppItem(
            packageName = "com.example.notes.old",
            label = "Notes",
            launchCount = 30,
            lastLaunchedTime = 100L
        )
        val recent = AppItem(
            packageName = "com.example.notes.recent",
            label = "Notes",
            launchCount = 1,
            lastLaunchedTime = 200L
        )

        assertEquals(recent, AppSearchMatcher.filterAndSort(listOf(frequentOlder, recent), "notes").first())
    }

    @Test
    fun exactMatchStaysAheadOfMoreRecentlyUsedFuzzyMatch() {
        val exact = AppItem(packageName = "com.example.mail", label = "Mail")
        val fuzzy = AppItem(
            packageName = "com.example.mail.beta",
            label = "Mail Beta",
            launchCount = 100,
            lastLaunchedTime = Long.MAX_VALUE
        )

        assertEquals(exact, AppSearchMatcher.filterAndSort(listOf(fuzzy, exact), "mail").first())
    }
}
