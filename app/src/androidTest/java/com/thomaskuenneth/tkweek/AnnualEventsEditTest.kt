package com.thomaskuenneth.tkweek

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.AdapterView
import android.widget.ScrollView
import androidx.annotation.StringRes
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.longClick
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.thomaskuenneth.tkweek.adapter.AnnualEventsListAdapter
import com.thomaskuenneth.tkweek.fragment.AnnualEventsFragment
import com.thomaskuenneth.tkweek.fragment.DESCR
import com.thomaskuenneth.tkweek.fragment.REQUEST_KEY_NEW_EVENT_FRAGMENT
import com.thomaskuenneth.tkweek.types.Event
import com.thomaskuenneth.tkweek.util.Helper
import com.thomaskuenneth.tkweek.util.Helper.DATE
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.hamcrest.CustomTypeSafeMatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Calendar
import java.util.Date

private const val DESCRIPTION = "Moon party"
private const val CHANGED = "Sun party"
private const val LOAD_TIMEOUT_MILLIS = 20_000L

@HiltAndroidTest
class AnnualEventsEditTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Before
    fun setUp() {
        hiltRule.inject()
        device.setOrientationNatural()
        grantMyDayRuntimePermissions(context.packageName)
        removeUserEvents()
        AnnualEventsListAdapter.create(context, null).apply {
            addEventNoCheck(Event(DESCRIPTION, Date(), true))
            save(context)
        }
    }

    @After
    fun releaseTheOrientation() {
        device.setOrientationNatural()
        device.unfreezeRotation()
    }

    @After
    fun removeUserEvents() {
        AnnualEventsListAdapter.getUserEventsFile(context).delete()
    }

    private fun launchAnnualEvents(): ActivityScenario<TKWeekCompose> =
        ActivityScenario.launch(
            Intent(context, TKWeekCompose::class.java)
                .putExtra(Helper.CLAZZ, AnnualEventsFragment::class.java.name)
        )

    private fun events(scenario: ActivityScenario<TKWeekCompose>): List<Event> {
        var result = emptyList<Event>()
        scenario.onActivity { activity ->
            val adapter =
                activity.findViewById<AdapterView<*>>(R.id.listView)?.adapter ?: return@onActivity
            result = (0 until adapter.count).map { adapter.getItem(it) as Event }
        }
        return result
    }

    private fun awaitEvent(scenario: ActivityScenario<TKWeekCompose>, description: String) =
        composeRule.waitUntil("$description is listed", LOAD_TIMEOUT_MILLIS) {
            events(scenario).any { it.descr == description }
        }

    private fun awaitNoEvent(scenario: ActivityScenario<TKWeekCompose>, description: String) =
        composeRule.waitUntil("$description is gone", LOAD_TIMEOUT_MILLIS) {
            events(scenario).run { isNotEmpty() && none { it.descr == description } }
        }

    private fun openContextMenu(matches: (Event) -> Boolean) {
        onData(object : CustomTypeSafeMatcher<Event>("the event") {
            override fun matchesSafely(item: Event) = matches(item)
        }).inAdapterView(withId(R.id.listView)).atPosition(0).perform(scrollTo(), longClick())
    }

    private fun choose(@StringRes entry: Int) {
        openContextMenu { it.descr == DESCRIPTION }
        onView(withText(entry)).perform(click())
    }

    @Test
    fun editingAnEvent_showsItsValuesAndReplacesIt() {
        launchAnnualEvents().use { scenario ->
            awaitEvent(scenario, DESCRIPTION)

            choose(R.string.edit)

            onView(withText(R.string.edit_event)).check(matches(isDisplayed()))
            onView(withId(R.id.new_event_annually_repeating)).check(matches(isChecked()))
            onView(withId(R.id.new_event_descr)).check(matches(withText(DESCRIPTION)))
                .perform(replaceText(CHANGED), closeSoftKeyboard())
            onView(withText(android.R.string.ok)).perform(click())

            awaitEvent(scenario, CHANGED)
            awaitNoEvent(scenario, DESCRIPTION)
        }
    }

    @Test
    fun aHalfFinishedEdit_survivesRecreation() {
        launchAnnualEvents().use { scenario ->
            awaitEvent(scenario, DESCRIPTION)
            choose(R.string.edit)
            onView(withId(R.id.new_event_descr)).perform(replaceText(CHANGED), closeSoftKeyboard())

            scenario.recreate()

            onView(withId(R.id.new_event_descr)).check(matches(withText(CHANGED)))
            onView(withText(android.R.string.ok)).perform(click())
            awaitEvent(scenario, CHANGED)
            awaitNoEvent(scenario, DESCRIPTION)
        }
    }

    @Test
    fun anEditTurnedToLandscape_canBeFinishedDownToTheLastCalendarRow() {
        launchAnnualEvents().use { scenario ->
            awaitEvent(scenario, DESCRIPTION)
            choose(R.string.edit)
            onView(withId(R.id.new_event_descr)).perform(replaceText(CHANGED), closeSoftKeyboard())

            device.setOrientationLandscape()

            onView(withId(R.id.new_event_descr)).check(matches(withText(CHANGED)))
            assertTrue("The window is upright", device.displayWidth > device.displayHeight)
            onView(withId(R.id.new_event_annually_repeating)).perform(scrollTo(), click())
            val lastDay = Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH)
            device.findObject(By.clazz(ScrollView::class.java))
                .scrollUntil(Direction.DOWN, Until.scrollFinished(Direction.DOWN))
            device.findObject(By.text("$lastDay")).click()
            onView(withText(android.R.string.ok)).perform(click())

            awaitEvent(scenario, CHANGED)
            val event = events(scenario).single { it.descr == CHANGED }
            assertEquals(lastDay, event.day)
            assertFalse(event.annuallyRepeating)
        }
    }

    @Test
    fun deletingAnEvent_removesItFromTheList() {
        launchAnnualEvents().use { scenario ->
            awaitEvent(scenario, DESCRIPTION)

            choose(R.string.menu_delete)

            awaitNoEvent(scenario, DESCRIPTION)
        }
    }

    @Test
    fun aViewThatIsGoneBeforeTheEventIsSaved_showsItWhenItReturns() {
        launchAnnualEvents().use { scenario ->
            awaitEvent(scenario, DESCRIPTION)
            lateinit var fragment: AnnualEventsFragment
            scenario.onActivity { activity ->
                activity.supportFragmentManager.run {
                    fragment = fragments.filterIsInstance<AnnualEventsFragment>().single()
                    setFragmentResult(REQUEST_KEY_NEW_EVENT_FRAGMENT, Bundle().apply {
                        putString(DESCR, CHANGED)
                        putSerializable(DATE, Date())
                    })
                    beginTransaction().detach(fragment).commitNow()
                }
            }
            composeRule.waitUntil("$CHANGED is saved", LOAD_TIMEOUT_MILLIS) {
                AnnualEventsListAdapter.getUserEventsFile(context).readText().contains(CHANGED)
            }

            scenario.onActivity { activity ->
                activity.supportFragmentManager.beginTransaction().attach(fragment).commitNow()
            }

            awaitEvent(scenario, CHANGED)
        }
    }

    @Test
    fun aBuiltInEvent_offersNeitherEditNorDelete() {
        launchAnnualEvents().use { scenario ->
            awaitEvent(scenario, DESCRIPTION)

            openContextMenu { it.builtin }

            onView(withText(R.string.days_between_dates_activity_text1))
                .check(matches(isDisplayed()))
            onView(withText(R.string.edit)).check(doesNotExist())
            onView(withText(R.string.menu_delete)).check(doesNotExist())
        }
    }
}
