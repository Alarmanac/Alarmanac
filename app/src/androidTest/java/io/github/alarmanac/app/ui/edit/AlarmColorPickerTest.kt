package io.github.alarmanac.app.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alarmanac.app.R
import io.github.alarmanac.app.data.AlarmColor
import io.github.alarmanac.app.ui.theme.AlarmanacTheme
import io.github.alarmanac.app.ui.theme.nameRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmColorPickerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)

    private var color by mutableStateOf<AlarmColor?>(null)

    private fun showEditScreen(initial: AlarmColor?) {
        color = initial
        composeRule.setContent {
            AlarmanacTheme {
                AlarmEditScreen(
                    uiState = AlarmEditUiState(isLoading = false, isNew = false, color = color),
                    onTimeChange = { _, _ -> },
                    onToggleDay = {},
                    onLabelChange = {},
                    onReadBriefingChange = {},
                    onSave = {},
                    onDelete = {},
                    onBack = {},
                    onColorChange = { color = it },
                )
            }
        }
    }

    @Test
    fun pickingAColor_appliesItAndClosesTheDialog_andNoColorClearsIt() {
        showEditScreen(initial = null)
        // No color: the advanced options start closed.
        composeRule.onNodeWithText(text(R.string.advanced_options)).performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.alarm_color_none)).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.alarm_color)).performScrollTo().performClick()
        composeRule.onNodeWithContentDescription(text(R.string.alarm_color_none)).assertIsSelected()
        composeRule.onNodeWithContentDescription(text(R.string.alarm_color_teal)).assertIsNotSelected()
        composeRule.onNodeWithContentDescription(text(R.string.alarm_color_teal)).performClick()

        assertEquals(AlarmColor.TEAL, color)
        composeRule.onNodeWithContentDescription(text(R.string.alarm_color_pink)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.alarm_color_teal)).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.alarm_color)).performScrollTo().performClick()
        composeRule.onNodeWithContentDescription(text(R.string.alarm_color_teal)).assertIsSelected()
        composeRule.onNodeWithContentDescription(text(R.string.alarm_color_none)).performClick()
        assertNull(color)
    }

    @Test
    fun everyColorIsOffered_andCancelChangesNothing() {
        showEditScreen(initial = AlarmColor.BLUE)
        // A color is set: the advanced options start open and show its name.
        composeRule.onNodeWithText(text(R.string.alarm_color_blue)).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.alarm_color)).performScrollTo().performClick()
        val names = listOf(R.string.alarm_color_none) + AlarmColor.entries.map { it.nameRes }
        for (name in names) composeRule.onNodeWithContentDescription(text(name)).assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.action_cancel)).performClick()
        assertEquals(AlarmColor.BLUE, color)
        composeRule.onNodeWithContentDescription(text(R.string.alarm_color_red)).assertDoesNotExist()
    }

}
