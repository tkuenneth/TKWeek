package com.thomaskuenneth.tkweek.adapter

import android.content.Context
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import com.thomaskuenneth.tkweek.R
import com.thomaskuenneth.tkweek.types.Event
import com.thomaskuenneth.tkweek.util.DateUtilities.NO_CHURCHES
import com.thomaskuenneth.tkweek.util.DateUtilities.OSTERSONNTAG
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AnnualEventsDefaultsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aNewInstallation_listsChristmas() {
        assertTrue(context.getString(R.string.erster_weihnachtstag) in eventsOfAYear())
    }

    @Test
    fun openingTheSettingsForTheFirstTime_changesNoEvents() {
        val before = eventsOfAYear()

        PreferenceManager.setDefaultValues(context, R.xml.tkweek_preferences, true)

        assertEquals(before, eventsOfAYear())
    }

    @Test
    fun hidingTheChurchHolidays_removesChristmas() {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit(commit = true) { putString(OSTERSONNTAG, NO_CHURCHES) }

        assertTrue(context.getString(R.string.erster_weihnachtstag) !in eventsOfAYear())
    }

    private fun eventsOfAYear(): List<String?> {
        val adapter = AnnualEventsListAdapter(
            context, day(Calendar.JANUARY, 1), day(Calendar.DECEMBER, 31), false, null
        )
        return (0 until adapter.count).map { (adapter.getItem(it) as Event).descr }
    }

    private fun day(month: Int, day: Int): Calendar =
        Calendar.getInstance().apply { set(YEAR, month, day) }

    private companion object {
        const val YEAR = 2026
    }
}
