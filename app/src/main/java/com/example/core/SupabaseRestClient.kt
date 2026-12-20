package com.example.core

import android.util.Log
import com.example.data.AppTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger

class SupabaseRestClient(val authManager: SupabaseAuthManager) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    val realtime = SupabaseRealtimeHub(authManager)

    fun currentUserId(): String? = authManager.session.value?.userId
    fun requireUserId(): String = currentUserId()?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("Authentication required")

    fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    suspend fun getArray(table: String, query: String = ""): JSONArray {
        val qs = if (query.isBlank()) "" else "?$query"
        val raw = execute("GET", "/rest/v1/$table$qs", null, null)
        return if (raw.isBlank()) JSONArray() else JSONArray(raw)
    }

    suspend fun insertRow(table: String, payload: JSONObject, upsert: Boolean = false): JSONObject {
        val prefer = if (upsert) "resolution=merge-duplicates,return=representation" else "return=representation"
        val raw = execute("POST", "/rest/v1/$table", payload.toString(), prefer)
        val arr = if (raw.isBlank()) JSONArray() else JSONArray(raw)
        return if (arr.length() > 0) arr.getJSONObject(0) else payload
    }

    suspend fun patchRows(table: String, filterQuery: String, payload: JSONObject): JSONArray {
        val raw = execute("PATCH", "/rest/v1/$table?$filterQuery", payload.toString(), "return=representation")
        return if (raw.isBlank()) JSONArray() else JSONArray(raw)
    }

    suspend fun deleteRows(table: String, filterQuery: String) {
        execute("DELETE", "/rest/v1/$table?$filterQuery", null, "return=minimal")
    }

    suspend fun rpc(functionName: String, params: JSONObject): String {
        return execute("POST", "/rest/v1/rpc/$functionName", params.toString(), null)
    }

    fun <T> observeTable(
        table: String,
        pollIntervalMs: Long = 5000L,
        fetcher: suspend () -> T
    ): Flow<T> = flow {
        emit(fetcher())
        realtime.ensureConnected()
        var lastTick = System.currentTimeMillis()
        while (true) {
            var changed = false
            val waitJob = kotlinx.coroutines.coroutineScope {
                val job = launch {
                    realtime.tableEvents.collect { evtTable ->
                        if (evtTable == "*" || evtTable == table) {
                            changed = true
                        }
                    }
                }
                val start = System.currentTimeMillis()
                while (!changed && System.currentTimeMillis() - start < pollIntervalMs) {
                    delay(250L)
                }
                job.cancel()
            }
            if (changed || System.currentTimeMillis() - lastTick >= pollIntervalMs) {
                emit(fetcher())
                lastTick = System.currentTimeMillis()
            }
            waitJob
        }
    }

    private suspend fun execute(
        method: String,
        path: String,
        jsonBody: String?,
        prefer: String?,
        retried: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val token = authManager.getValidAccessToken()
            ?: throw IllegalStateException("Authentication required")
        val reqBuilder = Request.Builder()
            .url("${SupabaseConfig.url}$path")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
        if (prefer != null) reqBuilder.header("Prefer", prefer)
        when (method) {
            "GET" -> reqBuilder.get()
            "POST" -> reqBuilder.post((jsonBody ?: "{}").toRequestBody(jsonMedia))
            "PATCH" -> reqBuilder.patch((jsonBody ?: "{}").toRequestBody(jsonMedia))
            "DELETE" -> reqBuilder.delete()
            else -> reqBuilder.get()
        }
        try {
            SupabaseConfig.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code == 401 && !retried && !authManager.session.value?.refreshToken.isNullOrBlank()) {
                    val refreshed = authManager.refreshSession()
                    if (refreshed.isSuccess) {
                        return@withContext execute(method, path, jsonBody, prefer, retried = true)
                    }
                }
                if (!resp.isSuccessful) {
                    val friendly = formatPostgrestError(resp.code, raw)
                    Log.e("SupabaseREST", "$method $path -> ${resp.code}: $raw")
                    throw IllegalStateException(friendly)
                }
                raw
            }
        } catch (ce: CancellationException) {
            throw ce
        }
    }

    private fun formatPostgrestError(code: Int, raw: String): String {
        return when {
            code == 404 || raw.contains("PGRST205") || raw.contains("42P01") ->
                "Missing Supabase table — run supabase_schema.sql in Supabase SQL Editor."
            raw.contains("42501") || code == 403 ->
                "Permission denied by Supabase Row-Level Security (RLS)."
            else -> {
                val msg = try {
                    val obj = JSONObject(raw)
                    obj.optString("message", obj.optString("error", raw))
                } catch (_: Exception) { raw }
                msg.take(200).ifBlank { "Supabase error (HTTP $code)" }
            }
        }
    }

    companion object {
        private val isoFormats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )

        fun parseTimestamp(raw: String?): AppTimestamp? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.replace(Regex("(\\.\\d{3})\\d+"), "$1")
            for (pattern in isoFormats) {
                try {
                    val fmt = SimpleDateFormat(pattern, Locale.US)
                    fmt.timeZone = TimeZone.getTimeZone("UTC")
                    val d = fmt.parse(normalized) ?: continue
                    return AppTimestamp.fromMillis(d.time)
                } catch (_: Exception) { }
            }
            return null
        }

        fun stringList(json: JSONObject, key: String): List<String> {
            val arr = json.optJSONArray(key) ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i, "")
                    if (v.isNotEmpty()) add(v)
                }
            }
        }

        fun stringMap(json: JSONObject, key: String): Map<String, String> {
            val obj = json.optJSONObject(key) ?: return emptyMap()
            return buildMap {
                obj.keys().forEach { k -> put(k, obj.optString(k, "")) }
            }
        }

        fun toJsonArray(list: List<String>): JSONArray {
            val arr = JSONArray()
            list.forEach { arr.put(it) }
            return arr
        }

        fun toJsonObject(map: Map<String, String>): JSONObject {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            return obj
        }
    }
}

class SupabaseRealtimeHub(private val authManager: SupabaseAuthManager) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refCounter = AtomicInteger(1)
    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var connected = false

    private val _tableEvents = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val tableEvents: SharedFlow<String> = _tableEvents.asSharedFlow()

    @Synchronized
    fun ensureConnected() {
        if (connected) return
        val token = authManager.session.value?.accessToken ?: return
        connected = true
        val req = Request.Builder().url(SupabaseConfig.realtimeWebSocketUrl()).build()
        webSocket = SupabaseConfig.httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val joinRef = refCounter.getAndIncrement().toString()
                val joinPayload = JSONObject()
                    .put("topic", "realtime:public")
                    .put("event", "phx_join")
                    .put(
                        "payload",
                        JSONObject().put(
                            "config",
                            JSONObject().put(
                                "postgres_changes",
                                JSONArray().put(
                                    JSONObject()
                                        .put("event", "*")
                                        .put("schema", "public")
                                )
                            )
                        ).put("access_token", token)
                    )
                    .put("ref", joinRef)
                ws.send(joinPayload.toString())
                heartbeatJob?.cancel()
                heartbeatJob = scope.launch {
                    while (connected) {
                        delay(25_000L)
                        val hb = JSONObject()
                            .put("topic", "phoenix")
                            .put("event", "heartbeat")
                            .put("payload", JSONObject())
                            .put("ref", refCounter.getAndIncrement().toString())
                        ws.send(hb.toString())
                    }
                }
            }

            override fun onMessage(ws: WebSocket, text: String) {
                try {
                    val obj = JSONObject(text)
                    val evt = obj.optString("event", "")
                    if (evt == "postgres_changes") {
                        val table = obj.optJSONObject("payload")
                            ?.optJSONObject("data")
                            ?.optString("table", "*") ?: "*"
                        _tableEvents.tryEmit(table)
                    }
                } catch (_: Exception) { }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                Log.d("SupabaseRT", "WebSocket disconnected (polling active): ${t.message}")
                connected = false
                heartbeatJob?.cancel()
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                connected = false
                heartbeatJob?.cancel()
            }
        })
    }

    @Synchronized
    fun disconnect() {
        connected = false
        heartbeatJob?.cancel()
        webSocket?.close(1000, "Sign out")
        webSocket = null
    }
}
