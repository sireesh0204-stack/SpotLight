package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.SmartAnswer
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object SmartAnswerEngine {

    private val tipPattern1 = Regex("""^(\d+(?:\.\d+)?)\s*%\s*tip\s+(?:on\s+)?[\$₹€£]?\s*(\d+(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val tipPattern2 = Regex("""^tip\s+(\d+(?:\.\d+)?)\s*%\s*(?:on\s+)?[\$₹€£]?\s*(\d+(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val pctOfPattern = Regex("""^(\d+(?:\.\d+)?)\s*%\s+of\s+[\$₹€£]?\s*(\d+(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val conversionPattern = Regex("""^(-?\d+(?:\.\d+)?)\s*([a-zA-Z°]{1,6})\s+(?:to|in)\s+([a-zA-Z°]{1,6})$""", RegexOption.IGNORE_CASE)
    private val timePattern1 = Regex("""^(?:time\s+in|current\s+time\s+in)\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val timePattern2 = Regex("""^(.+?)\s+time$""", RegexOption.IGNORE_CASE)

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
        "tokyo" to CityZone("Tokyo", "Asia/Tokyo"),
        "japan" to CityZone("Tokyo", "Asia/Tokyo"),
        "jst" to CityZone("Tokyo", "Asia/Tokyo"),
        "london" to CityZone("London", "Europe/London"),
        "uk" to CityZone("London", "Europe/London"),
        "gmt" to CityZone("GMT", "GMT"),
        "utc" to CityZone("UTC", "UTC"),
        "new york" to CityZone("New York", "America/New_York"),
        "ny" to CityZone("New York", "America/New_York"),
        "nyc" to CityZone("New York", "America/New_York"),
        "sf" to CityZone("San Francisco", "America/Los_Angeles"),
        "san francisco" to CityZone("San Francisco", "America/Los_Angeles"),
        "la" to CityZone("Los Angeles", "America/Los_Angeles"),
        "dubai" to CityZone("Dubai", "Asia/Dubai"),
        "singapore" to CityZone("Singapore", "Asia/Singapore"),
        "sg" to CityZone("Singapore", "Asia/Singapore"),
        "sydney" to CityZone("Sydney", "Australia/Sydney"),
        "paris" to CityZone("Paris", "Europe/Paris"),
        "berlin" to CityZone("Berlin", "Europe/Berlin"),
        "india" to CityZone("India", "Asia/Kolkata"),
        "ist" to CityZone("IST", "Asia/Kolkata"),
        "hyderabad" to CityZone("Hyderabad", "Asia/Kolkata"),
        "mumbai" to CityZone("Mumbai", "Asia/Kolkata"),
        "bengaluru" to CityZone("Bengaluru", "Asia/Kolkata"),
    )

    fun evaluate(
        rawQuery: String,
        tipSplitDivisor: Int = 2,
        currencySwapped: Boolean = false,
        now: Instant = Instant.now(),
        localZone: ZoneId = ZoneId.systemDefault(),
    ): SmartAnswer? {
        val query = rawQuery.trim()
        if (query.length < 3) return null

        parseTip(query, tipSplitDivisor)?.let { return it }
        parseWorldTime(query, now, localZone)?.let { return it }
        parseConversion(query, currencySwapped)?.let { return it }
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
        val tipText = formatCurrency(tipAmount, "$")
        val totalText = formatCurrency(total, "$")
        val perPersonText = formatCurrency(perPerson, "$")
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

    private fun parseTip(query: String, splitCount: Int): SmartAnswer.TipSplitAnswer? {
        val match = tipPattern1.matchEntire(query) ?: tipPattern2.matchEntire(query) ?: return null
        val pct = match.groupValues[1].toDoubleOrNull() ?: return null
        val amount = match.groupValues[2].toDoubleOrNull() ?: return null
        return buildTipAnswer(amount, pct, splitCount)
    }

    private fun parsePercentOf(query: String): SmartAnswer.MathAnswer? {
        val match = pctOfPattern.matchEntire(query) ?: return null
        val pct = match.groupValues[1].toDoubleOrNull() ?: return null
        val base = match.groupValues[2].toDoubleOrNull() ?: return null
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

    private fun parseConversion(query: String, swapped: Boolean): SmartAnswer? {
        val match = conversionPattern.matchEntire(query) ?: return null
        val amount = match.groupValues[1].toDoubleOrNull() ?: return null
        val rawFrom = match.groupValues[2].replace("°", "")
        val rawTo = match.groupValues[3].replace("°", "")

        val fromCode = rawFrom.uppercase(Locale.US)
        val toCode = rawTo.uppercase(Locale.US)
        if (fromCode in usdRates && toCode in usdRates && fromCode != toCode) {
            val activeFrom = if (swapped) toCode else fromCode
            val activeTo = if (swapped) fromCode else toCode
            val rate = usdRates.getValue(activeTo) / usdRates.getValue(activeFrom)
            val converted = amount * rate
            val symbol = currencySymbols[activeTo] ?: "$activeTo "
            val formattedValue = formatCurrency(converted, symbol)
            val rateFormatted = formatCurrency(rate, "")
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

        val fromLower = rawFrom.lowercase(Locale.US)
        val toLower = rawTo.lowercase(Locale.US)
        if (fromLower == toLower) return null

        // Length
        if (fromLower in lengthToMeters && toLower in lengthToMeters) {
            val meters = amount * lengthToMeters.getValue(fromLower)
            val converted = meters / lengthToMeters.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(
                amount = amount,
                fromUnit = fromLower,
                toUnit = toLower,
                converted = converted,
                heroValue = "$formatted $toLower",
                subtitle = "${formatNumber(amount)} $fromLower",
                copyValue = formatted,
            )
        }

        // Mass
        if (fromLower in massToGrams && toLower in massToGrams) {
            val grams = amount * massToGrams.getValue(fromLower)
            val converted = grams / massToGrams.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(
                amount = amount,
                fromUnit = fromLower,
                toUnit = toLower,
                converted = converted,
                heroValue = "$formatted $toLower",
                subtitle = "${formatNumber(amount)} $fromLower",
                copyValue = formatted,
            )
        }

        // Data size
        if (fromLower in dataToMb && toLower in dataToMb) {
            val mb = amount * dataToMb.getValue(fromLower)
            val converted = mb / dataToMb.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(
                amount = amount,
                fromUnit = fromLower.uppercase(Locale.US),
                toUnit = toLower.uppercase(Locale.US),
                converted = converted,
                heroValue = "$formatted ${toLower.uppercase(Locale.US)}",
                subtitle = "${formatNumber(amount)} ${fromLower.uppercase(Locale.US)}",
                copyValue = formatted,
            )
        }

        // Temperature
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
            return SmartAnswer.UnitAnswer(
                amount = amount,
                fromUnit = srcSuffix,
                toUnit = suffix,
                converted = converted,
                heroValue = "$formatted $suffix",
                subtitle = "${formatNumber(amount)} $srcSuffix",
                copyValue = formatted,
            )
        }

        return null
    }

    private fun parseWorldTime(
        query: String,
        now: Instant,
        localZone: ZoneId,
    ): SmartAnswer.WorldTimeAnswer? {
        val cityKey = (timePattern1.matchEntire(query) ?: timePattern2.matchEntire(query))
            ?.groupValues?.get(1)
            ?.trim()
            ?.lowercase(Locale.US)
            ?: return null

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

    private val thousandsCommaPattern = Regex("""(?<=\d),(?=\d{3}(?!\d))""")

    private fun parseArithmetic(query: String): SmartAnswer.MathAnswer? {
        if (query.length > 120) return null
        val normalizedOps = query.replace('×', '*').replace('÷', '/')
        val withoutThousands = thousandsCommaPattern.replace(normalizedOps, "")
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

    private fun formatCurrency(value: Double, symbol: String): String {
        val pattern = if (symbol == "₹") "#,##0.00" else "#,##0.00"
        val fmt = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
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
