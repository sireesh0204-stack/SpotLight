package com.portfolio.spotlight.domain

import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.SmartAnswer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class SmartAnswerEngineTest {

    @Test
    fun evaluatesArithmeticWithPrecedence() {
        val answer = SmartAnswerEngine.evaluate("12 + 8 * 5") as? SmartAnswer.MathAnswer
        assertNotNull(answer)
        assertEquals(52.0, answer!!.result, 0.0001)
        assertEquals("52", answer.heroValue)
    }

    @Test
    fun evaluatesPercentOf() {
        val answer = SmartAnswerEngine.evaluate("20% of 250") as? SmartAnswer.MathAnswer
        assertNotNull(answer)
        assertEquals(50.0, answer!!.result, 0.0001)
        assertEquals("50", answer.heroValue)
    }

    @Test
    fun evaluatesTipAndBillSplit() {
        val answer = SmartAnswerEngine.evaluate("18% tip on 145", tipSplitDivisor = 2) as? SmartAnswer.TipSplitAnswer
        assertNotNull(answer)
        assertEquals(26.10, answer!!.tipAmount, 0.001)
        assertEquals(171.10, answer.totalAmount, 0.001)
        assertEquals("$ 26.10", answer.heroValue)
        assertTrue(answer.subtitle.contains("171.10"))
        assertTrue(answer.subtitle.contains("85.55"))

        val split3 = SmartAnswerEngine.evaluate("18% tip on 145", tipSplitDivisor = 3) as? SmartAnswer.TipSplitAnswer
        assertNotNull(split3)
        assertTrue(split3!!.subtitle.contains("57.03"))
    }

    @Test
    fun evaluatesCurrencyConversionAndSwap() {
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
    fun evaluatesUnitConversionsIncludingSpeedAreaVolume() {
        val kmToMi = SmartAnswerEngine.evaluate("10 km to miles") as? SmartAnswer.UnitAnswer
        assertEquals(6.2137, kmToMi!!.converted, 0.01)

        val cToF = SmartAnswerEngine.evaluate("100 c to f") as? SmartAnswer.UnitAnswer
        assertEquals(212.0, cToF!!.converted, 0.001)
        assertEquals("212 °F", cToF.heroValue)

        val speed = SmartAnswerEngine.evaluate("100 kmh to mph") as? SmartAnswer.UnitAnswer
        assertEquals(62.14, speed!!.converted, 0.1)

        val area = SmartAnswerEngine.evaluate("1000 sqft to sqm") as? SmartAnswer.UnitAnswer
        assertEquals(92.9, area!!.converted, 0.2)

        val vol = SmartAnswerEngine.evaluate("2 l to oz") as? SmartAnswer.UnitAnswer
        assertEquals(67.63, vol!!.converted, 0.2)
    }

    @Test
    fun evaluatesWorldTimeAndClockKeywords() {
        val fixedNow = Instant.parse("2026-12-22T12:58:00Z")
        val ist = ZoneId.of("Asia/Kolkata")

        val timeBoard = SmartAnswerEngine.evaluate("time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldClockBoardAnswer
        assertNotNull(timeBoard)
        assertEquals(4, timeBoard!!.clocks.size)

        val clockBoard = SmartAnswerEngine.evaluate("clock", now = fixedNow, localZone = ist) as? SmartAnswer.WorldClockBoardAnswer
        assertNotNull(clockBoard)

        val currentTime = SmartAnswerEngine.evaluate("current time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldClockBoardAnswer
        assertNotNull(currentTime)

        val usTime = SmartAnswerEngine.evaluate("us time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertEquals("New York (US)", usTime?.cityLabel)

        val tokyo = SmartAnswerEngine.evaluate("tokyo time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertTrue(tokyo!!.heroValue.startsWith("21:58"))
        assertTrue(tokyo.subtitle.contains("+3h 30m"))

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
    fun evaluatesHardwareTimerAlarmColorAndNote() {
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

        val timer = SmartAnswerEngine.evaluate("timer 5m") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(timer!!.isTimer)
        assertEquals(300, timer.durationSeconds)
        assertEquals("05:00", timer.heroValue)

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

        // Bare & flexible timer triggers
        val bareTimer = SmartAnswerEngine.evaluate("timer") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(bareTimer != null && bareTimer.isTimer && bareTimer.isPromptOnly)
        assertEquals(300, bareTimer!!.durationSeconds)

        val bareTimers = SmartAnswerEngine.evaluate("timers") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(bareTimers != null && bareTimers.isTimer && bareTimers.isPromptOnly)

        val setTimer = SmartAnswerEngine.evaluate("set timer") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(setTimer != null && setTimer.isTimer && setTimer.isPromptOnly)

        val bareMinTimer = SmartAnswerEngine.evaluate("timer 5") as? SmartAnswer.TimerAlarmAnswer
        assertEquals(300, bareMinTimer?.durationSeconds)
        assertEquals("05:00", bareMinTimer?.heroValue)

        val clockTimer = SmartAnswerEngine.evaluate("timer 2:30") as? SmartAnswer.TimerAlarmAnswer
        assertEquals(150, clockTimer?.durationSeconds)
        assertEquals("02:30", clockTimer?.heroValue)

        val suffixBareTimer = SmartAnswerEngine.evaluate("5 timer") as? SmartAnswer.TimerAlarmAnswer
        assertEquals(300, suffixBareTimer?.durationSeconds)

        val setATimer = SmartAnswerEngine.evaluate("set a 5 min timer") as? SmartAnswer.TimerAlarmAnswer
        assertEquals(300, setATimer?.durationSeconds)

        // Bare alarm triggers
        val bareAlarm = SmartAnswerEngine.evaluate("alarm") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(bareAlarm != null && !bareAlarm.isTimer && bareAlarm.isPromptOnly)

        val bareAlarms = SmartAnswerEngine.evaluate("alarms") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(bareAlarms != null && !bareAlarms.isTimer && bareAlarms.isPromptOnly)

        val setAlarm = SmartAnswerEngine.evaluate("set alarm") as? SmartAnswer.TimerAlarmAnswer
        assertTrue(setAlarm != null && !setAlarm.isTimer && setAlarm.isPromptOnly)

        // Bare & 1-char note triggers
        val bareNote = SmartAnswerEngine.evaluate("note") as? SmartAnswer.QuickNoteAnswer
        assertNotNull(bareNote)
        assertEquals("", bareNote?.noteText)

        val bareNotes = SmartAnswerEngine.evaluate("notes") as? SmartAnswer.QuickNoteAnswer
        assertNotNull(bareNotes)
        assertEquals("", bareNotes?.noteText)

        val bareTodo = SmartAnswerEngine.evaluate("todo") as? SmartAnswer.QuickNoteAnswer
        assertNotNull(bareTodo)
        assertEquals("", bareTodo?.noteText)

        val oneCharNote = SmartAnswerEngine.evaluate("note x") as? SmartAnswer.QuickNoteAnswer
        assertEquals("x", oneCharNote?.noteText)

        val pluralNotes = SmartAnswerEngine.evaluate("notes buy eggs") as? SmartAnswer.QuickNoteAnswer
        assertEquals("buy eggs", pluralNotes?.noteText)
    }

    @Test
    fun evaluatesCalendarAndRelativeDates() {
        val fixedNow = Instant.parse("2026-12-22T12:58:00Z")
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
