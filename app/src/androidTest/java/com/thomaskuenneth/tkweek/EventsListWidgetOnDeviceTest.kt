package com.thomaskuenneth.tkweek

import android.Manifest
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import com.thomaskuenneth.tkweek.adapter.AnnualEventsListAdapter
import com.thomaskuenneth.tkweek.appwidget.EventsListWidget
import com.thomaskuenneth.tkweek.types.Event
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val HOST_ID = 4711
private const val UPDATE_TIMEOUT_SECONDS = 30L

@LargeTest
@RunWith(AndroidJUnit4::class)
class EventsListWidgetOnDeviceTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val firstEvent = CompletableFuture<String>()
    private val host = object : AppWidgetHost(context, HOST_ID) {
        override fun onCreateView(
            context: Context,
            appWidgetId: Int,
            appWidget: AppWidgetProviderInfo?
        ) = object : AppWidgetHostView(context) {
            override fun updateAppWidget(remoteViews: RemoteViews?) {
                super.updateAppWidget(remoteViews)
                findViewById<TextView>(R.id.text_1l)?.let {
                    firstEvent.complete(it.text.toString())
                }
            }
        }
    }

    @After
    fun removeTheHost() {
        instrumentation.runOnMainSync {
            host.stopListening()
            host.deleteHost()
        }
    }

    @Test
    fun aNewlyBoundWidget_isFilledWithTheNextEvent() {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, EventsListWidget::class.java)
        val widgetId = host.allocateAppWidgetId()
        instrumentation.runOnMainSync { host.startListening() }

        assertTrue("The widget was not bound", bind(manager, widgetId, provider))
        instrumentation.runOnMainSync {
            host.createView(context, widgetId, manager.getAppWidgetInfo(widgetId))
        }

        val shown = firstEvent.get(UPDATE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        val adapter = AnnualEventsListAdapter.create(context, null)
        val known = (0 until adapter.count).map {
            adapter.getDescription(adapter.getItem(it) as Event, context)
        }
        assertTrue("$shown", shown in known)
    }

    private fun bind(manager: AppWidgetManager, widgetId: Int, provider: ComponentName): Boolean {
        val automation = instrumentation.uiAutomation
        automation.adoptShellPermissionIdentity(Manifest.permission.BIND_APPWIDGET)
        return try {
            manager.bindAppWidgetIdIfAllowed(widgetId, provider)
        } finally {
            automation.dropShellPermissionIdentity()
        }
    }
}
