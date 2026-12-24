plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

android {
    namespace = "io.github.alarmanac.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.alarmanac.app"
        minSdk = 31
        targetSdk = 37
        versionCode = 10
        versionName = "0.6.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // A separate app ("Alarmanac Dev"), so a debug build installs next to the Play
            // version instead of replacing it. Its name is in src/debug/res.
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        // BuildConfig.DEBUG shows developer-only tools such as the briefing preview.
        buildConfig = true
    }
}

/**
 * Copies the repository's release notes (folder release-notes, one file per language) into
 * the app's assets for "What's new", so there is one source for the app and Play Console.
 */
abstract class CopyChangelogTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val notes: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val out = outputDir.get().asFile
        out.deleteRecursively()
        out.mkdirs()
        notes.get().asFile.copyRecursively(out.resolve("release-notes"))
    }
}

val copyChangelog = tasks.register<CopyChangelogTask>("copyChangelog") {
    notes.set(rootProject.layout.projectDirectory.dir("release-notes"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyChangelog, CopyChangelogTask::outputDir)
    }
}

room {
    // Exported schemas are committed so that future database migrations can be tested.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
/**
 * Writes the newest section of every release-notes file in the format Play Console
 * expects ("<en-US> … </en-US>"), to paste as the release notes of a new release.
 * Run `./gradlew playReleaseNotes`; the result is in build/play-release-notes.txt.
 */
tasks.register("playReleaseNotes") {
    val notes = rootProject.layout.projectDirectory.dir("release-notes").asFile
    val out = layout.buildDirectory.file("play-release-notes.txt")
    inputs.dir(notes)
    outputs.file(out)
    doLast {
        val text = notes.listFiles { f -> f.name.endsWith(".md") }!!.sortedBy { it.name }.joinToString("\n") { file ->
            val tag = file.name.removeSuffix(".md")
            val section = file.readText().lines()
                .dropWhile { !it.startsWith("## ") }.drop(1)
                .takeWhile { !it.startsWith("## ") }
                .joinToString("\n").trim()
                .replace(Regex("(?m)^- "), "• ")
            "<$tag>\n$section\n</$tag>"
        }
        out.get().asFile.writeText(text + "\n")
        println(out.get().asFile)
    }
}
