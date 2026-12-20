package io.github.alarmanac.app.ui.info

import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesTest {

    // Unit tests run in the app module folder.
    private val folder = File("../release-notes")

    @Test
    fun assetFollowsTheAppLanguage() {
        assertEquals("release-notes/it-IT.md", releaseNotesAsset(Locale.ITALY))
        assertEquals("release-notes/pt-BR.md", releaseNotesAsset(Locale.forLanguageTag("pt-BR")))
        assertEquals("release-notes/de-DE.md", releaseNotesAsset(Locale.forLanguageTag("de-AT")))
        assertEquals("release-notes/en-US.md", releaseNotesAsset(Locale.UK))
    }

    @Test
    fun otherLanguages_fallBackToEnglish() {
        assertEquals("release-notes/en-US.md", releaseNotesAsset(Locale.JAPAN))
    }

    @Test
    fun everyLanguageFile_existsAndHasTheSameVersions() {
        val english = versions(File(folder, "en-US.md"))
        assertTrue(english.isNotEmpty())
        for (tag in listOf("it-IT", "es-ES", "fr-FR", "de-DE", "pt-BR")) {
            assertEquals(tag, english, versions(File(folder, "$tag.md")))
        }
    }

    @Test
    fun newestNotes_matchTheNewestChangelogVersion() {
        val changelog = File("../CHANGELOG.md").readLines().first { it.startsWith("## [") && !it.contains("Unreleased") }
        assertEquals(changelog, versions(File(folder, "en-US.md")).first())
    }

    @Test
    fun everyVersion_hasText() {
        for (file in folder.listFiles { f -> f.name.endsWith(".md") }!!) {
            val blocks = parseChangelog(file.readText())
            val versions = blocks.count { it is ChangelogBlock.Version }
            val texts = blocks.count { it is ChangelogBlock.Bullet || it is ChangelogBlock.Paragraph }
            assertTrue(file.name, versions > 0 && texts >= versions)
        }
    }

    private fun versions(file: File) = file.readLines().filter { it.startsWith("## [") }
}
