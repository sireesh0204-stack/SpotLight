package com.portfolio.spotlight.data

import com.portfolio.spotlight.model.AppItem
import com.portfolio.spotlight.model.ClipboardKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataHelpersTest {

    @Test
    fun appItemExtractsCamelCaseWordsAndInitials() {
        val yt = AppItem("com.google.android.youtube", "Main", "YouTube")
        assertEquals(listOf("you", "tube"), yt.searchCamelWords)
        assertEquals("yt", yt.searchInitials)

        val wa = AppItem("com.whatsapp", "Main", "WhatsApp")
        assertEquals(listOf("whats", "app"), wa.searchCamelWords)
        assertEquals("wa", wa.searchInitials)

        val gm = AppItem("com.google.android.apps.maps", "Main", "Google Maps")
        assertEquals(listOf("google", "maps"), gm.searchCamelWords)
        assertEquals("gm", gm.searchInitials)

        val onePass = AppItem("com.agilebits.onepassword", "Main", "1Password")
        assertEquals(listOf("1", "password"), onePass.searchCamelWords)
        assertEquals("1p", onePass.searchInitials)
    }

    @Test
    fun launchHistoryFrecencyRewardsRecencyAndFrequency() {
        val now = 1_700_000_000_000L
        val recentOnce = LaunchHistoryRepository.computeFrecencyScore(
            LaunchHistoryRepository.LaunchRecord("a/Main", count = 1, lastLaunchedAtMs = now - 60_000L),
            nowMs = now,
        )
        val oldOnce = LaunchHistoryRepository.computeFrecencyScore(
            LaunchHistoryRepository.LaunchRecord("b/Main", count = 1, lastLaunchedAtMs = now - 40L * 86_400_000L),
            nowMs = now,
        )
        val frequent = LaunchHistoryRepository.computeFrecencyScore(
            LaunchHistoryRepository.LaunchRecord("c/Main", count = 20, lastLaunchedAtMs = now - 120_000L),
            nowMs = now,
        )
        assertTrue(recentOnce > oldOnce)
        assertTrue(frequent > recentOnce)
    }

    @Test
    fun fileMediaDedupeNormalizationMatchesMediaStoreAndDirectoryScan() {
        val fromMediaStore = FileMediaRepository.normalizeDedupeKey("Download/", "Report.PDF")
        val fromScan = FileMediaRepository.normalizeDedupeKey("download", "report.pdf")
        assertEquals(fromMediaStore, fromScan)

        val id1 = FileMediaRepository.stableNegativeId("/storage/emulated/0/Download/a.pdf")
        val id2 = FileMediaRepository.stableNegativeId("/storage/emulated/0/Download/b.pdf")
        assertTrue(id1 < 0L)
        assertTrue(id2 < 0L)
        assertNotEquals(id1, id2)
    }

    @Test
    fun contactScoringPrioritizesExactAndPrefixOverMiddleSubstring() {
        val exact = ContactRepository.scoreContact("sam", listOf("sam"), "1234567890", "sam", "")
        val prefix = ContactRepository.scoreContact("samuel", listOf("samuel"), "1234567890", "sam", "")
        val wordStart = ContactRepository.scoreContact("abigail samuel", listOf("abigail", "samuel"), "1234567890", "sam", "")
        val middle = ContactRepository.scoreContact("sesame", listOf("sesame"), "1234567890", "sam", "")
        val phone = ContactRepository.scoreContact("alice", listOf("alice"), "9876543210", "5432", "5432")

        assertTrue(exact > prefix)
        assertTrue(prefix > wordStart)
        assertTrue(wordStart > middle)
        assertTrue(middle > 0)
        assertTrue(phone > 0)
    }

    @Test
    fun clipboardClassifierRejectsDecimalsAndVersionsAsUrls() {
        assertFalse(ShortcutLauncher.isLikelyUrl("12.34"))
        assertFalse(ShortcutLauncher.isLikelyUrl("v0.1.7"))
        assertFalse(ShortcutLauncher.isLikelyUrl("3.14159"))
        assertNull(ShortcutLauncher.classifyClipboardText("12.34"))
        assertNull(ShortcutLauncher.classifyClipboardText("v0.1.7"))

        assertTrue(ShortcutLauncher.isLikelyUrl("https://github.com/portfolio"))
        assertTrue(ShortcutLauncher.isLikelyUrl("example.com/docs"))
        assertEquals(ClipboardKind.URL, ShortcutLauncher.classifyClipboardText("https://example.com")?.kind)
        assertEquals(ClipboardKind.PHONE, ShortcutLauncher.classifyClipboardText("+1 (555) 123-4567")?.kind)
        assertNotNull(ShortcutLauncher.classifyClipboardText("openai.com"))
    }
}
