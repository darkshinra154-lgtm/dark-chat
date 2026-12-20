package com.example.core

import kotlinx.coroutines.CancellationException

fun extractFirestoreRootError(error: Throwable): Throwable? {
    if (error is CancellationException) {
        val cause = error.cause ?: return null
        return if (cause is CancellationException) extractFirestoreRootError(cause) else cause
    }
    return error
}
