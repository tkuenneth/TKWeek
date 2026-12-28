package com.thomaskuenneth.tkweek.types

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
class EventTest {

    @Test
    fun aParceledEvent_keepsEveryValue() {
        val event = Event(
            "Moon party", 2019, Calendar.MARCH, 14, true, true, 7, "Family", "an id", 3
        )
        val parcel = Parcel.obtain()
        event.writeToParcel(parcel, 0)
        parcel.setDataPosition(0)

        val restored = Event.CREATOR.createFromParcel(parcel)

        parcel.recycle()
        assertEquals(event.toString(), restored.toString())
    }
}
