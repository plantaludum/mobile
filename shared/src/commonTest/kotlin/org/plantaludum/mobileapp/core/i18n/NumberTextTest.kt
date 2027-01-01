package org.plantaludum.mobileapp.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

class NumberTextTest {

    private fun english(value: Double) = formatNumber(value, { before, after -> "$before,$after" }, { whole, fraction -> "$whole.$fraction" })
    private fun french(value: Double) = formatNumber(value, { before, after -> "$before\u202F$after" }, { whole, fraction -> "$whole,$fraction" })

    private val texts = RangeTexts(
        number = ::english,
        withUnit = { number, unit -> "$number $unit" },
        upTo = { "Up to $it" },
        between = { min, max -> "From $min to $max" },
    )

    @Test
    fun aNumberIsWrittenWithTheSeparatorsOfTheLanguage() {
        assertEquals("0", english(0.0))
        assertEquals("80", english(80.0))
        assertEquals("999", english(999.0))
        assertEquals("1,700", english(1700.0))
        assertEquals("1\u202F700", french(1700.0))
        assertEquals("1,234,567", english(1234567.0))
        assertEquals("0.5", english(0.5))
        assertEquals("0,5", french(0.5))
        assertEquals("2.25", english(2.25))
        assertEquals("1,000.1", english(1000.1))
    }

    @Test
    fun aNumberKeepsTwoDecimalsAtMostAndNoTrailingZero() {
        assertEquals("1.24", english(1.236))
        assertEquals("3", english(2.999))
        assertEquals("1.5", english(1.50))
        assertEquals("-1.5", english(-1.5))
        assertEquals("0", english(-0.001))
    }

    @Test
    fun aValueThatIsNotANumberGivesNoText() {
        assertEquals("", english(Double.NaN))
        assertEquals("", english(Double.POSITIVE_INFINITY))
    }

    @Test
    fun aRangeFromZeroReadsUpToItsMaximum() {
        assertEquals("Up to 80 cm", formatRange(0.0, 80.0, "cm", texts))
    }

    @Test
    fun aRangeWhoseZeroIsAValueLikeTheOthersKeepsBothEnds() {
        assertEquals("From 0 to 1,700 m", formatRange(0.0, 1700.0, "m", texts, upToFromZero = false))
    }

    @Test
    fun aRangeWritesItsUnitOnce() {
        assertEquals("From 10 to 60 cm", formatRange(10.0, 60.0, "cm", texts))
    }

    @Test
    fun aSingleNumberIsWrittenAlone() {
        assertEquals("80 cm", formatRange(80.0, 80.0, "cm", texts))
        assertEquals("0 m", formatRange(0.0, 0.0, "m", texts))
    }

    @Test
    fun aRangeWithoutAUnitHasNone() {
        assertEquals("From 3 to 5.5", formatRange(3.0, 5.5, null, texts))
        assertEquals("Up to 7", formatRange(0.0, 7.0, " ", texts))
    }
}
