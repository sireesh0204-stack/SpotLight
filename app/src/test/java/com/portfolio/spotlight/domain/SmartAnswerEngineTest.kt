package com.portfolio.spotlight.domain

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
        assertTrue(answer.heroValue.contains("37,890.00"))

        val swapped = SmartAnswerEngine.evaluate("450 usd to inr", currencySwapped = true) as? SmartAnswer.CurrencyAnswer
        assertNotNull(swapped)
        assertEquals("INR", swapped!!.fromCode)
        assertEquals("USD", swapped.toCode)
    }

    @Test
    fun evaluatesFlexibleCurrencyPhrases() {
        assertEquals(84.20, (SmartAnswerEngine.evaluate("usd to inr") as SmartAnswer.CurrencyAnswer).converted, 0.01)
        assertEquals(84.20, (SmartAnswerEngine.evaluate("currency") as SmartAnswer.CurrencyAnswer).converted, 0.01)
        assertEquals(37890.0, (SmartAnswerEngine.evaluate("450 usd inr") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(37890.0, (SmartAnswerEngine.evaluate("\$450 to inr") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(37890.0, (SmartAnswerEngine.evaluate("\$450") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(84200.0, (SmartAnswerEngine.evaluate("1,000 usd to inr") as SmartAnswer.CurrencyAnswer).converted, 0.1)
        assertEquals(37890.0, (SmartAnswerEngine.evaluate("450 dollars to rupees") as SmartAnswer.CurrencyAnswer).converted, 0.1)
    }

    @Test
    fun evaluatesUnitConversions() {
        val kmToMi = SmartAnswerEngine.evaluate("10 km to miles") as? SmartAnswer.UnitAnswer
        assertNotNull(kmToMi)
        assertEquals(6.2137, kmToMi!!.converted, 0.01)

        val cToF = SmartAnswerEngine.evaluate("100 c to f") as? SmartAnswer.UnitAnswer
        assertNotNull(cToF)
        assertEquals(212.0, cToF!!.converted, 0.001)
        assertEquals("212 °F", cToF.heroValue)
    }

    @Test
    fun evaluatesWorldTimeAndWorldClockBoard() {
        val fixedNow = Instant.parse("2026-12-22T12:58:00Z")
        val ist = ZoneId.of("Asia/Kolkata")
        val tokyo = SmartAnswerEngine.evaluate("tokyo time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertNotNull(tokyo)
        assertEquals("Tokyo", tokyo!!.cityLabel)
        assertTrue(tokyo.heroValue.startsWith("21:58"))
        assertTrue(tokyo.subtitle.contains("+3h 30m"))

        val timeTokyo = SmartAnswerEngine.evaluate("time tokyo", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertEquals("Tokyo", timeTokyo?.cityLabel)

        val est = SmartAnswerEngine.evaluate("est", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertEquals("EST", est?.cityLabel)

        val seattle = SmartAnswerEngine.evaluate("seattle time", now = fixedNow, localZone = ist) as? SmartAnswer.WorldTimeAnswer
        assertEquals("Seattle", seattle?.cityLabel)

        val board = SmartAnswerEngine.evaluate("world clock", now = fixedNow, localZone = ist) as? SmartAnswer.WorldClockBoardAnswer
        assertNotNull(board)
        assertEquals(4, board!!.clocks.size)
        assertEquals("NYC", board.clocks[0].code)
        assertEquals("TYO", board.clocks[3].code)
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
        assertTrue(today.subtitle.startsWith("Today"))

        val tomorrow = SmartAnswerEngine.evaluate("tomorrow", now = fixedNow, localZone = ist) as? SmartAnswer.CalendarDateAnswer
        assertTrue(tomorrow!!.heroValue.contains("23 Dec 2026"))
        assertTrue(tomorrow.subtitle.startsWith("Tomorrow"))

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
        assertNotNull(thousands)
        assertEquals(1002.0, thousands!!.result, 0.0001)

        val large = SmartAnswerEngine.evaluate("12,500 * 2") as? SmartAnswer.MathAnswer
        assertNotNull(large)
        assertEquals(25000.0, large!!.result, 0.0001)

        val euro = SmartAnswerEngine.evaluate("12,5 + 2,5") as? SmartAnswer.MathAnswer
        assertNotNull(euro)
        assertEquals(15.0, euro!!.result, 0.0001)
    }

    @Test
    fun guardsAgainstDeepRecursion() {
        val deep = "(".repeat(40) + "1+1" + ")".repeat(40)
        assertNull(SmartAnswerEngine.evaluate(deep))
    }
}
