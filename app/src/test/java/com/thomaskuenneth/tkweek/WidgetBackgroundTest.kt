package com.thomaskuenneth.tkweek

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.color.MaterialColors
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetBackgroundTest {

    @Test
    fun everyWidget_isPaintedInTheContainerColourOfItsOwnTheme() {
        val context: Context = ApplicationProvider.getApplicationContext()
        listOf(
            R.layout.date_widget_layout,
            R.layout.week_info_widget,
            R.layout.events_list_widget_layout,
        ).forEach { layout ->
            val widget = LayoutInflater.from(context).inflate(layout, null)
            assertEquals(
                context.resources.getResourceEntryName(layout),
                MaterialColors.getColor(
                    widget,
                    com.google.android.material.R.attr.colorSecondaryContainer
                ),
                (widget.background as GradientDrawable).color?.defaultColor
            )
        }
    }
}
