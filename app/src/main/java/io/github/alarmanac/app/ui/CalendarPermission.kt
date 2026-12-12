package io.github.alarmanac.app.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import io.github.alarmanac.app.R

/**
 * Returns a function to call when the user turns on "Read today's events". It calls
 * [onResult] with true if calendar access is (or becomes) allowed, false otherwise.
 * When access is missing it first explains why, then shows the system request. If the
 * system no longer shows the request (the user denied it twice), it says where to
 * allow it instead.
 */
@Composable
fun rememberCalendarPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    var showDenied by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // No rationale after a refusal means the system will not ask again.
        if (!granted && context.findActivity()?.shouldShowRequestPermissionRationale(PERMISSION) == false) {
            showDenied = true
        }
        currentOnResult(granted)
    }

    if (showExplanation) {
        AlertDialog(
            onDismissRequest = { showExplanation = false },
            title = { Text(stringResource(R.string.calendar_permission_title)) },
            text = { Text(stringResource(R.string.calendar_permission_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showExplanation = false
                    launcher.launch(PERMISSION)
                }) { Text(stringResource(R.string.action_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showExplanation = false }) {
                    Text(stringResource(R.string.action_not_now))
                }
            },
        )
    }
    if (showDenied) {
        AlertDialog(
            onDismissRequest = { showDenied = false },
            text = { Text(stringResource(R.string.calendar_permission_denied)) },
            confirmButton = {
                TextButton(onClick = { showDenied = false }) { Text(stringResource(R.string.action_ok)) }
            },
        )
    }

    return {
        if (ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED) {
            currentOnResult(true)
        } else {
            showExplanation = true
        }
    }
}

private const val PERMISSION = Manifest.permission.READ_CALENDAR

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
