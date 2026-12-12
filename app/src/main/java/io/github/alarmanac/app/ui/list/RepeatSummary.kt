package io.github.alarmanac.app.ui.list

import java.time.DayOfWeek
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY

/** How an alarm's repeat days are described in the list. Mapped to strings by the UI. */
sealed interface RepeatSummary {
    data object Once : RepeatSummary
    data object EveryDay : RepeatSummary
    data object Weekdays : RepeatSummary
    data object Weekends : RepeatSummary

    /** Any other combination, ordered from [firstDayOfWeek][repeatSummary]. */
    data class Days(val days: List<DayOfWeek>) : RepeatSummary
}

private val WEEKEND = setOf(SATURDAY, SUNDAY)
private val WEEKDAYS = DayOfWeek.entries.toSet() - WEEKEND

fun repeatSummary(days: Set<DayOfWeek>, firstDayOfWeek: DayOfWeek): RepeatSummary = when (days) {
    emptySet<DayOfWeek>() -> RepeatSummary.Once
    DayOfWeek.entries.toSet() -> RepeatSummary.EveryDay
    WEEKDAYS -> RepeatSummary.Weekdays
    WEEKEND -> RepeatSummary.Weekends
    else -> RepeatSummary.Days(weekStartingOn(firstDayOfWeek).filter { it in days })
}

/** The seven days of the week, starting on [firstDayOfWeek] (locale dependent). */
fun weekStartingOn(firstDayOfWeek: DayOfWeek): List<DayOfWeek> =
    List(7) { firstDayOfWeek.plus(it.toLong()) }
