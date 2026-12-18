package io.github.alarmanac.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.alarmanac.app.R

/**
 * Shown at the start after the app closed because of an error: offers to send the saved
 * report by email or on GitHub. Nothing is sent from here; the mail app or the browser
 * opens with the report filled in, and the user decides there.
 */
@Composable
fun CrashReportDialog(
    reportText: String,
    onEmail: () -> Unit,
    onGitHub: () -> Unit,
    onNoThanks: () -> Unit,
) {
    var showDetails by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        // Tapping outside closes it without deciding; it comes back at the next start.
        onDismissRequest = {},
        title = { Text(stringResource(R.string.crash_report_title)) },
        text = {
            Column {
                Text(stringResource(R.string.crash_report_text))
                TextButton(onClick = { showDetails = !showDetails }) {
                    Text(
                        stringResource(
                            if (showDetails) R.string.crash_report_hide_details else R.string.crash_report_show_details,
                        ),
                    )
                }
                if (showDetails) {
                    SelectionContainer {
                        Text(
                            text = reportText,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onGitHub) { Text(stringResource(R.string.crash_report_github)) }
                TextButton(onClick = onEmail) { Text(stringResource(R.string.crash_report_email)) }
            }
        },
        dismissButton = { TextButton(onClick = onNoThanks) { Text(stringResource(R.string.crash_report_no_thanks)) } },
    )
}
