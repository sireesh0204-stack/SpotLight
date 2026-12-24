package com.portfolio.spotlight.model

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap

enum class GlassFinish(val id: String, val label: String) {
    ESPRESSO("espresso", "Espresso 3D"),
    AURORA("aurora", "Aurora"),
    TITANIUM("titanium", "Titanium"),
    GRAPHITE("graphite", "Graphite"),
    BRONZE("bronze", "Bronze"),
    GLACIER("glacier", "Glacier"),
    FOREST("forest", "Forest"),
    SAPPHIRE("sapphire", "Sapphire");

    companion object {
        fun fromId(id: String?): GlassFinish =
            entries.firstOrNull { it.id == id } ?: ESPRESSO
    }
}

enum class LayoutStyle(val id: String, val label: String) {
    TITANIUM_ISLAND("island", "Titanium Island"),
    THUMB_DECK("thumb", "Thumb Deck"),
    TOP_CLASSIC("top", "Top Classic");

    companion object {
        fun fromId(id: String?): LayoutStyle =
            entries.firstOrNull { it.id == id } ?: TITANIUM_ISLAND
    }
}

enum class AiProvider(
    val id: String,
    val label: String,
    val packageName: String,
    val webUrlTemplate: String,
) {
    GEMINI(
        id = "gemini",
        label = "Gemini",
        packageName = "com.google.android.apps.bard",
        webUrlTemplate = "https://gemini.google.com/app?q=%s",
    ),
    CHATGPT(
        id = "chatgpt",
        label = "ChatGPT",
        packageName = "com.openai.chatgpt",
        webUrlTemplate = "https://chatgpt.com/?q=%s",
    ),
    CLAUDE(
        id = "claude",
        label = "Claude",
        packageName = "com.anthropic.claude",
        webUrlTemplate = "https://claude.ai/new?q=%s",
    ),
    PERPLEXITY(
        id = "perplexity",
        label = "Perplexity",
        packageName = "ai.perplexity.app.android",
        webUrlTemplate = "https://www.perplexity.ai/search?q=%s",
    );

    companion object {
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

enum class SearchProvider(
    val id: String,
    val label: String,
    val packageName: String?,
    val webUrlTemplate: String,
) {
    GOOGLE(
        id = "google",
        label = "Google",
        packageName = "com.google.android.googlequicksearchbox",
        webUrlTemplate = "https://www.google.com/search?q=%s",
    ),
    DUCKDUCKGO(
        id = "ddg",
        label = "DuckDuckGo",
        packageName = "com.duckduckgo.mobile.android",
        webUrlTemplate = "https://duckduckgo.com/?q=%s",
    ),
    BRAVE(
        id = "brave",
        label = "Brave",
        packageName = "com.brave.browser",
        webUrlTemplate = "https://search.brave.com/search?q=%s",
    ),
    CHROME(
        id = "chrome",
        label = "Chrome",
        packageName = "com.android.chrome",
        webUrlTemplate = "https://www.google.com/search?q=%s",
    );

    companion object {
        fun fromId(id: String?): SearchProvider =
            entries.firstOrNull { it.id == id } ?: GOOGLE
    }
}

enum class SearchScope(val label: String) {
    APPS("Apps"),
    FILES("Files"),
    MEDIA("Media"),
}

enum class ClipboardKind {
    URL,
    PHONE,
    TEXT,
}

enum class HardwareActionType {
    FLASHLIGHT,
    WIFI,
    BLUETOOTH,
    HOTSPOT,
    DND,
    BRIGHTNESS,
    BATTERY,
    SOUND,
}

data class SpotLightSettings(
    val finish: GlassFinish = GlassFinish.ESPRESSO,
    val layoutStyle: LayoutStyle = LayoutStyle.TITANIUM_ISLAND,
    val filesEnabled: Boolean = true,
    val mediaEnabled: Boolean = true,
    val contactsEnabled: Boolean = true,
    val clipboardSuggestionsEnabled: Boolean = false,
    val autoOpenSingleApp: Boolean = true,
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val searchProvider: SearchProvider = SearchProvider.GOOGLE,
    val showLensShortcut: Boolean = true,
    val showSongShortcut: Boolean = true,
    val showOffHomeFrequent: Boolean = true,
    val homeScreenPackages: Set<String> = emptySet(),
)

data class AppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val usageScore: Long = 0L,
    val icon: ImageBitmap? = null,
) {
    val stableKey: String get() = "$packageName/$activityName"
    val searchLabel: String = label.lowercase()
    val searchWords: List<String> = searchLabel.split(' ', '-', '_', '.')
    val searchPackageSuffix: String = packageName.substringAfterLast('.').lowercase()
}

data class FileItem(
    val id: Long,
    val displayName: String,
    val sizeText: String,
    val folderName: String,
    val extension: String,
    val mimeType: String,
    val uri: Uri,
)

data class MediaItem(
    val id: Long,
    val displayName: String,
    val isVideo: Boolean,
    val durationText: String?,
    val subtitleTag: String,
    val mimeType: String,
    val uri: Uri,
)

data class ContactItem(
    val id: Long,
    val name: String,
    val phoneNumber: String,
)

data class ClipboardSuggestion(
    val rawText: String,
    val displaySnippet: String,
    val kind: ClipboardKind,
)

data class QuickNoteItem(
    val id: String,
    val text: String,
    val createdAtMillis: Long,
)

sealed interface SmartAnswer {
    val eyebrow: String
    val heroValue: String
    val subtitle: String
    val copyValue: String
    val isCompactPreferred: Boolean get() = false

    data class CurrencyAnswer(
        val amount: Double,
        val fromCode: String,
        val toCode: String,
        val converted: Double,
        val rate: Double,
        val isLive: Boolean = false,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = if (isLive) "Currency · Live" else "Currency · Ref"
    }

    data class TipSplitAnswer(
        val baseAmount: Double,
        val tipPercent: Double,
        val tipAmount: Double,
        val totalAmount: Double,
        val splitCount: Int,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = "Tip · Instant"
    }

    data class MathAnswer(
        val expression: String,
        val result: Double,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = "Calc · Instant"
        override val isCompactPreferred: Boolean get() = true
    }

    data class UnitAnswer(
        val amount: Double,
        val fromUnit: String,
        val toUnit: String,
        val converted: Double,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = "Unit · Instant"
        override val isCompactPreferred: Boolean get() = true
    }

    data class WorldTimeAnswer(
        val cityLabel: String,
        val zoneId: String,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = "World Time"
        override val isCompactPreferred: Boolean get() = true
    }

    data class CityClock(
        val code: String,
        val city: String,
        val timeText: String,
        val offsetText: String,
    )

    data class WorldClockBoardAnswer(
        val clocks: List<CityClock>,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = "World Clock"
    }

    data class CalendarDayCell(
        val dayShort: String,
        val dayNum: String,
        val isHighlighted: Boolean,
    )

    data class CalendarDateAnswer(
        val dayTitle: String,
        val monthYear: String,
        val weekLabel: String,
        val weekDays: List<CalendarDayCell>,
        val selectedIndex: Int,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = weekLabel
    }

    data class HardwareActionAnswer(
        val actionType: HardwareActionType,
        val actionLabel: String,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = "Quick Control"
    }

    data class TimerAlarmAnswer(
        val isTimer: Boolean,
        val durationSeconds: Int = 0,
        val hour24: Int = 0,
        val minute: Int = 0,
        val label: String = "",
        val isPromptOnly: Boolean = false,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = if (isTimer) "Timer · Instant" else "Alarm · Instant"
    }

    data class ColorSwatchAnswer(
        val hexCode: String,
        val argbInt: Int,
        val rgbText: String,
        val hslText: String,
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = "Color · Swatch"
    }

    data class QuickNoteAnswer(
        val noteText: String = "",
        override val heroValue: String,
        override val subtitle: String,
        override val copyValue: String,
    ) : SmartAnswer {
        override val eyebrow: String get() = "Quick Note"
    }
}
