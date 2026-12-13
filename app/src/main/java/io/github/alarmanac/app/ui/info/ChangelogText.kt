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
