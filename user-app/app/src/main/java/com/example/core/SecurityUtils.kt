package com.example.core

import java.security.MessageDigest

data class MessageSafetyResult(
    val isSuspicious: Boolean = false,
    val severity: String = "none", // "none", "warning", "high"
    val reasonsAr: List<String> = emptyList(),
    val reasonsEn: List<String> = emptyList(),
    val detectedUrls: List<String> = emptyList()
)

object SecurityUtils {
    private val URL_REGEX = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private val IP_URL_REGEX = Regex("""https?://\d{1,3}(\.\d{1,3}){3}(:\d+)?(/|\b)""", RegexOption.IGNORE_CASE)
    private val SHORTENER_HOSTS = listOf(
        "bit.ly", "tinyurl.com", "t.co", "is.gd", "rb.gy", "cutt.ly", "shorturl.at", "goo.gl"
    )
    private val PHISHING_TERMS = listOf(
        "verify your account", "confirm otp", "verification code", "suspended account",
        "urgent bank", "claim prize", "free gift card", "wallet seed", "private key",
        "تحقق من حسابك", "رمز التحقق", "تم إيقاف حسابك", "ربحت جائزة", "تحديث بياناتك البنكية",
        "ارسل الكود", "كلمة المرور", "رابط سري"
    )

    fun sha256Hex(input: String, salt: String = "darkchat_lock_v1"): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$input".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format("%.1f MB", mb)
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return String.format("%d:%02d", min, sec)
    }

    /**
     * Local on-device heuristic analyzer for suspicious links and scam patterns.
     * Runs strictly locally without sending chat contents to any server.
     */
    fun analyzeMessageSafety(raw: String): MessageSafetyResult {
        if (raw.isBlank()) return MessageSafetyResult()
        val lower = raw.lowercase()
        val urls = URL_REGEX.findAll(raw).map { it.value.trimEnd('.', ',', ';', ')') }.toList()
        val reasonsAr = mutableListOf<String>()
        val reasonsEn = mutableListOf<String>()
        var score = 0

        if (IP_URL_REGEX.containsMatchIn(raw)) {
            score += 2
            reasonsAr += "يحتوي على رابط بعنوان IP مباشر غير موثق"
            reasonsEn += "Contains a direct IP-address link"
        }
        val hasShortener = urls.any { url ->
            val uLower = url.lowercase()
            SHORTENER_HOSTS.any { host -> uLower.contains("://$host/") || uLower.contains(".$host/") }
        }
        if (hasShortener) {
            score += 1
            reasonsAr += "يحتوي على رابط مختصر يخفي الوجهة الحقيقية"
            reasonsEn += "Contains a shortened URL hiding its real destination"
        }
        val hasPhishTerm = PHISHING_TERMS.any { lower.contains(it.lowercase()) }
        if (hasPhishTerm) {
            score += 2
            reasonsAr += "يتضمن عبارات شائعة في محاولات التصيد أو طلب رموز سرية"
            reasonsEn += "Contains phrasing commonly used in phishing or OTP scams"
        }
        val hasInsecureHttpWithSensitive = urls.any { it.lowercase().startsWith("http://") } && hasPhishTerm
        if (hasInsecureHttpWithSensitive) {
            score += 1
            reasonsAr += "رابط غير مشفر (HTTP) مع طلب بيانات حساسة"
            reasonsEn += "Unencrypted HTTP link paired with a sensitive request"
        }
        val severity = when {
            score >= 3 -> "high"
            score >= 1 -> "warning"
            else -> "none"
        }
        return MessageSafetyResult(
            isSuspicious = score >= 1,
            severity = severity,
            reasonsAr = reasonsAr,
            reasonsEn = reasonsEn,
            detectedUrls = urls
        )
    }
}
