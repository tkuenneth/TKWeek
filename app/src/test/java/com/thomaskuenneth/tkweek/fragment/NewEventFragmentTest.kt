package com.thomaskuenneth.tkweek.fragment

import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.CheckBox
import android.widget.DatePicker
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.BundleCompat
import com.thomaskuenneth.tkweek.R
import com.thomaskuenneth.tkweek.types.Event
import com.thomaskuenneth.tkweek.util.Helper.DATE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar

private const val DESCRIPTION = "Moon party"
private const val YEAR = 2019
private const val MONTH = Calendar.MARCH
private const val DAY = 14
private const val CHANGED_DESCRIPTION = "Sun party"
private const val CHANGED_YEAR = 2027
private const val CHANGED_MONTH = Calendar.JUNE
private const val CHANGED_DAY = 21

@RunWith(RobolectricTestRunner::class)
class NewEventFragmentTest {

    private lateinit var activity: AppCompatActivity
    private var result: Bundle? = null

    @Before
    fun setUp() {
        val controller = Robolectric.buildActivity(AppCompatActivity::class.java)
        activity = controller.get()
        activity.setTheme(R.style.AppTheme)
        controller.setup()
        activity.supportFragmentManager.setFragmentResultListener(
            REQUEST_KEY_NEW_EVENT_FRAGMENT, activity
        ) { _, bundle -> result = bundle }
    }

    private fun show(fragment: NewEventFragment): AlertDialog {
        fragment.show(activity.supportFragmentManager, null)
        idle()
        return fragment.requireDialog() as AlertDialog
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun AlertDialog.title() =
        view<TextView>(androidx.appcompat.R.id.alertTitle).text.toString()

    private fun AlertDialog.description() = view<EditText>(R.id.new_event_descr)

    private fun AlertDialog.repeating() = view<CheckBox>(R.id.new_event_annually_repeating)

    private fun AlertDialog.date() = view<DatePicker>(R.id.new_event_date)

    private fun <T : View> AlertDialog.view(id: Int): T =
        checkNotNull(findViewById<T>(id))

    private fun AlertDialog.confirm(): Bundle {
        getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        return checkNotNull(result) { "The dialog returned nothing" }
    }

    private fun storedEvent() = Event(DESCRIPTION, YEAR, MONTH, DAY, false, true)

    @Test
    fun editing_showsTheStoredValues() {
        val dialog = show(NewEventFragment.forEditing(storedEvent()))

        assertEquals(activity.getString(R.string.edit_event), dialog.title())
        assertEquals(DESCRIPTION, dialog.description().text.toString())
        assertTrue(dialog.repeating().isChecked)
        assertEquals(YEAR, dialog.date().year)
        assertEquals(MONTH, dialog.date().month)
        assertEquals(DAY, dialog.date().dayOfMonth)
    }

    @Test
    fun editing_returnsTheNewValuesTogetherWithTheOldEvent() {
        val dialog = show(NewEventFragment.forEditing(storedEvent()))
        dialog.description().setText(CHANGED_DESCRIPTION)
        dialog.repeating().isChecked = false
        dialog.date().updateDate(CHANGED_YEAR, CHANGED_MONTH, CHANGED_DAY)

        val returned = dialog.confirm()

        assertEquals(CHANGED_DESCRIPTION, returned.getString(DESCR))
        assertFalse(returned.getBoolean(ANNUALLY_REPEATING))
        val date = GregorianCalendar().apply { time = checkNotNull(returned.getSerializable(DATE, Date::class.java)) }
        assertEquals(CHANGED_YEAR, date[Calendar.YEAR])
        assertEquals(CHANGED_MONTH, date[Calendar.MONTH])
        assertEquals(CHANGED_DAY, date[Calendar.DAY_OF_MONTH])
        val original = checkNotNull(BundleCompat.getParcelable(returned, EVENT, Event::class.java))
        assertEquals(DESCRIPTION, original.descr)
        assertEquals(YEAR, original.year)
    }

    @Test
    fun aNewEvent_startsEmptyAndNamesNoOldEvent() {
        val dialog = show(NewEventFragment())

        assertEquals(activity.getString(R.string.new_event), dialog.title())
        assertEquals("", dialog.description().text.toString())
        assertFalse(dialog.repeating().isChecked)
        assertNull(BundleCompat.getParcelable(dialog.confirm(), EVENT, Event::class.java))
    }
}
