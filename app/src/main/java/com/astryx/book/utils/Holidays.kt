package com.astryx.book.utils

import android.icu.util.Calendar
import android.icu.util.HebrewCalendar
import android.icu.util.TimeZone
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Holidays the photo's songs follow, from Android's own calendars (nothing fetched). */
object Holidays {
    /**
     * Whether [date] is in Hanukkah: its eight days from 25 Kislev, and the evening before, when its
     * first candle is lit (2026: December 4 to 12). Facebook describes a lit Hanukkiah as a "candle
     * holder" (read on the phone 2026-12-11), so its candles are told only by the date.
     */
    fun isHanukkah(date: LocalDate = LocalDate.now()): Boolean {
        // Kislev of the date's Hebrew year: the year starts in the autumn, so a Hanukkah running into
        // January is still that year's.
        val hebrew = HebrewCalendar(TimeZone.GMT_ZONE)
        hebrew.timeInMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        hebrew.set(Calendar.MONTH, HebrewCalendar.KISLEV)
        hebrew.set(Calendar.DATE, 25)
        val first = Instant.ofEpochMilli(hebrew.timeInMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return !date.isBefore(first.minusDays(1)) && !date.isAfter(first.plusDays(7))
    }
}
