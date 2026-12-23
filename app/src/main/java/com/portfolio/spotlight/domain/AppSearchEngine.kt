package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.AppItem

object AppSearchEngine {

    fun searchApps(
        apps: List<AppItem>,
        query: String,
        limit: Int = 8,
    ): List<AppItem> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()

        return apps
            .mapNotNull { app ->
                val score = bestMatchScore(app, trimmed)
                if (score != null) app to score else null
            }
            .sortedWith(
                compareByDescending<Pair<AppItem, Int>> { it.second }
                    .thenByDescending { it.first.usageScore }
                    .thenBy { it.first.label.lowercase() }
            )
            .take(limit)
            .map { it.first }
    }

    fun singleAutoLaunchCandidate(
        apps: List<AppItem>,
        query: String,
    ): AppItem? {
        if (query.endsWith(' ')) return null
        val trimmed = query.trim().lowercase()
        if (trimmed.length < 2) return null

        val matches = apps.mapNotNull { app ->
            val score = bestMatchScore(app, trimmed)
            if (score != null) app to score else null
        }
        return if (matches.size == 1 && matches[0].second >= AUTO_LAUNCH_MIN_SCORE) {
            matches[0].first
        } else {
            null
        }
    }

    private fun bestMatchScore(app: AppItem, normalizedQuery: String): Int? =
        matchScore(app.label.lowercase(), normalizedQuery)
            ?: matchScore(app.packageName.substringAfterLast('.').lowercase(), normalizedQuery)?.minus(15)

    private const val AUTO_LAUNCH_MIN_SCORE = 50

    fun offHomeFrequentApps(
        apps: List<AppItem>,
        homePackages: Set<String>,
        selfPackage: String,
        limit: Int = 8,
    ): List<AppItem> {
        return apps
            .asSequence()
            .filter { it.packageName != selfPackage }
            .filter { it.packageName !in homePackages }
            .sortedWith(
                compareByDescending<AppItem> { it.usageScore }
                    .thenBy { it.label.lowercase() }
            )
            .take(limit)
            .toList()
    }

    internal fun matchScore(text: String, query: String): Int? {
        if (text.isEmpty() || query.isEmpty()) return null
        if (text == query) return 100
        if (text.startsWith(query)) return maxOf(73, 85 - (text.length - query.length))

        // Word-boundary start match (e.g., "maps" in "Google Maps")
        val words = text.split(' ', '-', '_', '.')
        if (words.any { it.startsWith(query) }) return 72

        // Substring match
        val subIndex = text.indexOf(query)
        if (subIndex >= 0) return 60 - subIndex.coerceAtMost(10)

        // Fuzzy ordered subsequence match (e.g., "trp" -> "TripIt")
        var qIdx = 0
        var lastMatch = -1
        var consecutiveBonus = 0
        for (i in text.indices) {
            if (text[i] == query[qIdx]) {
                if (lastMatch == i - 1) consecutiveBonus += 3
                lastMatch = i
                qIdx++
                if (qIdx == query.length) {
                    return (30 + consecutiveBonus.coerceAtMost(15) - (text.length - query.length).coerceAtMost(12)).coerceAtLeast(1)
                }
            }
        }
        return null
    }
}
