package com.astryx.book.utils

import android.graphics.Bitmap
import android.media.ExifInterface
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Holidays: each holiday's days, from Android's calendars, against published dates. */
@RunWith(RobolectricTestRunner::class)
class HolidaysTest {

    // The days from [from] to [to] that are in [holiday].
    private fun days(holiday: Holiday, from: String, to: String): List<String> =
        generateSequence(LocalDate.parse(from)) { it.plusDays(1) }.takeWhile { !it.isAfter(LocalDate.parse(to)) }
            .filter { holiday in Holidays.on(it) }.map { it.toString() }.toList()

    private fun span(from: String, to: String) =
        generateSequence(LocalDate.parse(from)) { it.plusDays(1) }.takeWhile { !it.isAfter(LocalDate.parse(to)) }.map { it.toString() }.toList()

    @Test
    fun hanukkah_isItsEightDays_fromTheEveningOfItsFirstCandle() {
        assertEquals(span("2026-12-04", "2026-12-12"), days(Holiday.HANUKKAH, "2026-11-20", "2026-12-31"))
        // One running into January.
        assertEquals(span("2027-12-24", "2028-01-01"), days(Holiday.HANUKKAH, "2027-12-01", "2028-01-15"))
    }

    @Test
    fun theHebrewCalendarsOtherHolidays() {
        // Passover 2027 from the evening of April 21; Rosh Hashanah 2027 from the evening of October 1.
        assertEquals(span("2027-04-21", "2027-04-29"), days(Holiday.PASSOVER, "2027-04-01", "2027-05-10"))
        assertEquals(span("2027-10-01", "2027-10-03"), days(Holiday.ROSH_HASHANAH, "2027-09-15", "2027-10-15"))
    }

    @Test
    fun theIslamicCalendarsHolidays() {
        // Ramadan 2027 from about February 8, Eid al-Fitr about March 10, Eid al-Adha about May 17
        // (Umm al-Qura; a day either way where the moon is seen).
        val ramadan = days(Holiday.RAMADAN, "2027-01-20", "2027-03-20")
        assertEquals(30, ramadan.size)
        assertEquals(true, "2027-02-08" in ramadan && "2027-03-08" in ramadan)
        val eid = days(Holiday.EID, "2027-03-01", "2027-06-01")
        assertEquals(true, "2027-03-10" in eid && "2027-05-17" in eid)
        assertEquals(8, eid.size)
    }

    @Test
    fun easter_diwali_andLunarNewYear() {
        // Easter Sunday 2027 is March 28; Diwali 2027 October 29; Lunar New Year 2027 February 6.
        assertEquals(span("2027-03-21", "2027-03-29"), days(Holiday.EASTER, "2027-03-01", "2027-04-30"))
        assertEquals(span("2027-10-27", "2027-10-31"), days(Holiday.DIWALI, "2027-10-01", "2027-11-30"))
        // Android's Chinese calendar has 2027's new moon (23:56 in China) just after midnight, so its
        // year starts a day late: the day before still counts, so the published day (February 6) is in.
        val lunar = days(Holiday.LUNAR_NEW_YEAR, "2027-01-20", "2027-02-28")
        assertEquals(9, lunar.size)
        assertEquals(true, "2027-02-06" in lunar && "2027-02-13" in lunar)
    }

    // The day a photo was taken, from its EXIF data; none without it.
    @Test
    fun aPhotosDay_isReadFromItsExif() {
        val photo = File.createTempFile("photo", ".jpg")
        try {
            photo.outputStream().use { Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it) }
            assertEquals(null, Holidays.takenOn(photo))
            ExifInterface(photo.path).apply { setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:12:06 18:30:00"); saveAttributes() }
            assertEquals(LocalDate.parse("2026-12-06"), Holidays.takenOn(photo))
            assertEquals(null, Holidays.takenOn(File(photo.path + ".missing")))
        } finally {
            photo.delete()
        }
    }

    @Test
    fun theFixedDatesHolidays() {
        assertEquals(setOf(Holiday.HANUKKAH), Holidays.on(LocalDate.parse("2026-12-11")))
        // Christmas from December 15 to 26.
        assertEquals(emptySet<Holiday>(), Holidays.on(LocalDate.parse("2026-12-14")))
        assertEquals(setOf(Holiday.CHRISTMAS), Holidays.on(LocalDate.parse("2026-12-15")))
        assertEquals(setOf(Holiday.CHRISTMAS), Holidays.on(LocalDate.parse("2026-12-26")))
        assertEquals(emptySet<Holiday>(), Holidays.on(LocalDate.parse("2026-12-27")))
        assertEquals(setOf(Holiday.NEW_YEAR), Holidays.on(LocalDate.parse("2027-01-01")))
        assertEquals(setOf(Holiday.VALENTINES), Holidays.on(LocalDate.parse("2026-02-13")))
        // Days in several at once: 2027's Valentine's Day in Ramadan and the Lunar New Year's week.
        assertEquals(setOf(Holiday.VALENTINES, Holiday.RAMADAN, Holiday.LUNAR_NEW_YEAR), Holidays.on(LocalDate.parse("2027-02-13")))
        assertEquals(setOf(Holiday.HALLOWEEN), Holidays.on(LocalDate.parse("2026-10-31")))
        assertEquals(emptySet<Holiday>(), Holidays.on(LocalDate.parse("2027-07-15")))
    }
}
