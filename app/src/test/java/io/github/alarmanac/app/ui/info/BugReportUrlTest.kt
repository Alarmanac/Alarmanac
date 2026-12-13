package io.github.alarmanac.app.ui.info

import org.junit.Assert.assertEquals
import org.junit.Test

class BugReportUrlTest {

    @Test
    fun url_selectsTemplateAndEncodesFields() {
        val url = bugReportUrl(
            BugReportInfo(
                appVersion = "1.0 (1)",
                androidVersion = "17 (API 37)",
                device = "samsung SM-A576B",
                appLanguage = "it-IT",
            ),
        )
        assertEquals(
            "https://github.com/Alarmanac/Alarmanac/issues/new?template=bug_report.yml" +
                "&app-version=1.0+%281%29&android-version=17+%28API+37%29" +
                "&device=samsung+SM-A576B&app-language=it-IT",
            url,
        )
    }

    @Test
    fun url_escapesCharactersThatWouldBreakTheQuery() {
        val url = bugReportUrl(BugReportInfo("1&2", "a=b", "c#d", "e?f"))
        assertEquals(
            "https://github.com/Alarmanac/Alarmanac/issues/new?template=bug_report.yml" +
                "&app-version=1%262&android-version=a%3Db&device=c%23d&app-language=e%3Ff",
            url,
        )
    }
}
