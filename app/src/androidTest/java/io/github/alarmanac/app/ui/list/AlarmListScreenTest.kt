package io.github.alarmanac.app.ui.list

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.ui.theme.tint
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class AlarmListScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun emptyStateAndAddButtonAreShown() {
        var addClicks = 0
        composeRule.setContent {
            AlarmanacTheme {
                AlarmListScreen(
                    uiState = AlarmListUiState(isLoading = false),
                    onAddAlarm = { addClicks++ },
                    onAlarmClick = {},
                    onEnabledChange = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.alarm_list_empty)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_add_alarm))
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, addClicks)

        composeRule.onNodeWithText(context.getString(R.string.alarm_list_empty_action)).performClick()
        assertEquals(2, addClicks)
    }

    @Test
    fun overflowMenu_showsOptionsReportBugInfo_andReportsClicks() {
        val clicked = mutableListOf<String>()
        composeRule.setContent {
            AlarmanacTheme {
                AlarmListScreen(
                    uiState = AlarmListUiState(isLoading = false),
                    onAddAlarm = {},
                    onAlarmClick = {},
                    onEnabledChange = { _, _ -> },
                    onOpenOptions = { clicked += "options" },
                    onReportBug = { clicked += "bug" },
                    onOpenInfo = { clicked += "info" },
                )
            }
        }

        val entries = listOf(
            R.string.menu_options to "options",
            R.string.menu_report_bug to "bug",
            R.string.menu_info to "info",
        )
        entries.forEach { (label, _) ->
            composeRule.onNodeWithContentDescription(context.getString(R.string.action_more_options)).performClick()
            entries.forEach { (shown, _) -> composeRule.onNodeWithText(context.getString(shown)).assertIsDisplayed() }
            composeRule.onNodeWithText(context.getString(label)).performClick()
        }

        assertEquals(listOf("options", "bug", "info"), clicked)
    }

    @Test
    fun alarmRow_showsLabelAndSummary_andReportsClicks() {
        var clickedId: Long? = null
        var toggled: Pair<Long, Boolean>? = null
        composeRule.setContent {
            AlarmanacTheme {
                AlarmListScreen(
                    uiState = AlarmListUiState(
                        isLoading = false,
                        alarms = listOf(Alarm(id = 5, hour = 7, minute = 30, label = "Work", enabled = false)),
                    ),
                    onAddAlarm = {},
                    onAlarmClick = { clickedId = it },
                    onEnabledChange = { id, enabled -> toggled = id to enabled },
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.repeat_once)).assertIsDisplayed()
        composeRule.onNodeWithText("Work").assertIsDisplayed().performClick()
        assertEquals(5L, clickedId)

        val switch = composeRule.onNode(
            hasContentDescription(
                context.getString(R.string.alarm_enabled_switch, ""),
                substring = true,
            ),
        )
        switch.assertIsOff().performClick()
        assertEquals(5L to true, toggled)
    }

    @Test
    fun longPress_startsSelection_withItsBar_lockedSwitches_andNoAddButton() {
        var selected by mutableStateOf(emptySet<Long>())
        var opened: Long? = null
        var selectAllClicks = 0
        var deleteClicks = 0
        composeRule.setContent {
            AlarmanacTheme {
                AlarmListScreen(
                    uiState = AlarmListUiState(
                        isLoading = false,
                        alarms = listOf(
                            Alarm(id = 1, hour = 7, minute = 0, label = "First"),
                            Alarm(id = 2, hour = 8, minute = 0, label = "Second"),
                        ),
                        selected = selected,
                    ),
                    onAddAlarm = {},
                    onAlarmClick = { opened = it },
                    onEnabledChange = { _, _ -> },
                    selection = SelectionActions(
                        onToggle = { id -> selected = if (id in selected) selected - id else selected + id },
                        onSelectAll = { selectAllClicks++ },
                        onClear = { selected = emptySet() },
                        onDelete = { deleteClicks++ },
                    ),
                )
            }
        }
        val resources = context.resources

        composeRule.onAllNodes(isToggleable()).assertCountEquals(2)
        composeRule.onNodeWithText("First").performTouchInput { longClick() }
        assertEquals(setOf(1L), selected)
        composeRule.onNodeWithText(resources.getQuantityString(R.plurals.alarms_selected, 1, 1)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_add_alarm)).assertDoesNotExist()
        // Switches are locked: no on/off control is left on screen.
        composeRule.onAllNodes(isToggleable()).assertCountEquals(0)

        // A tap now selects instead of opening the alarm.
        composeRule.onNodeWithText("Second").performClick()
        assertEquals(setOf(1L, 2L), selected)
        assertNull(opened)
        composeRule.onNodeWithText(resources.getQuantityString(R.plurals.alarms_selected, 2, 2)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_select_all)).performClick()
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_delete)).performClick()
        assertEquals(1, selectAllClicks)
        assertEquals(1, deleteClicks)

        composeRule.onNodeWithContentDescription(context.getString(R.string.action_close_selection)).performClick()
        assertTrue(selected.isEmpty())
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_add_alarm)).assertIsDisplayed()
        composeRule.onNodeWithText("First").performClick()
        assertEquals(1L, opened)
    }

    @Test
    fun deletedAlarms_showUndo_whichReportsTheDeletion() {
        val deleted = UndoableChange(UndoableChange.Kind.DELETED, listOf(Alarm(id = 1, hour = 7, minute = 0), Alarm(id = 2, hour = 8, minute = 0)))
        var undone: UndoableChange? = null
        composeRule.setContent {
            AlarmanacTheme {
                AlarmListScreen(
                    uiState = AlarmListUiState(isLoading = false),
                    onAddAlarm = {},
                    onAlarmClick = {},
                    onEnabledChange = { _, _ -> },
                    lastChange = deleted,
                    onUndo = { undone = it },
                )
            }
        }

        composeRule.onNodeWithText(context.resources.getQuantityString(R.plurals.alarms_deleted, 2, 2))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_undo)).performClick()
        composeRule.waitForIdle()
        assertSame(deleted, undone)
    }

    @Test
    fun megaphoneIcon_shownOnlyForAlarmsWithBriefing() {
        composeRule.setContent {
            AlarmanacTheme {
                AlarmListScreen(
                    uiState = AlarmListUiState(
                        isLoading = false,
                        alarms = listOf(
                            Alarm(id = 1, hour = 7, minute = 0, label = "With", readBriefing = true),
                            Alarm(id = 2, hour = 8, minute = 0, label = "Without", readBriefing = false),
                        ),
                    ),
                    onAddAlarm = {},
                    onAlarmClick = {},
                    onEnabledChange = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Without").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription(context.getString(R.string.alarm_reads_briefing))
            .assertCountEquals(1)[0]
            .assertIsDisplayed()
    }

    @Test
    fun alarmColor_tintsItsCard_andTheNextAlarmCard_butNotASelectedCard() {
        val zone = ZoneId.of("Europe/Rome")
        val now = ZonedDateTime.of(2026, 12, 15, 22, 0, 0, 0, zone)
        val alarms = listOf(
            Alarm(id = 1, hour = 23, minute = 0, color = AlarmColor.TEAL),
            Alarm(id = 2, hour = 7, minute = 0),
            Alarm(id = 3, hour = 8, minute = 0, color = AlarmColor.ORANGE),
        )
        var selected by mutableStateOf(emptySet<Long>())
        lateinit var scheme: ColorScheme
        composeRule.setContent {
            // Fixed colors (no wallpaper colors), so that the expected shades are known.
            AlarmanacTheme(darkTheme = false, dynamicColor = false) {
                scheme = MaterialTheme.colorScheme
                AlarmListScreen(
                    uiState = AlarmListUiState(
                        isLoading = false,
                        alarms = alarms,
                        nextRings = mapOf(1L to now.withHour(23), 2L to now.plusDays(1).withHour(7)),
                        now = now,
                        selected = selected,
                    ),
                    onAddAlarm = {},
                    onAlarmClick = {},
                    onEnabledChange = { _, _ -> },
                )
            }
        }

        val teal = AlarmColor.TEAL.tint(dark = false).container
        assertBackground(teal, NEXT_ALARM_CARD_TAG)
        assertBackground(teal, alarmCardTag(1))
        assertBackground(AlarmColor.ORANGE.tint(dark = false).container, alarmCardTag(3))
        assertBackground(scheme.surfaceContainerHighest, alarmCardTag(2))

        // Selecting: the selected card looks like every selected card, its color comes back after.
        selected = setOf(3L)
        assertBackground(scheme.secondaryContainer, alarmCardTag(3))
        assertBackground(teal, alarmCardTag(1))
        selected = emptySet()
        assertBackground(AlarmColor.ORANGE.tint(dark = false).container, alarmCardTag(3))
    }

    /** Checks the card's background just below its top edge (inside its padding, away from any text). */
    private fun assertBackground(expected: Color, tag: String) {
        composeRule.waitForIdle()
        val image = composeRule.onNodeWithTag(tag).captureToImage().toPixelMap()
        val y = with(composeRule.density) { 12.dp.roundToPx() }
        val actual = image[image.width / 2, y]
        val close = abs(actual.red - expected.red) < 0.02f &&
            abs(actual.green - expected.green) < 0.02f &&
            abs(actual.blue - expected.blue) < 0.02f
        assertTrue("$tag: expected $expected, was $actual", close)
    }
}
