package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.SmartAnswer
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object SmartAnswerEngine {

    private val tipPattern1 = Regex("""^(\d+(?:\.\d+)?)\s*%\s*tip\s+(?:on\s+)?[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val tipPattern2 = Regex("""^tip\s+(\d+(?:\.\d+)?)\s*%\s*(?:on\s+)?[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val pctOfPattern = Regex("""^(\d+(?:\.\d+)?)\s*%\s+of\s+[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val conversionPattern = Regex("""^(-?\d+(?:,\d{3})*(?:\.\d+)?)\s*([a-zA-Z°/\$₹€£¥0-9]{1,10})\s+(?:to|in)\s+([a-zA-Z°/\$₹€£¥0-9]{1,10})$""", RegexOption.IGNORE_CASE)
    private val currencyPairNoKeyword = Regex("""^([\$₹€£¥])?\s*(\d+(?:,\d{3})*(?:\.\d+)?)?\s*([a-zA-Z\$₹€£¥]{1,10})\s+(?:(?:to|in)\b\s*|->\s*|=\s*)?([a-zA-Z\$₹€£¥]{1,10})$""", RegexOption.IGNORE_CASE)
    private val symbolAmountToCurrency = Regex("""^([\$₹€£¥])\s*(\d+(?:,\d{3})*(?:\.\d+)?)(?:\s+(?:(?:to|in)\b\s*|->\s*|=\s*)?([a-zA-Z\$₹€£¥]{1,10}))?$""", RegexOption.IGNORE_CASE)
    private val trailingSymbolCurrency = Regex("""^(\d+(?:,\d{3})*(?:\.\d+)?)\s*([\$₹€£¥])(?:\s+(?:(?:to|in)\b\s*|->\s*|=\s*)?([a-zA-Z\$₹€£¥]{1,10}))?$""", RegexOption.IGNORE_CASE)
    private val singleAmountCurrency = Regex("""^(\d+(?:,\d{3})*(?:\.\d+)?)\s*([a-zA-Z\$₹€£¥]{1,10})$""", RegexOption.IGNORE_CASE)
    private val timePrefixPattern = Regex("""^(?:current\s+time\s+in|time\s+in|time\s+at|time|clock)\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val timeSuffixPattern = Regex("""^(.+?)\s+(?:time|clock)$""", RegexOption.IGNORE_CASE)
    private val inDaysPattern = Regex("""^(?:in\s+)?(\d{1,4})\s+days?(?:\s+from\s+(?:now|today))?$""", RegexOption.IGNORE_CASE)
    private val hexColorPattern = Regex("""^(?:color\s+)?#([0-9a-fA-F]{6}|[0-9a-fA-F]{3})$""", RegexOption.IGNORE_CASE)
    private val quickNotePattern = Regex("""^(?:note|notes|quick\s+note|todo|remind)\s+(.{1,240})$""", RegexOption.IGNORE_CASE)
    private val timerPrefixPattern = Regex("""^(?:set\s+)?(?:a\s+)?timer\s+(?:for\s+)?(.+)$""", RegexOption.IGNORE_CASE)
    private val timerSuffixPattern = Regex("""^(?:(?:set\s+)?(?:a\s+)?)?(.+?)\s+timer$""", RegexOption.IGNORE_CASE)
    private val timerClockPattern = Regex("""^(\d{1,3}):(\d{2})$""")
    private val timerBareMinutesPattern = Regex("""^(\d{1,4})$""")
    private val durationPartPattern = Regex("""(\d+)\s*(h|hr|hrs|hour|hours|m|min|mins|minute|minutes|s|sec|secs|second|seconds)""", RegexOption.IGNORE_CASE)
    private val alarmPattern = Regex("""^(?:set\s+)?alarm\s+(?:for\s+|at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)?$""", RegexOption.IGNORE_CASE)
    private val thousandsCommaPattern = Regex("""(?<=\d),(?=\d{3}(?!\d))""")

    private val bareNoteKeywords = setOf("note", "notes", "quick note", "todo", "todos", "remind")
    private val bareTimerKeywords = setOf("timer", "timers", "set timer", "countdown")
    private val bareAlarmKeywords = setOf("alarm", "alarms", "set alarm")

    val defaultUsdRates = mapOf(
        "USD" to 1.0,
        "INR" to 84.20,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "JPY" to 154.50,
        "CAD" to 1.39,
        "AUD" to 1.54,
        "AED" to 3.67,
        "SGD" to 1.34,
        "CHF" to 0.88,
    )

    private val currencyAliases = mapOf(
        "usd" to "USD", "dollar" to "USD", "dollars" to "USD", "$" to "USD", "us" to "USD",
        "inr" to "INR", "rupee" to "INR", "rupees" to "INR", "rs" to "INR", "₹" to "INR",
        "eur" to "EUR", "euro" to "EUR", "euros" to "EUR", "€" to "EUR",
        "gbp" to "GBP", "pound" to "GBP", "pounds" to "GBP", "£" to "GBP",
        "jpy" to "JPY", "yen" to "JPY", "¥" to "JPY",
        "cad" to "CAD",
        "aud" to "AUD",
        "aed" to "AED", "dirham" to "AED", "dirhams" to "AED",
        "sgd" to "SGD",
        "chf" to "CHF", "franc" to "CHF", "francs" to "CHF",
    )

    private val currencySymbols = mapOf(
        "USD" to "$",
        "INR" to "₹",
        "EUR" to "€",
        "GBP" to "£",
        "JPY" to "¥",
        "CAD" to "C$",
        "AUD" to "A$",
        "AED" to "AED ",
        "SGD" to "S$",
        "CHF" to "CHF ",
    )

    private val lengthToMeters = mapOf(
        "m" to 1.0, "meter" to 1.0, "meters" to 1.0,
        "km" to 1000.0, "kms" to 1000.0,
        "cm" to 0.01, "mm" to 0.001,
        "mi" to 1609.344, "mile" to 1609.344, "miles" to 1609.344,
        "ft" to 0.3048, "foot" to 0.3048, "feet" to 0.3048,
        "in" to 0.0254, "inch" to 0.0254, "inches" to 0.0254,
    )

    private val massToGrams = mapOf(
        "g" to 1.0, "gram" to 1.0, "grams" to 1.0,
        "kg" to 1000.0, "kgs" to 1000.0,
        "lb" to 453.59237, "lbs" to 453.59237,
        "oz" to 28.349523125,
    )

    private val dataToMb = mapOf(
        "kb" to 1.0 / 1024.0,
        "mb" to 1.0,
        "gb" to 1024.0,
        "tb" to 1024.0 * 1024.0,
    )

    private val speedToMps = mapOf(
        "mps" to 1.0, "m/s" to 1.0,
        "kmh" to 1.0 / 3.6, "kph" to 1.0 / 3.6, "km/h" to 1.0 / 3.6,
        "mph" to 0.44704,
        "kt" to 0.514444, "knot" to 0.514444, "knots" to 0.514444,
    )

    private val areaToSqm = mapOf(
        "sqm" to 1.0, "m2" to 1.0,
        "sqft" to 0.092903, "sf" to 0.092903, "ft2" to 0.092903,
        "acre" to 4046.8564, "acres" to 4046.8564,
        "ha" to 10000.0, "hectare" to 10000.0, "hectares" to 10000.0,
    )

    private val volumeToLiters = mapOf(
        "l" to 1.0, "liter" to 1.0, "liters" to 1.0, "litre" to 1.0, "litres" to 1.0,
        "ml" to 0.001,
        "gal" to 3.78541, "gallon" to 3.78541, "gallons" to 3.78541,
        "oz" to 0.0295735, "floz" to 0.0295735,
        "cup" to 0.236588, "cups" to 0.236588,
    )

    private data class CityZone(val label: String, val zoneId: String)

    private val cityZones = mapOf(
        // Americas
        "us" to CityZone("New York (US)", "America/New_York"),
        "usa" to CityZone("New York (US)", "America/New_York"),
        "america" to CityZone("New York (US)", "America/New_York"),
        "united states" to CityZone("New York (US)", "America/New_York"),
        "new york" to CityZone("New York", "America/New_York"),
        "ny" to CityZone("New York", "America/New_York"),
        "nyc" to CityZone("New York", "America/New_York"),
        "est" to CityZone("EST", "America/New_York"),
        "edt" to CityZone("EDT", "America/New_York"),
        "boston" to CityZone("Boston", "America/New_York"),
        "miami" to CityZone("Miami", "America/New_York"),
        "toronto" to CityZone("Toronto", "America/Toronto"),
        "canada" to CityZone("Toronto", "America/Toronto"),
        "chicago" to CityZone("Chicago", "America/Chicago"),
        "cst" to CityZone("CST", "America/Chicago"),
        "dallas" to CityZone("Dallas", "America/Chicago"),
        "austin" to CityZone("Austin", "America/Chicago"),
        "denver" to CityZone("Denver", "America/Denver"),
        "mst" to CityZone("MST", "America/Denver"),
        "sf" to CityZone("San Francisco", "America/Los_Angeles"),
        "san francisco" to CityZone("San Francisco", "America/Los_Angeles"),
        "la" to CityZone("Los Angeles", "America/Los_Angeles"),
        "los angeles" to CityZone("Los Angeles", "America/Los_Angeles"),
        "seattle" to CityZone("Seattle", "America/Los_Angeles"),
        "vancouver" to CityZone("Vancouver", "America/Vancouver"),
        "pst" to CityZone("PST", "America/Los_Angeles"),
        "pdt" to CityZone("PDT", "America/Los_Angeles"),
        // Europe
        "europe" to CityZone("Berlin", "Europe/Berlin"),
        "london" to CityZone("London", "Europe/London"),
        "uk" to CityZone("London", "Europe/London"),
        "dublin" to CityZone("Dublin", "Europe/Dublin"),
        "gmt" to CityZone("GMT", "GMT"),
        "utc" to CityZone("UTC", "UTC"),
        "paris" to CityZone("Paris", "Europe/Paris"),
        "berlin" to CityZone("Berlin", "Europe/Berlin"),
        "amsterdam" to CityZone("Amsterdam", "Europe/Amsterdam"),
        "zurich" to CityZone("Zurich", "Europe/Zurich"),
        "madrid" to CityZone("Madrid", "Europe/Madrid"),
        "cet" to CityZone("CET", "Europe/Berlin"),
        // Middle East
        "dubai" to CityZone("Dubai", "Asia/Dubai"),
        "uae" to CityZone("Dubai", "Asia/Dubai"),
        "abu dhabi" to CityZone("Abu Dhabi", "Asia/Dubai"),
        "gst" to CityZone("GST", "Asia/Dubai"),
        "doha" to CityZone("Doha", "Asia/Qatar"),
        "riyadh" to CityZone("Riyadh", "Asia/Riyadh"),
        // India & Asia-Pacific
        "india" to CityZone("India", "Asia/Kolkata"),
        "ist" to CityZone("IST", "Asia/Kolkata"),
        "hyderabad" to CityZone("Hyderabad", "Asia/Kolkata"),
        "hyd" to CityZone("Hyderabad", "Asia/Kolkata"),
        "mumbai" to CityZone("Mumbai", "Asia/Kolkata"),
        "delhi" to CityZone("Delhi", "Asia/Kolkata"),
        "new delhi" to CityZone("New Delhi", "Asia/Kolkata"),
        "bengaluru" to CityZone("Bengaluru", "Asia/Kolkata"),
        "bangalore" to CityZone("Bengaluru", "Asia/Kolkata"),
        "chennai" to CityZone("Chennai", "Asia/Kolkata"),
        "kolkata" to CityZone("Kolkata", "Asia/Kolkata"),
        "singapore" to CityZone("Singapore", "Asia/Singapore"),
        "sg" to CityZone("Singapore", "Asia/Singapore"),
        "sgt" to CityZone("SGT", "Asia/Singapore"),
        "bangkok" to CityZone("Bangkok", "Asia/Bangkok"),
        "hong kong" to CityZone("Hong Kong", "Asia/Hong_Kong"),
        "hk" to CityZone("Hong Kong", "Asia/Hong_Kong"),
        "china" to CityZone("Shanghai", "Asia/Shanghai"),
        "beijing" to CityZone("Beijing", "Asia/Shanghai"),
        "shanghai" to CityZone("Shanghai", "Asia/Shanghai"),
        "tokyo" to CityZone("Tokyo", "Asia/Tokyo"),
        "japan" to CityZone("Tokyo", "Asia/Tokyo"),
        "jst" to CityZone("Tokyo", "Asia/Tokyo"),
        "seoul" to CityZone("Seoul", "Asia/Seoul"),
        "korea" to CityZone("Seoul", "Asia/Seoul"),
        "australia" to CityZone("Sydney", "Australia/Sydney"),
        "sydney" to CityZone("Sydney", "Australia/Sydney"),
        "melbourne" to CityZone("Melbourne", "Australia/Melbourne"),
        "aest" to CityZone("AEST", "Australia/Sydney"),
        "auckland" to CityZone("Auckland", "Pacific/Auckland"),
    )

    private val directTzCodes = setOf(
        "utc", "gmt", "est", "edt", "pst", "pdt", "cst", "mst", "cet", "ist", "jst", "aest", "sgt", "gst",
    )

    private val worldClockKeywords = setOf(
        "time", "clock", "time now", "current time", "world clock", "worldclock", "world time", "worldtime", "clocks",
    )

    private val currencyKeywords = setOf(
        "currency", "currency exchange", "currency converter", "exchange", "exchange rate",
        "exchange rates", "fx", "forex", "usd rate", "dollar rate", "rupee rate", "euro rate",
    )

    private val defaultBoardCities = listOf(
        Triple("NYC", "New York", "America/New_York"),
        Triple("LON", "London", "Europe/London"),
        Triple("DXB", "Dubai", "Asia/Dubai"),
        Triple("TYO", "Tokyo", "Asia/Tokyo"),
    )

    fun evaluate(
        rawQuery: String,
        tipSplitDivisor: Int = 2,
        currencySwapped: Boolean = false,
        rates: Map<String, Double> = defaultUsdRates,
        ratesLive: Boolean = false,
        torchEnabled: Boolean = false,
        now: Instant = Instant.now(),
        localZone: ZoneId = ZoneId.systemDefault(),
    ): SmartAnswer? {
        val query = rawQuery.trim()
        if (query.length < 2) return null

        parseHexColor(query)?.let { return it }
        parseQuickNote(query)?.let { return it }
        parseHardwareAction(query, torchEnabled)?.let { return it }
        parseTimerOrAlarm(query)?.let { return it }
        parseCalendar(query, now, localZone)?.let { return it }
        parseWorldClockBoard(query, now, localZone)?.let { return it }
        parseTip(query, tipSplitDivisor)?.let { return it }
        parseWorldTime(query, now, localZone)?.let { return it }
        parseCurrencyFlexible(query, currencySwapped, rates, ratesLive)?.let { return it }
        parseUnitConversion(query)?.let { return it }
        parsePercentOf(query)?.let { return it }
        parseArithmetic(query)?.let { return it }
        return null
    }

    fun buildTipAnswer(
        baseAmount: Double,
        tipPercent: Double,
        splitCount: Int,
    ): SmartAnswer.TipSplitAnswer {
        val safeSplit = splitCount.coerceIn(1, 12)
        val tipAmount = baseAmount * (tipPercent / 100.0)
        val total = baseAmount + tipAmount
        val perPerson = total / safeSplit
        val tipText = formatCurrency(tipAmount)
        val totalText = formatCurrency(total)
        val perPersonText = formatCurrency(perPerson)
        return SmartAnswer.TipSplitAnswer(
            baseAmount = baseAmount,
            tipPercent = tipPercent,
            tipAmount = tipAmount,
            totalAmount = total,
            splitCount = safeSplit,
            heroValue = "$ $tipText",
            subtitle = "Total \$$totalText · Per person \$$perPersonText",
            copyValue = tipText,
        )
    }

    private fun parseHexColor(query: String): SmartAnswer.ColorSwatchAnswer? {
        val match = hexColorPattern.matchEntire(query) ?: return null
        val rawHex = match.groupValues[1].uppercase(Locale.US)
        val fullHex = if (rawHex.length == 3) {
            "${rawHex[0]}${rawHex[0]}${rawHex[1]}${rawHex[1]}${rawHex[2]}${rawHex[2]}"
        } else {
            rawHex
        }
        val r = fullHex.substring(0, 2).toInt(16)
        val g = fullHex.substring(2, 4).toInt(16)
        val b = fullHex.substring(4, 6).toInt(16)
        val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

        val rf = r / 255.0
        val gf = g / 255.0
        val bf = b / 255.0
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val l = (maxC + minC) / 2.0
        val d = maxC - minC
        val s = if (d == 0.0) 0.0 else d / (1.0 - abs(2.0 * l - 1.0))
        val h = when {
            d == 0.0 -> 0.0
            maxC == rf -> 60.0 * (((gf - bf) / d) % 6.0)
            maxC == gf -> 60.0 * (((bf - rf) / d) + 2.0)
            else -> 60.0 * (((rf - gf) / d) + 4.0)
        }.let { if (it < 0.0) it + 360.0 else it }

        val hexLabel = "#$fullHex"
        val rgbText = "RGB($r, $g, $b)"
        val hslText = "HSL(${h.roundToInt()}°, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)"
        return SmartAnswer.ColorSwatchAnswer(
            hexCode = hexLabel,
            argbInt = argb,
            rgbText = rgbText,
            hslText = hslText,
            heroValue = hexLabel,
            subtitle = "$rgbText · $hslText",
            copyValue = hexLabel,
        )
    }

    private fun parseQuickNote(query: String): SmartAnswer.QuickNoteAnswer? {
        val lower = query.lowercase(Locale.US)
        if (lower in bareNoteKeywords) {
            return SmartAnswer.QuickNoteAnswer(
                noteText = "",
                heroValue = "Quick Notes",
                subtitle = "Type: note <text> to save",
                copyValue = "",
            )
        }
        val match = quickNotePattern.matchEntire(query) ?: return null
        val text = match.groupValues[1].trim()
        if (text.isEmpty()) return null
        return SmartAnswer.QuickNoteAnswer(
            noteText = text,
            heroValue = text,
            subtitle = "Save in SpotLight or send to Keep",
            copyValue = text,
        )
    }

    private fun parseHardwareAction(
        query: String,
        torchEnabled: Boolean,
    ): SmartAnswer.HardwareActionAnswer? {
        return when (query.lowercase(Locale.US)) {
            "torch", "flash", "flashlight" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.FLASHLIGHT,
                actionLabel = if (torchEnabled) "Turn Off" else "Turn On",
                heroValue = if (torchEnabled) "Flashlight On" else "Flashlight Off",
                subtitle = "Camera LED · Tap to toggle",
                copyValue = if (torchEnabled) "on" else "off",
            )
            "wifi", "wi-fi" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.WIFI,
                actionLabel = "Open Panel",
                heroValue = "Wi-Fi & Internet",
                subtitle = "Quick connectivity panel",
                copyValue = "wifi",
            )
            "bluetooth", "bt" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.BLUETOOTH,
                actionLabel = "Open",
                heroValue = "Bluetooth",
                subtitle = "Paired devices & audio",
                copyValue = "bluetooth",
            )
            "hotspot" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.HOTSPOT,
                actionLabel = "Open",
                heroValue = "Hotspot & Tethering",
                subtitle = "Wireless sharing settings",
                copyValue = "hotspot",
            )
            "dnd", "do not disturb", "silent" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.DND,
                actionLabel = "Open",
                heroValue = "Sound & DND",
                subtitle = "Alerts and quiet mode",
                copyValue = "dnd",
            )
            "brightness", "display" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.BRIGHTNESS,
                actionLabel = "Open",
                heroValue = "Display & Brightness",
                subtitle = "Screen and refresh settings",
                copyValue = "brightness",
            )
            "battery" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.BATTERY,
                actionLabel = "Open",
                heroValue = "Battery",
                subtitle = "Usage and charging details",
                copyValue = "battery",
            )
            "sound", "volume" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.SOUND,
                actionLabel = "Open",
                heroValue = "Sound & Volume",
                subtitle = "Media, ring and vibration",
                copyValue = "sound",
            )
            else -> null
        }
    }

    fun formatTimerDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    private fun parseTimerOrAlarm(query: String): SmartAnswer.TimerAlarmAnswer? {
        val lower = query.lowercase(Locale.US)
        if (lower in bareTimerKeywords) {
            return SmartAnswer.TimerAlarmAnswer(
                isTimer = true,
                durationSeconds = 300,
                label = "05:00 Timer",
                isPromptOnly = true,
                heroValue = "05:00",
                subtitle = "Tap a preset or type e.g. timer 5m",
                copyValue = "05:00",
            )
        }
        if (lower in bareAlarmKeywords) {
            return SmartAnswer.TimerAlarmAnswer(
                isTimer = false,
                hour24 = 7,
                minute = 0,
                label = "SpotLight Alarm",
                isPromptOnly = true,
                heroValue = "7:00 AM",
                subtitle = "Tap a preset or type e.g. alarm 7:30 am",
                copyValue = "7:00 AM",
            )
        }

        // Timer
        val timerSpec = (timerPrefixPattern.matchEntire(query) ?: timerSuffixPattern.matchEntire(query))
            ?.groupValues?.get(1)?.trim()
        if (!timerSpec.isNullOrBlank()) {
            var totalSeconds = 0
            val clockMatch = timerClockPattern.matchEntire(timerSpec)
            if (clockMatch != null) {
                val mins = clockMatch.groupValues[1].toIntOrNull()
                val secs = clockMatch.groupValues[2].toIntOrNull()
                if (mins != null && secs != null && secs in 0..59) {
                    totalSeconds = mins * 60 + secs
                }
            } else {
                val matches = durationPartPattern.findAll(timerSpec).toList()
                if (matches.isNotEmpty()) {
                    for (m in matches) {
                        val value = m.groupValues[1].toIntOrNull() ?: continue
                        val unit = m.groupValues[2].lowercase(Locale.US)
                        totalSeconds += when {
                            unit.startsWith("h") -> value * 3600
                            unit.startsWith("m") -> value * 60
                            else -> value
                        }
                    }
                } else {
                    timerBareMinutesPattern.matchEntire(timerSpec)?.let { bare ->
                        val minutes = bare.groupValues[1].toIntOrNull()
                        if (minutes != null && minutes in 1..1440) {
                            totalSeconds = minutes * 60
                        }
                    }
                }
            }
            if (totalSeconds in 1..86400) {
                val hero = formatTimerDuration(totalSeconds)
                return SmartAnswer.TimerAlarmAnswer(
                    isTimer = true,
                    durationSeconds = totalSeconds,
                    label = "$hero Timer",
                    heroValue = hero,
                    subtitle = "Tap Start Timer to launch Clock",
                    copyValue = hero,
                )
            }
        }

        // Alarm
        alarmPattern.matchEntire(query)?.let { m ->
            val rawHour = m.groupValues[1].toIntOrNull() ?: return null
            val minute = if (m.groupValues[2].isNotBlank()) m.groupValues[2].toIntOrNull() ?: return null else 0
            val amPm = m.groupValues[3].lowercase(Locale.US)
            if (minute !in 0..59) return null
            val hour24 = when {
                amPm == "am" -> {
                    if (rawHour !in 1..12) return null
                    if (rawHour == 12) 0 else rawHour
                }
                amPm == "pm" -> {
                    if (rawHour !in 1..12) return null
                    if (rawHour == 12) 12 else rawHour + 12
                }
                else -> {
                    if (rawHour !in 0..23) return null
                    rawHour
                }
            }
            val displayHour = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val suffix = if (hour24 < 12) "AM" else "PM"
            val hero = String.format(Locale.US, "%d:%02d %s", displayHour, minute, suffix)
            return SmartAnswer.TimerAlarmAnswer(
                isTimer = false,
                hour24 = hour24,
                minute = minute,
                label = "SpotLight Alarm",
                heroValue = hero,
                subtitle = "Tap Set Alarm to confirm in Clock",
                copyValue = hero,
            )
        }

        return null
    }

    private fun parseCalendar(
        query: String,
        now: Instant,
        localZone: ZoneId,
    ): SmartAnswer.CalendarDateAnswer? {
        val lower = query.lowercase(Locale.US)
        val today = ZonedDateTime.ofInstant(now, localZone).toLocalDate()
        val targetDate: LocalDate = when {
            lower == "calendar" || lower == "today" || lower == "date" || lower == "cal" ||
                lower == "week" || lower == "week number" || lower == "this week" -> today
            lower == "tomorrow" -> today.plusDays(1)
            lower == "yesterday" -> today.minusDays(1)
            else -> {
                val match = inDaysPattern.matchEntire(lower) ?: return null
                val days = match.groupValues[1].toLongOrNull() ?: return null
                today.plusDays(days)
            }
        }

        val weekFields = WeekFields.of(DayOfWeek.MONDAY, 4)
        val weekNum = targetDate.get(weekFields.weekOfWeekBasedYear())
        val monday = targetDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val dayShortFmt = DateTimeFormatter.ofPattern("EEE", Locale.US)
        val weekDays = (0L..6L).map { offset ->
            val d = monday.plusDays(offset)
            SmartAnswer.CalendarDayCell(
                dayShort = d.format(dayShortFmt).take(1),
                dayNum = d.dayOfMonth.toString(),
                isHighlighted = d == targetDate,
            )
        }
        val selectedIndex = (0..6).firstOrNull { weekDays[it].isHighlighted } ?: 0
        val dayTitleFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.US)
        val monthYearFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
        val dayTitle = targetDate.format(dayTitleFmt)
        val monthYear = targetDate.format(monthYearFmt)
        val deltaDays = ChronoUnit.DAYS.between(today, targetDate)
        val deltaLabel = when (deltaDays) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            else -> if (deltaDays > 0) "In $deltaDays days" else "${abs(deltaDays)} days ago"
        }

        return SmartAnswer.CalendarDateAnswer(
            dayTitle = dayTitle,
            monthYear = monthYear,
            weekLabel = "Calendar · Week $weekNum",
            weekDays = weekDays,
            selectedIndex = selectedIndex,
            heroValue = dayTitle,
            subtitle = "$deltaLabel · $monthYear",
            copyValue = dayTitle,
        )
    }

    private fun parseWorldClockBoard(
        query: String,
        now: Instant,
        localZone: ZoneId,
    ): SmartAnswer.WorldClockBoardAnswer? {
        val lower = query.lowercase(Locale.US)
        if (lower !in worldClockKeywords) return null
        val localZdt = ZonedDateTime.ofInstant(now, localZone)
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

        val clocks = defaultBoardCities.map { (code, city, zoneId) ->
            val zdt = ZonedDateTime.ofInstant(now, ZoneId.of(zoneId))
            val diffMin = (zdt.offset.totalSeconds - localZdt.offset.totalSeconds) / 60
            SmartAnswer.CityClock(
                code = code,
                city = city,
                timeText = zdt.format(timeFmt),
                offsetText = formatOffsetDiff(diffMin),
            )
        }
        val summary = clocks.joinToString(" · ") { "${it.code} ${it.timeText}" }
        return SmartAnswer.WorldClockBoardAnswer(
            clocks = clocks,
            heroValue = localZdt.format(timeFmt),
            subtitle = "Local · ${localZdt.format(DateTimeFormatter.ofPattern("zzz", Locale.US))}",
            copyValue = summary,
        )
    }

    private fun parseTip(query: String, splitCount: Int): SmartAnswer.TipSplitAnswer? {
        val match = tipPattern1.matchEntire(query) ?: tipPattern2.matchEntire(query) ?: return null
        val pct = match.groupValues[1].toDoubleOrNull() ?: return null
        val amount = stripThousands(match.groupValues[2]).toDoubleOrNull() ?: return null
        return buildTipAnswer(amount, pct, splitCount)
    }

    private fun parsePercentOf(query: String): SmartAnswer.MathAnswer? {
        val match = pctOfPattern.matchEntire(query) ?: return null
        val pct = match.groupValues[1].toDoubleOrNull() ?: return null
        val base = stripThousands(match.groupValues[2]).toDoubleOrNull() ?: return null
        val result = base * (pct / 100.0)
        val formatted = formatNumber(result)
        return SmartAnswer.MathAnswer(
            expression = query,
            result = result,
            heroValue = formatted,
            subtitle = "${formatNumber(pct)}% of ${formatNumber(base)}",
            copyValue = formatted,
        )
    }

    private fun parseCurrencyFlexible(
        query: String,
        swapped: Boolean,
        rates: Map<String, Double>,
        ratesLive: Boolean,
    ): SmartAnswer.CurrencyAnswer? {
        val lower = query.lowercase(Locale.US)

        // Keyword triggers: "currency", "currency exchange", "exchange", "fx", etc.
        if (lower in currencyKeywords) {
            return buildCurrencyAnswer(1.0, "USD", "INR", swapped, rates, ratesLive)
        }

        // Bare currency code/alias: "usd", "eur", "dollar", "inr", etc.
        resolveCurrency(lower)?.let { from ->
            // Avoid hijacking "us" alone if user searches apps starting with "us" unless exact alias
            if (lower != "us") {
                val to = if (from == "INR") "USD" else "INR"
                return buildCurrencyAnswer(1.0, from, to, swapped, rates, ratesLive)
            }
        }

        // Leading symbol: "$450", "$450 to inr", "€100 inr"
        symbolAmountToCurrency.matchEntire(query)?.let { m ->
            val from = resolveCurrency(m.groupValues[1]) ?: return@let
            val amount = stripThousands(m.groupValues[2]).toDoubleOrNull() ?: return@let
            val rawTo = m.groupValues[3]
            val to = if (rawTo.isNotBlank()) resolveCurrency(rawTo) ?: return@let
            else if (from == "INR") "USD" else "INR"
            if (from != to) return buildCurrencyAnswer(amount, from, to, swapped, rates, ratesLive)
        }

        // Trailing symbol: "100$ to inr", "100$", "500₹ to usd"
        trailingSymbolCurrency.matchEntire(query)?.let { m ->
            val amount = stripThousands(m.groupValues[1]).toDoubleOrNull() ?: return@let
            val from = resolveCurrency(m.groupValues[2]) ?: return@let
            val rawTo = m.groupValues[3]
            val to = if (rawTo.isNotBlank()) resolveCurrency(rawTo) ?: return@let
            else if (from == "INR") "USD" else "INR"
            if (from != to) return buildCurrencyAnswer(amount, from, to, swapped, rates, ratesLive)
        }

        // Pair with optional amount & optional "to"/"in": "usd to inr", "450 usd inr", "1,000 dollars to rupees"
        currencyPairNoKeyword.matchEntire(query)?.let { m ->
            val sym = m.groupValues[1]
            val amtStr = m.groupValues[2]
            val tok1 = m.groupValues[3]
            val tok2 = m.groupValues[4]
            val from = if (sym.isNotBlank()) resolveCurrency(sym) else resolveCurrency(tok1)
            val to = resolveCurrency(tok2)
            if (from != null && to != null && from != to && (sym.isBlank() || tok1.isNotBlank())) {
                val amount = if (amtStr.isNotBlank()) stripThousands(amtStr).toDoubleOrNull() ?: return@let else 1.0
                return buildCurrencyAnswer(amount, from, to, swapped, rates, ratesLive)
            }
        }

        // Single amount + currency: "450 usd" -> auto-convert to INR (or USD if INR)
        singleAmountCurrency.matchEntire(query)?.let { m ->
            val amount = stripThousands(m.groupValues[1]).toDoubleOrNull() ?: return@let
            val from = resolveCurrency(m.groupValues[2]) ?: return@let
            val to = if (from == "INR") "USD" else "INR"
            return buildCurrencyAnswer(amount, from, to, swapped, rates, ratesLive)
        }

        return null
    }

    private fun resolveCurrency(raw: String): String? =
        currencyAliases[raw.trim().lowercase(Locale.US)]

    private fun buildCurrencyAnswer(
        amount: Double,
        fromCode: String,
        toCode: String,
        swapped: Boolean,
        rates: Map<String, Double>,
        ratesLive: Boolean,
    ): SmartAnswer.CurrencyAnswer {
        val activeFrom = if (swapped) toCode else fromCode
        val activeTo = if (swapped) fromCode else toCode
        val fromRate = rates[activeFrom] ?: defaultUsdRates.getValue(activeFrom)
        val toRate = rates[activeTo] ?: defaultUsdRates.getValue(activeTo)
        val rate = toRate / fromRate
        val converted = amount * rate
        val symbol = currencySymbols[activeTo] ?: "$activeTo "
        val formattedValue = formatCurrency(converted)
        val rateFormatted = formatCurrency(rate)
        return SmartAnswer.CurrencyAnswer(
            amount = amount,
            fromCode = activeFrom,
            toCode = activeTo,
            converted = converted,
            rate = rate,
            isLive = ratesLive,
            heroValue = "$symbol $formattedValue".replace("  ", " "),
            subtitle = "${formatNumber(amount)} $activeFrom · 1 $activeFrom = $rateFormatted $activeTo",
            copyValue = formattedValue,
        )
    }

    private fun parseUnitConversion(query: String): SmartAnswer.UnitAnswer? {
        val match = conversionPattern.matchEntire(query) ?: return null
        val amount = stripThousands(match.groupValues[1]).toDoubleOrNull() ?: return null
        val rawFrom = match.groupValues[2].replace("°", "")
        val rawTo = match.groupValues[3].replace("°", "")

        if (resolveCurrency(rawFrom) != null && resolveCurrency(rawTo) != null) return null

        val fromLower = rawFrom.lowercase(Locale.US)
        val toLower = rawTo.lowercase(Locale.US)
        if (fromLower == toLower) return null

        if (fromLower in lengthToMeters && toLower in lengthToMeters) {
            val converted = (amount * lengthToMeters.getValue(fromLower)) / lengthToMeters.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(amount, fromLower, toLower, converted, "$formatted $toLower", "${formatNumber(amount)} $fromLower", formatted)
        }

        if (fromLower in massToGrams && toLower in massToGrams) {
            val converted = (amount * massToGrams.getValue(fromLower)) / massToGrams.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(amount, fromLower, toLower, converted, "$formatted $toLower", "${formatNumber(amount)} $fromLower", formatted)
        }

        if (fromLower in dataToMb && toLower in dataToMb) {
            val converted = (amount * dataToMb.getValue(fromLower)) / dataToMb.getValue(toLower)
            val formatted = formatNumber(converted)
            val upTo = toLower.uppercase(Locale.US)
            return SmartAnswer.UnitAnswer(amount, fromLower.uppercase(Locale.US), upTo, converted, "$formatted $upTo", "${formatNumber(amount)} ${fromLower.uppercase(Locale.US)}", formatted)
        }

        if (fromLower in speedToMps && toLower in speedToMps) {
            val converted = (amount * speedToMps.getValue(fromLower)) / speedToMps.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(amount, fromLower, toLower, converted, "$formatted $toLower", "${formatNumber(amount)} $fromLower", formatted)
        }

        if (fromLower in areaToSqm && toLower in areaToSqm) {
            val converted = (amount * areaToSqm.getValue(fromLower)) / areaToSqm.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(amount, fromLower, toLower, converted, "$formatted $toLower", "${formatNumber(amount)} $fromLower", formatted)
        }

        if (fromLower in volumeToLiters && toLower in volumeToLiters) {
            val converted = (amount * volumeToLiters.getValue(fromLower)) / volumeToLiters.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(amount, fromLower, toLower, converted, "$formatted $toLower", "${formatNumber(amount)} $fromLower", formatted)
        }

        val tempUnits = setOf("c", "f", "k")
        if (fromLower in tempUnits && toLower in tempUnits) {
            val celsius = when (fromLower) {
                "c" -> amount
                "f" -> (amount - 32.0) * 5.0 / 9.0
                else -> amount - 273.15
            }
            val converted = when (toLower) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                else -> celsius + 273.15
            }
            val formatted = formatNumber(converted)
            val suffix = if (toLower == "k") "K" else "°${toLower.uppercase(Locale.US)}"
            val srcSuffix = if (fromLower == "k") "K" else "°${fromLower.uppercase(Locale.US)}"
            return SmartAnswer.UnitAnswer(amount, srcSuffix, suffix, converted, "$formatted $suffix", "${formatNumber(amount)} $srcSuffix", formatted)
        }

        return null
    }

    private fun parseWorldTime(
        query: String,
        now: Instant,
        localZone: ZoneId,
    ): SmartAnswer.WorldTimeAnswer? {
        val lower = query.lowercase(Locale.US)
        val cityKey = when {
            lower in directTzCodes -> lower
            else -> (timePrefixPattern.matchEntire(query) ?: timeSuffixPattern.matchEntire(query))
                ?.groupValues?.get(1)
                ?.trim()
                ?.lowercase(Locale.US)
                ?: return null
        }

        val city = cityZones[cityKey] ?: return null
        val targetZone = ZoneId.of(city.zoneId)
        val targetZdt = ZonedDateTime.ofInstant(now, targetZone)
        val localZdt = ZonedDateTime.ofInstant(now, localZone)

        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        val zoneAbbr = targetZdt.format(DateTimeFormatter.ofPattern("zzz", Locale.US))
        val dayShort = targetZdt.format(DateTimeFormatter.ofPattern("EEE", Locale.US))
        val offsetDiffMinutes = (targetZdt.offset.totalSeconds - localZdt.offset.totalSeconds) / 60
        val offsetText = formatOffsetDiff(offsetDiffMinutes)
        val hero = "${targetZdt.format(timeFmt)} $zoneAbbr"
        return SmartAnswer.WorldTimeAnswer(
            cityLabel = city.label,
            zoneId = city.zoneId,
            heroValue = hero,
            subtitle = "$offsetText · $dayShort",
            copyValue = hero,
        )
    }

    private fun formatOffsetDiff(diffMinutes: Int): String {
        if (diffMinutes == 0) return "Same time"
        val sign = if (diffMinutes > 0) "+" else "-"
        val total = abs(diffMinutes)
        val hrs = total / 60
        val mins = total % 60
        return when {
            hrs > 0 && mins > 0 -> "${sign}${hrs}h ${mins}m"
            hrs > 0 -> "${sign}${hrs}h"
            else -> "${sign}${mins}m"
        }
    }

    private fun parseArithmetic(query: String): SmartAnswer.MathAnswer? {
        if (query.length > 120) return null
        val normalizedOps = query.replace('×', '*').replace('÷', '/')
        val withoutThousands = stripThousands(normalizedOps)
        val normalized = if ('.' in withoutThousands) {
            withoutThousands
        } else {
            withoutThousands.replace(',', '.')
        }
        if (!normalized.any { it == '+' || it == '-' || it == '*' || it == '/' }) return null
        if (!normalized.all { it.isDigit() || it in "+-*/(). " }) return null

        val parser = MathParser(normalized)
        val value = parser.parse() ?: return null
        if (value.isNaN() || value.isInfinite()) return null
        val formatted = formatNumber(value)
        return SmartAnswer.MathAnswer(
            expression = query,
            result = value,
            heroValue = formatted,
            subtitle = query,
            copyValue = formatted,
        )
    }

    private fun stripThousands(raw: String): String =
        thousandsCommaPattern.replace(raw, "")

    private fun formatCurrency(value: Double): String {
        val fmt = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
        return fmt.format(value)
    }

    private fun formatNumber(value: Double): String {
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (rounded == rounded.toLong().toDouble()) {
            DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(rounded.toLong())
        } else {
            DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US)).format(rounded)
        }
    }

    private class MathParser(private val input: String) {
        private var pos = 0
        private var depth = 0
        private val maxDepth = 32

        fun parse(): Double? {
            val result = parseExpr() ?: return null
            skipWhitespace()
            return if (pos == input.length) result else null
        }

        private fun parseExpr(): Double? {
            var left = parseTerm() ?: return null
            while (true) {
                skipWhitespace()
                left = when {
                    consume('+') -> left + (parseTerm() ?: return null)
                    consume('-') -> left - (parseTerm() ?: return null)
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double? {
            var left = parseFactor() ?: return null
            while (true) {
                skipWhitespace()
                when {
                    consume('*') -> left *= (parseFactor() ?: return null)
                    consume('/') -> {
                        val right = parseFactor() ?: return null
                        if (right == 0.0) return null
                        left /= right
                    }
                    else -> return left
                }
            }
        }

        private fun parseFactor(): Double? {
            if (++depth > maxDepth) return null
            try {
                skipWhitespace()
                if (consume('+')) return parseFactor()
                if (consume('-')) return -(parseFactor() ?: return null)
                if (consume('(')) {
                    val inner = parseExpr() ?: return null
                    skipWhitespace()
                    if (!consume(')')) return null
                    return inner
                }
                val start = pos
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                if (pos == start) return null
                return input.substring(start, pos).toDoubleOrNull()
            } finally {
                depth--
            }
        }

        private fun consume(ch: Char): Boolean {
            if (pos < input.length && input[pos] == ch) {
                pos++
                return true
            }
            return false
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }
    }
}
