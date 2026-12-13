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
    fun emptyLastSectionIsRemoved() {
        val input = "## [0.1.0]\n\nFirst.\n\n## [0.0.1]\n\n"
        assertEquals("## [0.1.0]\n\nFirst.\n", withoutEmptySections(input))
    }
}
