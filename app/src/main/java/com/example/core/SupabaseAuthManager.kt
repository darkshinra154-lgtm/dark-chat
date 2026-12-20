package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

private val Context.supabaseAuthStore by preferencesDataStore(name = "dark_chat_supabase_auth")

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
    val userId: String,
    val email: String = "",
    val phone: String = "",
    val displayName: String = "",
    val isAnonymous: Boolean = false
) {
    fun isExpiredOrExpiringSoon(): Boolean {
        val nowSec = System.currentTimeMillis() / 1000L
        return expiresAtEpochSeconds <= nowSec + 60L
    }

    fun isAdminOwner(): Boolean =
        email.equals(SupabaseConfig.ADMIN_OWNER_EMAIL, ignoreCase = true)
}

sealed interface AuthResult {
    data class Authenticated(val session: SupabaseSession) : AuthResult
    data class MessageSent(val message: String) : AuthResult
}

class SupabaseAuthManager(private val context: Context) {
    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val EXPIRES_AT = longPreferencesKey("expires_at")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val IS_ANON = booleanPreferencesKey("is_anon")
    }

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val refreshMutex = Mutex()

    private val _session = MutableStateFlow<SupabaseSession?>(null)
    val session: StateFlow<SupabaseSession?> = _session.asStateFlow()

    private val _restored = MutableStateFlow(false)
    val restored: StateFlow<Boolean> = _restored.asStateFlow()

    suspend fun restoreSession(): SupabaseSession? {
        val prefs: Preferences = context.supabaseAuthStore.data.first()
        val token = prefs[Keys.ACCESS_TOKEN].orEmpty()
        val refresh = prefs[Keys.REFRESH_TOKEN].orEmpty()
        val uid = prefs[Keys.USER_ID].orEmpty()
        if (token.isBlank() || uid.isBlank()) {
            _session.value = null
            _restored.value = true
            return null
        }
        val loaded = SupabaseSession(
            accessToken = token,
            refreshToken = refresh,
            expiresAtEpochSeconds = prefs[Keys.EXPIRES_AT] ?: 0L,
            userId = uid,
            email = prefs[Keys.EMAIL].orEmpty(),
            phone = prefs[Keys.PHONE].orEmpty(),
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            isAnonymous = prefs[Keys.IS_ANON] ?: false
        )
        _session.value = loaded
        _restored.value = true
        if (loaded.isExpiredOrExpiringSoon() && loaded.refreshToken.isNotBlank()) {
            refreshSession(loaded.refreshToken)
        }
        return _session.value
    }

    suspend fun getValidAccessToken(): String? {
        val current = _session.value ?: return null
        if (!current.isExpiredOrExpiringSoon()) return current.accessToken
        if (current.refreshToken.isBlank()) return current.accessToken
        return refreshSession(current.refreshToken).getOrNull()?.accessToken ?: current.accessToken
    }

    suspend fun refreshSession(refreshToken: String? = _session.value?.refreshToken): Result<SupabaseSession> =
        refreshMutex.withLock {
            val tokenToUse = refreshToken?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("No refresh token available"))
            val body = JSONObject().put("refresh_token", tokenToUse)
            postAuthJson("/auth/v1/token?grant_type=refresh_token", body, bearerToken = null, isArabic = true)
                .mapCatching { json ->
                    val updated = parseSession(json) ?: error("Invalid refreshed session")
                    saveSession(updated)
                    updated
                }
        }

    suspend fun signInWithEmailPassword(
        email: String,
        password: String,
        isArabic: Boolean
    ): Result<SupabaseSession> {
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException(if (isArabic) "أدخل بريداً إلكترونياً صحيحاً." else "Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException(if (isArabic) "كلمة المرور يجب أن تكون 6 أحرف على الأقل." else "Password must be at least 6 characters."))
        }
        val payload = JSONObject()
            .put("email", cleanEmail)
            .put("password", password)
        return postAuthJson("/auth/v1/token?grant_type=password", payload, null, isArabic)
            .mapCatching { json ->
                val session = parseSession(json) ?: error(if (isArabic) "لم يتم إرجاع جلسة صالحة." else "No session returned.")
                saveSession(session)
                session
            }
    }

    suspend fun signUpWithEmailPassword(
        email: String,
        password: String,
        displayName: String,
        isArabic: Boolean
    ): Result<AuthResult> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException(if (isArabic) "أدخل بريداً إلكترونياً صحيحاً." else "Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException(if (isArabic) "كلمة المرور يجب أن تكون 6 أحرف على الأقل." else "Password must be at least 6 characters."))
        }
        val payload = JSONObject()
            .put("email", cleanEmail)
            .put("password", password)
            .put("data", JSONObject().put("display_name", cleanName).put("full_name", cleanName))
        return postAuthJson("/auth/v1/signup", payload, null, isArabic)
            .mapCatching { json ->
                val session = parseSession(json)
                if (session != null) {
                    saveSession(session)
                    AuthResult.Authenticated(session)
                } else {
                    AuthResult.MessageSent(
                        if (isArabic) "تم إنشاء الحساب! افتح رسالة التأكيد في بريدك الإلكتروني (أو عطّل Confirm email في Supabase للدخول الفوري)."
                        else "Account created! Check your inbox to confirm your email (or disable Confirm email in Supabase for instant sign-in)."
                    )
                }
            }
    }

    suspend fun sendEmailOtp(email: String, isArabic: Boolean): Result<String> {
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException(if (isArabic) "أدخل بريداً إلكترونياً صحيحاً." else "Enter a valid email address."))
        }
        val payload = JSONObject()
            .put("email", cleanEmail)
            .put("create_user", true)
        return postAuthJson("/auth/v1/otp", payload, null, isArabic).map {
            if (isArabic) "تم إرسال رمز التحقق (OTP) ورابط الدخول إلى بريدك الإلكتروني."
            else "A verification OTP code and sign-in link have been sent to your email."
        }
    }

    suspend fun verifyEmailOtp(email: String, token: String, isArabic: Boolean): Result<SupabaseSession> {
        val cleanEmail = email.trim()
        val cleanToken = token.trim()
        if (cleanToken.length < 6) {
            return Result.failure(IllegalArgumentException(if (isArabic) "أدخل رمز OTP المكون من 6 أرقام كاملاً." else "Enter the full 6-digit OTP code."))
        }
        val payload = JSONObject()
            .put("email", cleanEmail)
            .put("token", cleanToken)
            .put("type", "email")
        return postAuthJson("/auth/v1/verify", payload, null, isArabic).mapCatching { json ->
            val session = parseSession(json) ?: error(if (isArabic) "الرمز غير صالح أو منتهي." else "Invalid or expired code.")
            saveSession(session)
            session
        }
    }

    suspend fun sendPhoneOtp(phone: String, isArabic: Boolean): Result<String> {
        val cleaned = phone.trim().replace(" ", "").replace("-", "")
        if (!cleaned.startsWith("+") || cleaned.length < 9) {
            return Result.failure(IllegalArgumentException(if (isArabic) "أدخل الرقم بالصيغة الدولية مثل +201001234567." else "Enter phone in international format, e.g. +201001234567."))
        }
        val payload = JSONObject()
            .put("phone", cleaned)
            .put("create_user", true)
        return postAuthJson("/auth/v1/otp", payload, null, isArabic).map {
            if (isArabic) "تم إرسال رمز SMS إلى $cleaned." else "SMS verification code sent to $cleaned."
        }
    }

    suspend fun verifyPhoneOtp(phone: String, token: String, isArabic: Boolean): Result<SupabaseSession> {
        val cleaned = phone.trim().replace(" ", "").replace("-", "")
        val cleanToken = token.trim()
        if (cleanToken.length < 4) {
            return Result.failure(IllegalArgumentException(if (isArabic) "أدخل رمز SMS كاملاً." else "Enter the full SMS code."))
        }
        val payload = JSONObject()
            .put("phone", cleaned)
            .put("token", cleanToken)
            .put("type", "sms")
        return postAuthJson("/auth/v1/verify", payload, null, isArabic).mapCatching { json ->
            val session = parseSession(json) ?: error(if (isArabic) "الرمز غير صالح أو منتهي." else "Invalid or expired code.")
            saveSession(session)
            session
        }
    }

    suspend fun sendPasswordReset(email: String, isArabic: Boolean): Result<String> {
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException(if (isArabic) "أدخل بريدك الإلكتروني أولاً." else "Enter your email address first."))
        }
        val payload = JSONObject().put("email", cleanEmail)
        return postAuthJson("/auth/v1/recover", payload, null, isArabic).map {
            if (isArabic) "تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك."
            else "Password reset email sent."
        }
    }

    suspend fun signInAnonymouslyCloud(displayName: String, isArabic: Boolean): Result<SupabaseSession> {
        val payload = JSONObject()
            .put("data", JSONObject().put("display_name", displayName.trim().ifBlank { "Dark Chat Guest" }))
        return postAuthJson("/auth/v1/signup", payload, null, isArabic).mapCatching { json ->
            val session = parseSession(json) ?: error(
                if (isArabic) "فعّل Anonymous Sign-Ins في Supabase Dashboard → Authentication → Providers."
                else "Enable Anonymous Sign-Ins in Supabase Dashboard → Authentication → Providers."
            )
            saveSession(session)
            session
        }
    }

    suspend fun updatePassword(newPassword: String, isArabic: Boolean): Result<Unit> {
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException(if (isArabic) "كلمة المرور يجب أن تكون 6 أحرف على الأقل." else "Password must be at least 6 characters."))
        }
        val token = getValidAccessToken()
            ?: return Result.failure(IllegalStateException(if (isArabic) "يجب تسجيل الدخول أولاً." else "Sign in required."))
        return withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().put("password", newPassword).toString()
                val req = Request.Builder()
                    .url("${SupabaseConfig.url}/auth/v1/user")
                    .header("apikey", SupabaseConfig.anonKey)
                    .header("Authorization", "Bearer $token")
                    .put(payload.toRequestBody(jsonMedia))
                    .build()
                SupabaseConfig.httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException(formatSupabaseAuthError(resp.code, body, isArabic))
                }
            }.onFailure { if (it is CancellationException) throw it }
        }
    }

    suspend fun signOut() {
        val token = _session.value?.accessToken
        withContext(Dispatchers.IO) {
            if (!token.isNullOrBlank()) {
                try {
                    val req = Request.Builder()
                        .url("${SupabaseConfig.url}/auth/v1/logout")
                        .header("apikey", SupabaseConfig.anonKey)
                        .header("Authorization", "Bearer $token")
                        .post("{}".toRequestBody(jsonMedia))
                        .build()
                    SupabaseConfig.httpClient.newCall(req).execute().close()
                } catch (_: Exception) { }
            }
        }
        clearSession()
    }

    private suspend fun saveSession(session: SupabaseSession) {
        _session.value = session
        context.supabaseAuthStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.EXPIRES_AT] = session.expiresAtEpochSeconds
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.PHONE] = session.phone
            prefs[Keys.DISPLAY_NAME] = session.displayName
            prefs[Keys.IS_ANON] = session.isAnonymous
        }
    }

    private suspend fun clearSession() {
        _session.value = null
        context.supabaseAuthStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.EXPIRES_AT)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.PHONE)
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.IS_ANON)
        }
    }

    private fun parseSession(json: JSONObject): SupabaseSession? {
        val access = json.optString("access_token", "")
        val userObj = json.optJSONObject("user") ?: return null
        val uid = userObj.optString("id", "")
        if (access.isBlank() || uid.isBlank()) return null
        val refresh = json.optString("refresh_token", "")
        val expiresIn = json.optLong("expires_in", 3600L)
        val expiresAt = json.optLong("expires_at", (System.currentTimeMillis() / 1000L) + expiresIn)
        val meta = userObj.optJSONObject("user_metadata")
        val displayName = meta?.optString("display_name", "")
            ?.ifBlank { meta.optString("full_name", "") }
            ?.ifBlank { userObj.optString("email", "").substringBefore("@") }
            ?: ""
        return SupabaseSession(
            accessToken = access,
            refreshToken = refresh,
            expiresAtEpochSeconds = expiresAt,
            userId = uid,
            email = userObj.optString("email", ""),
            phone = userObj.optString("phone", ""),
            displayName = displayName,
            isAnonymous = userObj.optBoolean("is_anonymous", false)
        )
    }

    private suspend fun postAuthJson(
        path: String,
        body: JSONObject,
        bearerToken: String?,
        isArabic: Boolean
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val reqBuilder = Request.Builder()
                .url("${SupabaseConfig.url}$path")
                .header("apikey", SupabaseConfig.anonKey)
                .header("Content-Type", "application/json")
                .post(body.toString().toRequestBody(jsonMedia))
            if (!bearerToken.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer $bearerToken")
            }
            SupabaseConfig.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(formatSupabaseAuthError(resp.code, raw, isArabic))
                }
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }
        }.onFailure { if (it is CancellationException) throw it }
    }

    private fun formatSupabaseAuthError(code: Int, rawBody: String, isArabic: Boolean): String {
        val json = try { JSONObject(rawBody) } catch (_: Exception) { JSONObject() }
        val errCode = json.optString("error_code", json.optString("error", "")).lowercase()
        val msg = json.optString("msg", json.optString("error_description", json.optString("message", rawBody)))
        return when {
            errCode.contains("invalid_credentials") || msg.contains("Invalid login credentials", true) ->
                if (isArabic) "البريد الإلكتروني أو كلمة المرور غير صحيحة." else "Invalid email or password."
            errCode.contains("email_not_confirmed") || msg.contains("Email not confirmed", true) ->
                if (isArabic) "يرجى تأكيد بريدك الإلكتروني من الرسالة المرسلة إليك (أو تعطيل Confirm Email في إعدادات Supabase)."
                else "Please confirm your email address first (or disable Confirm Email in Supabase settings)."
            errCode.contains("user_already_exists") || msg.contains("already registered", true) ->
                if (isArabic) "هذا البريد الإلكتروني مسجّل بالفعل — استخدم تبويب تسجيل الدخول." else "This email is already registered — switch to Sign In."
            errCode.contains("weak_password") ->
                if (isArabic) "كلمة المرور ضعيفة، استخدم 6 أحرف وأرقام على الأقل." else "Password is too weak. Use at least 6 characters."
            errCode.contains("otp_expired") || errCode.contains("invalid_otp") ->
                if (isArabic) "رمز التحقق غير صحيح أو منتهي الصلاحية." else "Invalid or expired verification code."
            errCode.contains("over_email_send_rate_limit") || code == 429 ->
                if (isArabic) "محاولات كثيرة متتالية — انتظر دقيقة ثم أعد المحاولة." else "Rate limit reached — please wait a minute and retry."
            errCode.contains("anonymous_provider_disabled") ->
                if (isArabic) "الدخول السحابي كضيف معطّل في Supabase. فعّل Anonymous Sign-Ins من لوحة Supabase أو استخدم وضع الضيف المحلي."
                else "Cloud anonymous sign-in is disabled in Supabase. Enable it in Dashboard or use Local Guest Mode."
            errCode.contains("phone_provider_disabled") || msg.contains("sms", true) && msg.contains("unsupported", true) ->
                if (isArabic) "الدخول برقم الهاتف غير مفعّل في Supabase — فعّل مزوّد SMS من Authentication → Providers."
                else "Phone SMS auth is not enabled in Supabase — configure an SMS provider in Authentication → Providers."
            msg.isNotBlank() -> msg
            else -> if (isArabic) "خطأ في المصادقة (HTTP $code)" else "Authentication error (HTTP $code)"
        }
    }
}
