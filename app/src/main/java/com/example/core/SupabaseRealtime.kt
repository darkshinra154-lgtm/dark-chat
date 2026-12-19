package com.example.core

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lightweight Supabase Realtime client over OkHttp WebSocket using Phoenix Channels v1.0.0.
 * Emits table names whenever `postgres_changes` arrives, and keeps a fallback refresh tick
 * so screens remain synchronized even on transient network drops.
 */
class SupabaseRealtime(private val client: SupabaseClient) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refCounter = AtomicInteger(1)
    private val _changes = MutableSharedFlow<String>(extraBufferCapacity = 64)

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    private var started = false

    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null

    private val watchedTables = listOf(
        "conversations",
        "messages",
        "channels",
        "channel_posts",
        "statuses",
        "communities",
        "reports"
    )

    fun start() {
        if (started || !SupabaseConfig.isConfigured || client.session.value == null) return
        started = true
        connect()
    }

    fun stop() {
        started = false
        heartbeatJob?.cancel()
        reconnectJob?.cancel()
        heartbeatJob = null
        reconnectJob = null
        webSocket?.close(1000, "Sign out")
        webSocket = null
    }

    fun notifyLocalChange(table: String) {
        _changes.tryEmit(table)
    }

    fun observeTable(table: String, fallbackPollMs: Long = 15_000L): Flow<Unit> = channelFlow {
        send(Unit)
        val eventJob = launch {
            _changes.filter { it == table }.collect {
                send(Unit)
            }
        }
        val pollJob = launch {
            while (true) {
                delay(fallbackPollMs)
                send(Unit)
            }
        }
        eventJob.join()
        pollJob.cancel()
    }

    private fun connect() {
        if (!started) return
        val wsUrl = SupabaseConfig.realtimeWsUrl
        val request = Request.Builder().url(wsUrl).build()
        webSocket = client.okHttp.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "Realtime connected")
                val token = client.session.value?.accessToken.orEmpty()
                watchedTables.forEach { table ->
                    val join = JSONObject().apply {
                        put("topic", "realtime:public:$table")
                        put("event", "phx_join")
                        put("payload", JSONObject().apply {
                            if (token.isNotBlank()) put("access_token", token)
                            put("config", JSONObject().apply {
                                put("broadcast", JSONObject().put("self", false))
                                put("presence", JSONObject().put("key", ""))
                                put("postgres_changes", JSONArray().apply {
                                    put(JSONObject().apply {
                                        put("event", "*")
                                        put("schema", "public")
                                        put("table", table)
                                    })
                                })
                            })
                        })
                        put("ref", refCounter.getAndIncrement().toString())
                    }
                    webSocket.send(join.toString())
                }
                startHeartbeat(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val obj = JSONObject(text)
                    val event = obj.optString("event")
                    if (event == "postgres_changes") {
                        val table = obj.optJSONObject("payload")
                            ?.optJSONObject("data")
                            ?.optString("table")
                            .orEmpty()
                        if (table.isNotBlank()) {
                            _changes.tryEmit(table)
                        }
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.w(TAG, "Realtime failure: ${t.message}")
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (started) scheduleReconnect()
            }
        })
    }

    private fun startHeartbeat(ws: WebSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (started) {
                delay(25_000L)
                val hb = JSONObject().apply {
                    put("topic", "phoenix")
                    put("event", "heartbeat")
                    put("payload", JSONObject())
                    put("ref", refCounter.getAndIncrement().toString())
                }
                ws.send(hb.toString())
            }
        }
    }

    private fun scheduleReconnect() {
        heartbeatJob?.cancel()
        if (!started || reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            delay(5_000L)
            if (started) connect()
        }
    }

    companion object {
        private const val TAG = "SupabaseRealtime"
    }
}
