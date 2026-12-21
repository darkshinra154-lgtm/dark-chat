package com.example.core

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.PreferencesRepository
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * FCM-free background sync worker using Android WorkManager.
 * Periodically checks GET /api/sync/notifications?since=<ts> when the app is backgrounded.
 */
class BackgroundSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesRepository(applicationContext)
        val session = prefs.savedSession.first()
        if (!session.isAuthenticated) return Result.success()

        val baseUrl = prefs.serverUrl.first()
        val lastSync = prefs.lastSyncTs.first()
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        return try {
            val req = Request.Builder()
                .url("$baseUrl/api/sync/notifications?since=$lastSync")
                .header("Authorization", "Bearer ${session.token}")
                .header("ngrok-skip-browser-warning", "true")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return Result.retry()
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val serverTime = json.optLong("serverTime", System.currentTimeMillis())

                val msgs = json.optJSONArray("unreadMessages")
                if (msgs != null) {
                    for (i in 0 until msgs.length()) {
                        val m = msgs.optJSONObject(i) ?: continue
                        if (m.optBoolean("muted", false)) continue
                        AppNotificationHelper.showMessageNotification(
                            context = applicationContext,
                            conversationId = m.optString("conversationId"),
                            title = m.optString("conversationTitle").ifBlank { m.optString("senderName") },
                            body = "${m.optString("senderName")}: ${m.optString("preview")}"
                        )
                    }
                }

                val calls = json.optJSONArray("ringingCalls")
                if (calls != null) {
                    for (i in 0 until calls.length()) {
                        val c = calls.optJSONObject(i) ?: continue
                        AppNotificationHelper.showIncomingCallNotification(
                            context = applicationContext,
                            callId = c.optString("id"),
                            peerName = c.optString("callerName"),
                            callType = c.optString("callType", "voice")
                        )
                    }
                }

                prefs.setLastSyncTs(serverTime)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "dark_chat_background_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<BackgroundSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
