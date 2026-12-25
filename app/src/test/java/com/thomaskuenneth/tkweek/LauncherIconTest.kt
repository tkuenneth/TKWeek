package com.thomaskuenneth.tkweek

import android.app.Application
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.VectorDrawable
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LauncherIconTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    @Config(sdk = [ANDROID_7])
    fun onAndroid7_theLauncherIconIsAVector() {
        assertTrue(launcherIcon() is VectorDrawable)
    }

    @Test
    @Config(sdk = [ANDROID_8])
    fun fromAndroid8_theLauncherIconIsAdaptive() {
        assertTrue(launcherIcon() is AdaptiveIconDrawable)
    }

    @Test
    @Config(sdk = [ANDROID_7, ANDROID_8])
    fun theSummaryNotification_showsTheLauncherIcon() {
        val notification = AlarmReceiver.createSummaryBuilder(context, 0).build()

        val shown = checkNotNull(notification.getLargeIcon()) { "The summary has no large icon" }.loadDrawable(context)

        assertEquals(launcherIcon().javaClass, shown?.javaClass)
    }

    private fun launcherIcon(): Drawable =
        checkNotNull(context.getDrawable(R.mipmap.ic_launcher)) { "There is no launcher icon" }

    private companion object {
        const val ANDROID_7 = 24
        const val ANDROID_8 = 26
    }
}
