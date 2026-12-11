package com.astryx.book.utils

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Holidays: Hanukkah's dates from Android's Hebrew calendar (first candles: 2026-12-04, 2027-12-24). */
@RunWith(RobolectricTestRunner::class)
class HolidaysTest {

    private fun hanukkahDays(from: String, to: String): List<String> {
        val days = generateSequence(LocalDate.parse(from)) { it.plusDays(1) }.takeWhile { !it.isAfter(LocalDate.parse(to)) }
        return days.filter { Holidays.isHanukkah(it) }.map { it.toString() }.toList()
    }

    @Test
    fun hanukkah_isItsEightDays_fromTheEveningOfItsFirstCandle() {
        assertEquals((4..12).map { "2026-12-%02d".format(it) }, hanukkahDays("2026-11-20", "2026-12-31"))
        // One running into January.
        assertEquals((24..31).map { "2027-12-$it" } + "2028-01-01", hanukkahDays("2027-12-01", "2028-01-15"))
    }
}
