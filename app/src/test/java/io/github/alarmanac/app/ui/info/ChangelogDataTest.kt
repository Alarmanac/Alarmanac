package io.github.alarmanac.app.ui.info

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.util.Locale
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogDataTest {

    /** Same format as tools/PackData.java. */
    private fun pack(vararg entries: Pair<String, ByteArray>): ByteArray {
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).run {
            writeInt(entries.size)
            entries.forEach { (name, bytes) ->
                writeUTF(name)
                writeInt(bytes.size)
                write(bytes)
            }
        }
        val key = "Alarmanac".toByteArray()
        return buffer.toByteArray().mapIndexed { i, b -> (b.toInt() xor key[i % key.size].toInt()).toByte() }.toByteArray()
    }

    private val data = ChangelogData.read(
        pack(
            "1" to byteArrayOf(1, 2, 3),
            "en.one" to "%d tap".toByteArray(),
            "en.other" to "%d taps".toByteArray(),
            "it.one" to "%d tocco".toByteArray(),
            "it.other" to "%d tocchi".toByteArray(),
        ),
    )

    @Test
    fun readsEntries() {
        assertArrayEquals(byteArrayOf(1, 2, 3), data.bytes("1"))
        assertNull(data.bytes("2"))
    }

    @Test
    fun countText_usesLanguageAndPluralForm() {
        assertEquals("1 tap", data.countText(1, Locale.ENGLISH, "one"))
        assertEquals("5 tocchi", data.countText(5, Locale.ITALIAN, "other"))
        // Missing form: "other" is used.
        assertEquals("5 tocchi", data.countText(5, Locale.ITALIAN, "many"))
        // Missing language: English is used.
        assertEquals("2 taps", data.countText(2, Locale.GERMAN, "other"))
    }

    @Test
    fun bundledFile_hasPicturesAndTextsInBothLanguages() {
        val bundled = ChangelogData.read(File("src/main/assets/${ChangelogData.ASSET}").readBytes())
        listOf("1", "2", "3", "4").forEach { assertNotNull(it, bundled.bytes(it)) }
        assertTrue(bundled.countText(16, Locale.ENGLISH, "other")!!.contains("16"))
        assertTrue(bundled.countText(16, Locale.ITALIAN, "other")!!.contains("16"))
        assertTrue(bundled.countText(1, Locale.ITALIAN, "one")!!.contains("1"))
    }
}
