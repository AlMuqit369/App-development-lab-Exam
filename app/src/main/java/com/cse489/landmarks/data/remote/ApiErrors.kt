package com.cse489.landmarks.data.remote

import retrofit2.HttpException
import java.io.IOException

/** Turns any network/API failure into a message a user can understand. */
fun Throwable.userMessage(): String = when (this) {
    is HttpException -> {
        val body = runCatching { response()?.errorBody()?.string() }.getOrNull().orEmpty()
        when {
            body.contains("invalid_or_expired_key") ->
                "Your API key is invalid or expired (HTTP 403). Check API_KEY in local.properties."
            code() == 403 -> "The server refused this request (HTTP 403)."
            body.contains("job_not_found") -> "The server could not find this visit job (HTTP 404)."
            body.contains("landmark_not_found") || body.contains("landmark not found") ->
                "This landmark no longer exists on the server."
            code() == 400 -> "The server rejected the request: missing fields (HTTP 400)."
            code() == 404 -> "Not found on the server (HTTP 404)."
            else -> "Server error (HTTP ${code()})."
        }
    }
    is IOException -> "No internet connection. Please try again when you are online."
    else -> message ?: "Something went wrong."
}

val Throwable.isNetworkError: Boolean get() = this is IOException
