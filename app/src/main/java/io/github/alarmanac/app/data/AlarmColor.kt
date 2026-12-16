package io.github.alarmanac.app.data

/**
 * Color the user gave an alarm, to tell alarms apart at a glance.
 *
 * Stored by [key], not as a color value, so that the shade can follow the light or dark
 * theme (see `ui/theme/AlarmColors.kt`) and change in later versions without a migration.
 * The order of the entries is the order of the picker.
 */
enum class AlarmColor(val key: String) {
    RED("red"),
    ORANGE("orange"),
    YELLOW("yellow"),
    GREEN("green"),
    TEAL("teal"),
    BLUE("blue"),
    PURPLE("purple"),
    PINK("pink"),
    ;

    companion object {
        /** The color stored as [key]; null for no color, or for a key this version does not know. */
        fun fromKey(key: String?): AlarmColor? = entries.firstOrNull { it.key == key }
    }
}
