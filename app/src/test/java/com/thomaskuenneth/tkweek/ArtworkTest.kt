package com.thomaskuenneth.tkweek

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArtworkTest {

    @get:Rule
    val output = TemporaryFolder()

    @Test
    fun theScript_writesTheCommittedGraphics_byteForByte() {
        listOf(PYTHON, "rsvg-convert", "magick").forEach { tool ->
            assumeTrue("$tool is not available", isAvailable(tool))
        }

        val process = ProcessBuilder(
            PYTHON, "-I", File("../artwork/render_graphics.py").path, output.root.path
        ).redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader().readText()
        assertEquals("The script failed: $log", 0, process.waitFor())

        listOf(FEATURE_GRAPHIC, GITHUB_PREVIEW).forEach { name ->
            val written = File(output.root, name)
            assertTrue("The script does not write $name", written.isFile)
            assertArrayEquals(
                "$name differs from what the script writes",
                File("../$name").readBytes(), written.readBytes()
            )
        }
    }

    private fun isAvailable(tool: String) =
        runCatching { ProcessBuilder(tool, "--version").start().waitFor() == 0 }.getOrDefault(false)

    private companion object {
        const val PYTHON = "python3"
        const val FEATURE_GRAPHIC =
            "fastlane/metadata/android/en-US/images/featureGraphic.png"
        const val GITHUB_PREVIEW = "artwork/GitHub social media preview.png"
    }
}
