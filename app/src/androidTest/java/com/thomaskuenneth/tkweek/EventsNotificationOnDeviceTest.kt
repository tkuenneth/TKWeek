package com.thomaskuenneth.tkweek

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.thomaskuenneth.tkweek.adapter.AnnualEventsListAdapter
import java.util.Calendar
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val NOTIFICATION_TIMEOUT_MILLIS = 30_000L
private const val DAYS_IN_A_YEAR = 365

@LargeTest
@RunWith(AndroidJUnit4::class)
class EventsNotificationOnDeviceTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)

    @Before
    fun setUp() {
        grantMyDayRuntimePermissions(context.packageName)
        notifications.cancelAll()
        preferences.edit(commit = true) {
            putInt(AlarmReceiver.KEY_NOTIFICATIONS_OFFSET_TO, daysUntilTheNextEvent())
        }
    }

    @After
    fun tearDown() {
        notifications.cancelAll()
        preferences.edit(commit = true) { remove(AlarmReceiver.KEY_NOTIFICATIONS_OFFSET_TO) }
    }

    @Test
    fun theSummaryOfTheDailyNotification_showsTheLauncherIcon() {
        AlarmReceiver().onReceive(context, Intent())

        composeRule.waitUntil("The summary was not posted", NOTIFICATION_TIMEOUT_MILLIS) { summary() != null }

        val shown = summary()?.getLargeIcon()?.loadDrawable(context)
        assertEquals(context.getDrawable(R.mipmap.ic_launcher)?.javaClass, shown?.javaClass)
    }

    private fun summary() = notifications.activeNotifications.map { it.notification }
        .firstOrNull { it.flags and Notification.FLAG_GROUP_SUMMARY != 0 }

    private fun daysUntilTheNextEvent() = (0..DAYS_IN_A_YEAR).first { days ->
        val until = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
        AnnualEventsListAdapter(context, Calendar.getInstance(), until, false, null).count > 0
    }
}
