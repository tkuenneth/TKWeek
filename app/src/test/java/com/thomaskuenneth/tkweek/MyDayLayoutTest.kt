package com.thomaskuenneth.tkweek

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyDayLayoutTest {

    private lateinit var myDay: View

    @Before
    fun inflateMyDay() {
        val context: Context =
            ContextThemeWrapper(ApplicationProvider.getApplicationContext(), R.style.AppTheme)
        myDay = LayoutInflater.from(context).inflate(R.layout.myday, null)
    }

    @Test
    fun editingANote_isAPlainIconWithoutAContainer() {
        assertHasNoContainer(R.id.my_day_symbol_notes)
    }

    @Test
    fun deletingANote_isAPlainIconWithoutAContainer_enabledAndDisabled() {
        assertHasNoContainer(R.id.my_day_symbol_delete)
        myDay.findViewById<View>(R.id.my_day_symbol_delete).isEnabled = false
        assertHasNoContainer(R.id.my_day_symbol_delete)
    }

    private fun assertHasNoContainer(id: Int) {
        val button = myDay.findViewById<MaterialButton>(id)
        assertEquals(Color.TRANSPARENT, button.containerColor())
        assertEquals(0, button.strokeWidth)
    }
}
