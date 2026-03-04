package com.skeddy.main.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.skeddy.main.R
import kotlinx.coroutines.delay

@Composable
fun VerifyEmailScreen(
    email: String,
    isVerifying: Boolean = false,
    isResending: Boolean = false,
    resendCount: Int = 0,
    error: String? = null,
    onCodeComplete: (code: String) -> Unit = {},
    onResendCode: () -> Unit = {},
    onSkip: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .testTag("screen_verify_email"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.screen_verify_email_title),
            style = MaterialTheme.typography.headlineMedium,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.verify_code_sent_to, email),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag("verify_email_info_text"),
        )

        Spacer(modifier = Modifier.height(32.dp))

        var code by rememberSaveable { mutableStateOf("") }
        var autoNavigated by rememberSaveable { mutableStateOf(false) }

        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }

        OutlinedTextField(
            value = code,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() }.take(6)
                code = filtered
                if (filtered.length < 6) {
                    autoNavigated = false
                }
                if (filtered.length == 6 && !autoNavigated) {
                    autoNavigated = true
                    onCodeComplete(filtered)
                }
            },
            label = { Text(stringResource(R.string.verify_code_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            enabled = !isVerifying,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .testTag("verify_email_code_field"),
        )

        if (isVerifying) {
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(
                modifier = Modifier
                    .size(24.dp)
                    .testTag("verify_email_loading_indicator"),
                strokeWidth = 2.dp,
            )
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("verify_email_error_message"),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Resend cooldown (60 seconds), restarted on successful resend
        var canResend by rememberSaveable(resendCount) { mutableStateOf(false) }

        LaunchedEffect(resendCount) {
            canResend = false
            delay(60_000)
            canResend = true
        }

        Button(
            onClick = {
                code = ""
                autoNavigated = false
                onResendCode()
            },
            enabled = canResend && !isResending && !isVerifying,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("verify_email_resend_button"),
        ) {
            if (isResending) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(24.dp)
                        .testTag("verify_email_resend_loading"),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(text = stringResource(R.string.resend_code))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onSkip,
            modifier = Modifier.testTag("verify_email_skip_button"),
        ) {
            Text(text = stringResource(R.string.skip_for_now))
        }
    }
}
