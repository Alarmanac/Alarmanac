package io.github.alarmanac.app.ui.list

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alarmanac.app.R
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
            AlarmanacTheme { AlarmListScreen(onAddAlarm = { addClicks++ }) }
        }

        composeRule.onNodeWithText(context.getString(R.string.alarm_list_empty)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_add_alarm))
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, addClicks)
    }
}
