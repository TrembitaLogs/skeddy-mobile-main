package com.skeddy.main.util

import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

// HTTP error from the API (e.g. 400, 422, 500).
class ApiException(
    message: String,
    val code: Int? = null,
    val errorCode: String? = null,
) : Exception(message)

// Connectivity / IO error (device offline, timeout, DNS failure).
class NetworkException(message: String) : Exception(message)

// Matches the API error envelope: { "error": { "code": "...", "message": "..." } }
@Serializable
internal data class ErrorResponse(
    val error: ErrorBody,
)

@Serializable
internal data class ErrorBody(
    val message: String,
    val code: String? = null,
)

private val lenientJson = Json { ignoreUnknownKeys = true }

// Parses the full error body from an API error JSON string.
// Returns null when the body is null, blank, or not valid JSON.
internal fun parseErrorBody(errorBody: String?): ErrorBody? {
    if (errorBody.isNullOrBlank()) return null
    return try {
        lenientJson.decodeFromString<ErrorResponse>(errorBody).error
    } catch (_: Exception) {
        null
    }
}

// Extracts a human-readable message from an API error body JSON string.
// Returns null when the body is null, blank, or not valid JSON.
internal fun parseErrorMessage(errorBody: String?): String? {
    return parseErrorBody(errorBody)?.message
}

// Retries [block] up to [times] on [IOException] with exponential backoff.
// Non-IO exceptions propagate immediately without retry.
suspend fun <T> retryWithBackoff(
    times: Int = 3,
    initialDelay: Long = 1000,
    factor: Double = 2.0,
    block: suspend () -> T,
): T {
    var currentDelay = initialDelay
    repeat(times - 1) {
        try {
            return block()
        } catch (_: IOException) {
            delay(currentDelay)
            currentDelay = (currentDelay * factor).toLong()
        }
    }
    return block() // Last attempt — exception propagates to caller
}

// Wraps a suspend API call and returns a typed Result.
// HttpException  → ApiException (with parsed server message and HTTP code)
// IOException    → NetworkException
// Other          → propagated as-is
suspend fun <T> safeApiCall(apiCall: suspend () -> T): Result<T> {
    return try {
        Result.success(apiCall())
    } catch (e: HttpException) {
        val errorBody = e.response()?.errorBody()?.string()
        val parsed = parseErrorBody(errorBody)
        val message = parsed?.message ?: "Unknown error"
        Result.failure(ApiException(message, e.code(), parsed?.code))
    } catch (e: IOException) {
        Result.failure(NetworkException("Network error. Please check your connection."))
    } catch (e: Exception) {
        Result.failure(e)
    }
}
