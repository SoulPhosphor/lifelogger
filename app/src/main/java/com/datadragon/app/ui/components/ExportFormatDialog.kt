package com.datadragon.app.ui.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.datadragon.app.ui.theme.AppTheme

/**
 * One format offered by an export dialog. The title follows docs/STYLE.md §7.
 * Existing descriptions are retained in the model but not displayed.
 */
data class ExportFormatOption(
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit,
)

/**
 * The app's export dialog — the same one for every exportable thing.
 *
 * [thing] is the word for what is being exported ("List", "Form"); the title
 * reads "Export <thing>". Options are soft Material surfaces (no press flash,
 * per the app-wide rule), never pills or cards. Format titles appear without hints.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportFormatDialog(
    thing: String,
    options: List<ExportFormatOption>,
    onDismiss: () -> Unit,
    enabled: Boolean = true,
    header: @Composable ((Int) -> Unit)? = null,
) {
    var invalidAttempt by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export $thing") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.compact)) {
                header?.invoke(invalidAttempt)
                options.forEach { option ->
                    Surface(
                        onClick = { if (enabled) option.onClick() else invalidAttempt++ },
                        shape = AppTheme.shapes.control,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = AppTheme.spacing.screenInset, vertical = AppTheme.spacing.optionVerticalInset)) {
                            Text(
                                option.title,
                                style = AppTheme.textStyles.dialogOptionTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            PopupButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
