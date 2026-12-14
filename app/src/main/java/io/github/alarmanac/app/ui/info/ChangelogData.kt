package io.github.alarmanac.app.ui.info

import android.icu.text.PluralRules
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.util.Locale

/** Named entries of the "What's new" screen's data file (made with tools/PackData.java). */
class ChangelogData(private val entries: Map<String, ByteArray>) {

    fun bytes(name: String): ByteArray? = entries[name]

    /**
     * The count message for [count] in [locale]; [category] is the plural form for
     * [count] ("one", "many", "other"...), see [pluralCategory].
     */
    fun countText(count: Int, locale: Locale, category: String): String? {
        val language = if (entries.keys.any { it.startsWith("${locale.language}.") }) locale.language else "en"
        val template = entries["$language.$category"] ?: entries["$language.other"] ?: return null
        return String.format(locale, template.toString(Charsets.UTF_8), count)
    }

    companion object {
        fun pluralCategory(count: Int, locale: Locale): String =
            PluralRules.forLocale(locale).select(count.toDouble())

        const val ASSET = "changelog.bin"
        private val KEY = "Alarmanac".toByteArray()

        fun read(scrambled: ByteArray): ChangelogData {
            val bytes = ByteArray(scrambled.size) { i -> (scrambled[i].toInt() xor KEY[i % KEY.size].toInt()).toByte() }
            val input = DataInputStream(ByteArrayInputStream(bytes))
            val entries = buildMap {
                repeat(input.readInt()) {
                    val name = input.readUTF()
                    val value = ByteArray(input.readInt())
                    input.readFully(value)
                    put(name, value)
                }
            }
            return ChangelogData(entries)
        }
    }
}
