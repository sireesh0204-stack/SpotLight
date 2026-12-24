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
    private val timeQuestionPattern = Regex("""^what(?:'s|\s+is)?\s+(?:the\s+)?(?:current\s+|local\s+)?time(?:\s+is\s+it)?\s+(?:in|at|of|for)\s+(.+?)(?:\s+(?:right\s+)?now)?$""", RegexOption.IGNORE_CASE)
    private val timePrefixPattern = Regex("""^(?:current\s+|local\s+)?(?:time|clock)\s+(?:(?:in|at|of|for)\s+)?(.+?)(?:\s+(?:right\s+)?now)?$""", RegexOption.IGNORE_CASE)
    private val timeSuffixPattern = Regex("""^(.+?)\s+(?:current\s+|local\s+)?(?:time|clock)(?:\s+(?:right\s+)?now)?$""", RegexOption.IGNORE_CASE)
    private val whitespacePattern = Regex("""\s+""")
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
            subtitle = "${city.label} · $offsetText · $dayShort",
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
