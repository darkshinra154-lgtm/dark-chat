package com.example.core

import kotlinx.coroutines.CancellationException

/**
 * Structured exception representing an HTTP/API error returned by the Dark Chat Node.js server.
 */
class ServerApiException(
    val statusCode: Int,
    override val message: String
) : Exception(message)

/**
 * Walks the causal chain to surface actionable API/network errors without swallowing coroutine cancellation.
 */
fun extractApiRootError(error: Throwable): Throwable? {
    if (error is CancellationException) return null
    val apiErr = generateSequence(error) { it.cause }
        .filterIsInstance<ServerApiException>()
        .firstOrNull()
    return apiErr ?: error
}
