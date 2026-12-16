package io.github.alarmanac.app.ui.theme

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.AlarmColor

/**
 * The shades of one [AlarmColor] for one theme (light or dark).
 *
 * Text drawn with [onContainer], [onContainerVariant] or [accent] on [container], and
 * [onAccent] on [accent], has at least the WCAG AA contrast for normal text (4.5:1);
 * `AlarmColorsTest` checks every pair.
 *
 * @property container background of a card or screen tinted with the color.
 * @property onContainer main text on [container].
 * @property onContainerVariant secondary text and icons on [container].
 * @property accent the color itself: picker swatch, buttons, highlights.
 * @property onAccent text and icons on [accent].
 */
data class AlarmTint(
    val container: Color,
    val onContainer: Color,
    val onContainerVariant: Color,
    val accent: Color,
    val onAccent: Color,
)

// Tones of each hue, as in Material 3 tonal palettes: light theme 90 / 10 / 30 / 40 / white,
// dark theme 30 / 90 / 80 / 80 / 20.
private val lightTints: Map<AlarmColor, AlarmTint> = mapOf(
    AlarmColor.RED to tint(0xFFFFDAD6, 0xFF410002, 0xFF93000A, 0xFFBA1A1A, 0xFFFFFFFF),
    AlarmColor.ORANGE to tint(0xFFFFDBC8, 0xFF321200, 0xFF753400, 0xFF994700, 0xFFFFFFFF),
    AlarmColor.YELLOW to tint(0xFFF9E287, 0xFF221B00, 0xFF524600, 0xFF6D5E00, 0xFFFFFFFF),
    AlarmColor.GREEN to tint(0xFFC4EFA9, 0xFF072100, 0xFF225106, 0xFF386A20, 0xFFFFFFFF),
    AlarmColor.TEAL to tint(0xFFB2F0E8, 0xFF00201D, 0xFF00504A, 0xFF006A63, 0xFFFFFFFF),
    AlarmColor.BLUE to tint(0xFFD8E2FF, 0xFF001A41, 0xFF004494, 0xFF005AC1, 0xFFFFFFFF),
    AlarmColor.PURPLE to tint(0xFFEADDFF, 0xFF21005D, 0xFF4F378B, 0xFF6750A4, 0xFFFFFFFF),
    AlarmColor.PINK to tint(0xFFFFD9E2, 0xFF3E001D, 0xFF7B2949, 0xFF984061, 0xFFFFFFFF),
)

private val darkTints: Map<AlarmColor, AlarmTint> = mapOf(
    AlarmColor.RED to tint(0xFF93000A, 0xFFFFDAD6, 0xFFFFB4AB, 0xFFFFB4AB, 0xFF690005),
    AlarmColor.ORANGE to tint(0xFF753400, 0xFFFFDBC8, 0xFFFFB68B, 0xFFFFB68B, 0xFF522300),
    AlarmColor.YELLOW to tint(0xFF524600, 0xFFF9E287, 0xFFDCC66E, 0xFFDCC66E, 0xFF393000),
    AlarmColor.GREEN to tint(0xFF225106, 0xFFC4EFA9, 0xFFA9D38F, 0xFFA9D38F, 0xFF0F3900),
    AlarmColor.TEAL to tint(0xFF00504A, 0xFFB2F0E8, 0xFF96D3CB, 0xFF96D3CB, 0xFF003733),
    AlarmColor.BLUE to tint(0xFF004494, 0xFFD8E2FF, 0xFFADC6FF, 0xFFADC6FF, 0xFF002E69),
    AlarmColor.PURPLE to tint(0xFF4F378B, 0xFFEADDFF, 0xFFD0BCFF, 0xFFD0BCFF, 0xFF381E72),
    AlarmColor.PINK to tint(0xFF7B2949, 0xFFFFD9E2, 0xFFFFB1C8, 0xFFFFB1C8, 0xFF5E1133),
)

private fun tint(container: Long, onContainer: Long, variant: Long, accent: Long, onAccent: Long) =
    AlarmTint(Color(container), Color(onContainer), Color(variant), Color(accent), Color(onAccent))

/** The shades of this color for a light ([dark] false) or dark theme. */
fun AlarmColor.tint(dark: Boolean): AlarmTint = (if (dark) darkTints else lightTints).getValue(this)

/**
 * The shades of this color for the current theme. Light or dark follows the theme's
 * background, so it also matches a forced light or dark theme.
 */
@Composable
@ReadOnlyComposable
fun AlarmColor.tint(): AlarmTint = tint(dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f)

/** The color's name, read by TalkBack in the picker. */
@get:StringRes
val AlarmColor.nameRes: Int
    get() = when (this) {
        AlarmColor.RED -> R.string.alarm_color_red
        AlarmColor.ORANGE -> R.string.alarm_color_orange
        AlarmColor.YELLOW -> R.string.alarm_color_yellow
        AlarmColor.GREEN -> R.string.alarm_color_green
        AlarmColor.TEAL -> R.string.alarm_color_teal
        AlarmColor.BLUE -> R.string.alarm_color_blue
        AlarmColor.PURPLE -> R.string.alarm_color_purple
        AlarmColor.PINK -> R.string.alarm_color_pink
    }
