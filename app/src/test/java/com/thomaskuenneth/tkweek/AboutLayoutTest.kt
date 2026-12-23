package com.thomaskuenneth.tkweek

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import androidx.appcompat.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AboutLayoutTest {

    private lateinit var openSourceLicenses: MaterialButton
    private lateinit var sourceCode: MaterialButton

    @Before
    fun layOutTheAboutPage() {
        val context: Context =
            ContextThemeWrapper(ApplicationProvider.getApplicationContext(), R.style.AppTheme)
        val about = LayoutInflater.from(context).inflate(R.layout.about, null)
        about.measure(
            MeasureSpec.makeMeasureSpec(WIDTH, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(HEIGHT, MeasureSpec.EXACTLY)
        )
        about.layout(0, 0, WIDTH, HEIGHT)
        openSourceLicenses = about.findViewById(R.id.about_open_source_licenses)
        sourceCode = about.findViewById(R.id.about_source_code)
    }

    @Test
    fun openSourceLicenses_comesBeforeSourceCode_onScreenAndForScreenReaders() {
        assertTrue(openSourceLicenses.bottom <= sourceCode.top)
        assertTrue(openSourceLicenses.positionInParent() < sourceCode.positionInParent())
    }

    @Test
    fun openSourceLicenses_isTheOnlyEmphasisedButton_andTonal() {
        assertEquals(
            MaterialColors.getColor(
                openSourceLicenses,
                com.google.android.material.R.attr.colorSecondaryContainer
            ),
            openSourceLicenses.containerColor()
        )
        assertEquals(0, openSourceLicenses.strokeWidth)
        assertEquals(Color.TRANSPARENT, sourceCode.containerColor())
    }

    private fun View.positionInParent() =
        (parent as ViewGroup).indexOfChild(this)

    private fun MaterialButton.containerColor() =
        checkNotNull(backgroundTintList) { "The button has no container colour" }
            .getColorForState(drawableState, Color.MAGENTA)

    private companion object {
        const val WIDTH = 1080
        const val HEIGHT = 2400
    }
}
