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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.skeddy.main.R

@Composable
fun ResetPasswordScreen(
    email: String,
    code: String,
    isLoading: Boolean = false,
    passwordReset: Boolean = false,
    error: String? = null,
    onResetPassword: (email: String, code: String, newPassword: String) -> Unit = { _, _, _ -> },
    onNavigateToLogin: () -> Unit = {},
    onErrorClear: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .testTag("screen_reset_password"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.screen_reset_password_title),
            style = MaterialTheme.typography.headlineMedium,
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (passwordReset) {
            Text(
                text = stringResource(R.string.reset_password_success),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag("reset_success_message"),
            )

            Spacer(modifier = Modifier.height(24.dp))

            TextButton(
                onClick = onNavigateToLogin,
                modifier = Modifier.testTag("reset_back_to_login"),
            ) {
                Text(text = stringResource(R.string.back_to_login))
            }
        } else {
            var newPassword by rememberSaveable { mutableStateOf("") }
            var confirmPassword by rememberSaveable { mutableStateOf("") }

            val isValidPassword = newPassword.length >= 8
            val passwordsMatch = newPassword == confirmPassword && confirmPassword.isNotEmpty()

            OutlinedTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    onErrorClear()
                },
                label = { Text(stringResource(R.string.new_password_hint)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                enabled = !isLoading,
                isError = newPassword.isNotEmpty() && !isValidPassword,
                supportingText = if (newPassword.isNotEmpty() && !isValidPassword) {
                    { Text(stringResource(R.string.error_password_too_short)) }
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_new_password_field"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    onErrorClear()
                },
                label = { Text(stringResource(R.string.confirm_password_hint)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                enabled = !isLoading,
                isError = !passwordsMatch && confirmPassword.isNotEmpty(),
                supportingText = if (!passwordsMatch && confirmPassword.isNotEmpty()) {
                    { Text(stringResource(R.string.error_passwords_mismatch)) }
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_confirm_password_field"),
            )

            if (error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("reset_error_message"),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { onResetPassword(email, code, newPassword) },
                enabled = !isLoading && isValidPassword && passwordsMatch,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(24.dp)
                            .testTag("reset_loading_indicator"),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(text = stringResource(R.string.reset_password_button))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onNavigateToLogin,
                modifier = Modifier.testTag("reset_back_to_login"),
            ) {
                Text(text = stringResource(R.string.back_to_login))
            }
        }
    }
}
