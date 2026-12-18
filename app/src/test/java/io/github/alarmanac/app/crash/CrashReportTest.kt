package io.github.alarmanac.app.crash

import io.github.alarmanac.app.ui.info.BugReportInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.URLDecoder
import java.time.Duration
import java.time.Instant

class CrashReportTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val time = Instant.parse("2026-12-18T21:30:00Z")
    private val report = CrashReport(
        time = time,
        info = BugReportInfo("0.3.2 (5)", "17 (API 37)", "samsung SM-A576B", "it-IT"),
        thread = "main",
        stackTrace = "java.lang.IllegalStateException: boom\n\tat a.b.C.d(C.kt:1)\nCaused by: java.io.IOException\n\tat e.f.G.h(G.kt:2)",
    )

    @Test
    fun text_listsTheFactsThenTheStackTrace() {
        assertEquals(
            "Time: 2026-12-18T21:30:00Z\nApp version: 0.3.2 (5)\nAndroid version: 17 (API 37)\n" +
                "Device: samsung SM-A576B\nApp language: it-IT\nThread: main\n\n" + report.stackTrace,
            report.toText(),
        )
    }

    @Test
    fun parse_readsBackWhatToTextWrote() {
        assertEquals(report, parseCrashReport(report.toText()))
    }

    @Test
    fun parse_rejectsDamagedText() {
        assertNull(parseCrashReport(""))
        assertNull(parseCrashReport("garbage without facts"))
        assertNull(parseCrashReport("Time: not a time\nApp version: 1\n\ntrace"))
        assertNull(parseCrashReport("Time: 2026-12-18T21:30:00Z\n\ntrace")) // Facts missing.
    }

    @Test
    fun fresh_untilThirtyDaysOld() {
        assertTrue(report.isFresh(time))
        assertTrue(report.isFresh(time + Duration.ofDays(30)))
        assertFalse(report.isFresh(time + Duration.ofDays(30).plusSeconds(1)))
    }

    @Test
    fun fresh_toleratesAClockMovedBackByLessThanADay() {
        assertTrue(report.isFresh(time - Duration.ofHours(23)))
        assertFalse(report.isFresh(time - Duration.ofDays(2)))
    }

    @Test
    fun shorten_keepsShortTracesAndCutsLongOnesAtALineBreak() {
        assertEquals("abc", shortenStackTrace("abc", max = 10))
        val long = (1..100).joinToString("\n") { "\tat line$it" }
        val short = shortenStackTrace(long, max = 50)
        assertTrue(short.endsWith("\n… (shortened)"))
        val kept = short.removeSuffix("\n… (shortened)")
        assertTrue(kept.length <= 50)
        assertTrue(long.startsWith(kept + "\n"))
    }

    @Test
    fun githubUrl_fillsTheFormAndStaysShortForALongTrace() {
        val huge = report.copy(stackTrace = (1..5000).joinToString("\n") { "\tat x.Y.z$it(Y.kt:$it)" })
        val url = huge.githubUrl()
        assertTrue(url.startsWith("https://github.com/Alarmanac/Alarmanac/issues/new?template=bug_report.yml&what-happened="))
        assertTrue(url.contains("&app-version=0.3.2+%285%29"))
        val whatHappened = URLDecoder.decode(url.substringAfter("what-happened=").substringBefore("&"), "UTF-8")
        assertTrue(whatHappened.contains("… (shortened)"))
        // Browsers and GitHub handle links of this length; the full trace goes by email.
        assertTrue("URL length ${url.length}", url.length < 8000)
    }

    @Test
    fun email_subjectNamesTheVersion() {
        assertEquals("Alarmanac 0.3.2 (5) crash report", report.emailSubject())
        assertEquals("alarmanac@gmail.com", crashReportAddress)
    }

    @Test
    fun store_writesReadsAndDeletes() {
        val file = File(folder.root, "crash_report.txt")
        val store = CrashReportStore(file)
        assertNull(store.readFresh(time))
        store.write(report)
        assertEquals(report, store.readFresh(time))
        store.delete()
        assertFalse(file.exists())
    }

    @Test
    fun store_deletesAnOldOrDamagedReport() {
        val file = File(folder.root, "crash_report.txt")
        val store = CrashReportStore(file)
        store.write(report)
        assertNull(store.readFresh(time + Duration.ofDays(31)))
        assertFalse(file.exists())
        file.writeText("damaged")
        assertNull(store.readFresh(time))
        assertFalse(file.exists())
    }
}
