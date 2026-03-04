package com.skeddy.main.ui.auth

import android.util.Patterns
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
fun RegisterScreen(
    isLoading: Boolean = false,
    error: String? = null,
    onRegister: (email: String, password: String) -> Unit = { _, _ -> },
    onNavigateToLogin: () -> Unit = {},
    onErrorClear: () -> Unit = {},
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    val isValidEmail = email.matches(Patterns.EMAIL_ADDRESS.toRegex())
    val isValidPassword = password.length >= 8
    val passwordsMatch = password == confirmPassword && confirmPassword.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .testTag("screen_register"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.screen_register_title),
            style = MaterialTheme.typography.headlineMedium,
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                onErrorClear()
            },
            label = { Text(stringResource(R.string.login_email_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            enabled = !isLoading,
            isError = email.isNotEmpty() && !isValidEmail,
            supportingText = if (email.isNotEmpty() && !isValidEmail) {
                { Text(stringResource(R.string.error_invalid_email)) }
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_email_field"),
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                onErrorClear()
            },
            label = { Text(stringResource(R.string.login_password_hint)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = !isLoading,
            isError = password.isNotEmpty() && !isValidPassword,
            supportingText = if (password.isNotEmpty() && !isValidPassword) {
                { Text(stringResource(R.string.error_password_too_short)) }
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_password_field"),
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
                .testTag("register_confirm_password_field"),
        )

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("register_error_message"),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onRegister(email, password) },
            enabled = !isLoading && isValidEmail && isValidPassword && passwordsMatch,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_button"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(24.dp)
                        .testTag("register_loading_indicator"),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(text = stringResource(R.string.register_button))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onNavigateToLogin,
            modifier = Modifier.testTag("register_login_link"),
        ) {
            Text(text = stringResource(R.string.login_link))
        }
    }
}
