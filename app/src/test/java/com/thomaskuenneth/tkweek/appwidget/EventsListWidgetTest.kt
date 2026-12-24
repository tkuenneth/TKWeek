package com.thomaskuenneth.tkweek.appwidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.thomaskuenneth.tkweek.R
import com.thomaskuenneth.tkweek.adapter.AnnualEventsListAdapter
import com.thomaskuenneth.tkweek.types.Event
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBroadcastPendingResult

private const val UPDATE_TIMEOUT_SECONDS = 10L

@RunWith(RobolectricTestRunner::class)
class EventsListWidgetTest {

    class EmptyWidgetProvider : AppWidgetProvider()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val widgets = shadowOf(AppWidgetManager.getInstance(context))
    private val receiver = EventsListWidget()

    @Before
    fun register() {
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(AppWidgetManager.ACTION_APPWIDGET_UPDATE),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    @After
    fun unregister() {
        context.unregisterReceiver(receiver)
    }

    @Test
    fun theUpdateReportsBackOnlyOnceTheWidgetShowsTheNextEvents() {
        val widgetId = createEmptyWidget()
        val shownAtTheEnd = CompletableFuture<List<String>>()

        EventsListWidget.updateWidgets(
            context, AppWidgetManager.getInstance(context), intArrayOf(widgetId)
        ) {
            shownAtTheEnd.complete(eventsShownBy(widgetId))
        }

        val shown = shownAtTheEnd.get(UPDATE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        val known = descriptions()
        assertTrue("$shown", shown.all { it in known })
    }

    @Test
    fun aBroadcastedUpdateKeepsTheBroadcastOpen_andFinishesIt() {
        val widgetId = createEmptyWidget()

        context.sendBroadcast(
            Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .setPackage(context.packageName)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
        )
        shadowOf(Looper.getMainLooper()).idle()

        val broadcast = shadowOf(receiver)
        assertTrue("The update did not keep the broadcast open", broadcast.wentAsync())
        val pendingResult: ShadowBroadcastPendingResult =
            Shadow.extract(broadcast.originalPendingResult)
        pendingResult.future.get(UPDATE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    private fun createEmptyWidget() = widgets.createWidget(
        EmptyWidgetProvider::class.java, R.layout.events_list_widget_layout
    )

    private fun eventsShownBy(widgetId: Int) =
        listOf(R.id.text_1l, R.id.text_2l, R.id.text_3l, R.id.text_4l).map {
            widgets.getViewFor(widgetId).findViewById<TextView>(it).text.toString()
        }

    private fun descriptions(): Set<String> {
        val adapter = AnnualEventsListAdapter.create(context, null)
        return (0 until adapter.count).mapTo(mutableSetOf()) {
            adapter.getDescription(adapter.getItem(it) as Event, context)
        }
    }
}
