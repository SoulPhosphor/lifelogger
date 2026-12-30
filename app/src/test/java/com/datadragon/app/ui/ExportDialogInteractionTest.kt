package com.datadragon.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.datadragon.app.ui.components.ExportFormatDialog
import com.datadragon.app.ui.components.ExportFormatOption
import com.datadragon.app.ui.components.ExportRange
import com.datadragon.app.ui.components.ExportRangeRow
import com.datadragon.app.ui.components.RangeChoice
import com.datadragon.app.ui.theme.DataDragonTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ExportDialogInteractionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun incompleteCountKeepsFormatAvailableAndFocusesNumberBeforeExport() {
        var exports = 0
        compose.setContent {
            DataDragonTheme(dynamicColor = false) {
                var range by remember { mutableStateOf(ExportRange(choice = RangeChoice.Newest)) }
                ExportFormatDialog(
                    thing = "Form",
                    options = listOf(ExportFormatOption("Text Document (.txt)", "Simple plain text file.") { exports++ }),
                    enabled = range.valid,
                    onDismiss = {},
                    header = { attempt -> ExportRangeRow(range, "Entries", attempt) { range = it } },
                )
            }
        }
        compose.onNodeWithText("Simple plain text file.").assertDoesNotExist()
        compose.onNodeWithText("Text Document (.txt)").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(0, exports) }
        compose.onNodeWithContentDescription("Number of Entries").assertIsFocused().performTextInput("3")
        compose.onNodeWithText("Text Document (.txt)").performClick()
        compose.runOnIdle { assertEquals(1, exports) }
    }
}
