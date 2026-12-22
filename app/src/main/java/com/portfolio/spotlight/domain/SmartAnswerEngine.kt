package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.SmartAnswer
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object SmartAnswerEngine {

    private val tipPattern1 = Regex("""^(\d+(?:\.\d+)?)\s*%\s*tip\s+(?:on\s+)?[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val tipPattern2 = Regex("""^tip\s+(\d+(?:\.\d+)?)\s*%\s*(?:on\s+)?[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val pctOfPattern = Regex("""^(\d+(?:\.\d+)?)\s*%\s+of\s+[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val conversionPattern = Regex("""^(-?\d+(?:,\d{3})*(?:\.\d+)?)\s*([a-zA-Z°\$₹€£¥]{1,10})\s+(?:to|in)\s+([a-zA-Z°\$₹€£¥]{1,10})$""", RegexOption.IGNORE_CASE)
    private val currencyPairNoKeyword = Regex("""^([\$₹€£¥])?\s*(\d+(?:,\d{3})*(?:\.\d+)?)?\s*([a-zA-Z\$₹€£¥]{1,10})\s+(?:(?:to|in)\b\s*|->\s*|=\s*)?([a-zA-Z\$₹€£¥]{1,10})$""", RegexOption.IGNORE_CASE)
    private val symbolAmountToCurrency = Regex("""^([\$₹€£¥])\s*(\d+(?:,\d{3})*(?:\.\d+)?)(?:\s+(?:(?:to|in)\b\s*|->\s*|=\s*)?([a-zA-Z\$₹€£¥]{1,10}))?$""", RegexOption.IGNORE_CASE)
    private val singleAmountCurrency = Regex("""^(\d+(?:,\d{3})*(?:\.\d+)?)\s*([a-zA-Z\$₹€£¥]{1,10})$""", RegexOption.IGNORE_CASE)
    private val timePrefixPattern = Regex("""^(?:current\s+time\s+in|time\s+in|time\s+at|time|clock)\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val timeSuffixPattern = Regex("""^(.+?)\s+(?:time|clock)$""", RegexOption.IGNORE_CASE)
    private val inDaysPattern = Regex("""^(?:in\s+)?(\d{1,4})\s+days?(?:\s+from\s+(?:now|today))?$""", RegexOption.IGNORE_CASE)
    private val thousandsCommaPattern = Regex("""(?<=\d),(?=\d{3}(?!\d))""")

    // Built-in offline reference rates relative to 1 USD (marked clearly as Ref rates)
    private val usdRates = mapOf(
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

    private data class CityZone(val label: String, val zoneId: String)

    private val cityZones = mapOf(
        // Americas
        "new york" to CityZone("New York", "America/New_York"),
        "ny" to CityZone("New York", "America/New_York"),
        "nyc" to CityZone("New York", "America/New_York"),
        "est" to CityZone("EST", "America/New_York"),
        "edt" to CityZone("EDT", "America/New_York"),
        "boston" to CityZone("Boston", "America/New_York"),
        "miami" to CityZone("Miami", "America/New_York"),
        "toronto" to CityZone("Toronto", "America/Toronto"),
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
        "tokyo" to CityZone("Tokyo", "Asia/Tokyo"),
        "japan" to CityZone("Tokyo", "Asia/Tokyo"),
        "jst" to CityZone("Tokyo", "Asia/Tokyo"),
        "seoul" to CityZone("Seoul", "Asia/Seoul"),
        "sydney" to CityZone("Sydney", "Australia/Sydney"),
        "melbourne" to CityZone("Melbourne", "Australia/Melbourne"),
        "aest" to CityZone("AEST", "Australia/Sydney"),
        "auckland" to CityZone("Auckland", "Pacific/Auckland"),
    )

    private val directTzCodes = setOf(
        "utc", "gmt", "est", "edt", "pst", "pdt", "cst", "mst", "cet", "ist", "jst", "aest", "sgt", "gst",
    )

    private val worldClockKeywords = setOf(
        "world clock", "worldclock", "world time", "worldtime", "clocks",
    )

    private val currencyKeywords = setOf(
        "currency", "exchange", "fx", "usd rate", "dollar rate", "forex",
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
        now: Instant = Instant.now(),
        localZone: ZoneId = ZoneId.systemDefault(),
    ): SmartAnswer? {
        val query = rawQuery.trim()
        if (query.length < 2) return null

        parseCalendar(query, now, localZone)?.let { return it }
        parseWorldClockBoard(query, now, localZone)?.let { return it }
        parseTip(query, tipSplitDivisor)?.let { return it }
        parseWorldTime(query, now, localZone)?.let { return it }
        parseCurrencyFlexible(query, currencySwapped)?.let { return it }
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
        val deltaDays = java.time.temporal.ChronoUnit.DAYS.between(today, targetDate)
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

    private fun parseCurrencyFlexible(query: String, swapped: Boolean): SmartAnswer.CurrencyAnswer? {
        val lower = query.lowercase(Locale.US)

        // Bare keyword: "currency", "exchange", "fx"
        if (lower in currencyKeywords) {
            return buildCurrencyAnswer(1.0, "USD", "INR", swapped)
        }

        // Symbol-first: "$450", "$450 to inr", "€100 inr"
        symbolAmountToCurrency.matchEntire(query)?.let { m ->
            val from = resolveCurrency(m.groupValues[1]) ?: return@let
            val amount = stripThousands(m.groupValues[2]).toDoubleOrNull() ?: return@let
            val rawTo = m.groupValues[3]
            val to = if (rawTo.isNotBlank()) resolveCurrency(rawTo) ?: return@let
            else if (from == "INR") "USD" else "INR"
            if (from != to) return buildCurrencyAnswer(amount, from, to, swapped)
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
                return buildCurrencyAnswer(amount, from, to, swapped)
            }
        }

        // Single amount + currency: "450 usd" -> auto-convert to INR (or USD if INR)
        singleAmountCurrency.matchEntire(query)?.let { m ->
            val amount = stripThousands(m.groupValues[1]).toDoubleOrNull() ?: return@let
            val from = resolveCurrency(m.groupValues[2]) ?: return@let
            val to = if (from == "INR") "USD" else "INR"
            return buildCurrencyAnswer(amount, from, to, swapped)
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
    ): SmartAnswer.CurrencyAnswer {
        val activeFrom = if (swapped) toCode else fromCode
        val activeTo = if (swapped) fromCode else toCode
        val rate = usdRates.getValue(activeTo) / usdRates.getValue(activeFrom)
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

        // Skip currency pairs handled above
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
