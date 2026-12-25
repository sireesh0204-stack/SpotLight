package com.portfolio.spotlight.domain

import com.portfolio.spotlight.data.FxRateRepository
import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.QuickToolKind
import com.portfolio.spotlight.model.SmartAnswer
import java.security.SecureRandom
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

object SmartAnswerEngine {

    private val tipPattern1 = Regex("""^(\d+(?:\.\d+)?)\s*%\s*tip\s+(?:on\s+)?[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val tipPattern2 = Regex("""^tip\s+(\d+(?:\.\d+)?)\s*%\s*(?:on\s+)?[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val tipPattern3 = Regex("""^tip\s+(?:on\s+)?[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)\s+(\d+(?:\.\d+)?)\s*%?$""", RegexOption.IGNORE_CASE)
    private val pctOfPattern = Regex("""^(\d+(?:\.\d+)?)\s*%\s+of\s+[\$₹€£]?\s*(\d+(?:,\d{3})*(?:\.\d+)?)$""", RegexOption.IGNORE_CASE)
    private val conversionPattern = Regex("""^(-?\d+(?:,\d{3})*(?:\.\d+)?)\s*([a-zA-Z°/\$₹€£¥₩฿₱₫₪0-9]{1,14})\s+(?:to|in)\s+([a-zA-Z°/\$₹€£¥₩฿₱₫₪0-9]{1,14})$""", RegexOption.IGNORE_CASE)
    private val heightQuotePattern = Regex("""^(\d)'\s*(\d{1,2})(?:\"|'')?(?:\s+(?:to|in)\s+(?:cm|m|meters?))?$""", RegexOption.IGNORE_CASE)
    private val heightWordsPattern = Regex("""^(\d)\s*(?:ft|feet|foot)\s+(\d{1,2})\s*(?:in|inch|inches)?(?:\s+(?:to|in)\s+(?:cm|m|meters?))?$""", RegexOption.IGNORE_CASE)
    private val currencyPairNoKeyword = Regex("""^([\$₹€£¥₩฿₱₫₪])?\s*(\d+(?:,\d{3})*(?:\.\d+)?)?\s*([a-zA-Z\$₹€£¥₩฿₱₫₪]{1,10})\s+(?:(?:to|in)\b\s*|->\s*|=\s*)?([a-zA-Z\$₹€£¥₩฿₱₫₪]{1,10})$""", RegexOption.IGNORE_CASE)
    private val symbolAmountToCurrency = Regex("""^([\$₹€£¥₩฿₱₫₪])\s*(\d+(?:,\d{3})*(?:\.\d+)?)(?:\s+(?:(?:to|in)\b\s*|->\s*|=\s*)?([a-zA-Z\$₹€£¥₩฿₱₫₪]{1,10}))?$""", RegexOption.IGNORE_CASE)
    private val trailingSymbolCurrency = Regex("""^(\d+(?:,\d{3})*(?:\.\d+)?)\s*([\$₹€£¥₩฿₱₫₪])(?:\s+(?:(?:to|in)\b\s*|->\s*|=\s*)?([a-zA-Z\$₹€£¥₩฿₱₫₪]{1,10}))?$""", RegexOption.IGNORE_CASE)
    private val singleAmountCurrency = Regex("""^(\d+(?:,\d{3})*(?:\.\d+)?)\s*([a-zA-Z\$₹€£¥₩฿₱₫₪]{1,10})$""", RegexOption.IGNORE_CASE)
    private val timeQuestionPattern = Regex("""^what(?:'s|\s+is)?\s+(?:the\s+)?(?:current\s+|local\s+)?time(?:\s+is\s+it)?\s+(?:in|at|of|for)\s+(.+?)(?:\s+(?:right\s+)?now)?$""", RegexOption.IGNORE_CASE)
    private val timePrefixPattern = Regex("""^(?:current\s+|local\s+)?(?:time|clock)\s+(?:(?:in|at|of|for)\s+)?(.+?)(?:\s+(?:right\s+)?now)?$""", RegexOption.IGNORE_CASE)
    private val timeSuffixPattern = Regex("""^(.+?)\s+(?:current\s+|local\s+)?(?:time|clock)(?:\s+(?:right\s+)?now)?$""", RegexOption.IGNORE_CASE)
    private val whitespacePattern = Regex("""\s+""")
    private val inDaysPattern = Regex("""^(?:in\s+)?(\d{1,4})\s+days?(?:\s+from\s+(?:now|today))?$""", RegexOption.IGNORE_CASE)
    private val daysAgoPattern = Regex("""^(\d{1,4})\s+days?\s+ago$""", RegexOption.IGNORE_CASE)
    private val inWeeksPattern = Regex("""^(?:in\s+)?(\d{1,3})\s+weeks?(?:\s+from\s+(?:now|today))?$""", RegexOption.IGNORE_CASE)
    private val weeksAgoPattern = Regex("""^(\d{1,3})\s+weeks?\s+ago$""", RegexOption.IGNORE_CASE)
    private val inMonthsPattern = Regex("""^(?:in\s+)?(\d{1,3})\s+months?(?:\s+from\s+(?:now|today))?$""", RegexOption.IGNORE_CASE)
    private val monthsAgoPattern = Regex("""^(\d{1,3})\s+months?\s+ago$""", RegexOption.IGNORE_CASE)
    private val relativeWeekdayPattern = Regex("""^(next|last)\s+(monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat|sunday|sun)$""", RegexOption.IGNORE_CASE)
    private val daysUntilPattern = Regex("""^days?\s+(until|till|to|since)\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val isoDatePattern = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")
    private val monthDayPattern = Regex("""^([a-zA-Z]{3,9})\s+(\d{1,2})(?:(?:,|\s)+(\d{4}))?$""")
    private val dayMonthPattern = Regex("""^(\d{1,2})\s+([a-zA-Z]{3,9})(?:(?:,|\s)+(\d{4}))?$""")
    private val hexColorPattern = Regex("""^(?:color\s+)?#([0-9a-fA-F]{6}|[0-9a-fA-F]{3})$""", RegexOption.IGNORE_CASE)
    private val quickNotePattern = Regex("""^(?:note|notes|quick\s+note|todo|remind)\s+(.{1,240})$""", RegexOption.IGNORE_CASE)
    private val timerPrefixPattern = Regex("""^(?:set\s+)?(?:a\s+)?timer\s+(?:for\s+)?(.+)$""", RegexOption.IGNORE_CASE)
    private val timerSuffixPattern = Regex("""^(?:(?:set\s+)?(?:a\s+)?)?(.+?)\s+timer$""", RegexOption.IGNORE_CASE)
    private val timerClockPattern = Regex("""^(\d{1,3}):(\d{2})$""")
    private val timerBareMinutesPattern = Regex("""^(\d{1,4})$""")
    private val durationPartPattern = Regex("""(\d+)\s*(h|hr|hrs|hour|hours|m|min|mins|minute|minutes|s|sec|secs|second|seconds)""", RegexOption.IGNORE_CASE)
    private val alarmPattern = Regex("""^(?:set\s+)?alarm\s+(?:for\s+|at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)?$""", RegexOption.IGNORE_CASE)
    private val thousandsCommaPattern = Regex("""(?<=\d),(?=\d{3}(?!\d))""")
    private val diceNotationPattern = Regex("""^(?:roll\s+)?(\d{1,2})?d(\d{1,4})$""", RegexOption.IGNORE_CASE)
    private val randomRangePattern = Regex("""^(?:random|rand)(?:\s+(-?\d{1,7})(?:\s*(?:-|to|\s)\s*(-?\d{1,7}))?)?$""", RegexOption.IGNORE_CASE)
    private val passwordPattern = Regex("""^(?:password|passgen|gen\s+pass(?:word)?|generate\s+password)(?:\s+(\d{1,2}))?$""", RegexOption.IGNORE_CASE)

    private val bareNoteKeywords = setOf("note", "notes", "quick note", "todo", "todos", "remind")
    private val bareTimerKeywords = setOf("timer", "timers", "set timer", "countdown")
    private val bareAlarmKeywords = setOf("alarm", "alarms", "set alarm")
    private val coinKeywords = setOf("coin", "flip coin", "flip a coin", "coin flip", "toss coin", "heads or tails")
    private val bareDiceKeywords = setOf("dice", "roll dice", "roll a dice", "roll a die")
    private val localIpKeywords = setOf("ip", "my ip", "local ip", "ip address")

    private val reservedCommandStems = listOf(
        "time", "timer", "timers", "alarm", "alarms", "note", "notes", "todo", "remind",
        "calendar", "today", "tomorrow", "yesterday", "week", "days", "next", "last",
        "torch", "flash", "flashlight", "wifi", "wi-fi", "bluetooth", "hotspot", "battery",
        "brightness", "display", "sound", "volume", "silent", "settings", "storage",
        "developer", "airplane", "flight", "location", "currency", "exchange", "forex",
        "dollar", "rupee", "euro", "pound", "clock", "world", "california", "coin", "flip",
        "dice", "roll", "random", "rand", "password", "passgen", "tip", "sqrt", "color", "what",
        "set",
    )

    private val reservedCommandPrefixes: Set<String> = buildSet {
        for (stem in reservedCommandStems) {
            val maxPrefix = minOf(stem.length, 6)
            for (len in 2..maxPrefix) {
                add(stem.substring(0, len))
            }
        }
    }

    fun isReservedCommandPrefix(normalizedQuery: String): Boolean =
        normalizedQuery in reservedCommandPrefixes

    val defaultUsdRates: Map<String, Double> = FxRateRepository.DEFAULT_USD_RATES

    private val bareCurrencyBlocklist = setOf(
        "us", "try", "nok", "sek", "php", "real", "won", "rand",
        "omr", "bhd", "dkk", "pln", "ils", "npr", "lkr", "bdt", "vnd",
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
        "cny" to "CNY", "rmb" to "CNY", "yuan" to "CNY",
        "hkd" to "HKD",
        "nzd" to "NZD",
        "krw" to "KRW", "won" to "KRW", "₩" to "KRW",
        "mxn" to "MXN", "peso" to "MXN", "pesos" to "MXN",
        "brl" to "BRL", "real" to "BRL", "reais" to "BRL",
        "sar" to "SAR", "riyal" to "SAR", "riyals" to "SAR",
        "qar" to "QAR",
        "kwd" to "KWD", "dinar" to "KWD",
        "omr" to "OMR",
        "bhd" to "BHD",
        "myr" to "MYR", "ringgit" to "MYR",
        "thb" to "THB", "baht" to "THB", "฿" to "THB",
        "idr" to "IDR", "rupiah" to "IDR",
        "php" to "PHP", "₱" to "PHP",
        "vnd" to "VND", "dong" to "VND", "₫" to "VND",
        "pkr" to "PKR",
        "bdt" to "BDT", "taka" to "BDT",
        "lkr" to "LKR",
        "npr" to "NPR",
        "zar" to "ZAR", "rand" to "ZAR",
        "try" to "TRY", "lira" to "TRY",
        "sek" to "SEK", "krona" to "SEK",
        "nok" to "NOK",
        "dkk" to "DKK",
        "pln" to "PLN", "zloty" to "PLN",
        "twd" to "TWD",
        "ils" to "ILS", "shekel" to "ILS", "shekels" to "ILS", "₪" to "ILS",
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
        "CNY" to "¥",
        "HKD" to "HK$",
        "NZD" to "NZ$",
        "KRW" to "₩",
        "MXN" to "MX$",
        "BRL" to "R$",
        "SAR" to "SAR ",
        "QAR" to "QAR ",
        "KWD" to "KWD ",
        "OMR" to "OMR ",
        "BHD" to "BHD ",
        "MYR" to "RM ",
        "THB" to "฿",
        "IDR" to "Rp ",
        "PHP" to "₱",
        "VND" to "₫",
        "PKR" to "PKR ",
        "BDT" to "BDT ",
        "LKR" to "LKR ",
        "NPR" to "NPR ",
        "ZAR" to "R ",
        "TRY" to "₺",
        "SEK" to "SEK ",
        "NOK" to "NOK ",
        "DKK" to "DKK ",
        "PLN" to "PLN ",
        "TWD" to "NT$",
        "ILS" to "₪",
    )

    private val lengthToMeters = mapOf(
        "m" to 1.0, "meter" to 1.0, "meters" to 1.0, "metre" to 1.0, "metres" to 1.0,
        "km" to 1000.0, "kms" to 1000.0, "kilometer" to 1000.0, "kilometers" to 1000.0,
        "cm" to 0.01, "centimeter" to 0.01, "centimeters" to 0.01,
        "mm" to 0.001, "millimeter" to 0.001, "millimeters" to 0.001,
        "um" to 0.000001,
        "mi" to 1609.344, "mile" to 1609.344, "miles" to 1609.344,
        "yd" to 0.9144, "yard" to 0.9144, "yards" to 0.9144,
        "ft" to 0.3048, "foot" to 0.3048, "feet" to 0.3048,
        "in" to 0.0254, "inch" to 0.0254, "inches" to 0.0254,
    )

    private val massToGrams = mapOf(
        "mg" to 0.001,
        "g" to 1.0, "gram" to 1.0, "grams" to 1.0,
        "kg" to 1000.0, "kgs" to 1000.0, "kilogram" to 1000.0, "kilograms" to 1000.0,
        "ton" to 1_000_000.0, "tons" to 1_000_000.0, "tonne" to 1_000_000.0, "tonnes" to 1_000_000.0,
        "lb" to 453.59237, "lbs" to 453.59237, "pound" to 453.59237, "pounds" to 453.59237,
        "oz" to 28.349523125, "ounce" to 28.349523125, "ounces" to 28.349523125,
        "st" to 6350.29318, "stone" to 6350.29318, "stones" to 6350.29318,
    )

    private val dataToBytes = mapOf(
        "b" to 1.0, "byte" to 1.0, "bytes" to 1.0,
        "kb" to 1024.0,
        "mb" to 1024.0 * 1024.0,
        "gb" to 1024.0 * 1024.0 * 1024.0,
        "tb" to 1024.0 * 1024.0 * 1024.0 * 1024.0,
        "pb" to 1024.0 * 1024.0 * 1024.0 * 1024.0 * 1024.0,
    )

    private val dataRateToMbps = mapOf(
        "kbps" to 0.001,
        "mbps" to 1.0,
        "gbps" to 1000.0,
        "kb/s" to 0.008,
        "mb/s" to 8.0,
        "gb/s" to 8000.0,
    )

    private val timeToSeconds = mapOf(
        "ms" to 0.001, "millisecond" to 0.001, "milliseconds" to 0.001,
        "s" to 1.0, "sec" to 1.0, "secs" to 1.0, "second" to 1.0, "seconds" to 1.0,
        "min" to 60.0, "mins" to 60.0, "minute" to 60.0, "minutes" to 60.0,
        "h" to 3600.0, "hr" to 3600.0, "hrs" to 3600.0, "hour" to 3600.0, "hours" to 3600.0,
        "d" to 86400.0, "day" to 86400.0, "days" to 86400.0,
        "wk" to 604800.0, "week" to 604800.0, "weeks" to 604800.0,
        "yr" to 31536000.0, "year" to 31536000.0, "years" to 31536000.0,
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
        "ml" to 0.001, "cl" to 0.01,
        "gal" to 3.78541, "gallon" to 3.78541, "gallons" to 3.78541,
        "qt" to 0.946353, "quart" to 0.946353, "quarts" to 0.946353,
        "pt" to 0.473176, "pint" to 0.473176, "pints" to 0.473176,
        "oz" to 0.0295735, "floz" to 0.0295735,
        "cup" to 0.236588, "cups" to 0.236588,
        "tbsp" to 0.0147868, "tsp" to 0.00492892,
    )

    private val tempAliases = mapOf(
        "c" to "c", "celsius" to "c",
        "f" to "f", "fahrenheit" to "f",
        "k" to "k", "kelvin" to "k",
    )

    private val monthAliases = mapOf(
        "jan" to Month.JANUARY, "january" to Month.JANUARY,
        "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
        "mar" to Month.MARCH, "march" to Month.MARCH,
        "apr" to Month.APRIL, "april" to Month.APRIL,
        "may" to Month.MAY,
        "jun" to Month.JUNE, "june" to Month.JUNE,
        "jul" to Month.JULY, "july" to Month.JULY,
        "aug" to Month.AUGUST, "august" to Month.AUGUST,
        "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
        "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
        "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
        "dec" to Month.DECEMBER, "december" to Month.DECEMBER,
    )

    private val weekdayAliases = mapOf(
        "mon" to DayOfWeek.MONDAY, "monday" to DayOfWeek.MONDAY,
        "tue" to DayOfWeek.TUESDAY, "tues" to DayOfWeek.TUESDAY, "tuesday" to DayOfWeek.TUESDAY,
        "wed" to DayOfWeek.WEDNESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
        "thu" to DayOfWeek.THURSDAY, "thur" to DayOfWeek.THURSDAY, "thurs" to DayOfWeek.THURSDAY, "thursday" to DayOfWeek.THURSDAY,
        "fri" to DayOfWeek.FRIDAY, "friday" to DayOfWeek.FRIDAY,
        "sat" to DayOfWeek.SATURDAY, "saturday" to DayOfWeek.SATURDAY,
        "sun" to DayOfWeek.SUNDAY, "sunday" to DayOfWeek.SUNDAY,
    )

    private data class CityZone(val label: String, val zoneId: String)

    private val cityZones = mapOf(
        // Americas — All 50 US states + DC + major metros/aliases
        "us" to CityZone("New York (US)", "America/New_York"),
        "usa" to CityZone("New York (US)", "America/New_York"),
        "america" to CityZone("New York (US)", "America/New_York"),
        "united states" to CityZone("New York (US)", "America/New_York"),
        "united states of america" to CityZone("New York (US)", "America/New_York"),
        "california" to CityZone("California", "America/Los_Angeles"),
        "cali" to CityZone("California", "America/Los_Angeles"),
        "ca" to CityZone("California", "America/Los_Angeles"),
        "silicon valley" to CityZone("Silicon Valley", "America/Los_Angeles"),
        "bay area" to CityZone("Bay Area", "America/Los_Angeles"),
        "san jose" to CityZone("San Jose", "America/Los_Angeles"),
        "san diego" to CityZone("San Diego", "America/Los_Angeles"),
        "sacramento" to CityZone("Sacramento", "America/Los_Angeles"),
        "sf" to CityZone("San Francisco", "America/Los_Angeles"),
        "san francisco" to CityZone("San Francisco", "America/Los_Angeles"),
        "la" to CityZone("Los Angeles", "America/Los_Angeles"),
        "los angeles" to CityZone("Los Angeles", "America/Los_Angeles"),
        "seattle" to CityZone("Seattle", "America/Los_Angeles"),
        "washington" to CityZone("Washington", "America/Los_Angeles"),
        "washington state" to CityZone("Washington", "America/Los_Angeles"),
        "washington dc" to CityZone("Washington DC", "America/New_York"),
        "dc" to CityZone("Washington DC", "America/New_York"),
        "oregon" to CityZone("Oregon", "America/Los_Angeles"),
        "portland" to CityZone("Portland", "America/Los_Angeles"),
        "nevada" to CityZone("Nevada", "America/Los_Angeles"),
        "las vegas" to CityZone("Las Vegas", "America/Los_Angeles"),
        "vegas" to CityZone("Las Vegas", "America/Los_Angeles"),
        "arizona" to CityZone("Arizona", "America/Phoenix"),
        "az" to CityZone("Arizona", "America/Phoenix"),
        "phoenix" to CityZone("Phoenix", "America/Phoenix"),
        "new york" to CityZone("New York", "America/New_York"),
        "new york state" to CityZone("New York", "America/New_York"),
        "ny" to CityZone("New York", "America/New_York"),
        "nyc" to CityZone("New York", "America/New_York"),
        "new jersey" to CityZone("New Jersey", "America/New_York"),
        "nj" to CityZone("New Jersey", "America/New_York"),
        "boston" to CityZone("Boston", "America/New_York"),
        "massachusetts" to CityZone("Massachusetts", "America/New_York"),
        "ma" to CityZone("Massachusetts", "America/New_York"),
        "connecticut" to CityZone("Connecticut", "America/New_York"),
        "pennsylvania" to CityZone("Pennsylvania", "America/New_York"),
        "philadelphia" to CityZone("Philadelphia", "America/New_York"),
        "philly" to CityZone("Philadelphia", "America/New_York"),
        "maryland" to CityZone("Maryland", "America/New_York"),
        "baltimore" to CityZone("Baltimore", "America/New_York"),
        "virginia" to CityZone("Virginia", "America/New_York"),
        "va" to CityZone("Virginia", "America/New_York"),
        "west virginia" to CityZone("West Virginia", "America/New_York"),
        "delaware" to CityZone("Delaware", "America/New_York"),
        "rhode island" to CityZone("Rhode Island", "America/New_York"),
        "maine" to CityZone("Maine", "America/New_York"),
        "vermont" to CityZone("Vermont", "America/New_York"),
        "new hampshire" to CityZone("New Hampshire", "America/New_York"),
        "north carolina" to CityZone("North Carolina", "America/New_York"),
        "nc" to CityZone("North Carolina", "America/New_York"),
        "charlotte" to CityZone("Charlotte", "America/New_York"),
        "south carolina" to CityZone("South Carolina", "America/New_York"),
        "georgia" to CityZone("Georgia", "America/New_York"),
        "atlanta" to CityZone("Atlanta", "America/New_York"),
        "florida" to CityZone("Florida", "America/New_York"),
        "fl" to CityZone("Florida", "America/New_York"),
        "miami" to CityZone("Miami", "America/New_York"),
        "orlando" to CityZone("Orlando", "America/New_York"),
        "tampa" to CityZone("Tampa", "America/New_York"),
        "ohio" to CityZone("Ohio", "America/New_York"),
        "michigan" to CityZone("Michigan", "America/Detroit"),
        "detroit" to CityZone("Detroit", "America/Detroit"),
        "indiana" to CityZone("Indiana", "America/Indiana/Indianapolis"),
        "kentucky" to CityZone("Kentucky", "America/Kentucky/Louisville"),
        "tennessee" to CityZone("Tennessee", "America/Chicago"),
        "nashville" to CityZone("Nashville", "America/Chicago"),
        "texas" to CityZone("Texas", "America/Chicago"),
        "tx" to CityZone("Texas", "America/Chicago"),
        "houston" to CityZone("Houston", "America/Chicago"),
        "dallas" to CityZone("Dallas", "America/Chicago"),
        "austin" to CityZone("Austin", "America/Chicago"),
        "illinois" to CityZone("Illinois", "America/Chicago"),
        "chicago" to CityZone("Chicago", "America/Chicago"),
        "minnesota" to CityZone("Minnesota", "America/Chicago"),
        "minneapolis" to CityZone("Minneapolis", "America/Chicago"),
        "wisconsin" to CityZone("Wisconsin", "America/Chicago"),
        "missouri" to CityZone("Missouri", "America/Chicago"),
        "iowa" to CityZone("Iowa", "America/Chicago"),
        "kansas" to CityZone("Kansas", "America/Chicago"),
        "nebraska" to CityZone("Nebraska", "America/Chicago"),
        "oklahoma" to CityZone("Oklahoma", "America/Chicago"),
        "arkansas" to CityZone("Arkansas", "America/Chicago"),
        "louisiana" to CityZone("Louisiana", "America/Chicago"),
        "new orleans" to CityZone("New Orleans", "America/Chicago"),
        "alabama" to CityZone("Alabama", "America/Chicago"),
        "mississippi" to CityZone("Mississippi", "America/Chicago"),
        "north dakota" to CityZone("North Dakota", "America/Chicago"),
        "south dakota" to CityZone("South Dakota", "America/Chicago"),
        "colorado" to CityZone("Colorado", "America/Denver"),
        "denver" to CityZone("Denver", "America/Denver"),
        "utah" to CityZone("Utah", "America/Denver"),
        "salt lake city" to CityZone("Salt Lake City", "America/Denver"),
        "new mexico" to CityZone("New Mexico", "America/Denver"),
        "idaho" to CityZone("Idaho", "America/Boise"),
        "montana" to CityZone("Montana", "America/Denver"),
        "wyoming" to CityZone("Wyoming", "America/Denver"),
        "alaska" to CityZone("Alaska", "America/Anchorage"),
        "anchorage" to CityZone("Anchorage", "America/Anchorage"),
        "hawaii" to CityZone("Hawaii", "Pacific/Honolulu"),
        "honolulu" to CityZone("Honolulu", "Pacific/Honolulu"),
        // Canada, Mexico & Latin America
        "canada" to CityZone("Toronto (Canada)", "America/Toronto"),
        "toronto" to CityZone("Toronto", "America/Toronto"),
        "montreal" to CityZone("Montreal", "America/Toronto"),
        "ottawa" to CityZone("Ottawa", "America/Toronto"),
        "calgary" to CityZone("Calgary", "America/Edmonton"),
        "vancouver" to CityZone("Vancouver", "America/Vancouver"),
        "mexico" to CityZone("Mexico City", "America/Mexico_City"),
        "mexico city" to CityZone("Mexico City", "America/Mexico_City"),
        "cancun" to CityZone("Cancun", "America/Cancun"),
        "brazil" to CityZone("São Paulo (Brazil)", "America/Sao_Paulo"),
        "sao paulo" to CityZone("São Paulo", "America/Sao_Paulo"),
        "rio" to CityZone("Rio de Janeiro", "America/Sao_Paulo"),
        "argentina" to CityZone("Buenos Aires (Argentina)", "America/Argentina/Buenos_Aires"),
        "buenos aires" to CityZone("Buenos Aires", "America/Argentina/Buenos_Aires"),
        "colombia" to CityZone("Bogotá (Colombia)", "America/Bogota"),
        "bogota" to CityZone("Bogotá", "America/Bogota"),
        "chile" to CityZone("Santiago (Chile)", "America/Santiago"),
        "santiago" to CityZone("Santiago", "America/Santiago"),
        "peru" to CityZone("Lima (Peru)", "America/Lima"),
        "lima" to CityZone("Lima", "America/Lima"),
        "venezuela" to CityZone("Caracas (Venezuela)", "America/Caracas"),
        "ecuador" to CityZone("Guayaquil (Ecuador)", "America/Guayaquil"),
        "bolivia" to CityZone("La Paz (Bolivia)", "America/La_Paz"),
        "uruguay" to CityZone("Montevideo (Uruguay)", "America/Montevideo"),
        "paraguay" to CityZone("Asunción (Paraguay)", "America/Asuncion"),
        "cuba" to CityZone("Havana (Cuba)", "America/Havana"),
        "jamaica" to CityZone("Kingston (Jamaica)", "America/Jamaica"),
        "puerto rico" to CityZone("Puerto Rico", "America/Puerto_Rico"),
        "costa rica" to CityZone("Costa Rica", "America/Costa_Rica"),
        "panama" to CityZone("Panama", "America/Panama"),
        "guatemala" to CityZone("Guatemala", "America/Guatemala"),
        "dominican republic" to CityZone("Dominican Republic", "America/Santo_Domingo"),
        "bahamas" to CityZone("Nassau (Bahamas)", "America/Nassau"),
        // Europe
        "europe" to CityZone("Berlin (Europe)", "Europe/Berlin"),
        "uk" to CityZone("London (UK)", "Europe/London"),
        "united kingdom" to CityZone("London (UK)", "Europe/London"),
        "britain" to CityZone("London (UK)", "Europe/London"),
        "great britain" to CityZone("London (UK)", "Europe/London"),
        "england" to CityZone("London (England)", "Europe/London"),
        "scotland" to CityZone("Edinburgh (Scotland)", "Europe/London"),
        "wales" to CityZone("Cardiff (Wales)", "Europe/London"),
        "northern ireland" to CityZone("Belfast (UK)", "Europe/London"),
        "london" to CityZone("London", "Europe/London"),
        "ireland" to CityZone("Dublin (Ireland)", "Europe/Dublin"),
        "dublin" to CityZone("Dublin", "Europe/Dublin"),
        "france" to CityZone("Paris (France)", "Europe/Paris"),
        "paris" to CityZone("Paris", "Europe/Paris"),
        "germany" to CityZone("Berlin (Germany)", "Europe/Berlin"),
        "berlin" to CityZone("Berlin", "Europe/Berlin"),
        "italy" to CityZone("Rome (Italy)", "Europe/Rome"),
        "rome" to CityZone("Rome", "Europe/Rome"),
        "milan" to CityZone("Milan", "Europe/Rome"),
        "spain" to CityZone("Madrid (Spain)", "Europe/Madrid"),
        "madrid" to CityZone("Madrid", "Europe/Madrid"),
        "barcelona" to CityZone("Barcelona", "Europe/Madrid"),
        "portugal" to CityZone("Lisbon (Portugal)", "Europe/Lisbon"),
        "lisbon" to CityZone("Lisbon", "Europe/Lisbon"),
        "netherlands" to CityZone("Amsterdam (Netherlands)", "Europe/Amsterdam"),
        "holland" to CityZone("Amsterdam (Netherlands)", "Europe/Amsterdam"),
        "amsterdam" to CityZone("Amsterdam", "Europe/Amsterdam"),
        "belgium" to CityZone("Brussels (Belgium)", "Europe/Brussels"),
        "switzerland" to CityZone("Zurich (Switzerland)", "Europe/Zurich"),
        "zurich" to CityZone("Zurich", "Europe/Zurich"),
        "austria" to CityZone("Vienna (Austria)", "Europe/Vienna"),
        "vienna" to CityZone("Vienna", "Europe/Vienna"),
        "sweden" to CityZone("Stockholm (Sweden)", "Europe/Stockholm"),
        "stockholm" to CityZone("Stockholm", "Europe/Stockholm"),
        "norway" to CityZone("Oslo (Norway)", "Europe/Oslo"),
        "oslo" to CityZone("Oslo", "Europe/Oslo"),
        "denmark" to CityZone("Copenhagen (Denmark)", "Europe/Copenhagen"),
        "copenhagen" to CityZone("Copenhagen", "Europe/Copenhagen"),
        "finland" to CityZone("Helsinki (Finland)", "Europe/Helsinki"),
        "helsinki" to CityZone("Helsinki", "Europe/Helsinki"),
        "iceland" to CityZone("Reykjavik (Iceland)", "Atlantic/Reykjavik"),
        "poland" to CityZone("Warsaw (Poland)", "Europe/Warsaw"),
        "warsaw" to CityZone("Warsaw", "Europe/Warsaw"),
        "czech" to CityZone("Prague (Czechia)", "Europe/Prague"),
        "czechia" to CityZone("Prague (Czechia)", "Europe/Prague"),
        "czech republic" to CityZone("Prague (Czechia)", "Europe/Prague"),
        "prague" to CityZone("Prague", "Europe/Prague"),
        "hungary" to CityZone("Budapest (Hungary)", "Europe/Budapest"),
        "romania" to CityZone("Bucharest (Romania)", "Europe/Bucharest"),
        "bulgaria" to CityZone("Sofia (Bulgaria)", "Europe/Sofia"),
        "greece" to CityZone("Athens (Greece)", "Europe/Athens"),
        "athens" to CityZone("Athens", "Europe/Athens"),
        "croatia" to CityZone("Zagreb (Croatia)", "Europe/Zagreb"),
        "serbia" to CityZone("Belgrade (Serbia)", "Europe/Belgrade"),
        "slovakia" to CityZone("Bratislava (Slovakia)", "Europe/Bratislava"),
        "slovenia" to CityZone("Ljubljana (Slovenia)", "Europe/Ljubljana"),
        "ukraine" to CityZone("Kyiv (Ukraine)", "Europe/Kyiv"),
        "kyiv" to CityZone("Kyiv", "Europe/Kyiv"),
        "russia" to CityZone("Moscow (Russia)", "Europe/Moscow"),
        "moscow" to CityZone("Moscow", "Europe/Moscow"),
        "belarus" to CityZone("Minsk (Belarus)", "Europe/Minsk"),
        "estonia" to CityZone("Tallinn (Estonia)", "Europe/Tallinn"),
        "latvia" to CityZone("Riga (Latvia)", "Europe/Riga"),
        "lithuania" to CityZone("Vilnius (Lithuania)", "Europe/Vilnius"),
        "luxembourg" to CityZone("Luxembourg", "Europe/Luxembourg"),
        "malta" to CityZone("Malta", "Europe/Malta"),
        "cyprus" to CityZone("Nicosia (Cyprus)", "Asia/Nicosia"),
        "turkey" to CityZone("Istanbul (Turkey)", "Europe/Istanbul"),
        "turkiye" to CityZone("Istanbul (Türkiye)", "Europe/Istanbul"),
        "istanbul" to CityZone("Istanbul", "Europe/Istanbul"),
        // Middle East
        "dubai" to CityZone("Dubai", "Asia/Dubai"),
        "uae" to CityZone("Dubai (UAE)", "Asia/Dubai"),
        "united arab emirates" to CityZone("Dubai (UAE)", "Asia/Dubai"),
        "abu dhabi" to CityZone("Abu Dhabi", "Asia/Dubai"),
        "saudi" to CityZone("Riyadh (Saudi Arabia)", "Asia/Riyadh"),
        "saudi arabia" to CityZone("Riyadh (Saudi Arabia)", "Asia/Riyadh"),
        "riyadh" to CityZone("Riyadh", "Asia/Riyadh"),
        "jeddah" to CityZone("Jeddah", "Asia/Riyadh"),
        "mecca" to CityZone("Mecca", "Asia/Riyadh"),
        "qatar" to CityZone("Doha (Qatar)", "Asia/Qatar"),
        "doha" to CityZone("Doha", "Asia/Qatar"),
        "kuwait" to CityZone("Kuwait", "Asia/Kuwait"),
        "kuwait city" to CityZone("Kuwait City", "Asia/Kuwait"),
        "bahrain" to CityZone("Manama (Bahrain)", "Asia/Bahrain"),
        "manama" to CityZone("Manama", "Asia/Bahrain"),
        "oman" to CityZone("Muscat (Oman)", "Asia/Muscat"),
        "muscat" to CityZone("Muscat", "Asia/Muscat"),
        "israel" to CityZone("Tel Aviv (Israel)", "Asia/Jerusalem"),
        "tel aviv" to CityZone("Tel Aviv", "Asia/Jerusalem"),
        "jerusalem" to CityZone("Jerusalem", "Asia/Jerusalem"),
        "jordan" to CityZone("Amman (Jordan)", "Asia/Amman"),
        "lebanon" to CityZone("Beirut (Lebanon)", "Asia/Beirut"),
        "iraq" to CityZone("Baghdad (Iraq)", "Asia/Baghdad"),
        "iran" to CityZone("Tehran (Iran)", "Asia/Tehran"),
        "yemen" to CityZone("Aden (Yemen)", "Asia/Aden"),
        "syria" to CityZone("Damascus (Syria)", "Asia/Damascus"),
        // India, South Asia & Asia-Pacific
        "india" to CityZone("India", "Asia/Kolkata"),
        "hyderabad" to CityZone("Hyderabad", "Asia/Kolkata"),
        "hyd" to CityZone("Hyderabad", "Asia/Kolkata"),
        "mumbai" to CityZone("Mumbai", "Asia/Kolkata"),
        "delhi" to CityZone("Delhi", "Asia/Kolkata"),
        "new delhi" to CityZone("New Delhi", "Asia/Kolkata"),
        "bengaluru" to CityZone("Bengaluru", "Asia/Kolkata"),
        "bangalore" to CityZone("Bengaluru", "Asia/Kolkata"),
        "chennai" to CityZone("Chennai", "Asia/Kolkata"),
        "kolkata" to CityZone("Kolkata", "Asia/Kolkata"),
        "pune" to CityZone("Pune", "Asia/Kolkata"),
        "ahmedabad" to CityZone("Ahmedabad", "Asia/Kolkata"),
        "jaipur" to CityZone("Jaipur", "Asia/Kolkata"),
        "kochi" to CityZone("Kochi", "Asia/Kolkata"),
        "vizag" to CityZone("Visakhapatnam", "Asia/Kolkata"),
        "visakhapatnam" to CityZone("Visakhapatnam", "Asia/Kolkata"),
        "pakistan" to CityZone("Karachi (Pakistan)", "Asia/Karachi"),
        "karachi" to CityZone("Karachi", "Asia/Karachi"),
        "lahore" to CityZone("Lahore", "Asia/Karachi"),
        "islamabad" to CityZone("Islamabad", "Asia/Karachi"),
        "bangladesh" to CityZone("Dhaka (Bangladesh)", "Asia/Dhaka"),
        "dhaka" to CityZone("Dhaka", "Asia/Dhaka"),
        "sri lanka" to CityZone("Colombo (Sri Lanka)", "Asia/Colombo"),
        "colombo" to CityZone("Colombo", "Asia/Colombo"),
        "nepal" to CityZone("Kathmandu (Nepal)", "Asia/Kathmandu"),
        "kathmandu" to CityZone("Kathmandu", "Asia/Kathmandu"),
        "bhutan" to CityZone("Thimphu (Bhutan)", "Asia/Thimphu"),
        "maldives" to CityZone("Malé (Maldives)", "Indian/Maldives"),
        "afghanistan" to CityZone("Kabul (Afghanistan)", "Asia/Kabul"),
        "china" to CityZone("Shanghai (China)", "Asia/Shanghai"),
        "beijing" to CityZone("Beijing", "Asia/Shanghai"),
        "shanghai" to CityZone("Shanghai", "Asia/Shanghai"),
        "hong kong" to CityZone("Hong Kong", "Asia/Hong_Kong"),
        "hk" to CityZone("Hong Kong", "Asia/Hong_Kong"),
        "macau" to CityZone("Macau", "Asia/Macau"),
        "taiwan" to CityZone("Taipei (Taiwan)", "Asia/Taipei"),
        "taipei" to CityZone("Taipei", "Asia/Taipei"),
        "japan" to CityZone("Tokyo (Japan)", "Asia/Tokyo"),
        "tokyo" to CityZone("Tokyo", "Asia/Tokyo"),
        "osaka" to CityZone("Osaka", "Asia/Tokyo"),
        "korea" to CityZone("Seoul (Korea)", "Asia/Seoul"),
        "south korea" to CityZone("Seoul (South Korea)", "Asia/Seoul"),
        "north korea" to CityZone("Pyongyang (North Korea)", "Asia/Pyongyang"),
        "seoul" to CityZone("Seoul", "Asia/Seoul"),
        "busan" to CityZone("Busan", "Asia/Seoul"),
        "singapore" to CityZone("Singapore", "Asia/Singapore"),
        "sg" to CityZone("Singapore", "Asia/Singapore"),
        "malaysia" to CityZone("Kuala Lumpur (Malaysia)", "Asia/Kuala_Lumpur"),
        "kuala lumpur" to CityZone("Kuala Lumpur", "Asia/Kuala_Lumpur"),
        "kl" to CityZone("Kuala Lumpur", "Asia/Kuala_Lumpur"),
        "indonesia" to CityZone("Jakarta (Indonesia)", "Asia/Jakarta"),
        "jakarta" to CityZone("Jakarta", "Asia/Jakarta"),
        "bali" to CityZone("Bali", "Asia/Makassar"),
        "thailand" to CityZone("Bangkok (Thailand)", "Asia/Bangkok"),
        "bangkok" to CityZone("Bangkok", "Asia/Bangkok"),
        "vietnam" to CityZone("Ho Chi Minh (Vietnam)", "Asia/Ho_Chi_Minh"),
        "ho chi minh" to CityZone("Ho Chi Minh", "Asia/Ho_Chi_Minh"),
        "hanoi" to CityZone("Hanoi", "Asia/Ho_Chi_Minh"),
        "philippines" to CityZone("Manila (Philippines)", "Asia/Manila"),
        "manila" to CityZone("Manila", "Asia/Manila"),
        "myanmar" to CityZone("Yangon (Myanmar)", "Asia/Yangon"),
        "cambodia" to CityZone("Phnom Penh (Cambodia)", "Asia/Phnom_Penh"),
        "laos" to CityZone("Vientiane (Laos)", "Asia/Vientiane"),
        "brunei" to CityZone("Brunei", "Asia/Brunei"),
        "mongolia" to CityZone("Ulaanbaatar (Mongolia)", "Asia/Ulaanbaatar"),
        "kazakhstan" to CityZone("Almaty (Kazakhstan)", "Asia/Almaty"),
        "uzbekistan" to CityZone("Tashkent (Uzbekistan)", "Asia/Tashkent"),
        "australia" to CityZone("Sydney (Australia)", "Australia/Sydney"),
        "sydney" to CityZone("Sydney", "Australia/Sydney"),
        "melbourne" to CityZone("Melbourne", "Australia/Melbourne"),
        "brisbane" to CityZone("Brisbane", "Australia/Brisbane"),
        "perth" to CityZone("Perth", "Australia/Perth"),
        "adelaide" to CityZone("Adelaide", "Australia/Adelaide"),
        "new zealand" to CityZone("Auckland (New Zealand)", "Pacific/Auckland"),
        "nz" to CityZone("Auckland (New Zealand)", "Pacific/Auckland"),
        "auckland" to CityZone("Auckland", "Pacific/Auckland"),
        "wellington" to CityZone("Wellington", "Pacific/Auckland"),
        "fiji" to CityZone("Fiji", "Pacific/Fiji"),
        "papua new guinea" to CityZone("Port Moresby (PNG)", "Pacific/Port_Moresby"),
        "guam" to CityZone("Guam", "Pacific/Guam"),
        "samoa" to CityZone("Samoa", "Pacific/Apia"),
        // Africa
        "egypt" to CityZone("Cairo (Egypt)", "Africa/Cairo"),
        "cairo" to CityZone("Cairo", "Africa/Cairo"),
        "south africa" to CityZone("Johannesburg (South Africa)", "Africa/Johannesburg"),
        "johannesburg" to CityZone("Johannesburg", "Africa/Johannesburg"),
        "cape town" to CityZone("Cape Town", "Africa/Johannesburg"),
        "nigeria" to CityZone("Lagos (Nigeria)", "Africa/Lagos"),
        "lagos" to CityZone("Lagos", "Africa/Lagos"),
        "kenya" to CityZone("Nairobi (Kenya)", "Africa/Nairobi"),
        "nairobi" to CityZone("Nairobi", "Africa/Nairobi"),
        "morocco" to CityZone("Casablanca (Morocco)", "Africa/Casablanca"),
        "casablanca" to CityZone("Casablanca", "Africa/Casablanca"),
        "algeria" to CityZone("Algiers (Algeria)", "Africa/Algiers"),
        "tunisia" to CityZone("Tunis (Tunisia)", "Africa/Tunis"),
        "ghana" to CityZone("Accra (Ghana)", "Africa/Accra"),
        "ethiopia" to CityZone("Addis Ababa (Ethiopia)", "Africa/Addis_Ababa"),
        "tanzania" to CityZone("Dar es Salaam (Tanzania)", "Africa/Dar_es_Salaam"),
        "uganda" to CityZone("Kampala (Uganda)", "Africa/Kampala"),
        "zimbabwe" to CityZone("Harare (Zimbabwe)", "Africa/Harare"),
        "cameroon" to CityZone("Douala (Cameroon)", "Africa/Douala"),
        "senegal" to CityZone("Dakar (Senegal)", "Africa/Dakar"),
        "angola" to CityZone("Luanda (Angola)", "Africa/Luanda"),
        "mauritius" to CityZone("Mauritius", "Indian/Mauritius"),
        // Time zone abbreviations & region names
        "pt" to CityZone("PT", "America/Los_Angeles"),
        "pst" to CityZone("PST", "America/Los_Angeles"),
        "pdt" to CityZone("PDT", "America/Los_Angeles"),
        "pacific" to CityZone("Pacific Time", "America/Los_Angeles"),
        "pacific time" to CityZone("Pacific Time", "America/Los_Angeles"),
        "et" to CityZone("ET", "America/New_York"),
        "est" to CityZone("EST", "America/New_York"),
        "edt" to CityZone("EDT", "America/New_York"),
        "eastern" to CityZone("Eastern Time", "America/New_York"),
        "eastern time" to CityZone("Eastern Time", "America/New_York"),
        "ct" to CityZone("CT", "America/Chicago"),
        "cst" to CityZone("CST", "America/Chicago"),
        "cdt" to CityZone("CDT", "America/Chicago"),
        "central" to CityZone("Central Time", "America/Chicago"),
        "central time" to CityZone("Central Time", "America/Chicago"),
        "mt" to CityZone("MT", "America/Denver"),
        "mst" to CityZone("MST", "America/Denver"),
        "mdt" to CityZone("MDT", "America/Denver"),
        "mountain" to CityZone("Mountain Time", "America/Denver"),
        "mountain time" to CityZone("Mountain Time", "America/Denver"),
        "gmt" to CityZone("GMT", "GMT"),
        "utc" to CityZone("UTC", "UTC"),
        "bst" to CityZone("BST", "Europe/London"),
        "cet" to CityZone("CET", "Europe/Berlin"),
        "cest" to CityZone("CEST", "Europe/Berlin"),
        "eet" to CityZone("EET", "Europe/Athens"),
        "ist" to CityZone("IST", "Asia/Kolkata"),
        "gst" to CityZone("GST", "Asia/Dubai"),
        "sgt" to CityZone("SGT", "Asia/Singapore"),
        "hkt" to CityZone("HKT", "Asia/Hong_Kong"),
        "jst" to CityZone("JST", "Asia/Tokyo"),
        "kst" to CityZone("KST", "Asia/Seoul"),
        "aest" to CityZone("AEST", "Australia/Sydney"),
        "aedt" to CityZone("AEDT", "Australia/Sydney"),
        "nzst" to CityZone("NZST", "Pacific/Auckland"),
        "nzdt" to CityZone("NZDT", "Pacific/Auckland"),
        "pkt" to CityZone("PKT", "Asia/Karachi"),
        "pht" to CityZone("PHT", "Asia/Manila"),
        "wib" to CityZone("WIB", "Asia/Jakarta"),
        "brt" to CityZone("BRT", "America/Sao_Paulo"),
        "art" to CityZone("ART", "America/Argentina/Buenos_Aires"),
        "sast" to CityZone("SAST", "Africa/Johannesburg"),
        "eat" to CityZone("EAT", "Africa/Nairobi"),
        "wat" to CityZone("WAT", "Africa/Lagos"),
        "msk" to CityZone("MSK", "Europe/Moscow"),
        "trt" to CityZone("TRT", "Europe/Istanbul"),
    )

    private val dynamicIanaZones: Map<String, CityZone> by lazy {
        val map = HashMap<String, CityZone>(512)
        for (id in ZoneId.getAvailableZoneIds()) {
            if (!id.contains('/')) continue
            if (id.startsWith("Etc/") || id.startsWith("SystemV/") || id.startsWith("US/") || id.startsWith("Canada/")) continue
            val leaf = id.substringAfterLast('/').replace('_', ' ')
            val key = leaf.lowercase(Locale.US)
            if (key.length >= 3 && key !in map && key !in cityZones) {
                map[key] = CityZone(leaf, id)
            }
        }
        map
    }

    private val directTzCodes = setOf(
        "utc", "gmt", "pt", "et", "ct", "mt", "est", "edt", "pst", "pdt",
        "cst", "cdt", "mst", "mdt", "bst", "cet", "cest", "eet",
        "ist", "gst", "sgt", "hkt", "jst", "kst", "aest", "aedt",
        "nzst", "nzdt", "pkt", "pht", "wib", "brt", "art", "sast", "eat", "wat", "msk", "trt",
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
        Triple("SGP", "Singapore", "Asia/Singapore"),
    )

    private val secureRng = SecureRandom()

    fun isLocalIpQuery(rawQuery: String): Boolean =
        rawQuery.trim().lowercase(Locale.US) in localIpKeywords

    fun isQuickToolQuery(rawQuery: String): Boolean {
        val q = rawQuery.trim()
        if (q.length < 2) return false
        val lower = q.lowercase(Locale.US)
        return lower in coinKeywords ||
            lower in bareDiceKeywords ||
            lower in localIpKeywords ||
            diceNotationPattern.matches(q) ||
            randomRangePattern.matches(q) ||
            passwordPattern.matches(q)
    }

    fun evaluate(
        rawQuery: String,
        tipSplitDivisor: Int = 2,
        currencySwapped: Boolean = false,
        rates: Map<String, Double> = defaultUsdRates,
        ratesLive: Boolean = false,
        torchEnabled: Boolean = false,
        now: Instant = Instant.now(),
        localZone: ZoneId = ZoneId.systemDefault(),
        localIp: String? = null,
        randomSeed: Long? = null,
    ): SmartAnswer? {
        val query = rawQuery.trim()
        if (query.length < 2) return null

        parseHexColor(query)?.let { return it }
        parseQuickNote(query)?.let { return it }
        parseHardwareAction(query, torchEnabled)?.let { return it }
        parseTimerOrAlarm(query)?.let { return it }
        parseQuickTool(query, localIp, randomSeed)?.let { return it }
        parseCalendar(query, now, localZone)?.let { return it }
        parseWorldClockBoard(query, now, localZone)?.let { return it }
        parseTip(query, tipSplitDivisor)?.let { return it }
        parseWorldTime(query, now, localZone)?.let { return it }
        parseCurrencyFlexible(query, currencySwapped, rates, ratesLive)?.let { return it }
        parseHeightConversion(query)?.let { return it }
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
            heroValue = "$$tipText",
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
                subtitle = "Saved locally",
                copyValue = "",
            )
        }
        val match = quickNotePattern.matchEntire(query) ?: return null
        val text = match.groupValues[1].trim()
        if (text.isEmpty()) return null
        return SmartAnswer.QuickNoteAnswer(
            noteText = text,
            heroValue = text,
            subtitle = "Local note · Instant",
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
                subtitle = "Camera LED",
                copyValue = if (torchEnabled) "on" else "off",
            )
            "wifi", "wi-fi" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.WIFI,
                actionLabel = "Open Panel",
                heroValue = "Wi-Fi & Internet",
                subtitle = "Internet panel",
                copyValue = "wifi",
            )
            "bluetooth", "bt" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.BLUETOOTH,
                actionLabel = "Open",
                heroValue = "Bluetooth",
                subtitle = "Paired devices",
                copyValue = "bluetooth",
            )
            "hotspot" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.HOTSPOT,
                actionLabel = "Open",
                heroValue = "Hotspot & Tethering",
                subtitle = "Wireless sharing",
                copyValue = "hotspot",
            )
            "dnd", "do not disturb", "silent" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.DND,
                actionLabel = "Open",
                heroValue = "Do Not Disturb",
                subtitle = "Quiet mode & alerts",
                copyValue = "dnd",
            )
            "brightness", "display" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.BRIGHTNESS,
                actionLabel = "Open",
                heroValue = "Display & Brightness",
                subtitle = "Screen & refresh",
                copyValue = "brightness",
            )
            "battery" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.BATTERY,
                actionLabel = "Open",
                heroValue = "Battery",
                subtitle = "Power & charging",
                copyValue = "battery",
            )
            "sound", "volume" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.SOUND,
                actionLabel = "Open",
                heroValue = "Sound & Volume",
                subtitle = "Media & ring",
                copyValue = "sound",
            )
            "settings", "android settings", "system settings" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.SETTINGS,
                actionLabel = "Open",
                heroValue = "System Settings",
                subtitle = "Device preferences",
                copyValue = "settings",
            )
            "storage", "disk space", "free space" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.STORAGE,
                actionLabel = "Open",
                heroValue = "Storage",
                subtitle = "Device storage",
                copyValue = "storage",
            )
            "developer", "dev options", "developer options", "adb" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.DEVELOPER,
                actionLabel = "Open",
                heroValue = "Developer Options",
                subtitle = "USB & debug tools",
                copyValue = "developer",
            )
            "airplane", "airplane mode", "flight mode" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.AIRPLANE,
                actionLabel = "Open",
                heroValue = "Airplane Mode",
                subtitle = "Wireless radios",
                copyValue = "airplane",
            )
            "location", "gps" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.LOCATION,
                actionLabel = "Open",
                heroValue = "Location & GPS",
                subtitle = "Accuracy & services",
                copyValue = "location",
            )
            "nfc" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.NFC,
                actionLabel = "Open",
                heroValue = "NFC",
                subtitle = "Contactless & tap",
                copyValue = "nfc",
            )
            "manage apps", "app settings", "default apps" -> SmartAnswer.HardwareActionAnswer(
                actionType = HardwareActionType.APPS,
                actionLabel = "Open",
                heroValue = "Apps",
                subtitle = "Installed apps",
                copyValue = "apps",
            )
            else -> null
        }
    }

    private fun parseQuickTool(
        query: String,
        localIp: String?,
        randomSeed: Long?,
    ): SmartAnswer.QuickToolAnswer? {
        val lower = query.lowercase(Locale.US)
        val rng: java.util.Random = if (randomSeed != null) java.util.Random(randomSeed) else secureRng

        if (lower in coinKeywords) {
            val result = if (rng.nextBoolean()) "Heads" else "Tails"
            return SmartAnswer.QuickToolAnswer(
                toolKind = QuickToolKind.COIN,
                canRegenerate = true,
                eyebrow = "Coin · Instant",
                heroValue = result,
                subtitle = "Fair 50/50 flip",
                copyValue = result,
            )
        }

        if (lower in bareDiceKeywords) {
            val roll = rng.nextInt(6) + 1
            return SmartAnswer.QuickToolAnswer(
                toolKind = QuickToolKind.DICE,
                canRegenerate = true,
                eyebrow = "Dice · d6",
                heroValue = roll.toString(),
                subtitle = "1d6 roll",
                copyValue = roll.toString(),
            )
        }

        diceNotationPattern.matchEntire(query)?.let { m ->
            val count = (m.groupValues[1].toIntOrNull() ?: 1).coerceIn(1, 10)
            val sides = m.groupValues[2].toIntOrNull() ?: return@let
            if (sides !in 2..1000) return@let
            val rolls = IntArray(count) { rng.nextInt(sides) + 1 }
            val total = rolls.sum()
            val notation = "${count}d$sides"
            val subtitle = if (count == 1) {
                "$notation roll"
            } else {
                "$notation · [${rolls.joinToString(", ")}]"
            }
            return SmartAnswer.QuickToolAnswer(
                toolKind = QuickToolKind.DICE,
                canRegenerate = true,
                eyebrow = "Dice · $notation",
                heroValue = total.toString(),
                subtitle = subtitle,
                copyValue = total.toString(),
            )
        }

        randomRangePattern.matchEntire(query)?.let { m ->
            val first = m.groupValues[1].toIntOrNull()
            val second = m.groupValues[2].toIntOrNull()
            val (low, high) = when {
                first == null -> 1 to 100
                second == null -> {
                    if (first >= 1) 1 to first else first to 0
                }
                else -> min(first, second) to max(first, second)
            }
            val span = high.toLong() - low.toLong() + 1L
            if (span !in 1L..Int.MAX_VALUE.toLong()) return@let
            val value = low + rng.nextInt(span.toInt())
            return SmartAnswer.QuickToolAnswer(
                toolKind = QuickToolKind.RANDOM,
                canRegenerate = true,
                eyebrow = "Random · Instant",
                heroValue = value.toString(),
                subtitle = "Range $low–$high",
                copyValue = value.toString(),
            )
        }

        passwordPattern.matchEntire(query)?.let { m ->
            val requestedLen = m.groupValues[1].toIntOrNull() ?: 16
            val length = requestedLen.coerceIn(8, 64)
            val password = generatePassword(length, rng)
            return SmartAnswer.QuickToolAnswer(
                toolKind = QuickToolKind.PASSWORD,
                canRegenerate = true,
                eyebrow = "Password · Local",
                heroValue = password,
                subtitle = "$length chars · Offline",
                copyValue = password,
            )
        }

        if (lower in localIpKeywords) {
            val ip = localIp?.takeIf { it.isNotBlank() }
            return SmartAnswer.QuickToolAnswer(
                toolKind = QuickToolKind.LOCAL_IP,
                canRegenerate = true,
                eyebrow = "Network · Local",
                heroValue = ip ?: "Offline",
                subtitle = if (ip != null) "Local IPv4 address" else "No active Wi-Fi / LAN",
                copyValue = ip ?: "",
            )
        }

        return null
    }

    private fun generatePassword(length: Int, rng: java.util.Random): String {
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val digits = "23456789"
        val symbols = "!@#\$%&*+-_=?"
        val all = upper + lower + digits + symbols

        val chars = CharArray(length)
        chars[0] = upper[rng.nextInt(upper.length)]
        chars[1] = lower[rng.nextInt(lower.length)]
        chars[2] = digits[rng.nextInt(digits.length)]
        chars[3] = symbols[rng.nextInt(symbols.length)]
        for (i in 4 until length) {
            chars[i] = all[rng.nextInt(all.length)]
        }
        // Fisher-Yates shuffle
        for (i in length - 1 downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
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
                subtitle = "Presets · Clock",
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
                subtitle = "Presets · Clock",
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
                    subtitle = "Countdown · Clock",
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
                subtitle = "Next alarm · Clock",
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
        val lower = query.lowercase(Locale.US).replace(whitespacePattern, " ").trim()
        val today = ZonedDateTime.ofInstant(now, localZone).toLocalDate()
        var heroOverride: String? = null
        var copyOverride: String? = null

        val targetDate: LocalDate = when {
            lower == "calendar" || lower == "today" || lower == "date" || lower == "cal" ||
                lower == "week" || lower == "week number" || lower == "this week" -> today
            lower == "tomorrow" -> today.plusDays(1)
            lower == "yesterday" -> today.minusDays(1)
            inDaysPattern.matches(lower) -> {
                val days = inDaysPattern.matchEntire(lower)!!.groupValues[1].toLongOrNull() ?: return null
                today.plusDays(days)
            }
            daysAgoPattern.matches(lower) -> {
                val days = daysAgoPattern.matchEntire(lower)!!.groupValues[1].toLongOrNull() ?: return null
                today.minusDays(days)
            }
            inWeeksPattern.matches(lower) -> {
                val weeks = inWeeksPattern.matchEntire(lower)!!.groupValues[1].toLongOrNull() ?: return null
                today.plusWeeks(weeks)
            }
            weeksAgoPattern.matches(lower) -> {
                val weeks = weeksAgoPattern.matchEntire(lower)!!.groupValues[1].toLongOrNull() ?: return null
                today.minusWeeks(weeks)
            }
            inMonthsPattern.matches(lower) -> {
                val months = inMonthsPattern.matchEntire(lower)!!.groupValues[1].toLongOrNull() ?: return null
                today.plusMonths(months)
            }
            monthsAgoPattern.matches(lower) -> {
                val months = monthsAgoPattern.matchEntire(lower)!!.groupValues[1].toLongOrNull() ?: return null
                today.minusMonths(months)
            }
            relativeWeekdayPattern.matches(lower) -> {
                val m = relativeWeekdayPattern.matchEntire(lower)!!
                val dir = m.groupValues[1]
                val dow = weekdayAliases[m.groupValues[2]] ?: return null
                if (dir == "next") {
                    today.with(TemporalAdjusters.next(dow))
                } else {
                    today.with(TemporalAdjusters.previous(dow))
                }
            }
            daysUntilPattern.matches(lower) -> {
                val m = daysUntilPattern.matchEntire(lower)!!
                val mode = m.groupValues[1]
                val spec = m.groupValues[2].trim()
                val parsed = parseTargetDateSpec(spec, today, isSince = (mode == "since")) ?: return null
                val diff = abs(ChronoUnit.DAYS.between(today, parsed))
                val unit = if (diff == 1L) "day" else "days"
                heroOverride = "$diff $unit"
                copyOverride = diff.toString()
                parsed
            }
            else -> return null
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
            heroValue = heroOverride ?: dayTitle,
            subtitle = if (heroOverride != null) "$dayTitle · $deltaLabel" else "$deltaLabel · $monthYear",
            copyValue = copyOverride ?: dayTitle,
        )
    }

    private fun parseTargetDateSpec(spec: String, today: LocalDate, isSince: Boolean): LocalDate? {
        val clean = spec.lowercase(Locale.US).trim()
        when (clean) {
            "new year", "new years", "new year's", "new years day" -> {
                return if (isSince) LocalDate.of(today.year, Month.JANUARY, 1)
                else LocalDate.of(today.year + 1, Month.JANUARY, 1)
            }
            "christmas", "xmas" -> return resolveMonthDay(Month.DECEMBER, 25, null, today, isSince)
            "halloween" -> return resolveMonthDay(Month.OCTOBER, 31, null, today, isSince)
            "valentines", "valentine", "valentine's day", "valentines day" ->
                return resolveMonthDay(Month.FEBRUARY, 14, null, today, isSince)
        }

        isoDatePattern.matchEntire(clean)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val d = m.groupValues[3].toIntOrNull() ?: return null
            return runCatching { LocalDate.of(y, mo, d) }.getOrNull()
        }

        monthDayPattern.matchEntire(clean)?.let { m ->
            val month = monthAliases[m.groupValues[1]] ?: return null
            val day = m.groupValues[2].toIntOrNull() ?: return null
            val year = m.groupValues[3].toIntOrNull()
            return resolveMonthDay(month, day, year, today, isSince)
        }

        dayMonthPattern.matchEntire(clean)?.let { m ->
            val day = m.groupValues[1].toIntOrNull() ?: return null
            val month = monthAliases[m.groupValues[2]] ?: return null
            val year = m.groupValues[3].toIntOrNull()
            return resolveMonthDay(month, day, year, today, isSince)
        }

        return null
    }

    private fun resolveMonthDay(
        month: Month,
        day: Int,
        explicitYear: Int?,
        today: LocalDate,
        isSince: Boolean,
    ): LocalDate? {
        if (explicitYear != null) {
            return runCatching { LocalDate.of(explicitYear, month, day) }.getOrNull()
        }
        val thisYear = runCatching { LocalDate.of(today.year, month, day) }.getOrNull() ?: return null
        return when {
            isSince && thisYear.isAfter(today) -> runCatching { LocalDate.of(today.year - 1, month, day) }.getOrNull()
            !isSince && thisYear.isBefore(today) -> runCatching { LocalDate.of(today.year + 1, month, day) }.getOrNull()
            else -> thisYear
        }
    }

    private fun parseWorldClockBoard(
        query: String,
        now: Instant,
        localZone: ZoneId,
    ): SmartAnswer.WorldClockBoardAnswer? {
        val lower = query.lowercase(Locale.US)
        if (lower !in worldClockKeywords) return null
        val localZdt = ZonedDateTime.ofInstant(now, localZone)
        val fmt12 = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
        val fmt24 = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        val zoneAbbrFmt = DateTimeFormatter.ofPattern("zzz", Locale.US)
        val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.US)

        val localTimeCombined = "${localZdt.format(fmt12)} · ${localZdt.format(fmt24)}"
        val localAbbr = localZdt.format(zoneAbbrFmt)
        val localClock = SmartAnswer.CityClock(
            code = localAbbr,
            city = "Local Time",
            timeText = localTimeCombined,
            offsetText = localZdt.format(dateFmt),
            isLocal = true,
        )

        val worldClocks = defaultBoardCities
            .filter { (_, _, zoneId) -> zoneId != localZone.id }
            .take(4)
            .map { (code, city, zoneId) ->
                val zdt = ZonedDateTime.ofInstant(now, ZoneId.of(zoneId))
                val diffMin = (zdt.offset.totalSeconds - localZdt.offset.totalSeconds) / 60
                SmartAnswer.CityClock(
                    code = code,
                    city = city,
                    timeText = "${zdt.format(fmt12)} · ${zdt.format(fmt24)}",
                    offsetText = formatOffsetDiff(diffMin),
                    isLocal = false,
                )
            }

        val allClocks = listOf(localClock) + worldClocks
        val summary = allClocks.joinToString(" · ") { "${it.code} ${it.timeText}" }
        return SmartAnswer.WorldClockBoardAnswer(
            clocks = allClocks,
            heroValue = localTimeCombined,
            subtitle = "Local · $localAbbr",
            copyValue = summary,
        )
    }

    private fun parseTip(query: String, splitCount: Int): SmartAnswer.TipSplitAnswer? {
        val pctFirst = tipPattern1.matchEntire(query) ?: tipPattern2.matchEntire(query)
        if (pctFirst != null) {
            val pct = pctFirst.groupValues[1].toDoubleOrNull() ?: return null
            val amount = stripThousands(pctFirst.groupValues[2]).toDoubleOrNull() ?: return null
            return buildTipAnswer(amount, pct, splitCount)
        }
        val amtFirst = tipPattern3.matchEntire(query) ?: return null
        val amount = stripThousands(amtFirst.groupValues[1]).toDoubleOrNull() ?: return null
        val pct = amtFirst.groupValues[2].toDoubleOrNull() ?: return null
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

        if (lower in currencyKeywords) {
            return buildCurrencyAnswer(1.0, "USD", "INR", swapped, rates, ratesLive)
        }

        // Bare currency code/alias: "usd", "eur", "dollar", "inr", etc.
        resolveCurrency(lower)?.let { from ->
            if (lower !in bareCurrencyBlocklist) {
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
        val fromRate = rates[activeFrom] ?: defaultUsdRates[activeFrom] ?: 1.0
        val toRate = rates[activeTo] ?: defaultUsdRates[activeTo] ?: 1.0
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
            heroValue = "$symbol$formattedValue",
            subtitle = "${formatNumber(amount)} $activeFrom · 1 $activeFrom = $rateFormatted $activeTo",
            copyValue = formattedValue,
        )
    }

    private fun parseHeightConversion(query: String): SmartAnswer.UnitAnswer? {
        val match = heightQuotePattern.matchEntire(query) ?: heightWordsPattern.matchEntire(query) ?: return null
        val feet = match.groupValues[1].toIntOrNull() ?: return null
        val inches = match.groupValues[2].toIntOrNull() ?: return null
        if (feet !in 1..9 || inches !in 0..11) return null
        val totalInches = feet * 12.0 + inches
        val cm = totalInches * 2.54
        val meters = cm / 100.0
        val cmFmt = formatNumber(cm)
        val mFmt = formatNumber(meters)
        return SmartAnswer.UnitAnswer(
            amount = totalInches,
            fromUnit = "${feet}ft ${inches}in",
            toUnit = "cm",
            converted = cm,
            heroValue = "$cmFmt cm",
            subtitle = "${feet} ft ${inches} in · $mFmt m",
            copyValue = cmFmt,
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

        if (fromLower in dataToBytes && toLower in dataToBytes) {
            val converted = (amount * dataToBytes.getValue(fromLower)) / dataToBytes.getValue(toLower)
            val formatted = formatNumber(converted)
            val upFrom = fromLower.uppercase(Locale.US)
            val upTo = toLower.uppercase(Locale.US)
            return SmartAnswer.UnitAnswer(amount, upFrom, upTo, converted, "$formatted $upTo", "${formatNumber(amount)} $upFrom", formatted)
        }

        if (fromLower in dataRateToMbps && toLower in dataRateToMbps) {
            val converted = (amount * dataRateToMbps.getValue(fromLower)) / dataRateToMbps.getValue(toLower)
            val formatted = formatNumber(converted)
            val displayFrom = formatDataRateLabel(fromLower)
            val displayTo = formatDataRateLabel(toLower)
            return SmartAnswer.UnitAnswer(amount, displayFrom, displayTo, converted, "$formatted $displayTo", "${formatNumber(amount)} $displayFrom", formatted)
        }

        if (fromLower in timeToSeconds && toLower in timeToSeconds) {
            val converted = (amount * timeToSeconds.getValue(fromLower)) / timeToSeconds.getValue(toLower)
            val formatted = formatNumber(converted)
            return SmartAnswer.UnitAnswer(amount, fromLower, toLower, converted, "$formatted $toLower", "${formatNumber(amount)} $fromLower", formatted)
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

        val tempFrom = tempAliases[fromLower]
        val tempTo = tempAliases[toLower]
        if (tempFrom != null && tempTo != null && tempFrom != tempTo) {
            val celsius = when (tempFrom) {
                "c" -> amount
                "f" -> (amount - 32.0) * 5.0 / 9.0
                else -> amount - 273.15
            }
            val converted = when (tempTo) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                else -> celsius + 273.15
            }
            val formatted = formatNumber(converted)
            val suffix = if (tempTo == "k") "K" else "°${tempTo.uppercase(Locale.US)}"
            val srcSuffix = if (tempFrom == "k") "K" else "°${tempFrom.uppercase(Locale.US)}"
            return SmartAnswer.UnitAnswer(amount, srcSuffix, suffix, converted, "$formatted $suffix", "${formatNumber(amount)} $srcSuffix", formatted)
        }

        return null
    }

    private fun formatDataRateLabel(raw: String): String = when (raw) {
        "kbps" -> "Kbps"
        "mbps" -> "Mbps"
        "gbps" -> "Gbps"
        "kb/s" -> "KB/s"
        "mb/s" -> "MB/s"
        "gb/s" -> "GB/s"
        else -> raw
    }

    private fun parseWorldTime(
        query: String,
        now: Instant,
        localZone: ZoneId,
    ): SmartAnswer.WorldTimeAnswer? {
        val cleaned = query
            .trim()
            .trimEnd('?')
            .replace(whitespacePattern, " ")
            .trim()
        val lower = cleaned.lowercase(Locale.US)
        val cityKey = when {
            lower in directTzCodes -> lower
            else -> (
                timeQuestionPattern.matchEntire(cleaned)
                    ?: timePrefixPattern.matchEntire(cleaned)
                    ?: timeSuffixPattern.matchEntire(cleaned)
                )
                ?.groupValues?.get(1)
                ?.trim()
                ?.lowercase(Locale.US)
                ?: return null
        }

        val city = cityZones[cityKey] ?: dynamicIanaZones[cityKey] ?: return null
        val targetZone = ZoneId.of(city.zoneId)
        val targetZdt = ZonedDateTime.ofInstant(now, targetZone)
        val localZdt = ZonedDateTime.ofInstant(now, localZone)

        val fmt12 = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
        val fmt24 = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        val zoneAbbr = targetZdt.format(DateTimeFormatter.ofPattern("zzz", Locale.US))
        val offsetDiffMinutes = (targetZdt.offset.totalSeconds - localZdt.offset.totalSeconds) / 60
        val offsetText = formatOffsetDiff(offsetDiffMinutes)
        val dayDiff = ChronoUnit.DAYS.between(localZdt.toLocalDate(), targetZdt.toLocalDate())
        val dayDeltaSuffix = when {
            dayDiff > 0L -> " · +${dayDiff}d"
            dayDiff < 0L -> " · ${dayDiff}d"
            else -> ""
        }
        val time12 = targetZdt.format(fmt12)
        val time24 = targetZdt.format(fmt24)
        val hero = "$time12 · $time24"
        return SmartAnswer.WorldTimeAnswer(
            cityLabel = city.label,
            zoneId = city.zoneId,
            heroValue = hero,
            subtitle = "${city.label} · $zoneAbbr · $offsetText$dayDeltaSuffix",
            copyValue = "$time12 $zoneAbbr (${city.label})",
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
        val normalizedOps = query
            .replace('×', '*')
            .replace('÷', '/')
            .replace("**", "^")
        val withoutThousands = stripThousands(normalizedOps)
        val normalized = if ('.' in withoutThousands) {
            withoutThousands
        } else {
            withoutThousands.replace(',', '.')
        }

        val lower = normalized.lowercase(Locale.US)
        if (!lower.all { it.isDigit() || it.isLetter() || it in "+-*/^%(). " }) return null

        val parser = MathParser(lower)
        val parsed = parser.parse() ?: return null
        if (!parsed.hasOperation) return null
        val value = parsed.value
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

    private data class MathEval(val value: Double, val hasOperation: Boolean)
    private data class TermEval(val value: Double, val isPercentSuffix: Boolean)

    private class MathParser(private val input: String) {
        private var pos = 0
        private var depth = 0
        private val maxDepth = 32
        private var sawOperation = false

        fun parse(): MathEval? {
            val result = parseExpr() ?: return null
            skipWhitespace()
            return if (pos == input.length) MathEval(result, sawOperation) else null
        }

        private fun parseExpr(): Double? {
            val first = parseTermWithOptionalPct() ?: return null
            var left = if (first.isPercentSuffix) {
                sawOperation = true
                first.value / 100.0
            } else {
                first.value
            }
            while (true) {
                skipWhitespace()
                when {
                    consume('+') -> {
                        sawOperation = true
                        val right = parseTermWithOptionalPct() ?: return null
                        left = if (right.isPercentSuffix) {
                            left + left * (right.value / 100.0)
                        } else {
                            left + right.value
                        }
                    }
                    consume('-') -> {
                        sawOperation = true
                        val right = parseTermWithOptionalPct() ?: return null
                        left = if (right.isPercentSuffix) {
                            left - left * (right.value / 100.0)
                        } else {
                            left - right.value
                        }
                    }
                    else -> return left
                }
            }
        }

        private fun parseTermWithOptionalPct(): TermEval? {
            var left = parsePower() ?: return null
            var hasStandalonePct = false

            while (true) {
                skipWhitespace()
                when {
                    consume('*') -> {
                        sawOperation = true
                        val r = parsePower() ?: return null
                        val rVal = if (consumeTrailingPercent()) r / 100.0 else r
                        left *= rVal
                    }
                    consume('/') -> {
                        sawOperation = true
                        val r = parsePower() ?: return null
                        val rVal = if (consumeTrailingPercent()) r / 100.0 else r
                        if (rVal == 0.0) return null
                        left /= rVal
                    }
                    peek() == '%' -> {
                        if (isBinaryModuloAhead()) {
                            pos++ // consume '%'
                            sawOperation = true
                            val r = parsePower() ?: return null
                            if (r == 0.0) return null
                            left %= r
                        } else {
                            pos++ // consume trailing '%'
                            hasStandalonePct = true
                            break
                        }
                    }
                    isImplicitMultAhead() -> {
                        sawOperation = true
                        val r = parsePower() ?: return null
                        left *= r
                    }
                    else -> break
                }
            }
            return TermEval(left, hasStandalonePct)
        }

        private fun parsePower(): Double? {
            if (++depth > maxDepth) return null
            try {
                skipWhitespace()
                if (consume('+')) return parsePower()
                if (consume('-')) {
                    val inner = parsePower() ?: return null
                    return -inner
                }
                var base = parsePrimary() ?: return null
                skipWhitespace()
                if (consume('^')) {
                    sawOperation = true
                    val exp = parsePower() ?: return null
                    base = base.pow(exp)
                    if (base.isNaN() || base.isInfinite()) return null
                }
                return base
            } finally {
                depth--
            }
        }

        private fun parsePrimary(): Double? {
            if (++depth > maxDepth) return null
            try {
                skipWhitespace()
                if (consume('(')) {
                    val inner = parseExpr() ?: return null
                    skipWhitespace()
                    if (!consume(')')) return null
                    return inner
                }
                val ch = peek() ?: return null
                if (ch.isLetter()) {
                    val start = pos
                    while (pos < input.length && input[pos].isLetter()) pos++
                    val ident = input.substring(start, pos)
                    skipWhitespace()
                    if (consume('(')) {
                        sawOperation = true
                        val arg = parseExpr() ?: return null
                        skipWhitespace()
                        if (!consume(')')) return null
                        return evalFunction(ident, arg)
                    }
                    return when (ident) {
                        "pi" -> Math.PI
                        "e" -> Math.E
                        else -> null
                    }
                }
                val start = pos
                var dots = 0
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                    if (input[pos] == '.') dots++
                    pos++
                }
                if (pos == start || dots > 1) return null
                return input.substring(start, pos).toDoubleOrNull()
            } finally {
                depth--
            }
        }

        private fun evalFunction(name: String, arg: Double): Double? = when (name) {
            "sqrt" -> if (arg < 0.0) null else sqrt(arg)
            "cbrt" -> cbrt(arg)
            "abs" -> abs(arg)
            "ln" -> if (arg <= 0.0) null else ln(arg)
            "log" -> if (arg <= 0.0) null else log10(arg)
            "round" -> round(arg)
            "floor" -> floor(arg)
            "ceil" -> ceil(arg)
            else -> null
        }

        private fun isBinaryModuloAhead(): Boolean {
            var k = pos + 1
            while (k < input.length && input[k].isWhitespace()) k++
            if (k >= input.length) return false
            val next = input[k]
            return next.isDigit() || next == '.' || next == '(' || next.isLetter() || next == '-' || next == '+'
        }

        private fun consumeTrailingPercent(): Boolean {
            val saved = pos
            skipWhitespace()
            if (peek() == '%' && !isBinaryModuloAhead()) {
                pos++
                return true
            }
            pos = saved
            return false
        }

        private fun isImplicitMultAhead(): Boolean {
            val next = peek() ?: return false
            return next == '(' || next.isLetter()
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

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
