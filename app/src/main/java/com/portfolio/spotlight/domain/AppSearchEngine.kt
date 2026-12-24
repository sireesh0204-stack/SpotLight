package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.AppItem

data class AppSearchResult(
    val matches: List<AppItem>,
    val autoLaunchCandidate: AppItem?,
)

object AppSearchEngine {

    fun searchApps(
        apps: List<AppItem>,
        query: String,
        limit: Int = 8,
    ): List<AppItem> = searchAppsWithAutoCandidate(apps, query, limit).matches

    fun singleAutoLaunchCandidate(
        apps: List<AppItem>,
        query: String,
    ): AppItem? = searchAppsWithAutoCandidate(apps, query, limit = 1).autoLaunchCandidate

    fun searchAppsWithAutoCandidate(
        apps: List<AppItem>,
        query: String,
        limit: Int = 8,
    ): AppSearchResult {
        val trailingSpace = query.endsWith(' ')
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return AppSearchResult(emptyList(), null)

        val scored = ArrayList<Pair<AppItem, Int>>(minOf(apps.size, 32))
        var singleApp: AppItem? = null
        var singleScore = 0
        var totalMatches = 0

        for (i in apps.indices) {
            val app = apps[i]
            val score = bestMatchScore(app, trimmed) ?: continue
            scored += app to score
            totalMatches++
            if (totalMatches == 1) {
                singleApp = app
                singleScore = score
            }
        }

        if (scored.isEmpty()) return AppSearchResult(emptyList(), null)

        val autoCandidate = if (
            !trailingSpace &&
            trimmed.length >= 2 &&
            totalMatches == 1 &&
            singleScore >= AUTO_LAUNCH_MIN_SCORE
        ) {
            singleApp
        } else {
            null
        }

        scored.sortWith(
            compareByDescending<Pair<AppItem, Int>> { it.second }
                .thenByDescending { it.first.usageScore }
                .thenBy { it.first.searchLabel }
        )

        val takeCount = minOf(limit, scored.size)
        val matches = ArrayList<AppItem>(takeCount)
        for (i in 0 until takeCount) {
            matches += scored[i].first
        }
        return AppSearchResult(matches = matches, autoLaunchCandidate = autoCandidate)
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
                    .thenBy { it.searchLabel }
            )
            .take(limit)
            .toList()
    }

    private fun bestMatchScore(app: AppItem, normalizedQuery: String): Int? =
        matchScoreIndexed(app.searchLabel, app.searchWords, normalizedQuery)
            ?: matchScore(app.searchPackageSuffix, normalizedQuery)?.minus(15)

    internal fun matchScore(text: String, query: String): Int? {
        if (text.isEmpty() || query.isEmpty()) return null
        return matchScoreIndexed(text, text.split(' ', '-', '_', '.'), query)
    }

    private fun matchScoreIndexed(
        text: String,
        words: List<String>,
        query: String,
    ): Int? {
        if (text.isEmpty() || query.isEmpty()) return null
        if (text == query) return 100
        if (text.startsWith(query)) return maxOf(73, 85 - (text.length - query.length))

        // Word-boundary start match (e.g., "maps" in "Google Maps")
        for (i in words.indices) {
            if (words[i].startsWith(query)) return 72
        }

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

    private const val AUTO_LAUNCH_MIN_SCORE = 50
}
