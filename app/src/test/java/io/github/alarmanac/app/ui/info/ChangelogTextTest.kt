package io.github.alarmanac.app.ui.info

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangelogTextTest {

    @Test
    fun emptyUnreleasedSectionIsRemoved() {
        val input = "# Changelog\n\nIntro.\n\n## [Unreleased]\n\n## [0.1.0] - 2026-12-13\n\nFirst version.\n"
        val expected = "# Changelog\n\nIntro.\n\n## [0.1.0] - 2026-12-13\n\nFirst version.\n"
        assertEquals(expected, withoutEmptySections(input))
    }

    @Test
    fun unreleasedSectionWithEntriesIsKept() {
        val input = "## [Unreleased]\n\n- Fix.\n\n## [0.1.0]\n\nFirst.\n"
        assertEquals(input, withoutEmptySections(input))
    }

    @Test
    fun subsectionsCountAsContent() {
        val input = "## [0.1.0]\n\n### Added\n\n- Alarms.\n"
        assertEquals(input, withoutEmptySections(input))
    }

    @Test
    fun parseKeepsOnlyVersionsAndJoinsWrappedLines() {
        val input = """
            # Changelog

            Intro with a [link](https://example.org).

            ## [Unreleased]

            ## [0.1.0] - 2026-12-13

            First version (MVP).

            ### Added

            - Alarm list with time,
              repeat days and label.
            - Exact alarms with `setAlarmClock`.
            - See [the docs](https://example.org/docs).
        """.trimIndent()
        val expected = listOf(
            ChangelogBlock.Version("0.1.0 - 2026-12-13"),
            ChangelogBlock.Paragraph("First version (MVP)."),
            ChangelogBlock.Group("Added"),
            ChangelogBlock.Bullet("Alarm list with time, repeat days and label."),
            ChangelogBlock.Bullet("Exact alarms with `setAlarmClock`."),
            ChangelogBlock.Bullet("See the docs."),
        )
        assertEquals(expected, parseChangelog(input))
    }

    @Test
    fun parseHandlesWindowsLineEndings() {
        val input = "## [0.1.0]\r\n\r\n- One,\r\n  two.\r\n"
        assertEquals(
            listOf(ChangelogBlock.Version("0.1.0"), ChangelogBlock.Bullet("One, two.")),
            parseChangelog(input),
        )
    }

    @Test
    fun emptyLastSectionIsRemoved() {
        val input = "## [0.1.0]\n\nFirst.\n\n## [0.0.1]\n\n"
        assertEquals("## [0.1.0]\n\nFirst.\n", withoutEmptySections(input))
    }
}
