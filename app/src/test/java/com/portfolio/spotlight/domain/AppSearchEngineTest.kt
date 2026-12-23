package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.AppItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchEngineTest {

    private val sampleApps = listOf(
        AppItem("com.google.android.apps.maps", "MapsActivity", "Maps", usageScore = 500),
        AppItem("com.google.android.apps.photos", "PhotosActivity", "Photos", usageScore = 900),
        AppItem("com.tripit", "MainActivity", "TripIt", usageScore = 200),
        AppItem("com.ubercab", "MainActivity", "Uber", usageScore = 700),
        AppItem("com.spotify.music", "MainActivity", "Spotify", usageScore = 1200),
        AppItem("com.google.android.calculator", "CalcActivity", "Calculator", usageScore = 100),
        AppItem("com.portfolio.spotlight", "SpotlightActivity", "SpotLight", usageScore = 9999),
    )

    @Test
    fun exactAndPrefixRankAboveSubstringAndFuzzy() {
        val results = AppSearchEngine.searchApps(sampleApps, "trip")
        assertTrue(results.isNotEmpty())
        assertEquals("TripIt", results.first().label)
    }

    @Test
    fun supportsFuzzySubsequenceMatching() {
        val results = AppSearchEngine.searchApps(sampleApps, "trp")
        assertEquals("TripIt", results.firstOrNull()?.label)
    }

    @Test
    fun isCaseInsensitive() {
        val results = AppSearchEngine.searchApps(sampleApps, "MAPS")
        assertEquals("Maps", results.firstOrNull()?.label)
    }

    @Test
    fun offHomeFrequentExcludesHomeAndSelfPackagesAndSortsByUsage() {
        val homePkgs = setOf(
            "com.google.android.apps.photos",
            "com.ubercab",
        )
        val offHome = AppSearchEngine.offHomeFrequentApps(
            apps = sampleApps,
            homePackages = homePkgs,
            selfPackage = "com.portfolio.spotlight",
            limit = 4,
        )
        assertEquals(4, offHome.size)
        assertEquals("Spotify", offHome[0].label)
        assertEquals("Maps", offHome[1].label)
        assertFalse(offHome.any { it.packageName in homePkgs })
        assertFalse(offHome.any { it.packageName == "com.portfolio.spotlight" })
    }

    @Test
    fun blankQueryReturnsEmptyResults() {
        assertTrue(AppSearchEngine.searchApps(sampleApps, "   ").isEmpty())
    }

    @Test
    fun longPrefixMatchStillRanksAboveWordStart() {
        val apps = listOf(
            AppItem("com.example.mycal", "Main", "My Calendar", usageScore = 500),
            AppItem("com.example.calc", "Main", "Calculator Pro Deluxe Edition", usageScore = 100),
        )
        val results = AppSearchEngine.searchApps(apps, "cal")
        assertEquals("Calculator Pro Deluxe Edition", results.firstOrNull()?.label)
    }

    @Test
    fun singleAutoLaunchReturnsOnlyUniqueStrongMatch() {
        assertEquals("Spotify", AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "spotif")?.label)
        assertEquals("Uber", AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "uber")?.label)
        assertEquals("TripIt", AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "ipi")?.label)
    }

    @Test
    fun singleAutoLaunchRejectsAmbiguousShortTrailingSpaceAndWeakFuzzy() {
        // Matches both Spotify and SpotLight (including fuzzy subsequence on "spoti")
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "spot"))
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "spoti"))
        // Too short (1 char)
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "u"))
        // Trailing space implies multi-word / AI query
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "uber "))
        // Weak fuzzy subsequence match ("trp" -> TripIt score < 50)
        assertNull(AppSearchEngine.singleAutoLaunchCandidate(sampleApps, "trp"))
    }
}
