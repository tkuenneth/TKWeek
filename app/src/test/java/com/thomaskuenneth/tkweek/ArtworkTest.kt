package com.thomaskuenneth.tkweek

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArtworkTest {

    @get:Rule
    val output = TemporaryFolder()

    @Test
    fun theGraphicsScript_writesTheCommittedFiles_byteForByte() {
        assertWriteTheCommittedFiles(
            "render_graphics.py",
            listOf(
                "fastlane/metadata/android/en-US/images/featureGraphic.png",
                "artwork/GitHub social media preview.png",
            ),
        )
    }

    @Test
    fun theAppIconScript_writesTheCommittedFiles_byteForByte() {
        assertWriteTheCommittedFiles(
            "render_app_icon.py",
            listOf(
                "app/src/main/res/drawable/custom_list_item.xml",
                "app/src/main/res/drawable/list_activated_background.xml",
                "app/src/main/res/drawable/rounded_background_bottom.xml",
                "app/src/main/res/drawable/rounded_background_top.xml",
                "app/src/main/res/drawable/widget_background.xml",
                "app/src/main/res/drawable/ic_launcher_foreground.xml",
                "app/src/main/res/drawable/ic_tkweek_monochrome.xml",
                "app/src/main/res/drawable/ic_tkweek_no_gradients.xml",
                "app/src/main/res/drawable/ic_tkweek_one_sheet_no_gradients.xml",
                "app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml",
                "app/src/main/res/mipmap-anydpi/ic_launcher.xml",
                "app/src/main/res/values/ic_launcher_background.xml",
                "artwork/TKWeek_no_gradients.svg",
                "artwork/TKWeek_monochrome.svg",
                ".idea/icon.svg",
                "docs/favicon.svg",
                "fastlane/metadata/android/en-US/images/icon.png",
            ),
        )
    }

    private fun assertWriteTheCommittedFiles(script: String, files: List<String>) {
        listOf(PYTHON, "rsvg-convert", "magick").forEach { assumeTrue("$it is not available", isAvailable(it)) }

        val process = ProcessBuilder(PYTHON, "-I", File("../artwork/$script").path, output.root.path)
            .redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader().readText()
        assertEquals("$script failed: $log", 0, process.waitFor())

        val written = output.root.walkTopDown().filter { it.isFile }.map { it.relativeTo(output.root).invariantSeparatorsPath }
        assertEquals("$script writes other files", files.toSet(), written.toSet())
        files.forEach { file ->
            assertArrayEquals("$file differs from what $script writes", File(output.root, file).readBytes(), File("../$file").readBytes())
        }
    }

    private fun isAvailable(tool: String) =
        runCatching { ProcessBuilder(tool, "--version").start().waitFor() == 0 }.getOrDefault(false)

    private companion object {
        const val PYTHON = "python3"
    }
}
