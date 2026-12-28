package com.thomaskuenneth.tkweek.adapter

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.thomaskuenneth.tkweek.fragment.AnnualEventsFragment
import com.thomaskuenneth.tkweek.types.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.StringWriter
import java.util.Calendar
import java.util.GregorianCalendar

private const val MATCHING = "Moon party"
private const val OTHER = "Garden day"
private const val PASSED = "Spring walk"
private const val FAR_AWAY = "World trip"
private const val LONG_RUNNING = "Club anniversary"
private const val CHANGED = "Sun party"

@RunWith(RobolectricTestRunner::class)
class AnnualEventsListAdapterTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AnnualEventsListAdapter.create(context, null).apply {
            addEventNoCheck(event(MATCHING, 3))
            addEventNoCheck(event(OTHER, 4))
            save(context)
        }
    }

    private fun event(description: String, daysFromToday: Int) = Event(
        description,
        GregorianCalendar().apply { add(Calendar.DAY_OF_YEAR, daysFromToday) }.time,
        true
    )

    private fun persistedBy(search: String?): String {
        val writer = StringWriter()
        AnnualEventsListAdapter.create(context, search).saveUserEvents(writer)
        return writer.toString()
    }

    @Test
    fun anUnfilteredAdapterPersistsEveryUserEvent() {
        val persisted = persistedBy(null)

        assertTrue(persisted, persisted.contains(MATCHING))
        assertTrue(persisted, persisted.contains(OTHER))
    }

    @Test
    fun aFilteredAdapterPersistsEveryUserEventToo() {
        assertEquals(persistedBy(null), persistedBy("moon"))
    }

    private fun store(event: Event) {
        AnnualEventsListAdapter.create(context, null).apply {
            addEventNoCheck(event)
            save(context)
        }
    }

    private fun oneTimeEvent(description: String, daysFromToday: Int) =
        event(description, daysFromToday).apply { annuallyRepeating = false }

    @Test
    fun aYearlyEventThatHasPassedThisYear_survivesTheNextSave() {
        store(event(PASSED, -30))
        store(event(MATCHING, 5))

        assertTrue(persistedBy(null).contains(PASSED))
    }

    @Test
    fun aOneTimeEventBeyondTheListedPeriod_survivesTheNextSave() {
        store(oneTimeEvent(FAR_AWAY, 500))
        store(event(MATCHING, 5))

        assertTrue(persistedBy(null).contains(FAR_AWAY))
    }

    private fun AnnualEventsListAdapter.events() = (0 until count).map { getItem(it) as Event }

    private fun listed(description: String) =
        AnnualEventsListAdapter.create(context, null).events().filter { it.descr == description }

    private fun storedEventOf(
        description: String,
        matches: (Event) -> Boolean = { true }
    ): Event = AnnualEventsListAdapter.create(context, null).run {
        val last = events().last { it.descr == description && matches(it) }
        checkNotNull(getStoredEvent(last)) { "$description is not a user event" }
    }

    private fun delete(stored: Event) = AnnualEventsListAdapter.create(context, null).run {
        deleteUserEvent(stored)
        save(context)
    }

    private fun replace(stored: Event, changed: Event) =
        AnnualEventsListAdapter.create(context, null).run {
            AnnualEventsFragment.replaceUserEvent(context, this, stored, changed)
            save(context)
        }

    @Test
    fun deletingAYearlyEvent_removesTheWholeSeriesAndNothingElse() {
        delete(storedEventOf(MATCHING))

        assertTrue(listed(MATCHING).isEmpty())
        assertFalse(persistedBy(null).contains(MATCHING))
        assertTrue(persistedBy(null).contains(OTHER))
    }

    @Test
    fun deletingAOneTimeEvent_leavesTheYearlyOneOfTheSameNameAndDay() {
        store(oneTimeEvent(MATCHING, 3))

        delete(storedEventOf(MATCHING) { !it.annuallyRepeating })

        assertTrue(listed(MATCHING).isNotEmpty())
        assertTrue(listed(MATCHING).all { it.annuallyRepeating })
    }

    @Test
    fun deletingAnEvent_sparesThoseThatDifferInASingleValue() {
        val similar = listOf(
            Event(OTHER, 2020, Calendar.MAY, 10, false, true),
            Event(MATCHING, 2019, Calendar.MAY, 10, false, true),
            Event(MATCHING, 2020, Calendar.APRIL, 10, false, true),
            Event(MATCHING, 2020, Calendar.MAY, 9, false, true),
            Event(MATCHING, 2020, Calendar.MAY, 10, false, false)
        )
        AnnualEventsListAdapter.getUserEventsFile(context).delete()
        similar.forEach(::store)
        val before = persistedBy(null)
        val unwanted = Event(MATCHING, 2020, Calendar.MAY, 10, false, true)
        store(unwanted)

        delete(unwanted)

        assertEquals(before, persistedBy(null))
    }

    @Test
    fun aLaterOccurrence_leadsToTheEventAsItWasEntered() {
        val entered = event(LONG_RUNNING, 5).apply { year -= 10 }
        store(entered)

        val stored = storedEventOf(LONG_RUNNING)

        assertEquals(entered.year, stored.year)
        assertEquals(entered.month, stored.month)
        assertEquals(entered.day, stored.day)
    }

    @Test
    fun aBuiltInEvent_isNoStoredEvent() {
        val adapter = AnnualEventsListAdapter.create(context, null)

        assertNull(adapter.getStoredEvent(adapter.events().first { it.builtin }))
    }

    @Test
    fun editingAnEvent_replacesDescriptionDateAndRepetition() {
        val changed = oneTimeEvent(CHANGED, 20)

        replace(storedEventOf(MATCHING), changed)

        assertTrue(listed(MATCHING).isEmpty())
        val event = listed(CHANGED).single()
        assertFalse(event.annuallyRepeating)
        assertEquals(changed.year, event.year)
        assertEquals(changed.month, event.month)
        assertEquals(changed.day, event.day)
        assertTrue(listed(OTHER).isNotEmpty())
    }

    @Test
    fun renamingAHoliday_takesTheMarkAlong() {
        AnnualEventsFragment.setHoliday(context, event(MATCHING, 3), true)

        replace(storedEventOf(MATCHING), event(CHANGED, 3))

        assertTrue(AnnualEventsFragment.isHoliday(context, event(CHANGED, 3)))
        assertFalse(AnnualEventsFragment.isHoliday(context, event(MATCHING, 3)))
    }

    @Test
    fun renamingOneOfTwoHolidaysOfTheSameName_leavesTheOtherMarked() {
        store(oneTimeEvent(MATCHING, 500))
        AnnualEventsFragment.setHoliday(context, event(MATCHING, 3), true)

        replace(storedEventOf(MATCHING), event(CHANGED, 3))

        assertTrue(AnnualEventsFragment.isHoliday(context, event(CHANGED, 3)))
        assertTrue(AnnualEventsFragment.isHoliday(context, event(MATCHING, 3)))
    }

    @Test
    fun renamingAHolidayNamedLikeABuiltInOne_leavesTheBuiltInOneMarked() {
        val builtIn = AnnualEventsListAdapter.create(context, null).events().first { it.builtin }
        store(event(builtIn.descr, 3))
        AnnualEventsFragment.setHoliday(context, builtIn, true)

        replace(storedEventOf(builtIn.descr) { !it.builtin }, event(CHANGED, 3))

        assertTrue(AnnualEventsFragment.isHoliday(context, event(CHANGED, 3)))
        assertTrue(AnnualEventsFragment.isHoliday(context, builtIn))
    }

    @Test
    fun editingAHolidayWithoutRenamingIt_keepsTheMark() {
        AnnualEventsFragment.setHoliday(context, event(MATCHING, 3), true)

        replace(storedEventOf(MATCHING), event(MATCHING, 9))

        assertTrue(AnnualEventsFragment.isHoliday(context, event(MATCHING, 9)))
    }

    @Test
    fun renamingAnEventThatIsNoHoliday_marksNothing() {
        replace(storedEventOf(MATCHING), event(CHANGED, 3))

        assertFalse(AnnualEventsFragment.isHoliday(context, event(CHANGED, 3)))
    }
}
