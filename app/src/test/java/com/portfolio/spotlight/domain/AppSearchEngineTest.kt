package com.portfolio.spotlight.domain

import com.portfolio.spotlight.data.LaunchHistoryRepository
import com.portfolio.spotlight.model.AppItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchEngineTest {

    private val sampleApps = listOf(
        AppItem("com.google.android.apps.maps", "MapsActivity", "Google Maps", usageScore = 500),
        AppItem("com.google.android.apps.photos", "PhotosActivity", "Photos", usageScore = 900),
        AppItem("com.tripit", "MainActivity", "TripIt", usageScore = 200),
        AppItem("com.ubercab", "MainActivity", "Uber", usageScore = 700),
        AppItem("com.spotify.music", "MainActivity", "Spotify", usageScore = 1200),
        AppItem("com.google.android.calculator", "CalcActivity", "Calculator", usageScore = 100),
        AppItem("com.google.android.calendar", "CalActivity", "Calendar", usageScore = 150),
        AppItem("com.google.android.youtube", "YouTubeActivity", "YouTube", usageScore = 800),
        AppItem("com.whatsapp", "MainActivity", "WhatsApp", usageScore = 1000),
        AppItem("com.instagram.android", "MainActivity", "Instagram", usageScore = 600),
        AppItem("com.google.android.gm", "GmailActivity", "Gmail", usageScore = 650),
        AppItem("org.telegram.messenger", "MainActivity", "Telegram", usageScore = 400),
        AppItem("com.android.chrome", "ChromeActivity", "Chrome", usageScore = 750),
        AppItem("com.android.settings", "SettingsActivity", "Settings", usageScore = 300),
        AppItem("com.google.android.apps.safetyhub", "SafetyActivity", "Safety", usageScore = 50),
        AppItem("com.google.android.apps.docs", "DriveActivity", "Drive", usageScore = 300),
        AppItem("com.openai.chatgpt", "MainActivity", "ChatGPT", usageScore = 900),
    )

    @Test
    fun exactAndPrefixRankAboveSubstringAndFuzzy() {
        val results = AppSearchEngine.searchApps(sampleApps, "trip")
        assertTrue(results.isNotEmpty())
        assertEquals("TripIt", results.first().label)
    }

    @Test
    fun supportsTightFuzzySubsequenceMatchingWhenNoPrimaryMatch() {
        val results = AppSearchEngine.searchApps(sampleApps, "trp")
        assertEquals("TripIt", results.firstOrNull()?.label)
    }

    @Test
    fun isCaseInsensitive() {
        val results = AppSearchEngine.searchApps(sampleApps, "MAPS")
        assertEquals("Google Maps", results.firstOrNull()?.label)
    }

    @Test
    fun blankQueryReturnsEmptyResults() {
        assertTrue(AppSearchEngine.searchApps(sampleApps, "   ").isEmpty())
    }

    @Test
    fun longPrefixMatchStillRanksAboveWordStart() {
        val apps = listOf(
            AppItem("com.example.mycal", "Main", "My Calendar", usageScore = 0),
            AppItem("com.example.calc", "Main", "Calculator Pro Deluxe Edition", usageScore = 0),
        )
        val results = AppSearchEngine.searchApps(apps, "cal")
        assertEquals("Calculator Pro Deluxe Edition", results.firstOrNull()?.label)
    }

    @Test
    fun eliminatesShortQueryAndPackageNoise() {
        // QA #12 regression: "set" must match Settings and NOT Safety
        val setResults = AppSearchEngine.searchApps(sampleApps, "set")
        assertEquals(listOf("Settings"), setResults.map { it.label })

        // QA #12 regression: "c" must NOT match Drive via "docs" package suffix
        val cResults = AppSearchEngine.searchApps(sampleApps, "c")
        assertFalse("Drive must not match 'c'", cResults.any { it.label == "Drive" })
        assertTrue(cResults.any { it.label == "Chrome" })
        assertTrue(cResults.any { it.label == "Calculator" })

        // 2-char query must not match mid-word substring ("us" in Music)
        val musicApps = listOf(AppItem("com.example.music", "Main", "Music"))
        assertTrue(AppSearchEngine.searchApps(musicApps, "us").isEmpty())

        // 4-char package prefix ("docs") can still find Drive when typed explicitly
        val docsResults = AppSearchEngine.searchApps(sampleApps, "docs")
        assertEquals("Drive", docsResults.firstOrNull()?.label)
    }

    @Test
    fun supportsCamelCaseInitialsAndShorthandAliases() {
        assertEquals("YouTube", AppSearchEngine.searchApps(sampleApps, "yt").firstOrNull()?.label)
        assertEquals("WhatsApp", AppSearchEngine.searchApps(sampleApps, "wa").firstOrNull()?.label)
        assertEquals("Instagram", AppSearchEngine.searchApps(sampleApps, "ig").firstOrNull()?.label)
        assertEquals("Telegram", AppSearchEngine.searchApps(sampleApps, "tg").firstOrNull()?.label)
        assertEquals("ChatGPT", AppSearchEngine.searchApps(sampleApps, "cg").firstOrNull()?.label)

        val gmLabels = AppSearchEngine.searchApps(sampleApps, "gm").map { it.label }
        assertTrue(gmLabels.contains("Google Maps"))
        assertTrue(gmLabels.contains("Gmail"))
    }

    @Test
    fun supportsOneEditDamerauLevenshteinTypoTolerance() {
        // Deletion
        assertEquals("Spotify", AppSearchEngine.searchApps(sampleApps, "spotfy").firstOrNull()?.label)
        // Insertion
        assertEquals("Spotify", AppSearchEngine.searchApps(sampleApps, "spottify").firstOrNull()?.label)
        // Substitution
        assertEquals("Calendar", AppSearchEngine.searchApps(sampleApps, "calender").firstOrNull()?.label)
        // Adjacent transpositions
        assertEquals("Chrome", AppSearchEngine.searchApps(sampleApps, "chorme").firstOrNull()?.label)
        assertEquals("WhatsApp", AppSearchEngine.searchApps(sampleApps, "whtasapp").firstOrNull()?.label)
        // Prefix typo
        assertEquals("Spotify", AppSearchEngine.searchApps(sampleApps, "spotf").firstOrNull()?.label)

        // Typo match must NEVER pollute when a direct prefix match exists
        val phoneAndPhotos = listOf(
            AppItem("com.google.android.apps.photos", "Main", "Photos"),
            AppItem("com.android.dialer", "Main", "Phone"),
        )
        assertEquals(listOf("Photos"), AppSearchEngine.searchApps(phoneAndPhotos, "phot").map { it.label })
    }

    @Test
    fun frecencyBoostsFrequentlyLaunchedAppsToFirst() {
        val now = 1_700_000_000_000L
        val highFrecency = LaunchHistoryRepository.computeFrecencyScore(
            LaunchHistoryRepository.LaunchRecord("com.whatsapp/Main", count = 15, lastLaunchedAtMs = now - 60_000L),
            nowMs = now,
        )
        val apps = listOf(
            AppItem("com.waze", "Main", "Waze", usageScore = 0L),
            AppItem("com.whatsapp", "Main", "WhatsApp", usageScore = highFrecency),
        )
        // Even though "Waze" is shorter than "WhatsApp", frecency puts WhatsApp #1 on "w"
        assertEquals("WhatsApp", AppSearchEngine.searchApps(apps, "w").first().label)
        // Exact match "waze" still beats prefix+frecency
        assertEquals("Waze", AppSearchEngine.searchApps(apps, "waze").first().label)
    }

    @Test
    fun singleAutoLaunchReturnsOnlySafeUnambiguousStrongMatch() {
        val spotResult = AppSearchEngine.searchAppsWithAutoCandidate(sampleApps, "spotif")
        assertEquals("Spotify", spotResult.autoLaunchCandidate?.label)
        assertFalse(spotResult.autoLaunchIsExact)

        val uberResult = AppSearchEngine.searchAppsWithAutoCandidate(sampleApps, "uber")
        assertEquals("Uber", uberResult.autoLaunchCandidate?.label)
        assertTrue(uberResult.autoLaunchIsExact)

        // Exact 2-char app name is allowed
        val vkApps = listOf(AppItem("com.vkontakte.android", "Main", "VK"))
        assertEquals("VK", AppSearchEngine.singleAutoLaunchCandidate(vkApps, "vk")?.label)
    }

    @Test
    fun singleAutoLaunchBlocksShortSubstringsCommandPrefixesAcronymsAndTypos() {
        // Short 1-2 char non-exact prefixes blocked
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "u"))
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "ub"))
        // Trailing space implies multi-word / AI query
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "uber "))
        // Mid-word substring ("ipi" -> TripIt) must NOT auto-launch
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "ipi"))
        // Package prefix ("docs" -> Drive) must NOT auto-launch
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "docs"))
        // Initials / shorthand ("yt" -> YouTube, "ig" -> Instagram) must NOT auto-launch
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "yt"))
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "ig"))
        // Fuzzy & typo matches must NOT auto-launch
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "trp"))
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "spotfy"))

        // Reserved smart-command prefixes MUST NOT hijack mid-word typing!
        val trapApps = listOf(
            AppItem("com.notion.id", "Main", "Notion"),
            AppItem("com.timber", "Main", "Timber"),
            AppItem("com.alarmy", "Main", "Alarmy"),
            AppItem("com.calibre", "Main", "Calibre"),
            AppItem("com.android.settings", "Main", "Settings"),
            AppItem("com.flashscore", "Main", "FlashScore"),
        )
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(trapApps, "not"))   // typing "note ..."
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(trapApps, "tim"))   // typing "timer 5m"
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(trapApps, "ala"))   // typing "alarm 7am"
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(trapApps, "cali"))  // typing "california time"
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(trapApps, "set"))   // typing "set timer ..."
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(trapApps, "fla"))   // typing "flashlight"

        // Once past the reserved command prefix, auto-launch works cleanly!
        assertEquals("Notion", AppSearchEngine.singleAutoLaunchCandidate(trapApps, "notio")?.label)
        assertEquals("Timber", AppSearchEngine.singleAutoLaunchCandidate(trapApps, "timbe")?.label)
    }
}
