package com.example.core

import kotlinx.coroutines.CancellationException

data class AccountRestriction(
    val email: String = "",
    val status: String = "banned", // "banned" | "suspended"
    val reason: String = ""
)

/**
 * Structured exception representing an HTTP/API error returned by the Digital Chat backend.
 */
class ServerApiException(
    val statusCode: Int,
    override val message: String,
    val errorCode: String = "",
    val banReason: String = ""
) : Exception(message) {
    val isAccountRestricted: Boolean
        get() = errorCode == "ACCOUNT_BANNED" || errorCode == "ACCOUNT_SUSPENDED"
}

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

/**
 * Converts technical HTTP/network/server messages into clean WhatsApp-style user copy.
 * Never exposes HTTP status codes (404/502/503/504), URLs, SSE, Termux, Node.js, or LiveKit jargon.
 */
fun friendlyHttpMessage(statusCode: Int, serverError: String = "", isAr: Boolean = true): String {
    val cleaned = serverError.trim()
    val looksTechnical = cleaned.isBlank() ||
        cleaned.contains("HTTP", ignoreCase = true) ||
        cleaned.contains("SSE", ignoreCase = true) ||
        cleaned.contains("404") ||
        cleaned.contains("500") ||
        cleaned.contains("502") ||
        cleaned.contains("503") ||
        cleaned.contains("504") ||
        cleaned.contains("ngrok", ignoreCase = true) ||
        cleaned.contains("Termux", ignoreCase = true) ||
        cleaned.contains("Node.js", ignoreCase = true) ||
        cleaned.contains("LiveKit", ignoreCase = true) ||
        cleaned.contains("JSON", ignoreCase = true) ||
        cleaned.contains("ECONN", ignoreCase = true) ||
        cleaned.contains("timeout", ignoreCase = true) ||
        cleaned.contains("failed to connect", ignoreCase = true) ||
        cleaned.contains("Unable to resolve host", ignoreCase = true) ||
        cleaned.contains("Connection reset", ignoreCase = true) ||
        cleaned.contains("Not found", ignoreCase = true)

    if (!looksTechnical) return cleaned

    return when (statusCode) {
        0 -> if (isAr) "تحقق من اتصالك بالإنترنت وحاول مجدداً." else "Check your internet connection and try again."
        401 -> if (isAr) "يرجى تسجيل الدخول مجدداً." else "Please sign in again."
        403 -> if (isAr) "هذا الإجراء غير متاح لحسابك حالياً." else "This action isn't available for your account."
        404 -> if (isAr) "المحتوى غير متوفر حالياً." else "Content is currently unavailable."
        429 -> if (isAr) "محاولات كثيرة، انتظر لحظة ثم حاول مجدداً." else "Too many attempts. Please wait a moment."
        in 500..599 -> if (isAr) "الخدمة مشغولة مؤقتاً، حاول بعد لحظات." else "Service is temporarily busy. Try again shortly."
        else -> if (isAr) "تعذّر إتمام الطلب الآن، حاول مجدداً." else "Couldn't complete this action right now."
    }
}

fun friendlyUserErrorMessage(error: Throwable?, isAr: Boolean = true): String {
    if (error == null) {
        return if (isAr) "حدث خطأ غير متوقع، حاول مجدداً." else "Something went wrong. Please try again."
    }
    val root = extractApiRootError(error) ?: return ""
    if (root is ServerApiException) {
        if (root.isAccountRestricted) {
            return if (root.errorCode == "ACCOUNT_SUSPENDED") {
                if (isAr) "تم تجميد هذا الحساب مؤقتاً." else "This account is temporarily suspended."
            } else {
                if (isAr) "لا يمكن لهذا الحساب استخدام ديجيتال شات." else "This account can no longer use Digital Chat."
            }
        }
        return friendlyHttpMessage(root.statusCode, root.message, isAr)
    }
    return friendlyHttpMessage(0, root.localizedMessage.orEmpty(), isAr)
}
