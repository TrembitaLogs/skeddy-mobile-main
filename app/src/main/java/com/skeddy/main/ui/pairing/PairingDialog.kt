package com.skeddy.main.ui.pairing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skeddy.main.R
import com.skeddy.main.util.TimeFormatter

@Composable
fun PairingDialog(
    viewModel: PairingViewModel = hiltViewModel(),
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.generateCode()
    }

    PairingDialogContent(
        uiState = uiState,
        onCancel = {
            viewModel.cancelPairing()
            onDismiss()
        },
        onRetry = {
            viewModel.dismissError()
            viewModel.generateCode()
        },
        onSuccess = onSuccess,
    )
}

@Composable
internal fun PairingDialogContent(
    uiState: PairingUiState,
    onCancel: () -> Unit,
    onRetry: () -> Unit = {},
    onSuccess: () -> Unit = {},
) {
    LaunchedEffect(uiState.pairingSuccess) {
        if (uiState.pairingSuccess) {
            onSuccess()
        }
    }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.pair_device)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pairing_dialog_content"),
            ) {
                if (uiState.code != null) {
                    Text(
                        text = uiState.code,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("pairing_code_text"),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.pairing_code_title),
                        modifier = Modifier.testTag("pairing_code_instruction"),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            R.string.pairing_expires,
                            TimeFormatter.formatTime(uiState.remainingSeconds),
                        ),
                        color = if (uiState.remainingSeconds < 60) {
                            MaterialTheme.colorScheme.error
                        } else {
                            LocalContentColor.current
                        },
                        modifier = Modifier.testTag("pairing_timer_text"),
                    )
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(24.dp)
                            .testTag("pairing_waiting_indicator"),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.pairing_waiting),
                        modifier = Modifier.testTag("pairing_waiting_text"),
                    )
                } else if (uiState.errorResId != null) {
                    Text(
                        text = stringResource(uiState.errorResId),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag("pairing_error_text"),
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.testTag("pairing_loading_indicator"),
                    )
                }
            }
        },
        confirmButton = {
            if (uiState.errorResId != null) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("pairing_retry_button"),
                ) {
                    Text(stringResource(R.string.try_again))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("pairing_cancel_button"),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
        modifier = Modifier.testTag("pairing_dialog"),
    )
}
