package com.example.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ServerEvent(
    val topic: String,
    val conversationId: String = "",
    val channelId: String = "",
    val ts: Long = System.currentTimeMillis()
)

data class ServerHealth(
    val ok: Boolean,
    val version: String = "",
    val storage: String = "json-files",
    val brevoConfigured: Boolean = false,
    val brevoSenderEmail: String = "",
    val brevoSenderName: String = "Digital Chat",
    val livekitConfigured: Boolean = false,
    val livekitUrl: String = "",
    val mediaUploadsEnabled: Boolean = true,
    val e2eeImplemented: Boolean = false,
    val fcmPushEnabled: Boolean = false,
    val hasAdmin: Boolean = false,
    val publicBaseUrl: String = "",
    val latencyMs: Long = 0L,
    val errorMessage: String = ""
)

data class LiveKitTokenResponse(
    val url: String,
    val token: String,
    val roomName: String,
    val identity: String,
    val name: String,
    val callType: String,
    val expiresAt: Long
)

data class AuthSession(
    val token: String = "",
    val userId: String = "",
    val email: String = "",
    val isAdmin: Boolean = false,
    val isOwner: Boolean = false
) {
    val isAuthenticated: Boolean get() = token.isNotBlank() && userId.isNotBlank()
}

/**
 * HTTP + Server-Sent Events (SSE) client for the self-hosted Dark Chat Node.js server.
 *
 * Works seamlessly against:
 * - Reserved ngrok HTTPS domain: https://composure-hatchet-parasail.ngrok-free.dev
 * - Termux on the same phone: http://127.0.0.1:3000
 * - Android Emulator hitting host PC: http://10.0.2.2:3000
 * - Any deployed HTTPS platform (Render, Railway, Cloudflare Tunnel, VPS)
 */
class ServerApiClient(
    initialBaseUrl: String = DEFAULT_SERVER_URL
) {
    companion object {
        const val DEFAULT_SERVER_URL = "https://composure-hatchet-parasail.ngrok-free.dev"
        const val LOCAL_TERMUX_URL = "http://127.0.0.1:3000"
        const val EMULATOR_SERVER_URL = "http://10.0.2.2:3000"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val INVITE_URL_REGEX = Regex("/(?:invite/(?:group|community|channel)|join)/([A-Za-z0-9_-]{4,40})", RegexOption.IGNORE_CASE)

        fun normalizeServerUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return DEFAULT_SERVER_URL
            val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else if (trimmed.contains("ngrok", ignoreCase = true) || !trimmed.contains(":")) {
                "https://$trimmed"
            } else {
                "http://$trimmed"
            }
            return withScheme.trimEnd('/')
        }

        fun buildInviteUrl(baseUrl: String, targetType: String, rawCode: String): String {
            val code = extractInviteCode(rawCode)
            if (code.isBlank()) return ""
            val cleanBase = normalizeServerUrl(baseUrl)
            val safeType = when (targetType.lowercase()) {
                "community" -> "community"
                "channel" -> "channel"
                else -> "group"
            }
            return "$cleanBase/invite/$safeType/${encodeSegment(code)}?s=cl&p=a&iam=2"
        }

        fun extractInviteCode(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            val match = INVITE_URL_REGEX.find(trimmed)
            if (match != null) return match.groupValues[1].uppercase()
            val cleaned = trimmed.substringBefore("?").substringAfterLast("/").trim()
            return cleaned.uppercase()
        }

        fun encodeSegment(value: String): String =
            URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val sseClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // Keep SSE stream open indefinitely
        .build()

    private val sseScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sseJob: Job? = null

    private val _baseUrl = MutableStateFlow(normalizeServerUrl(initialBaseUrl))
    val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

    private val _session = MutableStateFlow(AuthSession())
    val session: StateFlow<AuthSession> = _session.asStateFlow()

    private val _events = MutableSharedFlow<ServerEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<ServerEvent> = _events.asSharedFlow()

    private val _streamConnected = MutableStateFlow(false)
    val streamConnected: StateFlow<Boolean> = _streamConnected.asStateFlow()

    private val _restriction = MutableStateFlow<AccountRestriction?>(null)
    val restriction: StateFlow<AccountRestriction?> = _restriction.asStateFlow()

    val currentUserId: String get() = _session.value.userId
    val currentEmail: String get() = _session.value.email
    val isAdmin: Boolean get() = _session.value.isAdmin
    val isOwner: Boolean get() = _session.value.isOwner

    fun triggerRestriction(email: String, status: String, reason: String) {
        _restriction.value = AccountRestriction(
            email = email.ifBlank { _session.value.email },
            status = if (status == "suspended") "suspended" else "banned",
            reason = reason
        )
        _session.value = AuthSession()
        stopEventStream()
    }

    fun clearRestriction() {
        _restriction.value = null
    }

    fun updateBaseUrl(rawUrl: String): String {
        val clean = normalizeServerUrl(rawUrl)
        if (_baseUrl.value != clean) {
            _baseUrl.value = clean
            restartEventStreamIfSignedIn()
        }
        return clean
    }

    fun setSession(session: AuthSession) {
        _session.value = session
        if (session.isAuthenticated) startEventStream()
        else stopEventStream()
    }

    fun clearSession() {
        _session.value = AuthSession()
        stopEventStream()
    }

    fun restartEventStreamIfSignedIn() {
        if (_session.value.isAuthenticated) startEventStream()
        else stopEventStream()
    }

    private fun startEventStream() {
        stopEventStream()
        sseJob = sseScope.launch {
            var backoffMs = 1500L
            while (isActive && _session.value.isAuthenticated) {
                val url = "${_baseUrl.value}/api/events"
                val token = _session.value.token
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("Authorization", "Bearer $token")
                        .header("Accept", "text/event-stream")
                        .header("ngrok-skip-browser-warning", "true")
                        .get()
                        .build()
                    sseClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            _streamConnected.value = false
                            if (resp.code == 403) {
                                val rawErr = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                                val errJson = runCatching { JSONObject(rawErr) }.getOrNull()
                                val errCode = errJson?.optString("code").orEmpty()
                                if (errCode == "ACCOUNT_BANNED" || errCode == "ACCOUNT_SUSPENDED") {
                                    triggerRestriction(
                                        email = _session.value.email,
                                        status = if (errCode == "ACCOUNT_SUSPENDED") "suspended" else "banned",
                                        reason = errJson?.optString("banReason").orEmpty()
                                    )
                                    return@use
                                }
                            }
                            if (resp.code == 401) {
                                delay(backoffMs)
                                return@use
                            }
                            throw ServerApiException(resp.code, friendlyHttpMessage(resp.code))
                        }
                        _streamConnected.value = true
                        backoffMs = 1500L
                        val body = resp.body ?: return@use
                        BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                            while (isActive && _session.value.isAuthenticated) {
                                val line = reader.readLine() ?: break
                                if (line.startsWith("data:")) {
                                    val raw = line.removePrefix("data:").trim()
                                    if (raw.isNotEmpty()) {
                                        runCatching {
                                            val json = JSONObject(raw)
                                            val topic = json.optString("topic")
                                            if (topic.isNotBlank() && topic != "connected") {
                                                _events.tryEmit(
                                                    ServerEvent(
                                                        topic = topic,
                                                        conversationId = json.optString("conversationId"),
                                                        channelId = json.optString("channelId"),
                                                        ts = json.optLong("ts", System.currentTimeMillis())
                                                    )
                                                )
                                            } else if (topic == "connected") {
                                                _events.tryEmit(ServerEvent(topic = "refresh_all"))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _streamConnected.value = false
                }
                delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(15_000L)
            }
            _streamConnected.value = false
        }
    }

    fun stopEventStream() {
        sseJob?.cancel()
        sseJob = null
        _streamConnected.value = false
    }

    suspend fun checkHealth(customBaseUrl: String? = null): ServerHealth = withContext(Dispatchers.IO) {
        val target = normalizeServerUrl(customBaseUrl ?: _baseUrl.value)
        val started = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url("$target/api/health")
                .header("ngrok-skip-browser-warning", "true")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val latency = System.currentTimeMillis() - started
                if (!resp.isSuccessful) {
                    return@withContext ServerHealth(
                        ok = false,
                        latencyMs = latency,
                        errorMessage = friendlyHttpMessage(resp.code)
                    )
                }
                val json = JSONObject(raw)
                ServerHealth(
                    ok = json.optBoolean("ok", false),
                    version = json.optString("version", "2.1.0"),
                    storage = json.optString("storage", "json-files"),
                    brevoConfigured = json.optBoolean("brevoConfigured", false),
                    brevoSenderEmail = json.optString("brevoSenderEmail", ""),
                    brevoSenderName = json.optString("brevoSenderName", "Digital Chat"),
                    livekitConfigured = json.optBoolean("livekitConfigured", false),
                    livekitUrl = json.optString("livekitUrl", ""),
                    mediaUploadsEnabled = json.optBoolean("mediaUploadsEnabled", true),
                    e2eeImplemented = json.optBoolean("e2eeImplemented", false),
                    fcmPushEnabled = json.optBoolean("fcmPushEnabled", false),
                    hasAdmin = json.optBoolean("hasAdmin", false),
                    publicBaseUrl = json.optString("publicBaseUrl", ""),
                    latencyMs = latency
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ServerHealth(
                ok = false,
                latencyMs = System.currentTimeMillis() - started,
                errorMessage = friendlyHttpMessage(0)
            )
        }
    }

    suspend fun submitBanAppeal(email: String, reason: String): Result<String> = runCatching {
        val resp = postJson(
            "/api/auth/ban-appeal",
            JSONObject()
                .put("email", email.trim())
                .put("reason", reason.trim()),
            requireAuth = false
        )
        resp.optString("message", "تم استلام طلب المراجعة بنجاح.")
    }

    suspend fun getJson(path: String, requireAuth: Boolean = true): JSONObject =
        requestJson("GET", path, null, requireAuth)

    suspend fun postJson(path: String, body: JSONObject = JSONObject(), requireAuth: Boolean = true): JSONObject =
        requestJson("POST", path, body, requireAuth)

    suspend fun patchJson(path: String, body: JSONObject = JSONObject(), requireAuth: Boolean = true): JSONObject =
        requestJson("PATCH", path, body, requireAuth)

    suspend fun deleteJson(path: String, requireAuth: Boolean = true): JSONObject =
        requestJson("DELETE", path, null, requireAuth)

    suspend fun deleteJsonWithBody(path: String, body: JSONObject, requireAuth: Boolean = true): JSONObject =
        requestJson("DELETE", path, body, requireAuth)

    suspend fun putJson(path: String, body: JSONObject = JSONObject(), requireAuth: Boolean = true): JSONObject =
        requestJson("PUT", path, body, requireAuth)

    suspend fun uploadBinaryMedia(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        conversationId: String = "",
        viewOnce: Boolean = false,
        durationMs: Long = 0L
    ): JSONObject = withContext(Dispatchers.IO) {
        val token = _session.value.token
        if (token.isBlank()) throw ServerApiException(401, "يجب تسجيل الدخول أولاً.")
        val safeName = encodeSegment(fileName.ifBlank { "file" })
        val safeMime = mimeType.ifBlank { "application/octet-stream" }
        val url = buildString {
            append("${_baseUrl.value}/api/media/upload")
            append("?fileName=").append(safeName)
            append("&mimeType=").append(encodeSegment(safeMime))
            if (conversationId.isNotBlank()) append("&conversationId=").append(encodeSegment(conversationId))
            if (viewOnce) append("&viewOnce=true")
            if (durationMs > 0L) append("&durationMs=").append(durationMs)
        }
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("ngrok-skip-browser-warning", "true")
            .post(bytes.toRequestBody(safeMime.toMediaType()))
            .build()
        try {
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                if (!resp.isSuccessful) {
                    val code = json.optString("code")
                    if (code == "ACCOUNT_BANNED" || code == "ACCOUNT_SUSPENDED") {
                        triggerRestriction(_session.value.email, if (code == "ACCOUNT_SUSPENDED") "suspended" else "banned", json.optString("banReason"))
                    }
                    throw ServerApiException(resp.code, friendlyHttpMessage(resp.code, json.optString("error")), code, json.optString("banReason"))
                }
                json
            }
        } catch (e: ServerApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            throw ServerApiException(0, friendlyHttpMessage(0))
        }
    }

    suspend fun downloadMediaBytes(mediaId: String): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
        val token = _session.value.token
        if (token.isBlank()) throw ServerApiException(401, "يرجى تسجيل الدخول أولاً.")
        val req = Request.Builder()
            .url("${_baseUrl.value}/api/media/${encodeSegment(mediaId)}")
            .header("Authorization", "Bearer $token")
            .header("ngrok-skip-browser-warning", "true")
            .get()
            .build()
        try {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                    val code = json.optString("code")
                    if (code == "ACCOUNT_BANNED" || code == "ACCOUNT_SUSPENDED") {
                        triggerRestriction(_session.value.email, if (code == "ACCOUNT_SUSPENDED") "suspended" else "banned", json.optString("banReason"))
                    }
                    throw ServerApiException(resp.code, friendlyHttpMessage(resp.code, json.optString("error")), code, json.optString("banReason"))
                }
                val contentType = resp.header("Content-Type", "application/octet-stream").orEmpty()
                val bytes = resp.body?.bytes() ?: ByteArray(0)
                bytes to contentType
            }
        } catch (e: ServerApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            throw ServerApiException(0, friendlyHttpMessage(0))
        }
    }

    private suspend fun requestJson(
        method: String,
        path: String,
        body: JSONObject?,
        requireAuth: Boolean
    ): JSONObject = withContext(Dispatchers.IO) {
        val url = "${_baseUrl.value}$path"
        val builder = Request.Builder()
            .url(url)
            .header("ngrok-skip-browser-warning", "true")
        val token = _session.value.token
        if (requireAuth) {
            if (token.isBlank()) throw ServerApiException(401, "يجب تسجيل الدخول أولاً.")
            builder.header("Authorization", "Bearer $token")
        } else if (token.isNotBlank()) {
            builder.header("Authorization", "Bearer $token")
        }

        val reqBody = body?.toString()?.toRequestBody(JSON_MEDIA)
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(reqBody ?: "{}".toRequestBody(JSON_MEDIA))
            "PATCH" -> builder.patch(reqBody ?: "{}".toRequestBody(JSON_MEDIA))
            "DELETE" -> builder.delete(reqBody)
            else -> builder.method(method, reqBody)
        }

        try {
            httpClient.newCall(builder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = if (raw.isNotBlank()) {
                    runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                } else JSONObject()

                if (!resp.isSuccessful) {
                    val code = json.optString("code")
                    val banReason = json.optString("banReason")
                    val rawMsg = json.optString("error")
                    if (code == "ACCOUNT_BANNED" || code == "ACCOUNT_SUSPENDED") {
                        val targetEmail = body?.optString("email").orEmpty().ifBlank { _session.value.email }
                        triggerRestriction(
                            email = targetEmail,
                            status = if (code == "ACCOUNT_SUSPENDED") "suspended" else "banned",
                            reason = banReason
                        )
                    }
                    val msg = friendlyHttpMessage(resp.code, rawMsg)
                    throw ServerApiException(resp.code, msg, code, banReason)
                }
                json
            }
        } catch (e: ServerApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            throw ServerApiException(0, friendlyHttpMessage(0))
        }
    }
}
