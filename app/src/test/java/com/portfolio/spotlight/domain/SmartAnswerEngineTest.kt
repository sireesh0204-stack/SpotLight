package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.QuickToolKind
import com.portfolio.spotlight.model.SmartAnswer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class SmartAnswerEngineTest {

    @Test
    fun evaluatesArithmeticWithPrecedencePowersModuloPercentImplicitAndFunctions() {
        val basic = SmartAnswerEngine.evaluate("12 + 8 * 5") as? SmartAnswer.MathAnswer
        assertNotNull(basic)
        assertEquals(52.0, basic!!.result, 0.0001)
        assertEquals("52", basic.heroValue)

        // Powers (right-associative & unary precedence)
        assertEquals(1024.0, (SmartAnswerEngine.evaluate("2^10") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(256.0, (SmartAnswerEngine.evaluate("2**8") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(512.0, (SmartAnswerEngine.evaluate("2^3^2") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(-4.0, (SmartAnswerEngine.evaluate("-2^2") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(4.0, (SmartAnswerEngine.evaluate("(-2)^2") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(0.125, (SmartAnswerEngine.evaluate("2^-3") as SmartAnswer.MathAnswer).result, 0.0001)

        // Modulo
        assertEquals(2.0, (SmartAnswerEngine.evaluate("17 % 5") as SmartAnswer.MathAnswer).result, 0.0001)
        assertNull(SmartAnswerEngine.evaluate("10 % 0"))

        // Inline percentage arithmetic
        assertEquals(118.0, (SmartAnswerEngine.evaluate("100 + 18%") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(200.0, (SmartAnswerEngine.evaluate("250 - 20%") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(30.0, (SmartAnswerEngine.evaluate("200 * 15%") as SmartAnswer.MathAnswer).result, 0.0001)

        // Implicit multiplication
        assertEquals(16.0, (SmartAnswerEngine.evaluate("2(5+3)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(25.0, (SmartAnswerEngine.evaluate("(2+3)(4+1)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(2.0 * Math.PI, (SmartAnswerEngine.evaluate("2pi") as SmartAnswer.MathAnswer).result, 0.0001)

        // Functions & constants
        assertEquals(12.0, (SmartAnswerEngine.evaluate("sqrt(144)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(3.0, (SmartAnswerEngine.evaluate("cbrt(27)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(42.0, (SmartAnswerEngine.evaluate("abs(-42)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(3.0, (SmartAnswerEngine.evaluate("log(1000)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(1.0, (SmartAnswerEngine.evaluate("ln(e)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(4.0, (SmartAnswerEngine.evaluate("round(3.7)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(3.0, (SmartAnswerEngine.evaluate("floor(3.9)") as SmartAnswer.MathAnswer).result, 0.0001)
        assertEquals(4.0, (SmartAnswerEngine.evaluate("ceil(3.1)") as SmartAnswer.MathAnswer).result, 0.0001)

        // Domain errors and bare constants rejected
        assertNull(SmartAnswerEngine.evaluate("sqrt(-4)"))
        assertNull(SmartAnswerEngine.evaluate("log(0)"))
        assertNull(SmartAnswerEngine.evaluate("ln(-1)"))
        assertNull(SmartAnswerEngine.evaluate("pi"))
        assertNull(SmartAnswerEngine.evaluate("e"))
    }

    @Test
    fun evaluatesPercentOf() {
        val answer = SmartAnswerEngine.evaluate("20% of 250") as? SmartAnswer.MathAnswer
        assertNotNull(answer)
        assertEquals(50.0, answer!!.result, 0.0001)
        assertEquals("50", answer.heroValue)
    }

    @Test
    fun evaluatesTipAndBillSplitWithoutStrayCurrencySpace() {
        val answer = SmartAnswerEngine.evaluate("18% tip on 145", tipSplitDivisor = 2) as? SmartAnswer.TipSplitAnswer
        assertNotNull(answer)
        assertEquals(26.10, answer!!.tipAmount, 0.001)
        assertEquals(171.10, answer.totalAmount, 0.001)
        assertEquals("$26.10", answer.heroValue)
        assertTrue(answer.subtitle.contains("171.10"))
        assertTrue(answer.subtitle.contains("85.55"))

        val split3 = SmartAnswerEngine.evaluate("18% tip on 145", tipSplitDivisor = 3) as? SmartAnswer.TipSplitAnswer
        assertNotNull(split3)
        assertTrue(split3!!.subtitle.contains("57.03"))

        // Amount-first tip phrases
        for (phrase in listOf("tip 145 18%", "tip \$145 18", "tip on 145 18%")) {
            val amtFirst = SmartAnswerEngine.evaluate(phrase, tipSplitDivisor = 2) as? SmartAnswer.TipSplitAnswer
            assertNotNull("Expected TipSplitAnswer for '$phrase'", amtFirst)
            assertEquals(26.10, amtFirst!!.tipAmount, 0.001)
            assertEquals("$26.10", amtFirst.heroValue)
        }
    }

    @Test
    fun evaluatesCurrencyConversionSwapAnd38GlobalCurrencies() {
        val answer = SmartAnswerEngine.evaluate("450 usd to inr") as? SmartAnswer.CurrencyAnswer
        assertNotNull(answer)
        assertEquals("USD", answer!!.fromCode)
        assertEquals("INR", answer.toCode)
        assertEquals(37890.0, answer.converted, 0.1)
        assertEquals("Currency · Ref", answer.eyebrow)

        val live = SmartAnswerEngine.evaluate("100 usd to inr", ratesLive = true) as? SmartAnswer.CurrencyAnswer
        assertEquals("Currency · Live", live?.eyebrow)

        val swapped = SmartAnswerEngine.evaluate("450 usd to inr", currencySwapped = true) as? SmartAnswer.CurrencyAnswer
        assertNotNull(swapped)
        assertEquals("INR", swapped!!.fromCode)
        assertEquals("USD", swapped.toCode)

        // Expanded global currencies
        assertTrue(SmartAnswerEngine.defaultUsdRates.size >= 38)
        assertNotNull(SmartAnswerEngine.evaluate("100 cny to usd") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("5000 krw to usd") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("500 sar to inr") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("100 brl to usd") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("1000 thb to usd") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("100 try to usd") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("500 pkr to usd") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("1000 mxn to usd") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("₩10000 to usd") as? SmartAnswer.CurrencyAnswer)
        assertNotNull(SmartAnswerEngine.evaluate("฿500 to usd") as? SmartAnswer.CurrencyAnswer)

        // Bare English-word collision guards
        assertNull(SmartAnswerEngine.evaluate("try"))
        assertNull(SmartAnswerEngine.evaluate("real"))
        assertNull(SmartAnswerEngine.evaluate("won"))
        assertNull(SmartAnswerEngine.evaluate("us"))
        assertNull(SmartAnswerEngine.evaluate("php"))
    }

    @Test
    fun evaluatesAllFlexibleCurrencyPhrases() {
        assertEquals(84.20, (SmartAnswerEngine.evaluate("usd to inr") as SmartAnswer.CurrencyAnswer).converted, 0.01)
        assertEquals(84.20, (SmartAnswerEngine.evaluate("currency") as SmartAnswer.CurrencyAnswer).converted, 0.01)
        assertEquals(84.20, (SmartAnswerEngine.evaluate("currency exchange") as SmartAnswer.CurrencyAnswer).converted, 0.01)
        assertEquals(84.20, (SmartAnswerEngine.evaluate("currency converter") as SmartAnswer.CurrencyAnswer).converted, 0.01)
        assertEquals(84.20, (SmartAnswerEngine.evaluate("usd") as SmartAnswer.CurrencyAnswer).converted, 0.01)
        assertEquals(84.20, (SmartAnswerEngine.evaluate("dollar") as SmartAnswer.CurrencyAnswer).converted, 0.01)
        assertEquals(37890.0, (SmartAnswerEngine.evaluate("450 usd inr") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(37890.0, (SmartAnswerEngine.evaluate("\$450 to inr") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(37890.0, (SmartAnswerEngine.evaluate("\$450") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(8420.0, (SmartAnswerEngine.evaluate("100\$ to inr") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(8420.0, (SmartAnswerEngine.evaluate("100\$") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(84200.0, (SmartAnswerEngine.evaluate("1,000 usd to inr") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(37890.0, (SmartAnswerEngine.evaluate("450 dollars to rupees") as SmartAnswer.CurrencyAnswer).converted, 0.1)
    }

    @Test
    fun evaluatesExpandedUnitConversionsAndHeight() {
        val kmToMi = SmartAnswerEngine.evaluate("10 km to miles") as? SmartAnswer.UnitAnswer
        assertEquals(6.2137, kmToMi!!.converted, 0.01)

        val cToF = SmartAnswerEngine.evaluate("100 c to f") as? SmartAnswer.UnitAnswer
        assertEquals(212.0, cToF!!.converted, 0.001)
        assertEquals("212 °F", cToF.heroValue)

        val fullTemp = SmartAnswerEngine.evaluate("100 celsius to fahrenheit") as? SmartAnswer.UnitAnswer
        assertEquals(212.0, fullTemp!!.converted, 0.001)

        val speed = SmartAnswerEngine.evaluate("100 kmh to mph") as? SmartAnswer.UnitAnswer
        assertEquals(62.14, speed!!.converted, 0.1)

        val area = SmartAnswerEngine.evaluate("1000 sqft to sqm") as? SmartAnswer.UnitAnswer
        assertEquals(92.9, area!!.converted, 0.2)

        val vol = SmartAnswerEngine.evaluate("2 l to oz") as? SmartAnswer.UnitAnswer
        assertEquals(67.63, vol!!.converted, 0.2)

        // Time durations
        val hrsToMin = SmartAnswerEngine.evaluate("2.5 hours to minutes") as? SmartAnswer.UnitAnswer
        assertEquals(150.0, hrsToMin!!.converted, 0.01)
        val daysToHrs = SmartAnswerEngine.evaluate("3 days to hours") as? SmartAnswer.UnitAnswer
        assertEquals(72.0, daysToHrs!!.converted, 0.01)

        // Storage & Data Rate
        val tbToGb = SmartAnswerEngine.evaluate("2 tb to gb") as? SmartAnswer.UnitAnswer
        assertEquals(2048.0, tbToGb!!.converted, 0.01)
        val mbpsToMbs = SmartAnswerEngine.evaluate("100 mbps to mb/s") as? SmartAnswer.UnitAnswer
        assertEquals(12.5, mbpsToMbs!!.converted, 0.01)

        // Height shortcut
        val height1 = SmartAnswerEngine.evaluate("5'10\"") as? SmartAnswer.UnitAnswer
        assertEquals(177.8, height1!!.converted, 0.1)
        assertEquals("177.8 cm", height1.heroValue)

        val height2 = SmartAnswerEngine.evaluate("5 ft 10 in to cm") as? SmartAnswer.UnitAnswer
        assertEquals(177.8, height2!!.converted, 0.1)
    }

    @Test
    fun evaluatesWorldTimeAndClockBoardWith12h24hAndLocalEntry() {
        val fixedNow = Instant.parse("2026-12-22T12:58:00Z")
        val ist = ZoneId.of("Asia/Kolkata")

        val timeBoard = SmartAnswerEngine.evaluate("time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldClockBoardAnswer
        assertNotNull(timeBoard)
        assertEquals(5, timeBoard!!.clocks.size)
        assertTrue(timeBoard.clocks.first().isLocal)
        assertEquals("Local Time", timeBoard.clocks.first().city)
        assertEquals("IST", timeBoard.clocks.first().code)
        assertTrue(timeBoard.clocks.first().timeText.contains("6:28 PM"))
        assertTrue(timeBoard.clocks.first().timeText.contains("18:28"))
        assertFalse(timeBoard.clocks[1].isLocal)
        assertEquals(listOf("New York", "London", "Dubai", "Tokyo"), timeBoard.clocks.drop(1).map { it.city })

        val clockBoard = SmartAnswerEngine.evaluate("clock", now = fixedNow, localZone = ist) as? SmartAnswer.WorldClockBoardAnswer
        assertNotNull(clockBoard)

        val currentTime = SmartAnswerEngine.evaluate("current time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldClockBoardAnswer
        assertNotNull(currentTime)

        val usTime = SmartAnswerEngine.evaluate("us time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertEquals("New York (US)", usTime?.cityLabel)

        val tokyo = SmartAnswerEngine.evaluate("tokyo time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertEquals("9:58 PM · 21:58", tokyo!!.heroValue)
        assertEquals("Tokyo · JST · +3h 30m", tokyo.subtitle)

        // Same-day California subtitle stays concise with zero day suffix
        val calSameDay = SmartAnswerEngine.evaluate(
            "california time",
            now = Instant.parse("2026-12-24T13:20:00Z"),
            localZone = ist,
        ) as? SmartAnswer.WorldTimeAnswer
        assertEquals("California · PST · -13h 30m", calSameDay?.subtitle)

        // Cross-date California subtitle appends concise -1d delta
        val calPrevDay = SmartAnswerEngine.evaluate(
            "california time",
            now = Instant.parse("2026-12-24T22:00:00Z"),
            localZone = ist,
        ) as? SmartAnswer.WorldTimeAnswer
        assertEquals("California · PST · -13h 30m · -1d", calPrevDay?.subtitle)

        // Cross-date Tokyo from PST appends concise +1d delta
        val tokyoNextDay = SmartAnswerEngine.evaluate(
            "tokyo time",
            now = Instant.parse("2026-12-24T16:00:00Z"),
            localZone = ZoneId.of("America/Los_Angeles"),
        ) as? SmartAnswer.WorldTimeAnswer
        assertEquals("Tokyo · JST · +17h · +1d", tokyoNextDay?.subtitle)

        val est = SmartAnswerEngine.evaluate("est", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertEquals("EST", est?.cityLabel)
    }

    @Test
    fun evaluatesCaliforniaUsStatesNationsAndDynamicIanaCities() {
        val fixedNow = Instant.parse("2026-12-24T13:20:00Z")
        val ist = ZoneId.of("Asia/Kolkata")

        val californiaQueries = listOf(
            "california time",
            "time in california",
            "what time is it in california?",
            "california time now",
        )
        for (q in californiaQueries) {
            val ans = SmartAnswerEngine.evaluate(q, now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
            assertNotNull("Expected WorldTimeAnswer for '$q'", ans)
            assertEquals("America/Los_Angeles", ans!!.zoneId)
            assertTrue("Expected California in subtitle for '$q': ${ans.subtitle}", ans.subtitle.contains("California"))
            assertTrue("Expected 12h + 24h in hero for '$q': ${ans.heroValue}", ans.heroValue.contains("AM") && ans.heroValue.contains("·"))
        }

        val nationAndStateExpectations = listOf(
            "texas time" to "America/Chicago",
            "hawaii time" to "Pacific/Honolulu",
            "germany time" to "Europe/Berlin",
            "france time" to "Europe/Paris",
            "brazil time" to "America/Sao_Paulo",
            "pakistan time" to "Asia/Karachi",
            "new zealand time" to "Pacific/Auckland",
            "saudi arabia time" to "Asia/Riyadh",
            "united kingdom time" to "Europe/London",
            "time in canada" to "America/Toronto",
            "reykjavik time" to "Atlantic/Reykjavik",
        )
        for ((q, expectedZone) in nationAndStateExpectations) {
            val ans = SmartAnswerEngine.evaluate(q, now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
            assertNotNull("Expected WorldTimeAnswer for '$q'", ans)
            assertEquals("Wrong zone for '$q'", expectedZone, ans!!.zoneId)
        }
    }

    @Test
    fun evaluatesHardwareTimerAlarmColorNoteAndExpandedControls() {
        val torch = SmartAnswerEngine.evaluate("torch", torchEnabled = false) as? SmartAnswer.HardwareActionAnswer
        assertEquals(HardwareActionType.FLASHLIGHT, torch?.actionType)
        assertEquals("Turn On", torch?.actionLabel)

        val torchOn = SmartAnswerEngine.evaluate("flashlight", torchEnabled = true) as? SmartAnswer.HardwareActionAnswer
        assertEquals("Turn Off", torchOn?.actionLabel)

        val wifi = SmartAnswerEngine.evaluate("wifi") as? SmartAnswer.HardwareActionAnswer
        assertEquals(HardwareActionType.WIFI, wifi?.actionType)

        val bt = SmartAnswerEngine.evaluate("bt") as? SmartAnswer.HardwareActionAnswer
        assertEquals(HardwareActionType.BLUETOOTH, bt?.actionType)

        val battery = SmartAnswerEngine.evaluate("battery") as? SmartAnswer.HardwareActionAnswer
        assertEquals(HardwareActionType.BATTERY, battery?.actionType)

        // 7 new Quick Controls
        assertEquals(HardwareActionType.SETTINGS, (SmartAnswerEngine.evaluate("settings") as? SmartAnswer.HardwareActionAnswer)?.actionType)
        assertEquals(HardwareActionType.STORAGE, (SmartAnswerEngine.evaluate("storage") as? SmartAnswer.HardwareActionAnswer)?.actionType)
        assertEquals(HardwareActionType.DEVELOPER, (SmartAnswerEngine.evaluate("developer options") as? SmartAnswer.HardwareActionAnswer)?.actionType)
        assertEquals(HardwareActionType.DEVELOPER, (SmartAnswerEngine.evaluate("adb") as? SmartAnswer.HardwareActionAnswer)?.actionType)
        assertEquals(HardwareActionType.AIRPLANE, (SmartAnswerEngine.evaluate("airplane mode") as? SmartAnswer.HardwareActionAnswer)?.actionType)
        assertEquals(HardwareActionType.LOCATION, (SmartAnswerEngine.evaluate("gps") as? SmartAnswer.HardwareActionAnswer)?.actionType)
        assertEquals(HardwareActionType.NFC, (SmartAnswerEngine.evaluate("nfc") as? SmartAnswer.HardwareActionAnswer)?.actionType)
        assertEquals(HardwareActionType.APPS, (SmartAnswerEngine.evaluate("manage apps") as? SmartAnswer.HardwareActionAnswer)?.actionType)

        val timer = SmartAnswerEngine.evaluate("timer 5m") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(timer!!.isTimer)
        assertEquals(300, timer.durationSeconds)
        assertEquals("05:00", timer.heroValue)
        assertFalse(timer.subtitle.contains("Tap Start Timer"))

        val longTimer = SmartAnswerEngine.evaluate("timer 1h 30m") as? SmartAnswer.TimerAlarmAnswer
        assertEquals(5400, longTimer?.durationSeconds)
        assertEquals("1:30:00", longTimer?.heroValue)

        val suffixTimer = SmartAnswerEngine.evaluate("10 min timer") as? SmartAnswer.TimerAlarmAnswer
        assertEquals(600, suffixTimer?.durationSeconds)

        val alarm = SmartAnswerEngine.evaluate("alarm 7:30 am") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(alarm != null && !alarm.isTimer)
        assertEquals(7, alarm!!.hour24)
        assertEquals(30, alarm.minute)

        val alarm24 = SmartAnswerEngine.evaluate("alarm 21:15") as? SmartAnswer.TimerAlarmAnswer
        assertEquals(21, alarm24?.hour24)
        assertEquals(15, alarm24?.minute)

        val color = SmartAnswerEngine.evaluate("#F6F3EC") as? SmartAnswer.ColorSwatchAnswer
        assertEquals("#F6F3EC", color?.hexCode)
        assertTrue(color!!.rgbText.contains("246"))

        val shortColor = SmartAnswerEngine.evaluate("#0f8") as? SmartAnswer.ColorSwatchAnswer
        assertEquals("#00FF88", shortColor?.hexCode)

        val note = SmartAnswerEngine.evaluate("note buy milk") as? SmartAnswer.QuickNoteAnswer
        assertEquals("buy milk", note?.noteText)

        // Bare & flexible timer/alarm/note triggers
        assertTrue((SmartAnswerEngine.evaluate("timer") as? SmartAnswer.TimerAlarmAnswer)?.isPromptOnly == true)
        assertEquals(300, (SmartAnswerEngine.evaluate("timer 5") as? SmartAnswer.TimerAlarmAnswer)?.durationSeconds)
        assertEquals(150, (SmartAnswerEngine.evaluate("timer 2:30") as? SmartAnswer.TimerAlarmAnswer)?.durationSeconds)
        assertEquals(300, (SmartAnswerEngine.evaluate("set a 5 min timer") as? SmartAnswer.TimerAlarmAnswer)?.durationSeconds)
        assertTrue((SmartAnswerEngine.evaluate("alarm") as? SmartAnswer.TimerAlarmAnswer)?.isPromptOnly == true)
        assertEquals("", (SmartAnswerEngine.evaluate("notes") as? SmartAnswer.QuickNoteAnswer)?.noteText)
        assertEquals("x", (SmartAnswerEngine.evaluate("note x") as? SmartAnswer.QuickNoteAnswer)?.noteText)
    }

    @Test
    fun evaluatesQuickToolsCoinDiceRandomPasswordAndLocalIp() {
        val coin = SmartAnswerEngine.evaluate("flip coin", randomSeed = 42L) as? SmartAnswer.QuickToolAnswer
        assertNotNull(coin)
        assertEquals(QuickToolKind.COIN, coin!!.toolKind)
        assertTrue(coin.heroValue == "Heads" || coin.heroValue == "Tails")
        assertTrue(coin.canRegenerate)

        val dice = SmartAnswerEngine.evaluate("2d6", randomSeed = 42L) as? SmartAnswer.QuickToolAnswer
        assertNotNull(dice)
        assertEquals(QuickToolKind.DICE, dice!!.toolKind)
        val diceSum = dice.heroValue.toInt()
        assertTrue(diceSum in 2..12)
        assertTrue(dice.subtitle.contains("["))

        val d20 = SmartAnswerEngine.evaluate("roll d20", randomSeed = 99L) as? SmartAnswer.QuickToolAnswer
        assertNotNull(d20)
        assertTrue(d20!!.heroValue.toInt() in 1..20)

        val rand = SmartAnswerEngine.evaluate("random 10-20", randomSeed = 7L) as? SmartAnswer.QuickToolAnswer
        assertNotNull(rand)
        assertEquals(QuickToolKind.RANDOM, rand!!.toolKind)
        assertTrue(rand.heroValue.toInt() in 10..20)

        val pass = SmartAnswerEngine.evaluate("password 20", randomSeed = 123L) as? SmartAnswer.QuickToolAnswer
        assertNotNull(pass)
        assertEquals(QuickToolKind.PASSWORD, pass!!.toolKind)
        assertEquals(20, pass.heroValue.length)
        assertTrue(pass.heroValue.any { it.isUpperCase() })
        assertTrue(pass.heroValue.any { it.isLowerCase() })
        assertTrue(pass.heroValue.any { it.isDigit() })
        assertTrue(pass.heroValue.any { !it.isLetterOrDigit() })

        // Bare "pass" must NOT hijack Samsung Pass / Compass searches
        assertNull(SmartAnswerEngine.evaluate("pass"))

        val ipOnline = SmartAnswerEngine.evaluate("local ip", localIp = "192.168.1.42") as? SmartAnswer.QuickToolAnswer
        assertEquals(QuickToolKind.LOCAL_IP, ipOnline?.toolKind)
        assertEquals("192.168.1.42", ipOnline?.heroValue)

        val ipOffline = SmartAnswerEngine.evaluate("ip", localIp = null) as? SmartAnswer.QuickToolAnswer
        assertEquals("Offline", ipOffline?.heroValue)
    }

    @Test
    fun evaluatesCalendarRelativeDatesAndDateMath() {
        val fixedNow = Instant.parse("2026-12-22T12:58:00Z") // Tuesday, 22 Dec 2026
        val ist = ZoneId.of("Asia/Kolkata")

        val today = SmartAnswerEngine.evaluate("calendar", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertNotNull(today)
        assertEquals(7, today!!.weekDays.size)
        assertTrue(today.heroValue.contains("22 Dec 2026"))
        assertTrue(today.weekLabel.contains("Week 52"))

        val tomorrow = SmartAnswerEngine.evaluate("tomorrow", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertTrue(tomorrow!!.heroValue.contains("23 Dec 2026"))

        val inTen = SmartAnswerEngine.evaluate("in 10 days", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertTrue(inTen!!.heroValue.contains("1 Jan 2027"))

        val twoWeeks = SmartAnswerEngine.evaluate("2 weeks from now", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertTrue(twoWeeks!!.heroValue.contains("5 Jan 2027"))

        val daysAgo = SmartAnswerEngine.evaluate("5 days ago", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertTrue(daysAgo!!.heroValue.contains("17 Dec 2026"))

        val nextMon = SmartAnswerEngine.evaluate("next monday", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertTrue(nextMon!!.heroValue.contains("28 Dec 2026"))

        val lastFri = SmartAnswerEngine.evaluate("last friday", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertTrue(lastFri!!.heroValue.contains("18 Dec 2026"))

        val untilXmas = SmartAnswerEngine.evaluate("days until christmas", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertEquals("3 days", untilXmas?.heroValue)
        assertEquals("3", untilXmas?.copyValue)

        val untilNewYear = SmartAnswerEngine.evaluate("days until 2027-01-01", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertEquals("10 days", untilNewYear?.heroValue)
    }

    @Test
    fun returnsNullForPlainSearchQueries() {
        assertNull(SmartAnswerEngine.evaluate("trip"))
        assertNull(SmartAnswerEngine.evaluate("maps"))
        assertNull(SmartAnswerEngine.evaluate(""))
        assertNull(SmartAnswerEngine.evaluate("g"))
    }

    @Test
    fun rejectsDivisionByZero() {
        assertNull(SmartAnswerEngine.evaluate("10 / 0"))
    }

    @Test
    fun handlesThousandsCommasAndEuropeanDecimals() {
        val thousands = SmartAnswerEngine.evaluate("1,000 + 2") as? SmartAnswer.MathAnswer
        assertEquals(1002.0, thousands!!.result, 0.0001)

        val large = SmartAnswerEngine.evaluate("12,500 * 2") as? SmartAnswer.MathAnswer
        assertEquals(25000.0, large!!.result, 0.0001)

        val euro = SmartAnswerEngine.evaluate("12,5 + 2,5") as? SmartAnswer.MathAnswer
        assertEquals(15.0, euro!!.result, 0.0001)
    }

    @Test
    fun guardsAgainstDeepRecursion() {
        val deep = "(".repeat(40) + "1+1" + ")".repeat(40)
        assertNull(SmartAnswerEngine.evaluate(deep))
    }
}
