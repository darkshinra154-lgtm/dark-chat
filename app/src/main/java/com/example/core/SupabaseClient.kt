package com.example.core

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private val Context.supabaseAuthStore: DataStore<Preferences> by preferencesDataStore(
    name = "dark_chat_supabase_auth"
)

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val displayName: String,
    val expiresAtEpochSec: Long
)

sealed interface SignUpResult {
    data class Authenticated(val session: SupabaseSession) : SignUpResult
    data object NeedsEmailConfirmation : SignUpResult
}

class SupabaseException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

fun extractSupabaseError(error: Throwable): Throwable? {
    if (error is CancellationException) return null
    return error
}

fun urlEncode(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name())

class SupabaseClient(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val EXPIRES_AT = longPreferencesKey("expires_at")
    }

    private val _session = MutableStateFlow<SupabaseSession?>(null)
    val session: StateFlow<SupabaseSession?> = _session.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    val realtime: SupabaseRealtime by lazy { SupabaseRealtime(this) }

    init {
        scope.launch {
            restoreSession()
            _isReady.value = true
        }
    }

    val currentUserId: String? get() = _session.value?.userId
    val currentEmail: String? get() = _session.value?.email
    val currentDisplayName: String? get() = _session.value?.displayName

    fun isVerifiedOwnerAdmin(): Boolean {
        val email = _session.value?.email?.lowercase() ?: return false
        return email == ADMIN_EMAIL
    }

    private suspend fun restoreSession() {
        runCatching {
            val prefs = appContext.supabaseAuthStore.data.first()
            val access = prefs[Keys.ACCESS_TOKEN]
            val refresh = prefs[Keys.REFRESH_TOKEN]
            val uid = prefs[Keys.USER_ID]
            if (!access.isNullOrBlank() && !refresh.isNullOrBlank() && !uid.isNullOrBlank()) {
                _session.value = SupabaseSession(
                    accessToken = access,
                    refreshToken = refresh,
                    userId = uid,
                    email = prefs[Keys.EMAIL].orEmpty(),
                    displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
                    expiresAtEpochSec = prefs[Keys.EXPIRES_AT] ?: 0L
                )
                if (SupabaseConfig.isConfigured) {
                    refreshSessionIfNeeded()
                }
            }
        }.onFailure {
            Log.w(TAG, "Failed to restore Supabase session: ${it.message}")
        }
    }

    private suspend fun persistSession(s: SupabaseSession?) {
        _session.value = s
        appContext.supabaseAuthStore.edit { prefs ->
            if (s == null) {
                prefs.clear()
            } else {
                prefs[Keys.ACCESS_TOKEN] = s.accessToken
                prefs[Keys.REFRESH_TOKEN] = s.refreshToken
                prefs[Keys.USER_ID] = s.userId
                prefs[Keys.EMAIL] = s.email
                prefs[Keys.DISPLAY_NAME] = s.displayName
                prefs[Keys.EXPIRES_AT] = s.expiresAtEpochSec
            }
        }
    }

    suspend fun signUp(email: String, password: String, displayName: String): Result<SignUpResult> =
        withContext(Dispatchers.IO) {
            if (!SupabaseConfig.isConfigured) {
                return@withContext Result.failure(SupabaseException(0, "Supabase is not configured yet."))
            }
            runCatching {
                val payload = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                    put("data", JSONObject().apply {
                        put("display_name", displayName.trim())
                    })
                }
                val req = Request.Builder()
                    .url("${SupabaseConfig.authUrl}/signup")
                    .addHeader("apikey", SupabaseConfig.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                val body = executeForBody(req)
                val obj = JSONObject(body)
                val accessToken = obj.optString("access_token")
                if (accessToken.isNotBlank()) {
                    val session = parseSession(obj)
                    persistSession(session)
                    realtime.start()
                    SignUpResult.Authenticated(session)
                } else {
                    SignUpResult.NeedsEmailConfirmation
                }
            }
        }

    suspend fun signInWithPassword(email: String, password: String): Result<SupabaseSession> =
        withContext(Dispatchers.IO) {
            if (!SupabaseConfig.isConfigured) {
                return@withContext Result.failure(SupabaseException(0, "Supabase is not configured yet."))
            }
            runCatching {
                val payload = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                }
                val req = Request.Builder()
                    .url("${SupabaseConfig.authUrl}/token?grant_type=password")
                    .addHeader("apikey", SupabaseConfig.anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()

                val body = executeForBody(req)
                val session = parseSession(JSONObject(body))
                persistSession(session)
                realtime.start()
                session
            }
        }

    suspend fun refreshSessionIfNeeded(): String? = refreshMutex.withLock {
        val current = _session.value ?: return@withLock null
        val nowSec = System.currentTimeMillis() / 1000L
        if (current.expiresAtEpochSec > nowSec + 60L) {
            return@withLock current.accessToken
        }
        if (!SupabaseConfig.isConfigured) return@withLock current.accessToken

        return@withLock try {
            val payload = JSONObject().apply {
                put("refresh_token", current.refreshToken)
            }
            val req = Request.Builder()
                .url("${SupabaseConfig.authUrl}/token?grant_type=refresh_token")
                .addHeader("apikey", SupabaseConfig.anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            val body = executeForBody(req)
            val refreshed = parseSession(JSONObject(body))
            persistSession(refreshed)
            refreshed.accessToken
        } catch (e: SupabaseException) {
            Log.w(TAG, "Token refresh failed (${e.statusCode}): ${e.message}")
            if (e.statusCode == 400 || e.statusCode == 401) {
                persistSession(null)
                realtime.stop()
                null
            } else {
                current.accessToken
            }
        } catch (e: Exception) {
            Log.w(TAG, "Token refresh error: ${e.message}")
            current.accessToken
        }
    }

    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val token = _session.value?.accessToken
            realtime.stop()
            if (SupabaseConfig.isConfigured && !token.isNullOrBlank()) {
                runCatching {
                    val req = Request.Builder()
                        .url("${SupabaseConfig.authUrl}/logout")
                        .addHeader("apikey", SupabaseConfig.anonKey)
                        .addHeader("Authorization", "Bearer $token")
                        .post("".toRequestBody(jsonMedia))
                        .build()
                    okHttp.newCall(req).execute().close()
                }
            }
            persistSession(null)
        }
    }

    private suspend fun requireAuthHeaders(): Pair<String, String> {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseException(0, "Supabase is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets.")
        }
        val token = refreshSessionIfNeeded()
            ?: throw SupabaseException(401, "Session expired. Please sign in again.")
        return SupabaseConfig.anonKey to "Bearer $token"
    }

    suspend fun getArray(tableAndQuery: String): JSONArray = withContext(Dispatchers.IO) {
        val (apikey, bearer) = requireAuthHeaders()
        val req = Request.Builder()
            .url("${SupabaseConfig.restUrl}/$tableAndQuery")
            .addHeader("apikey", apikey)
            .addHeader("Authorization", bearer)
            .addHeader("Accept", "application/json")
            .get()
            .build()
        val body = executeForBody(req)
        if (body.isBlank()) JSONArray() else JSONArray(body)
    }

    suspend fun getSingleOrNull(tableAndQuery: String): JSONObject? = withContext(Dispatchers.IO) {
        val arr = getArray(tableAndQuery)
        if (arr.length() > 0) arr.getJSONObject(0) else null
    }

    suspend fun postReturnArray(
        table: String,
        body: JSONObject,
        prefer: String = "return=representation"
    ): JSONArray = withContext(Dispatchers.IO) {
        val (apikey, bearer) = requireAuthHeaders()
        val req = Request.Builder()
            .url("${SupabaseConfig.restUrl}/$table")
            .addHeader("apikey", apikey)
            .addHeader("Authorization", bearer)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", prefer)
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
        val resp = executeForBody(req)
        if (resp.isBlank()) JSONArray() else JSONArray(resp)
    }

    suspend fun upsert(
        table: String,
        onConflict: String,
        body: JSONObject
    ): Unit = withContext(Dispatchers.IO) {
        val (apikey, bearer) = requireAuthHeaders()
        val req = Request.Builder()
            .url("${SupabaseConfig.restUrl}/$table?on_conflict=$onConflict")
            .addHeader("apikey", apikey)
            .addHeader("Authorization", bearer)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
        executeForBody(req)
    }

    suspend fun patch(
        tableAndFilter: String,
        body: JSONObject,
        prefer: String = "return=minimal"
    ): String = withContext(Dispatchers.IO) {
        val (apikey, bearer) = requireAuthHeaders()
        val req = Request.Builder()
            .url("${SupabaseConfig.restUrl}/$tableAndFilter")
            .addHeader("apikey", apikey)
            .addHeader("Authorization", bearer)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", prefer)
            .patch(body.toString().toRequestBody(jsonMedia))
            .build()
        executeForBody(req)
    }

    suspend fun delete(tableAndFilter: String): Unit = withContext(Dispatchers.IO) {
        val (apikey, bearer) = requireAuthHeaders()
        val req = Request.Builder()
            .url("${SupabaseConfig.restUrl}/$tableAndFilter")
            .addHeader("apikey", apikey)
            .addHeader("Authorization", bearer)
            .delete()
            .build()
        executeForBody(req)
    }

    suspend fun rpc(functionName: String, params: JSONObject = JSONObject()): String =
        withContext(Dispatchers.IO) {
            val (apikey, bearer) = requireAuthHeaders()
            val req = Request.Builder()
                .url("${SupabaseConfig.restUrl}/rpc/$functionName")
                .addHeader("apikey", apikey)
                .addHeader("Authorization", bearer)
                .addHeader("Content-Type", "application/json")
                .post(params.toString().toRequestBody(jsonMedia))
                .build()
            executeForBody(req)
        }

    private fun executeForBody(request: Request): String {
        okHttp.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsedMsg = parseErrorMessage(raw, response.code)
                Log.w(TAG, "HTTP ${response.code} ${request.method} ${request.url.encodedPath}: $parsedMsg")
                throw SupabaseException(response.code, parsedMsg)
            }
            return raw
        }
    }

    private fun parseErrorMessage(raw: String, statusCode: Int): String {
        return try {
            val obj = JSONObject(raw)
            obj.optString("msg")
                .ifBlank { obj.optString("message") }
                .ifBlank { obj.optString("error_description") }
                .ifBlank { obj.optString("error") }
                .ifBlank { "Request failed ($statusCode)" }
        } catch (_: Exception) {
            raw.take(180).ifBlank { "Request failed ($statusCode)" }
        }
    }

    private fun parseSession(obj: JSONObject): SupabaseSession {
        val accessToken = obj.getString("access_token")
        val refreshToken = obj.getString("refresh_token")
        val expiresIn = obj.optLong("expires_in", 3600L)
        val expiresAt = obj.optLong("expires_at", (System.currentTimeMillis() / 1000L) + expiresIn)
        val user = obj.getJSONObject("user")
        val uid = user.getString("id")
        val email = user.optString("email", "")
        val meta = user.optJSONObject("user_metadata")
        val displayName = meta?.optString("display_name")
            ?.ifBlank { meta.optString("full_name") }
            ?.ifBlank { email.substringBefore("@") }
            ?: email.substringBefore("@").ifBlank { "Dark Chat User" }

        return SupabaseSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = uid,
            email = email,
            displayName = displayName,
            expiresAtEpochSec = expiresAt
        )
    }

    companion object {
        private const val TAG = "SupabaseClient"
        const val ADMIN_EMAIL = "darkshinra154@gmail.com"
    }
}
