package org.pulse.launcher.data.repository

import org.pulse.launcher.data.model.AppItem
import java.util.Locale

object AppSearchMatcher {

    private data class RankedApp(
        val app: AppItem,
        val score: Int,
        val normalizedLabel: String
    )

    private fun matchScoreNormalized(app: AppItem, query: String, label: String): Int {
        if (query.isEmpty()) return 0
        val pkg = app.packageName.lowercase(Locale.ROOT)

        // 1. Exact match
        if (label == query) return 1000

        // 2. Starts with query
        if (label.startsWith(query)) {
            return 800 - (label.length - query.length)
        }

        // 3. Any word in the app label starts with query
        val words = label.split(" ", "-", "_", ".").filter { it.isNotEmpty() }
        for (word in words) {
            if (word.startsWith(query)) {
                return 600 - (word.length - query.length)
            }
        }

        // 4. Acronym match (e.g. "ytm" for "YouTube Music")
        if (words.size > 1 && query.length <= words.size) {
            val acronym = words.mapNotNull { it.firstOrNull() }.joinToString("")
            if (acronym.startsWith(query)) {
                return 500
            }
        }

        // 5. Contains substring
        val containsIndex = label.indexOf(query)
        if (containsIndex >= 0) {
            return 400 - containsIndex
        }

        // 6. Subsequence match (characters in order)
        if (isSubsequence(query, label)) {
            return 200 - (label.length - query.length)
        }

        // 7. Package name match fallback
        if (pkg.contains(query)) {
            return 100
        }

        return -1
    }

    private fun isSubsequence(query: String, target: String): Boolean {
        var qIdx = 0
        var tIdx = 0
        while (qIdx < query.length && tIdx < target.length) {
            if (query[qIdx] == target[tIdx]) {
                qIdx++
            }
            tIdx++
        }
        return qIdx == query.length
    }

    fun filterAndSort(apps: List<AppItem>, query: String): List<AppItem> {
        val normalizedQuery = query.trim().lowercase(Locale.ROOT)
        if (normalizedQuery.isEmpty()) return apps

        return apps.mapNotNull { app ->
            val normalizedLabel = app.displayLabel.lowercase(Locale.ROOT)
            val score = matchScoreNormalized(app, normalizedQuery, normalizedLabel)
            if (score >= 0) RankedApp(app, score, normalizedLabel) else null
        }.sortedWith(
            compareByDescending<RankedApp> { it.score }
                .thenByDescending { it.app.lastLaunchedTime }
                .thenByDescending { it.app.launchCount }
                .thenBy { it.normalizedLabel }
        ).map { it.app }
    }
}
