package com.thomaskuenneth.tkweek

import android.content.Context
import android.content.Intent
import android.widget.TextView
import androidx.annotation.PluralsRes
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.thomaskuenneth.tkweek.fragment.WeekFragment
import com.thomaskuenneth.tkweek.preference.PickBusinessDaysPreference
import com.thomaskuenneth.tkweek.util.Helper
import com.thomaskuenneth.tkweek.viewmodel.TKWeekViewModel
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.Calendar
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val RESULT_TIMEOUT_MILLIS = 5_000L
private const val MORE_THAN_A_YEAR = 400
private const val ONE_DAY_SHORT_OF_A_WEEK = 6

@LargeTest
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DaysBetweenDatesOnDeviceTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        hiltRule.inject()
        grantMyDayRuntimePermissions(context.packageName)
    }

    @Test
    fun theScreenShowsEveryResult_andCountsAgainWhenTheFirstDateIsIncluded() {
        launchWithFirstDate(MORE_THAN_A_YEAR) { scenario ->
            scenario.awaitTexts(expectedTexts(MORE_THAN_A_YEAR, includeFirstDate = false))

            onView(withId(R.id.checkbox_include_first_date)).perform(click())

            scenario.awaitTexts(expectedTexts(MORE_THAN_A_YEAR, includeFirstDate = true))
        }
    }

    @Test
    fun belowSevenDays_theScreenSaysLessThanAWeek() {
        launchWithFirstDate(ONE_DAY_SHORT_OF_A_WEEK) { scenario ->
            scenario.awaitTexts(
                expectedTexts(ONE_DAY_SHORT_OF_A_WEEK, includeFirstDate = false).toMutableList()
                    .also { it[WEEKS] = context.getString(R.string.less_than_a_week) }
            )

            onView(withId(R.id.checkbox_include_first_date)).perform(click())

            scenario.awaitTexts(expectedTexts(ONE_DAY_SHORT_OF_A_WEEK, includeFirstDate = true))
        }
    }

    private fun daysAgo(days: Int) =
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -days) }

    private fun launchWithFirstDate(
        daysAgo: Int,
        block: (ActivityScenario<TKWeekCompose>) -> Unit
    ) {
        val intent = Intent(context, TKWeekCompose::class.java)
            .putExtra(Helper.CLAZZ, WeekFragment::class.java.name)
        ActivityScenario.launch<TKWeekCompose>(intent).use { scenario ->
            composeRule.waitForIdle()
            scenario.onActivity {
                ViewModelProvider(it)[TKWeekViewModel::class.java].requestNavigation(
                    module = TKWeekModule.DaysBetweenDates,
                    date = daysAgo(daysAgo).timeInMillis,
                    topLevel = false
                )
            }

            block(scenario)
        }
    }

    private fun ActivityScenario<TKWeekCompose>.awaitTexts(expected: List<String>) {
        composeRule.waitUntil("The screen shows $expected", RESULT_TIMEOUT_MILLIS) {
            var shown = emptyList<String?>()
            onActivity { activity ->
                shown = RESULTS.map { activity.findViewById<TextView>(it)?.text?.toString() }
            }
            shown == expected
        }
    }

    private fun expectedTexts(daysAgo: Int, includeFirstDate: Boolean): List<String> {
        val result = daysBetweenDates(
            from = daysAgo(daysAgo),
            to = Calendar.getInstance(),
            includeFirstDate = includeFirstDate,
            businessDaysOfWeek = PickBusinessDaysPreference.getBusinessDays(context)
        )
        return listOf(
            quantity(R.plurals.days_between_dates_days, result.days),
            quantity(R.plurals.days_between_dates_business_days, result.businessDays),
            quantity(R.plurals.days_between_dates_weekends, result.weekends),
            quantity(R.plurals.days_between_dates_weeks, result.weeks),
            quantity(R.plurals.days_between_dates_month_turns, result.months),
            quantity(R.plurals.days_between_dates_year_turns, result.years),
        )
    }

    private fun quantity(@PluralsRes id: Int, value: Int) =
        context.resources.getQuantityString(id, value, value)

    private companion object {
        const val WEEKS = 3
        val RESULTS = listOf(
            R.id.days_between_dates_total1,
            R.id.days_between_dates_total2,
            R.id.days_between_dates_weekends,
            R.id.days_between_dates_weeks,
            R.id.days_between_dates_month_turns,
            R.id.days_between_dates_year_turns,
        )
    }
}
