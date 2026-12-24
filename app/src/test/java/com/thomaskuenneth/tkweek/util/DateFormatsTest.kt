package com.thomaskuenneth.tkweek.util

import java.text.DateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DateFormatsTest {

    private val originalLocale = Locale.getDefault()
    private val wednesday = GregorianCalendar(2026, Calendar.DECEMBER, 23, 18, 5).time

    @Before
    fun useTheFormatsInEnglishFirst() {
        Locale.setDefault(Locale.US)
        assertEquals("Wednesday", Helper.FORMAT_DAY_OF_WEEK.format(wednesday))
    }

    @After
    fun restoreTheLocale() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun weekdayAndMonthNames_followALanguageChange() {
        Locale.setDefault(Locale.GERMANY)

        assertEquals("Mittwoch", Helper.FORMAT_DAY_OF_WEEK.format(wednesday))
        assertEquals("Mi", Helper.FORMAT_DAY_OF_WEEK_SHORT.format(wednesday).removeSuffix("."))
        assertEquals("Dezember", Helper.FORMAT_MONTH.format(wednesday))
        assertEquals("Dez", Helper.FORMAT_MONTH_SHORT.format(wednesday).removeSuffix("."))
    }

    @Test
    fun datesAndTimes_followALanguageChange() {
        Locale.setDefault(Locale.GERMANY)

        listOf(
            DateFormat.getDateInstance(DateFormat.FULL) to Helper.FORMAT_FULL,
            DateFormat.getDateInstance() to Helper.FORMAT_DEFAULT,
            DateFormat.getDateInstance(DateFormat.SHORT) to Helper.FORMAT_DATE_SHORT,
            DateFormat.getTimeInstance(DateFormat.SHORT) to Helper.FORMAT_TIME_SHORT,
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) to
                Helper.FORMAT_DATE_TIME_SHORT,
        ).forEach { (german, ours) ->
            assertEquals(german.format(wednesday), ours.format(wednesday))
        }
        val weekdayAndDate = Helper.FORMAT_EEE_D_MMM_YYYY.format(wednesday)
        assertTrue(weekdayAndDate, weekdayAndDate.startsWith("Mi"))
    }
}
