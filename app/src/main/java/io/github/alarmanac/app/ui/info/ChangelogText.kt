package io.github.alarmanac.app.ui.info

/**
 * Removes level-2 sections ("## ...") that have no content before the next level-2
 * heading or the end of the text, such as an empty "## [Unreleased]". The repository's
 * CHANGELOG.md keeps that section (Keep a Changelog); the app does not need to show it.
 */
fun withoutEmptySections(markdown: String): String {
    val lines = markdown.lines()
    val kept = mutableListOf<String>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        if (line.startsWith("## ")) {
            var end = i + 1
            while (end < lines.size && !lines[end].startsWith("## ")) end++
            val empty = lines.subList(i + 1, end).all { it.isBlank() }
            if (empty) {
                i = end
                continue
            }
        }
        kept += line
        i++
    }
    return kept.joinToString("\n")
}

/** One block of the changelog as the "What's new" screen shows it. */
sealed interface ChangelogBlock {
    /** A version heading ("## [0.1.0] - 2026-12-13" becomes "0.1.0 - 2026-12-13"). */
    data class Version(val text: String) : ChangelogBlock

    /** A group heading inside a version, such as "Added". */
    data class Group(val text: String) : ChangelogBlock

    data class Bullet(val text: String) : ChangelogBlock

    data class Paragraph(val text: String) : ChangelogBlock
}

/**
 * Turns the small Markdown subset used in CHANGELOG.md into blocks. Only the version
 * sections are kept: the file title and the introduction are for developers. Empty
 * sections are dropped (see [withoutEmptySections]). Wrapped lines of a bullet or a
 * paragraph are joined; links keep only their text; `code` marks are kept for the
 * screen to style.
 */
fun parseChangelog(markdown: String): List<ChangelogBlock> {
    val blocks = mutableListOf<ChangelogBlock>()
    var current: StringBuilder? = null
    var currentIsBullet = false
    var inVersions = false

    fun flush() {
        val text = current?.toString()?.let(::inline) ?: return
        blocks += if (currentIsBullet) ChangelogBlock.Bullet(text) else ChangelogBlock.Paragraph(text)
        current = null
    }

    for (raw in withoutEmptySections(markdown).lines()) {
        val line = raw.trimEnd()
        when {
            line.startsWith("## ") -> {
                flush()
                inVersions = true
                blocks += ChangelogBlock.Version(inline(line.removePrefix("## ")))
            }
            !inVersions -> Unit
            line.startsWith("### ") -> {
                flush()
                blocks += ChangelogBlock.Group(inline(line.removePrefix("### ")))
            }
            line.startsWith("- ") -> {
                flush()
                current = StringBuilder(line.removePrefix("- ").trim())
                currentIsBullet = true
            }
            line.isBlank() -> flush()
            current != null -> current!!.append(' ').append(line.trim())
            else -> {
                current = StringBuilder(line.trim())
                currentIsBullet = false
            }
        }
    }
    flush()
    return blocks
}

private val LINK = Regex("""\[([^\]]+)]\([^)]*\)""")
private val BRACKETED = Regex("""\[([^\]]+)]""")

/** "[text](url)" becomes "text"; "[0.1.0]" becomes "0.1.0". */
private fun inline(text: String): String =
    text.replace(LINK, "$1").replace(BRACKETED, "$1")

/** Language files in the release-notes folder, by language code; English is the fallback. */
private val RELEASE_NOTES_FILES = mapOf(
    "it" to "it-IT",
    "es" to "es-ES",
    "fr" to "fr-FR",
    "de" to "de-DE",
    "pt" to "pt-BR",
)

/**
 * Asset path of the release notes shown in "What's new" for [locale] (the app language):
 * the file of that language, or the English one for any other language.
 */
fun releaseNotesAsset(locale: java.util.Locale): String =
    "release-notes/${RELEASE_NOTES_FILES[locale.language] ?: "en-US"}.md"
