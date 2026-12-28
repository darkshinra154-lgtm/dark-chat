package com.digitalchat.admin

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private val Context.adminPrefs by preferencesDataStore("dc_admin_v3")

data class AdminSession(
    val serverUrl: String = DEFAULT_SERVER,
    val token: String = "",
    val email: String = DEFAULT_OWNER_EMAIL
) {
    companion object {
        const val DEFAULT_SERVER = "https://composure-hatchet-parasail.ngrok-free.dev"
        const val DEFAULT_OWNER_EMAIL = "darkshinra154@gmail.com"
    }
}

class AdminSessionStore(private val context: Context) {
    private object Keys {
        val URL = stringPreferencesKey("server_url")
        val TOKEN = stringPreferencesKey("owner_token")
        val EMAIL = stringPreferencesKey("owner_email")
    }

    val flow: Flow<AdminSession> = context.adminPrefs.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            AdminSession(
                serverUrl = p[Keys.URL]?.trim().orEmpty().ifEmpty { AdminSession.DEFAULT_SERVER },
                token = p[Keys.TOKEN].orEmpty(),
                email = p[Keys.EMAIL].orEmpty().ifEmpty { AdminSession.DEFAULT_OWNER_EMAIL }
            )
        }

    suspend fun saveUrl(url: String) {
        context.adminPrefs.edit { it[Keys.URL] = url.trim().trimEnd('/') }
    }

    suspend fun saveAuth(token: String, email: String) {
        context.adminPrefs.edit {
            it[Keys.TOKEN] = token
            it[Keys.EMAIL] = email.trim()
        }
    }

    suspend fun clearAuth() {
        context.adminPrefs.edit { it.remove(Keys.TOKEN) }
    }
}

data class AdminStats(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val bannedUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val onlineNow: Int = 0,
    val groupsCount: Int = 0,
    val channelsCount: Int = 0,
    val messagesCount: Int = 0,
    val pendingAppeals: Int = 0,
    val openReports: Int = 0,
    val activeCalls: Int = 0,
    val totalCalls: Int = 0,
    val broadcastsCount: Int = 0,
    val statusesCount: Int = 0,
    val scheduledCount: Int = 0,
    val googleAuth: Boolean = false,
    val geminiAi: Boolean = false,
    val livekit: Boolean = false,
    val webrtcSignaling: Boolean = true
)

data class AdminUserRow(
    val id: String,
    val displayName: String,
    val email: String,
    val username: String,
    val phone: String,
    val role: String,
    val status: String,
    val banReason: String,
    val isOnline: Boolean
)

data class AdminAppealRow(
    val id: String,
    val userName: String,
    val userEmail: String,
    val message: String,
    val status: String,
    val adminReply: String
)

data class AdminReportRow(
    val id: String,
    val reporterName: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val status: String
)

data class AdminGroupRow(
    val id: String,
    val title: String,
    val membersCount: Int
)

data class AdminChannelRow(
    val id: String,
    val name: String,
    val handle: String,
    val followersCount: Int,
    val verified: Boolean
)

data class AdminCallRow(
    val id: String,
    val callerName: String,
    val type: String,
    val engine: String,
    val status: String,
    val participantsCount: Int,
    val createdAt: Long
)

data class AdminAuditRow(
    val id: String,
    val action: String,
    val summary: String,
    val createdAt: Long
)

data class DailyMessageBucket(
    val label: String,
    val count: Int
)

data class TopGroupMetric(
    val id: String,
    val title: String,
    val membersCount: Int,
    val messagesCount: Int
)

data class ReportCategoryMetric(
    val category: String,
    val count: Int
)

data class AdminAnalytics(
    val dailyMessages: List<DailyMessageBucket> = emptyList(),
    val callsWebRtcMesh: Int = 0,
    val callsLiveKit: Int = 0,
    val callsAudio: Int = 0,
    val callsVideo: Int = 0,
    val topGroups: List<TopGroupMetric> = emptyList(),
    val reportCategories: List<ReportCategoryMetric> = emptyList(),
    val appealResolutionRate: Int = 100,
    val totalChannels: Int = 0,
    val verifiedChannels: Int = 0,
    val totalQuickReplies: Int = 0,
    val totalCatalogItems: Int = 0,
    val businessProfilesCount: Int = 0,
    val meshMaxParticipants: Int = 4
)

data class AdminConfigState(
    val maxGroupMembers: Int = 1024,
    val maxCallParticipants: Int = 32,
    val meshMaxParticipants: Int = 4,
    val aiEnabled: Boolean = true,
    val callsEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val announcementBanner: String = ""
)

sealed class AdminRes<out T> {
    data class Ok<T>(val data: T) : AdminRes<T>()
    data class Err(val message: String, val status: Int = 0) : AdminRes<Nothing>()
}

class AdminApiClient {
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun call(
        serverUrl: String,
        method: String,
        path: String,
        token: String = "",
        body: JSONObject? = null
    ): AdminRes<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val base = serverUrl.trim().trimEnd('/').ifEmpty { AdminSession.DEFAULT_SERVER }
            val req = Request.Builder()
                .url("$base/api$path")
                .header("Accept", "application/json")
                .header("ngrok-skip-browser-warning", "true")
            if (token.isNotBlank()) req.header("Authorization", "Bearer $token")
            val b = body?.toString()?.toRequestBody(jsonType)
            when (method.uppercase()) {
                "GET" -> req.get()
                "POST" -> req.post(b ?: "{}".toRequestBody(jsonType))
                "PATCH" -> req.patch(b ?: "{}".toRequestBody(jsonType))
                "DELETE" -> if (b != null) req.delete(b) else req.delete()
                else -> req.get()
            }
            http.newCall(req.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = try { if (raw.startsWith("{")) JSONObject(raw) else JSONObject() } catch (_: Exception) { JSONObject() }
                if (resp.isSuccessful) AdminRes.Ok(json)
                else AdminRes.Err(json.optString("message").ifEmpty { "تعذر الاتصال بالخادم، تحقق من العنوان والإنترنت." }, resp.code)
            }
        } catch (_: Exception) {
            AdminRes.Err("لا يوجد اتصال بالخادم حاليًا.")
        }
    }
}
