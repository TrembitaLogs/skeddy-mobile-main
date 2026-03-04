package com.skeddy.main.util

// Centralized input validation rules.
// Password rules must match the server-side constraints defined in the API contract.
object InputValidation {
    const val MIN_PASSWORD_LENGTH = 8

    private val EMAIL_PATTERN = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")

    fun isValidEmail(email: String): Boolean =
        email.isNotBlank() && EMAIL_PATTERN.matches(email)

    fun isValidPassword(password: String): Boolean =
        password.length >= MIN_PASSWORD_LENGTH
}
