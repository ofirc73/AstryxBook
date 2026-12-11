package com.astryx.book.utils

import android.icu.util.Calendar
import android.media.ExifInterface
import android.icu.util.ChineseCalendar
import android.icu.util.HebrewCalendar
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** A holiday a photo's songs can be about (its searches and the things that show it: [PhotoTags]). */
enum class Holiday { HANUKKAH, CHRISTMAS, NEW_YEAR, VALENTINES, HALLOWEEN, EASTER, PASSOVER, ROSH_HASHANAH, RAMADAN, EID, DIWALI, LUNAR_NEW_YEAR }

/**
 * Which holidays a day is in, from Android's own calendars (Hebrew, Islamic, Chinese; nothing
 * fetched): Facebook describes what a photo shows ("May be an image of candle holder", a lit
 * Hanukkiah, read on the phone 2026-12-11), never the occasion, which the date tells.
 */
object Holidays {
    // Each holiday's days: its date in each year near the day asked about, and how many days
    // before and after it count (the evening before a Jewish holiday, a season's weeks).
    private class Days(val before: Long, val after: Long, val dates: (LocalDate) -> List<LocalDate>)

    private val DAYS = mapOf(
        // Its eight days from 25 Kislev (2026: candles from December 4 to 12).
        Holiday.HANUKKAH to Days(1, 7) { hebrew(it, HebrewCalendar.KISLEV, 25) },
        // From December 15 (from the 1st, a flower photo of the 11th got Christmas songs: too early, the user).
        Holiday.CHRISTMAS to Days(10, 1) { fixed(it, MonthDay.of(12, 25)) },
        Holiday.NEW_YEAR to Days(0, 1) { fixed(it, MonthDay.of(12, 31)) },
        Holiday.VALENTINES to Days(2, 0) { fixed(it, MonthDay.of(2, 14)) },
        Holiday.HALLOWEEN to Days(7, 0) { fixed(it, MonthDay.of(10, 31)) },
        Holiday.EASTER to Days(7, 1) { day -> (day.year - 1..day.year + 1).map(::easter) },
        Holiday.PASSOVER to Days(1, 7) { hebrew(it, HebrewCalendar.NISAN, 15) },
        Holiday.ROSH_HASHANAH to Days(1, 1) { hebrew(it, HebrewCalendar.TISHRI, 1) },
        // The month of Ramadan, and the days of Eid al-Fitr and Eid al-Adha.
        Holiday.RAMADAN to Days(1, 28) { islamic(it, IslamicCalendar.RAMADAN, 1) },
        Holiday.EID to Days(0, 3) { islamic(it, IslamicCalendar.SHAWWAL, 1) + islamic(it, IslamicCalendar.DHU_AL_HIJJAH, 10) },
        // Diwali follows the Hindu calendar, which Android doesn't have: its main day, by year.
        Holiday.DIWALI to Days(2, 2) { day -> DIWALI_DAYS.filter { kotlin.math.abs(it.year - day.year) <= 1 } },
        Holiday.LUNAR_NEW_YEAR to Days(1, 7) { lunarNewYear(it) },
    )

    // Diwali's main day (Lakshmi Puja), 2026 to 2030: after them, no Diwali songs until more are added.
    private val DIWALI_DAYS = listOf("2026-11-08", "2027-10-29", "2028-10-17", "2029-11-05", "2030-10-26").map(LocalDate::parse)

    /** The holidays [date] is in. */
    fun on(date: LocalDate = LocalDate.now()): Set<Holiday> = DAYS.filterValues { days ->
        days.dates(date).any { !date.isBefore(it.minusDays(days.before)) && !date.isAfter(it.plusDays(days.after)) }
    }.keys

    /**
     * The day a photo [file] was taken, from its EXIF data (a camera's photo has it; a screenshot or a
     * saved image often doesn't: null). A photo of a holiday shared weeks later is still the holiday's.
     */
    fun takenOn(file: File): LocalDate? = runCatching {
        val taken = ExifInterface(file.path).let { it.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: it.getAttribute(ExifInterface.TAG_DATETIME) }
        taken?.let { LocalDate.parse(it.take(10), EXIF_DAY) }
    }.getOrNull()

    private val EXIF_DAY = DateTimeFormatter.ofPattern("yyyy:MM:dd")

    private fun fixed(date: LocalDate, day: MonthDay) = (date.year - 1..date.year + 1).map { day.atYear(it) }

    // [month] and [day] of the Hebrew years around [date]'s.
    private fun hebrew(date: LocalDate, month: Int, day: Int) = around(date, HebrewCalendar(TimeZone.GMT_ZONE), month, day)

    private fun islamic(date: LocalDate, month: Int, day: Int) =
        around(date, IslamicCalendar(TimeZone.GMT_ZONE).apply { calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA }, month, day)

    // The Chinese calendar's months start at new moons seen from China: counted in its time (in UTC,
    // 2027's came a day late).
    private fun lunarNewYear(date: LocalDate) =
        around(date, ChineseCalendar(TimeZone.getTimeZone(CHINA)).apply { set(Calendar.IS_LEAP_MONTH, 0) }, 0, 1, ZoneId.of(CHINA))

    private const val CHINA = "Asia/Shanghai"

    // [month] and [day] in [calendar]'s years before, at and after [date]'s ([zone]: the calendar's).
    private fun around(date: LocalDate, calendar: Calendar, month: Int, day: Int, zone: ZoneId = ZoneOffset.UTC): List<LocalDate> {
        calendar.timeInMillis = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val year = calendar.get(Calendar.EXTENDED_YEAR)
        return (year - 1..year + 1).map { y ->
            calendar.clear()
            calendar.set(Calendar.EXTENDED_YEAR, y)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DATE, day)
            Instant.ofEpochMilli(calendar.timeInMillis).atZone(zone).toLocalDate()
        }
    }

    // Easter Sunday (the Gregorian computus, "Anonymous" algorithm).
    private fun easter(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate.of(year, month, day)
    }
}
