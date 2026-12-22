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
                val score = matchScore(app.label.lowercase(), trimmed)
                    ?: matchScore(app.packageName.substringAfterLast('.').lowercase(), trimmed)?.minus(15)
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
