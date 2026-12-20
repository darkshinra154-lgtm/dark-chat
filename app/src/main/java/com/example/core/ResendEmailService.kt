package com.example.core

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

/**
 * Transactional email delivery service backed by Resend (https://api.resend.com/emails).
 *
 * Security notes:
 * - Reads RESEND_API_KEY and RESEND_FROM_EMAIL strictly from BuildConfig (configured in AI Studio Secrets).
 * - Never logs the API key or plaintext verification code.
 * - Stores only a salted SHA-256 hash of the pending OTP code with a 10-minute TTL and 5-attempt cap.
 */
object ResendEmailService {
    private const val ENDPOINT = "https://api.resend.com/emails"
    private const val OTP_TTL_MS = 10L * 60L * 1000L
    private const val MAX_ATTEMPTS = 5
    private const val PLACEHOLDER_KEY = "MY_RESEND_API_KEY"

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private data class PendingOtp(
        val email: String,
        val salt: ByteArray,
        val codeHash: ByteArray,
        val expiresAtMs: Long,
        var attemptsLeft: Int
    )

    private val lock = Any()
    private var pendingOtp: PendingOtp? = null

    fun apiKeyConfigured(): Boolean {
        val key = BuildConfig.RESEND_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    fun fromEmail(): String {
        val raw = BuildConfig.RESEND_FROM_EMAIL.trim()
        return raw.ifBlank { "onboarding@resend.dev" }
    }

    fun maskedKeyStatus(): String {
        val key = BuildConfig.RESEND_API_KEY.trim()
        return when {
            key.isEmpty() || key == PLACEHOLDER_KEY -> "Not configured (set RESEND_API_KEY in Secrets)"
            key.length <= 8 -> "Configured (${key.take(3)}***)"
            else -> "Configured (${key.take(5)}…${key.takeLast(3)})"
        }
    }

    private fun isValidEmail(email: String): Boolean {
        val clean = email.trim()
        return clean.length in 5..120 &&
            clean.contains("@") &&
            clean.substringAfter("@").contains(".") &&
            !clean.contains(" ")
    }

    /**
     * Generates a 6-digit OTP, stores its salted SHA-256 hash in memory, and sends it via Resend.
     */
    suspend fun sendVerificationCode(
        toEmail: String,
        isAr: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = toEmail.trim().lowercase()
            require(isValidEmail(cleanEmail)) {
                if (isAr) "أدخل بريداً إلكترونياً صحيحاً." else "Please enter a valid email address."
            }
            require(apiKeyConfigured()) {
                if (isAr) {
                    "مفتاح RESEND_API_KEY غير مُضاف بعد. أضفه من لوحة Secrets في AI Studio ثم أعد بناء التطبيق."
                } else {
                    "RESEND_API_KEY is not configured yet. Add it in AI Studio Secrets and rebuild."
                }
            }

            val codeNum = SecureRandom().nextInt(900_000) + 100_000
            val code = codeNum.toString()
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val hash = sha256Salted(code, salt)

            val subject = if (isAr) "رمز التحقق الخاص بك في Dark Chat" else "Your Dark Chat Verification Code"
            val html = buildOtpHtml(code = code, isAr = isAr)
            val text = if (isAr) {
                "رمز التحقق الخاص بك في Dark Chat هو: $code\nصالح لمدة 10 دقائق. لا تشاركه مع أي شخص."
            } else {
                "Your Dark Chat verification code is: $code\nValid for 10 minutes. Do not share it with anyone."
            }

            sendEmailInternal(
                toEmail = cleanEmail,
                subject = subject,
                html = html,
                text = text,
                isAr = isAr
            )

            synchronized(lock) {
                pendingOtp = PendingOtp(
                    email = cleanEmail,
                    salt = salt,
                    codeHash = hash,
                    expiresAtMs = System.currentTimeMillis() + OTP_TTL_MS,
                    attemptsLeft = MAX_ATTEMPTS
                )
            }

            if (isAr) {
                "تم إرسال رمز التحقق المكوّن من 6 أرقام إلى $cleanEmail عبر Resend."
            } else {
                "A 6-digit verification code has been sent to $cleanEmail via Resend."
            }
        }
    }

    /**
     * Verifies a user-entered OTP code using constant-time SHA-256 comparison.
     */
    fun verifyCode(email: String, enteredCode: String, isAr: Boolean): Result<String> {
        val cleanEmail = email.trim().lowercase()
        val cleanCode = enteredCode.trim()
        if (cleanCode.length != 6 || !cleanCode.all { it.isDigit() }) {
            return Result.failure(
                IllegalArgumentException(
                    if (isAr) "أدخل الرمز المكوّن من 6 أرقام." else "Please enter the 6-digit code."
                )
            )
        }
        synchronized(lock) {
            val active = pendingOtp
                ?: return Result.failure(
                    IllegalStateException(
                        if (isAr) "لا يوجد رمز نشط حالياً — اضغط إرسال رمز التحقق أولاً."
                        else "No active verification code — please send a code first."
                    )
                )
            if (active.email != cleanEmail) {
                return Result.failure(
                    IllegalArgumentException(
                        if (isAr) "هذا البريد لا يطابق البريد الذي أُرسل له الرمز."
                        else "This email does not match the address the code was sent to."
                    )
                )
            }
            if (System.currentTimeMillis() > active.expiresAtMs) {
                pendingOtp = null
                return Result.failure(
                    IllegalStateException(
                        if (isAr) "انتهت صلاحية الرمز (10 دقائق) — أعد إرسال رمز جديد."
                        else "Verification code expired (10 min) — please request a new one."
                    )
                )
            }
            if (active.attemptsLeft <= 0) {
                pendingOtp = null
                return Result.failure(
                    IllegalStateException(
                        if (isAr) "تجاوزت عدد المحاولات المسموح — أرسل رمزاً جديداً."
                        else "Too many failed attempts — please request a new code."
                    )
                )
            }
            active.attemptsLeft -= 1
            val candidateHash = sha256Salted(cleanCode, active.salt)
            val matched = MessageDigest.isEqual(candidateHash, active.codeHash)
            return if (matched) {
                pendingOtp = null
                Result.success(cleanEmail)
            } else {
                Result.failure(
                    IllegalArgumentException(
                        if (isAr) "الرمز غير صحيح (متبقٍ ${active.attemptsLeft} محاولات)."
                        else "Incorrect code (${active.attemptsLeft} attempts left)."
                    )
                )
            }
        }
    }

    /**
     * Sends a Dark Chat invite or welcome email via Resend.
     */
    suspend fun sendInviteEmail(
        toEmail: String,
        senderName: String,
        inviteCode: String,
        isAr: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = toEmail.trim().lowercase()
            require(isValidEmail(cleanEmail)) {
                if (isAr) "أدخل بريد الصديق بشكل صحيح." else "Please enter a valid recipient email."
            }
            require(apiKeyConfigured()) {
                if (isAr) "مفتاح RESEND_API_KEY غير مُضاف في لوحة Secrets."
                else "RESEND_API_KEY is not configured in AI Studio Secrets."
            }
            val safeSender = escapeHtml(senderName.trim().ifBlank { "Dark Chat User" }.take(60))
            val safeCode = escapeHtml(inviteCode.trim().take(24))
            val subject = if (isAr) "دعوة للانضمام إلى Dark Chat" else "You're invited to Dark Chat"
            val html = if (isAr) {
                """
                <div dir="rtl" style="font-family:Arial,sans-serif;background:#0D1117;color:#E6EDF3;padding:24px;border-radius:14px;">
                  <h2 style="color:#00A884;margin:0 0 12px;">Dark Chat</h2>
                  <p style="font-size:15px;">دعاك <strong>$safeSender</strong> للانضمام إلى المحادثة.</p>
                  ${if (safeCode.isNotBlank()) "<p style=\"font-size:14px;\">كود الدعوة: <strong style=\"color:#00A884;letter-spacing:2px;\">$safeCode</strong></p>" else ""}
                  <p style="font-size:12px;color:#8B949E;margin-top:20px;">أُرسلت هذه الرسالة عبر Resend.</p>
                </div>
                """.trimIndent()
            } else {
                """
                <div style="font-family:Arial,sans-serif;background:#0D1117;color:#E6EDF3;padding:24px;border-radius:14px;">
                  <h2 style="color:#00A884;margin:0 0 12px;">Dark Chat</h2>
                  <p style="font-size:15px;"><strong>$safeSender</strong> invited you to join Dark Chat.</p>
                  ${if (safeCode.isNotBlank()) "<p style=\"font-size:14px;\">Invite code: <strong style=\"color:#00A884;letter-spacing:2px;\">$safeCode</strong></p>" else ""}
                  <p style="font-size:12px;color:#8B949E;margin-top:20px;">Delivered securely via Resend.</p>
                </div>
                """.trimIndent()
            }
            val text = if (isAr) {
                "دعاك $senderName للانضمام إلى Dark Chat." + if (inviteCode.isNotBlank()) " كود الدعوة: $inviteCode" else ""
            } else {
                "$senderName invited you to join Dark Chat." + if (inviteCode.isNotBlank()) " Invite code: $inviteCode" else ""
            }
            sendEmailInternal(cleanEmail, subject, html, text, isAr)
            if (isAr) "تم إرسال الدعوة بنجاح إلى $cleanEmail" else "Invitation sent to $cleanEmail"
        }
    }

    private fun sendEmailInternal(
        toEmail: String,
        subject: String,
        html: String,
        text: String,
        isAr: Boolean
    ) {
        val payload = JSONObject()
            .put("from", fromEmail())
            .put("to", JSONArray().put(toEmail))
            .put("subject", subject)
            .put("html", html)
            .put("text", text)

        val request = Request.Builder()
            .url(ENDPOINT)
            .addHeader("Authorization", "Bearer ${BuildConfig.RESEND_API_KEY.trim()}")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiMsg = runCatching {
                    JSONObject(rawBody).optString("message", "").ifBlank { rawBody.take(180) }
                }.getOrDefault(rawBody.take(180))
                val friendly = when (response.code) {
                    401 -> if (isAr) "مفتاح RESEND_API_KEY غير صالح (401)." else "Invalid RESEND_API_KEY (401)."
                    403 -> if (isAr) "تعذّر الإرسال (403): $apiMsg — في وضع الاختبار استخدم onboarding@resend.dev وبريد حساب Resend نفسه." else "Forbidden (403): $apiMsg"
                    422 -> if (isAr) "بيانات الإرسال غير صالحة (422): $apiMsg" else "Invalid email payload (422): $apiMsg"
                    429 -> if (isAr) "تجاوزت حد الإرسال المؤقت في Resend (429)." else "Resend rate limit exceeded (429)."
                    else -> "Resend error (${response.code}): $apiMsg"
                }
                error(friendly)
            }
        }
    }

    private fun buildOtpHtml(code: String, isAr: Boolean): String {
        val safeCode = escapeHtml(code)
        return if (isAr) {
            """
            <div dir="rtl" style="font-family:Arial,sans-serif;background:#0D1117;color:#E6EDF3;padding:28px;border-radius:16px;max-width:480px;margin:auto;">
              <h2 style="color:#00A884;margin:0 0 8px;">Dark Chat</h2>
              <p style="font-size:15px;color:#C9D1D9;">استخدم الرمز التالي لتأكيد بريدك الإلكتروني:</p>
              <div style="background:#161B22;border:1px solid #00A884;border-radius:12px;padding:18px;text-align:center;margin:18px 0;">
                <span style="font-size:32px;letter-spacing:8px;font-weight:bold;color:#00A884;">$safeCode</span>
              </div>
              <p style="font-size:12px;color:#8B949E;">صالح لمدة 10 دقائق. إذا لم تطلب هذا الرمز تجاهل الرسالة.</p>
            </div>
            """.trimIndent()
        } else {
            """
            <div style="font-family:Arial,sans-serif;background:#0D1117;color:#E6EDF3;padding:28px;border-radius:16px;max-width:480px;margin:auto;">
              <h2 style="color:#00A884;margin:0 0 8px;">Dark Chat</h2>
              <p style="font-size:15px;color:#C9D1D9;">Use this verification code to confirm your email address:</p>
              <div style="background:#161B22;border:1px solid #00A884;border-radius:12px;padding:18px;text-align:center;margin:18px 0;">
                <span style="font-size:32px;letter-spacing:8px;font-weight:bold;color:#00A884;">$safeCode</span>
              </div>
              <p style="font-size:12px;color:#8B949E;">Expires in 10 minutes. If you didn't request this, ignore this email.</p>
            </div>
            """.trimIndent()
        }
    }

    private fun sha256Salted(value: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(value.toByteArray(Charsets.UTF_8))
        return digest.digest()
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
