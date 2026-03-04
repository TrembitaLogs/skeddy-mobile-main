package com.skeddy.main.ui.permission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.skeddy.main.R
import kotlinx.coroutines.launch

sealed class NotificationPermissionState {
    data object Granted : NotificationPermissionState()
    data object Denied : NotificationPermissionState()
    data object ShouldShowRationale : NotificationPermissionState()
    data object PermanentlyDenied : NotificationPermissionState()
    data object NotRequired : NotificationPermissionState()
}

@Composable
fun NotificationPermissionHandler(
    snackbarHostState: SnackbarHostState,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    val activity = context as? Activity ?: return
    val permission = Manifest.permission.POST_NOTIFICATIONS

    // Already granted — nothing to do
    if (ContextCompat.checkSelfPermission(context, permission) ==
        PackageManager.PERMISSION_GRANTED
    ) return

    // Session-level guard: handle only once per composition lifecycle
    var handled by rememberSaveable { mutableStateOf(false) }
    if (handled) return

    val prefs = remember {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    val wasRequested = remember {
        prefs.getBoolean(KEY_PERMISSION_REQUESTED, false)
    }

    var showRationaleDialog by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        handled = true
        if (!isGranted) {
            val isPermanentlyDenied =
                !activity.shouldShowRequestPermissionRationale(permission)
            scope.launch {
                showDeniedSnackbar(
                    snackbarHostState = snackbarHostState,
                    context = context,
                    showSettingsAction = isPermanentlyDenied,
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!wasRequested) {
            // First time — request directly without rationale
            prefs.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply()
            permissionLauncher.launch(permission)
        } else {
            // Already requested before
            val state = resolvePermissionState(activity, permission)
            when (state) {
                NotificationPermissionState.ShouldShowRationale -> {
                    showRationaleDialog = true
                }
                NotificationPermissionState.PermanentlyDenied -> {
                    handled = true
                    showDeniedSnackbar(
                        snackbarHostState = snackbarHostState,
                        context = context,
                        showSettingsAction = true,
                    )
                }
                else -> {
                    handled = true
                }
            }
        }
    }

    if (showRationaleDialog) {
        NotificationRationaleDialog(
            onConfirm = {
                showRationaleDialog = false
                permissionLauncher.launch(permission)
            },
            onDismiss = {
                showRationaleDialog = false
                handled = true
            },
        )
    }
}

private fun resolvePermissionState(
    activity: Activity,
    permission: String,
): NotificationPermissionState {
    if (ContextCompat.checkSelfPermission(activity, permission) ==
        PackageManager.PERMISSION_GRANTED
    ) {
        return NotificationPermissionState.Granted
    }

    return if (activity.shouldShowRequestPermissionRationale(permission)) {
        NotificationPermissionState.ShouldShowRationale
    } else {
        NotificationPermissionState.PermanentlyDenied
    }
}

private suspend fun showDeniedSnackbar(
    snackbarHostState: SnackbarHostState,
    context: Context,
    showSettingsAction: Boolean,
) {
    val result = snackbarHostState.showSnackbar(
        message = context.getString(R.string.notif_permission_denied_message),
        actionLabel = if (showSettingsAction) {
            context.getString(R.string.notif_permission_settings)
        } else {
            null
        },
        duration = SnackbarDuration.Long,
    )
    if (result == SnackbarResult.ActionPerformed) {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        )
    }
}

@Composable
private fun NotificationRationaleDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notif_permission_rationale_title)) },
        text = { Text(stringResource(R.string.notif_permission_rationale_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.notif_permission_rationale_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.notif_permission_rationale_dismiss))
            }
        },
    )
}

private const val PREFS_NAME = "skeddy_prefs"
private const val KEY_PERMISSION_REQUESTED = "notification_permission_requested"
