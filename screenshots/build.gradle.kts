import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.awt.AlphaComposite
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.thomaskuenneth.tkweek.screenshots"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        testInstrumentationRunner = "com.thomaskuenneth.tkweek.screenshots.HiltTestRunner"
    }

    targetProjectPath = ":app"

    buildTypes {
        create("screenshots") {
            initWith(getByName("debug"))
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

androidComponents {
    beforeVariants { variant ->
        variant.enable = variant.buildType == "screenshots"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(project(":app"))
    implementation(libs.androidx.appcompat)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.junit)
    implementation(libs.androidx.espresso.core)
    implementation(libs.androidx.ui.test.junit4)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.window)
    implementation(libs.hilt.android)
    implementation(libs.hilt.android.testing)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
}

val storeScreenshotSequence = listOf(
    "module_list", "week", "my_day", "days_between_dates", "date_calculator",
    "events", "about_a_year", "calendar", "settings", "about",
)

val storeScreenshotAvds = listOf("Pixel_10", "Pixel_10_Pro_Fold", "Pixel_Tablet")

val storeGifNames = mapOf(
    "phone" to "screenshots.gif",
    "fold" to "screenshots_foldable.gif",
    "tablet" to "screenshots_tablet.gif"
)

val isWindows = org.gradle.internal.os.OperatingSystem.current().isWindows

val bashExecutable: String? by lazy {
    if (!isWindows) {
        "bash"
    } else {
        val gitDirectory = System.getenv("PATH").orEmpty().split(File.pathSeparator)
            .map { File(it, "git.exe") }.firstOrNull { it.isFile }?.parentFile?.parentFile
        listOfNotNull(
            gitDirectory?.resolve("bin/bash.exe"),
            File("C:/Program Files/Git/bin/bash.exe")
        ).firstOrNull { it.isFile }?.absolutePath
    }
}

val missingBash = "Git Bash was not found; it runs the helper scripts."

tasks.register("generateStoreScreenshots") {
    group = "screenshots"
    description = "Starts each of the AVDs ${storeScreenshotAvds.joinToString()} in turn, " +
        "captures and frames the store screenshots and rebuilds the docs GIF for every " +
        "device class."

    val rootDirectory = project.rootDir
    val buildDirectory = layout.buildDirectory.dir("store-screenshots").get().asFile
    val avds = storeScreenshotAvds
    val resolvedBash = bashExecutable
    val bashMissing = missingBash
    val bootAttempts = 3

    doLast {
        val bash = resolvedBash ?: throw GradleException(bashMissing)
        val withAvd = File(rootDirectory, "scripts/with_avd.sh").absolutePath.replace('\\', '/')
        val gradlew = File(rootDirectory, "gradlew").absolutePath.replace('\\', '/')
        check(File(withAvd).isFile) { "Missing scripts/with_avd.sh in ${rootDirectory.name}" }
        buildDirectory.mkdirs()
        val blankCaptures = File(buildDirectory, "blank-captures.txt")

        avds.forEach { avd ->
            var exitCode = -1
            for (attempt in 1..bootAttempts) {
                logger.lifecycle("Capturing on $avd")
                blankCaptures.delete()
                val process = ProcessBuilder(
                    bash, withAvd, avd, gradlew, "--console=plain",
                    ":screenshots:captureStoreScreenshots"
                ).directory(rootDirectory).redirectErrorStream(true).apply {
                    environment().entries.removeIf { it.value.isEmpty() }
                }.start()
                process.inputStream.bufferedReader().forEachLine { logger.lifecycle(it) }
                exitCode = process.waitFor()
                if (exitCode == 0 || !blankCaptures.isFile) break
                if (attempt < bootAttempts) {
                    logger.lifecycle("Captures came back blank, booting $avd again")
                }
            }
            if (exitCode != 0) {
                throw GradleException(
                    "Capturing the store screenshots on $avd failed (exit $exitCode)"
                )
            }
        }
    }
}

tasks.register("captureStoreScreenshots") {
    group = "screenshots"
    description = "Captures and frames the store screenshots on the emulator ANDROID_SERIAL " +
        "names (generateStoreScreenshots starts the emulators). The device class is detected " +
        "from the device's own screen."
    dependsOn(":app:uninstallScreenshots", ":app:installScreenshots", "installScreenshots")

    val rootDirectory = project.rootDir
    val rawDirectory = layout.buildDirectory.dir("store-screenshots/raw").get().asFile
    val buildDirectory = layout.buildDirectory.dir("store-screenshots").get().asFile
    val onWindows = isWindows
    val sequence = storeScreenshotSequence
    val gifNames = storeGifNames
    val resolvedBash = bashExecutable
    val bashMissing = missingBash

    doLast {
        fun runCommand(vararg command: String): String {
            val process = ProcessBuilder(*command).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            if (exitCode != 0) {
                throw GradleException(
                    "Command failed (exit $exitCode): ${command.joinToString(" ")}\n$output"
                )
            }
            return output.trim()
        }

        fun displaySize(layoutFile: File): Pair<Int, Int>? {
            val body = Regex("display\\s*\\{([^}]*)}").find(layoutFile.readText())
                ?.groupValues?.get(1) ?: return null
            val w = Regex("width\\s+(\\d+)").find(body)?.groupValues?.get(1)?.toInt()
            val h = Regex("height\\s+(\\d+)").find(body)?.groupValues?.get(1)?.toInt()
            return if (w == null || h == null) null else w to h
        }

        fun skinFor(width: Int, height: Int, sdkDirectory: String, avdName: String): File {
            val skinsRoot = File(sdkDirectory, "skins")
            val layouts = skinsRoot.listFiles().orEmpty().sortedBy { it.name }.flatMap { dir ->
                listOf(File(dir, "layout"), File(dir, "default/layout"))
            }.filter { it.isFile }
            val fitting = layouts.filter { displaySize(it) == width to height }
            check(fitting.isNotEmpty()) {
                "No emulator skin under $skinsRoot has a ${width}x$height display"
            }
            val avd = avdName.lowercase().replace(' ', '_')
            return (fitting.firstOrNull { layout ->
                val name = generateSequence(layout.parentFile) { it.parentFile }
                    .first { it.parentFile?.name == "skins" }.name
                avd.startsWith(name)
            } ?: fitting.first()).parentFile
        }

        fun parseSkinLayout(layoutFile: File): IntArray {
            val text = layoutFile.readText()
            val layoutsIndex = text.indexOf("layouts {")
            require(layoutsIndex >= 0) { "No 'layouts' block found in $layoutFile" }
            val layoutsSection = text.substring(layoutsIndex)

            val part2Body = checkNotNull(Regex("part2\\s*\\{([^}]*)}").find(layoutsSection)) {
                "No 'part2' block found in $layoutFile"
            }.groupValues[1]
            val deviceX = checkNotNull(Regex("x\\s+(\\d+)").find(part2Body)) {
                "No x position in the 'part2' block of $layoutFile"
            }.groupValues[1].toInt()
            val deviceY = checkNotNull(Regex("y\\s+(\\d+)").find(part2Body)) {
                "No y position in the 'part2' block of $layoutFile"
            }.groupValues[1].toInt()

            return intArrayOf(deviceX, deviceY)
        }

        fun readSkinImage(skinDir: File, name: String, bash: String): BufferedImage {
            val converted = File(rawDirectory.parentFile, "skin-${skinDir.name}-$name.png")
            runCommand(bash, "-lc", "magick '${File(skinDir, "$name.webp")}' '$converted'")
            return ImageIO.read(converted) ?: throw GradleException("Could not read $converted")
        }

        fun frameScreenshot(
            source: BufferedImage,
            sdkDirectory: String,
            avdName: String,
            bash: String
        ): BufferedImage {
            val skinDir = skinFor(source.width, source.height, sdkDirectory, avdName)
            val layoutValues = parseSkinLayout(File(skinDir, "layout"))
            val deviceX = layoutValues[0]
            val deviceY = layoutValues[1]

            val back = readSkinImage(skinDir, "back", bash)
            val mask = readSkinImage(skinDir, "mask", bash)

            val maskedSource = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_ARGB)
            val sg = maskedSource.createGraphics()
            sg.drawImage(source, 0, 0, source.width, source.height, null)
            sg.composite = AlphaComposite.DstOut
            sg.drawImage(mask, 0, 0, source.width, source.height, null)
            sg.dispose()

            val canvas = BufferedImage(back.width, back.height, BufferedImage.TYPE_INT_ARGB)
            val g = canvas.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.drawImage(back, 0, 0, null)
            g.drawImage(maskedSource, deviceX, deviceY, null)
            g.dispose()

            return canvas
        }

        fun isBlank(file: File): Boolean {
            val image = ImageIO.read(file)
                ?: throw GradleException("Could not read the capture ${file.name}")
            val colours = mutableSetOf<Int>()
            var y = image.height * 8 / 100
            val bottom = image.height * 92 / 100
            while (y < bottom && colours.size < 16) {
                var x = 0
                while (x < image.width && colours.size < 16) {
                    colours.add(image.getRGB(x, y))
                    x += 4
                }
                y += 4
            }
            return colours.size < 16
        }

        val sdkDir = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
            ?: throw GradleException("Set ANDROID_HOME (or ANDROID_SDK_ROOT) to your Android SDK location")
        val adbName = if (onWindows) "adb.exe" else "adb"
        val adb = File(sdkDir, "platform-tools/$adbName").absolutePath
        val appId = "com.thomaskuenneth.tkweek"
        val testAppId = "com.thomaskuenneth.tkweek.screenshots"
        val runner = "com.thomaskuenneth.tkweek.screenshots.HiltTestRunner"

        val bash = resolvedBash ?: throw GradleException(bashMissing)
        val gifScript = File(rootDirectory, "scripts/create_gif.sh")
        val foldableScript = File(rootDirectory, "scripts/open_foldable.sh")
        check(gifScript.isFile) { "Missing scripts/create_gif.sh in ${rootDirectory.name}" }
        check(foldableScript.isFile) { "Missing scripts/open_foldable.sh in ${rootDirectory.name}" }
        val magickProbe = ProcessBuilder(bash, "-lc", "command -v magick")
            .redirectErrorStream(true).start()
        check(magickProbe.waitFor() == 0) {
            "ImageMagick is not on the PATH. The GIF scripts need its 'magick' command - " +
                "install it (winget install ImageMagick.ImageMagick) and run this task again."
        }

        runCommand(bash, foldableScript.absolutePath.replace('\\', '/'))

        val avdName = runCommand(adb, "shell", "getprop", "ro.boot.qemu.avd_name")

        val instrumentOutput = runCommand(
            adb, "shell", "am", "instrument", "-w",
            "-e", "class", "com.thomaskuenneth.tkweek.screenshots.StoreScreenshotTest",
            "$testAppId/$runner"
        )
        if (!instrumentOutput.contains("OK (")) {
            throw GradleException("StoreScreenshotTest did not pass:\n$instrumentOutput")
        }

        rawDirectory.deleteRecursively()
        rawDirectory.mkdirs()
        runCommand(
            adb, "pull",
            "/sdcard/Android/data/$appId/files/store-screenshots/.",
            rawDirectory.absolutePath
        )

        val rawFiles = rawDirectory.listFiles()?.toList().orEmpty()
        check(rawFiles.isNotEmpty()) {
            "No screenshots found under ${rawDirectory.relativeTo(rootDirectory)} - did StoreScreenshotTest run?"
        }
        val blankCaptures = rawFiles.filter { it.extension == "png" && isBlank(it) }
        if (blankCaptures.isNotEmpty()) {
            File(buildDirectory, "blank-captures.txt")
                .writeText(blankCaptures.joinToString("\n") { it.name })
            throw GradleException(
                "The captures came back blank, so the committed store screenshots were left " +
                    "alone. The emulator's graphics service most likely died - check " +
                    "'adb logcat' for android.hardware crashes."
            )
        }

        val deviceClassFile = rawFiles.firstOrNull { it.name == "device-class.txt" }
            ?: throw GradleException("Missing device-class.txt - did StoreScreenshotTest run?")
        val deviceType = deviceClassFile.readText().trim()
        val isPhone = deviceType == "phone"
        val outputDirName = when (deviceType) {
            "phone" -> "phoneScreenshots"
            "fold" -> "sevenInchScreenshots"
            "tablet" -> "tenInchScreenshots"
            else -> throw GradleException(
                "No output folder configured for device class '$deviceType' yet"
            )
        }

        val namesForDevice = if (isPhone) sequence else sequence.drop(1)
        val firstRawIndex = if (isPhone) 0 else 1
        val outputDir = File(rootDirectory, "fastlane/metadata/android/en-US/images/$outputDirName")
        outputDir.mkdirs()

        namesForDevice.forEachIndexed { position, name ->
            val rawIndex = firstRawIndex + position
            val rawFile = rawFiles.firstOrNull { it.name.startsWith("%02d_".format(rawIndex)) }
                ?: throw GradleException("Missing captured screenshot for '$name' (index $rawIndex)")

            val framed = frameScreenshot(ImageIO.read(rawFile), sdkDir, avdName, bash)
            val outputFile = File(outputDir, "%02d.png".format(position + 1))
            ImageIO.write(framed, "png", outputFile)
            logger.lifecycle("Wrote ${outputFile.relativeTo(rootDirectory)}")
        }

        gifNames[deviceType]?.let { gifName ->
            val gifFile = File(rootDirectory, "docs/assets/$gifName")
            runCommand(
                bash, gifScript.absolutePath.replace('\\', '/'),
                outputDir.absolutePath.replace('\\', '/'),
                gifFile.absolutePath.replace('\\', '/')
            )
            logger.lifecycle("Wrote ${gifFile.relativeTo(rootDirectory)}")
        }
    }
}

project(":app").tasks.matching { it.name == "installScreenshots" }.configureEach { mustRunAfter(":app:uninstallScreenshots") }
