package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.AppItem
import java.util.Locale
import kotlin.math.abs

data class AppSearchResult(
    val matches: List<AppItem>,
    val autoLaunchCandidate: AppItem?,
    val autoLaunchIsExact: Boolean = false,
)

object AppSearchEngine {

    private const val TIER_EXACT = 120
    private const val TIER_PREFIX_BASE = 92
    private const val TIER_PREFIX_MIN = 80
    private const val TIER_WORD_START = 75
    private const val TIER_INITIALS_EXACT = 76
    private const val TIER_INITIALS_PREFIX = 73
    private const val TIER_SHORTHAND_ALIAS = 74
    private const val TIER_SUBSTRING_BASE = 62
    private const val TIER_PACKAGE_PREFIX = 48
    private const val TIER_TYPO_FULL = 44
    private const val TIER_TYPO_PREFIX = 40
    private const val TIER_FUZZY_MAX = 36
    private const val AUTO_LAUNCH_MIN_BASE_SCORE = TIER_WORD_START

    private val shorthandAliases: Map<String, Set<String>> = mapOf(
        "yt" to setOf("youtube", "com.google.android.youtube"),
        "wa" to setOf("whatsapp", "com.whatsapp", "com.whatsapp.w4b"),
        "ig" to setOf("instagram", "com.instagram.android"),
        "fb" to setOf("facebook", "com.facebook.katana", "com.facebook.lite"),
        "tg" to setOf("telegram", "org.telegram.messenger"),
        "gm" to setOf("gmail", "google maps", "com.google.android.gm", "com.google.android.apps.maps"),
        "gp" to setOf("google pay", "gpay", "google photos", "com.google.android.apps.nbu.paisa.user"),
        "gpay" to setOf("google pay", "gpay", "com.google.android.apps.nbu.paisa.user", "com.google.android.apps.walletnfcrel"),
        "sp" to setOf("spotify", "com.spotify.music"),
        "nf" to setOf("netflix", "com.netflix.mediaclient"),
        "amz" to setOf("amazon", "amazon shopping", "com.amazon.mShop.android.shopping"),
        "tt" to setOf("tiktok", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
        "sc" to setOf("snapchat", "com.snapchat.android"),
        "dc" to setOf("discord", "com.discord"),
        "gh" to setOf("github", "com.github.android"),
        "li" to setOf("linkedin", "com.linkedin.android"),
        "pp" to setOf("paypal", "phonepe", "com.paypal.android.p2pmobile", "com.phonepe.app"),
        "cg" to setOf("chatgpt", "com.openai.chatgpt"),
        "calc" to setOf("calculator"),
        "cam" to setOf("camera"),
        "cal" to setOf("calendar"),
        "msg" to setOf("messages", "messaging"),
        "set" to setOf("settings"),
        "gal" to setOf("gallery"),
        "pho" to setOf("photos", "phone"),
        "chr" to setOf("chrome"),
        "clk" to setOf("clock"),
    )

    private data class ScoredApp(
        val app: AppItem,
        val baseScore: Int,
        val sortScore: Int,
        val autoEligible: Boolean,
    )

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
        val trimmed = query.trim().lowercase(Locale.US)
        if (trimmed.isEmpty()) return AppSearchResult(emptyList(), null, false)

        val primaryHits = ArrayList<ScoredApp>(minOf(apps.size, 32))
        val fallbackHits = ArrayList<ScoredApp>(8)

        for (i in apps.indices) {
            val app = apps[i]
            val primaryScore = primaryMatchScore(app, trimmed)
            if (primaryScore != null) {
                val boost = frecencyBonus(app.usageScore, primaryScore)
                val autoOk = primaryScore >= AUTO_LAUNCH_MIN_BASE_SCORE &&
                    isDirectPrefixOrWordStart(app, trimmed)
                primaryHits += ScoredApp(
                    app = app,
                    baseScore = primaryScore,
                    sortScore = primaryScore + boost,
                    autoEligible = autoOk,
                )
            } else if (trimmed.length >= 3) {
                val fallbackScore = fallbackMatchScore(app, trimmed)
                if (fallbackScore != null) {
                    val boost = frecencyBonus(app.usageScore, fallbackScore)
                    fallbackHits += ScoredApp(
                        app = app,
                        baseScore = fallbackScore,
                        sortScore = fallbackScore + boost,
                        autoEligible = false,
                    )
                }
            }
        }

        // Only surface typo/fuzzy fallbacks when no direct primary match exists
        val active = if (primaryHits.isNotEmpty()) primaryHits else fallbackHits
        if (active.isEmpty()) return AppSearchResult(emptyList(), null, false)

        active.sortWith(
            compareByDescending<ScoredApp> { it.sortScore }
                .thenByDescending { it.app.usageScore }
                .thenBy { it.app.searchLabel }
        )

        val autoCandidateEntry = if (
            !trailingSpace &&
            primaryHits.size == 1 &&
            primaryHits[0].autoEligible
        ) {
            val sole = primaryHits[0]
            val isExact = sole.baseScore == TIER_EXACT
            val minLenOk = trimmed.length >= 3 || (trimmed.length == 2 && isExact)
            val commandGuardOk = isExact || !SmartAnswerEngine.isReservedCommandPrefix(trimmed)
            if (minLenOk && commandGuardOk) sole else null
        } else {
            null
        }

        val takeCount = minOf(limit, active.size)
        val matches = ArrayList<AppItem>(takeCount)
        for (i in 0 until takeCount) {
            matches += active[i].app
        }
        return AppSearchResult(
            matches = matches,
            autoLaunchCandidate = autoCandidateEntry?.app,
            autoLaunchIsExact = autoCandidateEntry?.baseScore == TIER_EXACT,
        )
    }

    private fun isDirectPrefixOrWordStart(app: AppItem, query: String): Boolean {
        if (app.searchLabel == query || app.searchLabel.startsWith(query)) return true
        for (i in app.searchWords.indices) {
            if (app.searchWords[i].startsWith(query)) return true
        }
        for (i in app.searchCamelWords.indices) {
            if (app.searchCamelWords[i].startsWith(query)) return true
        }
        return false
    }

    private fun primaryMatchScore(app: AppItem, query: String): Int? {
        val text = app.searchLabel
        if (text.isEmpty() || query.isEmpty()) return null

        // 1. Exact label match
        if (text == query) return TIER_EXACT

        // 2. Label prefix match
        if (text.startsWith(query)) {
            return maxOf(TIER_PREFIX_MIN, TIER_PREFIX_BASE - (text.length - query.length))
        }

        // 3. Word-start / camelCase-word-start match (e.g., "maps" in "Google Maps", "tube" in "YouTube")
        for (i in app.searchWords.indices) {
            if (app.searchWords[i].startsWith(query)) return TIER_WORD_START
        }
        for (i in app.searchCamelWords.indices) {
            if (app.searchCamelWords[i].startsWith(query)) return TIER_WORD_START
        }

        // 4. Acronym / initials match for 2+ char queries (e.g., "yt" -> YouTube, "wa" -> WhatsApp, "gm" -> Google Maps)
        if (query.length >= 2 && app.searchInitials.isNotEmpty()) {
            if (app.searchInitials == query) return TIER_INITIALS_EXACT
            if (app.searchInitials.startsWith(query)) return TIER_INITIALS_PREFIX
        }

        // 5. Curated shorthand aliases (e.g., "ig" -> Instagram, "tg" -> Telegram, "gm" -> Gmail)
        if (query.length >= 2) {
            val targets = shorthandAliases[query]
            if (targets != null && (text in targets || app.packageName.lowercase(Locale.US) in targets)) {
                return TIER_SHORTHAND_ALIAS
            }
        }

        // 6. Mid-word label substring (require >= 3 chars so 1-2 char queries never pull noise)
        if (query.length >= 3) {
            val subIndex = text.indexOf(query)
            if (subIndex >= 0) return TIER_SUBSTRING_BASE - subIndex.coerceAtMost(10)

            // 7. Package suffix prefix ONLY (require >= 3 chars — prevents "c" matching Drive's "docs")
            if (app.searchPackageSuffix.startsWith(query)) {
                return TIER_PACKAGE_PREFIX
            }
        }

        return null
    }

    private fun fallbackMatchScore(app: AppItem, query: String): Int? {
        val text = app.searchLabel
        if (text.isEmpty()) return null

        // 1. 1-edit Damerau-Levenshtein typo tolerance on >= 4-char queries
        if (query.length >= 4) {
            if (isEditDistanceAtMost1(query, text)) return TIER_TYPO_FULL
            for (i in app.searchWords.indices) {
                val word = app.searchWords[i]
                if (word.length >= 3 && isEditDistanceAtMost1(query, word)) {
                    return TIER_TYPO_FULL - 1
                }
            }
            // Prefix typo (e.g., "spotf" -> "spotify", "calendr" -> "calendar")
            if (text.length > query.length) {
                val sameLenPrefix = text.substring(0, query.length)
                if (isEditDistanceAtMost1(query, sameLenPrefix)) return TIER_TYPO_PREFIX
                val nextLenPrefix = text.substring(0, minOf(text.length, query.length + 1))
                if (isEditDistanceAtMost1(query, nextLenPrefix)) return TIER_TYPO_PREFIX
            }
        }

        // 2. Tight ordered subsequence match (e.g., "trp" -> "TripIt", never "set" -> "Safety")
        return tightSubsequenceScore(text, app.searchCamelWords, query)
    }

    private fun tightSubsequenceScore(
        text: String,
        camelWords: List<String>,
        query: String,
    ): Int? {
        if (query.length < 3 || query.length > text.length) return null
        var qIdx = 0
        var firstMatch = -1
        var lastMatch = -1
        var consecutiveCount = 0
        var startsConsecutive = false

        for (i in text.indices) {
            if (text[i] == query[qIdx]) {
                if (qIdx == 0) firstMatch = i
                if (lastMatch == i - 1) {
                    consecutiveCount++
                    if (qIdx == 1 && firstMatch == 0) startsConsecutive = true
                }
                lastMatch = i
                qIdx++
                if (qIdx == query.length) break
            }
        }
        if (qIdx != query.length) return null

        // Guard short 3-char queries against noisy scattered matches like "set" -> "Safety":
        // require match to anchor at index 0 with either an immediate consecutive prefix ("tr" in TripIt)
        // or multi-word camelCase coverage (e.g., "wsp" -> WhatsApp).
        if (query.length == 3) {
            val multiWordAnchor = firstMatch == 0 && camelWords.size >= 2 && consecutiveCount >= 1
            if (!(firstMatch == 0 && (startsConsecutive || multiWordAnchor))) {
                return null
            }
        } else {
            val span = lastMatch - firstMatch + 1
            if (span > query.length * 2 + 2) return null
        }

        val score = 26 + (consecutiveCount * 3).coerceAtMost(10) - (text.length - query.length).coerceAtMost(10)
        return score.coerceIn(1, TIER_FUZZY_MAX)
    }

    private fun frecencyBonus(usageScore: Long, baseScore: Int): Int {
        if (usageScore <= 0L || baseScore == TIER_EXACT) return 0
        return when {
            usageScore >= 1_500L -> 12
            usageScore >= 600L -> 9
            usageScore >= 250L -> 6
            else -> 3
        }
    }

    /**
     * Fast zero-allocation check for Damerau-Levenshtein distance <= 1
     * (handles 1 insertion, 1 deletion, 1 substitution, or 1 adjacent transposition).
     */
    internal fun isEditDistanceAtMost1(a: String, b: String): Boolean {
        val lenA = a.length
        val lenB = b.length
        val diff = abs(lenA - lenB)
        if (diff > 1) return false
        if (a == b) return true

        var i = 0
        var j = 0
        while (i < lenA && j < lenB && a[i] == b[j]) {
            i++
            j++
        }
        if (i == lenA || j == lenB) return true

        return when {
            lenA == lenB -> {
                // Substitution
                var subOk = true
                var k = i + 1
                while (k < lenA) {
                    if (a[k] != b[k]) {
                        subOk = false
                        break
                    }
                    k++
                }
                if (subOk) return true
                // Adjacent transposition (e.g., "chorme" <-> "chrome")
                if (i + 1 < lenA && a[i] == b[i + 1] && a[i + 1] == b[i]) {
                    var t = i + 2
                    while (t < lenA) {
                        if (a[t] != b[t]) return false
                        t++
                    }
                    return true
                }
                false
            }
            lenA > lenB -> {
                // Deletion from a (e.g., "spottify" -> "spotify")
                var k = i + 1
                var m = j
                while (k < lenA) {
                    if (a[k] != b[m]) return false
                    k++
                    m++
                }
                true
            }
            else -> {
                // Insertion into a (e.g., "spotfy" -> "spotify")
                var k = i
                var m = j + 1
                while (m < lenB) {
                    if (a[k] != b[m]) return false
                    k++
                    m++
                }
                true
            }
        }
    }
}
