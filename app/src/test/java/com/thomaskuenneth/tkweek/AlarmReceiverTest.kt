package com.thomaskuenneth.tkweek

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowPowerManager

@RunWith(RobolectricTestRunner::class)
class AlarmReceiverTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))

    @Test
    fun withNotificationsSwitchedOff_nothingIsPosted_andThePhoneMaySleepAgain() {
        notifications.setNotificationsEnabled(false)

        AlarmReceiver(Runnable::run).onReceive(context, Intent())

        assertEquals(0, notifications.size())
        assertFalse("The wake lock is still held", ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun withNotificationsSwitchedOn_thePhoneMaySleepAgain() {
        notifications.setNotificationsEnabled(true)

        AlarmReceiver(Runnable::run).onReceive(context, Intent())

        assertFalse("The wake lock is still held", ShadowPowerManager.getLatestWakeLock().isHeld)
    }
}
