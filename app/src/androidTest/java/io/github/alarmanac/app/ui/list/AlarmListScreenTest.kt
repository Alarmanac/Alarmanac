package io.github.alarmanac.app.ui.list

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.Alarm
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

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
}
