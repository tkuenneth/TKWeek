package com.thomaskuenneth.tkweek

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShippedLicenseTest {

    private val page = JSONObject(
        ApplicationProvider.getApplicationContext<Context>().resources.openRawResource(R.raw.aboutlibraries)
            .bufferedReader().use { it.readText() },
    )

    @Test
    fun theLicencesPage_showsTheNoticesOfJakartaInject_besideItsLicense() {
        val texts = licenseTextsOf("jakarta.inject:jakarta.inject-api")
        val noticesInTheLibraries = checkNotNull(javaClass.classLoader).getResources("META-INF/NOTICE.md").toList().map { it.readText() }

        assertTrue("The Apache License is missing", texts.any { "Apache License" in it && "TERMS AND CONDITIONS" in it })
        assertTrue("The notices are missing or outdated", texts.any { it.startsWith("# Notices for Eclipse Jakarta") && it in noticesInTheLibraries })
    }

    private fun licenseTextsOf(uniqueId: String): List<String> {
        val libraries = page.getJSONArray("libraries").let { all -> List(all.length(), all::getJSONObject) }
        val hashes = libraries.single { it.getString("uniqueId") == uniqueId }.getJSONArray("licenses")
        return List(hashes.length()) { page.getJSONObject("licenses").getJSONObject(hashes.getString(it)).getString("content") }
    }
}
