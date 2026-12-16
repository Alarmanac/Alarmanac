package io.github.alarmanac.app.ui.theme

import androidx.compose.ui.graphics.Color
import io.github.alarmanac.app.data.AlarmColor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmColorsTest {

    @Test
    fun everyColor_hasReadableTextInLightAndDarkTheme() {
        val failures = mutableListOf<String>()
        for (dark in listOf(false, true)) {
            for (color in AlarmColor.entries) {
                val tint = color.tint(dark)
                listOf(
                    "onContainer" to contrast(tint.onContainer, tint.container),
                    "onContainerVariant" to contrast(tint.onContainerVariant, tint.container),
                    "accent on container" to contrast(tint.accent, tint.container),
                    "onAccent" to contrast(tint.onAccent, tint.accent),
                ).forEach { (pair, ratio) ->
                    if (ratio < WCAG_AA) failures += "$color dark=$dark $pair: ${"%.2f".format(ratio)}"
                }
            }
        }
        assertTrue("Below 4.5:1: $failures", failures.isEmpty())
    }

    @Test
    fun lightAndDarkShades_areDifferent() {
        for (color in AlarmColor.entries) {
            assertTrue(color.tint(dark = false).container != color.tint(dark = true).container)
        }
    }

    @Test
    fun containers_areLightInLightThemeAndDarkInDarkTheme() {
        for (color in AlarmColor.entries) {
            assertTrue("$color light", luminance(color.tint(dark = false).container) > 0.5)
            assertTrue("$color dark", luminance(color.tint(dark = true).container) < 0.2)
        }
    }

    @Test
    fun keys_roundTrip_andUnknownKeysMeanNoColor() {
        for (color in AlarmColor.entries) assertEquals(color, AlarmColor.fromKey(color.key))
        assertEquals(AlarmColor.entries.size, AlarmColor.entries.map { it.key }.toSet().size)
        assertNull(AlarmColor.fromKey(null))
        assertNull(AlarmColor.fromKey("ultraviolet"))
        assertNull(AlarmColor.fromKey("RED"))
    }

    @Test
    fun paletteHasEightColors() {
        assertEquals(8, AlarmColor.entries.size)
    }

    /** WCAG 2.x contrast ratio, computed here so that the test does not trust the code under test. */
    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun luminance(color: Color): Double {
        fun channel(c: Float): Double =
            if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private companion object {
        const val WCAG_AA = 4.5
    }
}
