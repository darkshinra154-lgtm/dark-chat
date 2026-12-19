package com.example.data

import com.example.core.SupabaseClient
import com.example.core.currentIsoTimestamp
import com.example.core.urlEncode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

class ModerationRepository(private val client: SupabaseClient) {

    private fun currentUid(): String? = client.currentUserId
    private fun nowIso(): String = currentIsoTimestamp()

    fun observeMyReports(): Flow<List<ModerationReport>> =
        client.realtime.observeTable("reports", fallbackPollMs = 25_000L).map {
            val uid = currentUid() ?: return@map emptyList()
            val arr = client.getArray("reports?reporter_uid=eq.${urlEncode(uid)}&order=created_at.desc&limit=50")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(ModerationReport.fromJson(arr.getJSONObject(i)))
            }
        }

    fun observeAllReportsAdmin(): Flow<List<ModerationReport>> =
        client.realtime.observeTable("reports", fallbackPollMs = 20_000L).map {
            val arr = client.getArray("reports?order=created_at.desc&limit=100")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(ModerationReport.fromJson(arr.getJSONObject(i)))
            }
        }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        client.realtime.observeTable("profiles", fallbackPollMs = 30_000L).map {
            val arr = client.getArray("profiles?order=created_at.desc&limit=100")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(UserProfile.fromJson(arr.getJSONObject(i)))
            }
        }

    fun observeAdminLogs(): Flow<List<AdminLog>> =
        client.realtime.observeTable("admin_logs", fallbackPollMs = 30_000L).map {
            val arr = client.getArray("admin_logs?order=created_at.desc&limit=100")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(AdminLog.fromJson(arr.getJSONObject(i)))
            }
        }

    suspend fun submitReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String,
        attachedSnippet: String? = null
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val safeTargetType = targetType.takeIf { it in listOf("user", "message", "group", "channel") } ?: "user"
        val safeReason = reason.takeIf {
            it in listOf("spam", "fraud", "impersonation", "abuse", "illegal", "harassment", "fake")
        } ?: "spam"

        val body = JSONObject().apply {
            put("reporter_uid", uid)
            put("reporter_name", reporterName.ifBlank { "Dark Chat User" })
            put("target_type", safeTargetType)
            put("target_id", targetId.ifBlank { "unknown" })
            put("target_label", targetLabel.ifBlank { "Target" }.take(80))
            put("reason", safeReason)
            put("details", details.trim().take(600))
            if (!attachedSnippet.isNullOrBlank()) put("attached_snippet", attachedSnippet.take(300))
            put("review_status", "open")
        }
        client.postReturnArray("reports", body, prefer = "return=minimal")
        client.realtime.notifyLocalChange("reports")
    }

    suspend fun resolveReportAdmin(
        reportId: String,
        newStatus: String,
        decisionNote: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val safeStatus = newStatus.takeIf { it in listOf("reviewing", "resolved", "dismissed") } ?: "resolved"
        val patch = JSONObject().apply {
            put("review_status", safeStatus)
            put("decision_note", decisionNote.trim().take(400))
            put("reviewer_uid", uid)
            put("updated_at", nowIso())
        }
        client.patch("reports?id=eq.${urlEncode(reportId)}", patch)
        writeAuditLog(uid, "report_$safeStatus", "report", reportId, decisionNote)
        client.realtime.notifyLocalChange("reports")
    }

    suspend fun updateUserAccountStatusAdmin(
        targetUid: String,
        newStatus: String,
        reasonNote: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val safeStatus = newStatus.takeIf { it in listOf("active", "suspended", "banned") } ?: "active"
        val patch = JSONObject().apply {
            put("account_status", safeStatus)
            put("updated_at", nowIso())
        }
        client.patch("profiles?id=eq.${urlEncode(targetUid)}", patch)
        writeAuditLog(uid, "user_status_$safeStatus", "user", targetUid, reasonNote)
        client.realtime.notifyLocalChange("profiles")
    }

    suspend fun toggleChannelVerifiedAdmin(channelId: String, verified: Boolean): Result<Unit> =
        runCatching {
            val uid = currentUid() ?: error("Not authenticated")
            val patch = JSONObject().apply {
                put("verified_flag", verified)
                put("updated_at", nowIso())
            }
            client.patch("channels?id=eq.${urlEncode(channelId)}", patch)
            writeAuditLog(
                uid,
                if (verified) "channel_verified" else "channel_unverified",
                "channel",
                channelId,
                ""
            )
            client.realtime.notifyLocalChange("channels")
        }

    private suspend fun writeAuditLog(
        actorUid: String,
        action: String,
        targetType: String,
        targetId: String,
        note: String
    ) {
        val logBody = JSONObject().apply {
            put("actor_uid", actorUid)
            put("actor_email", client.currentEmail.orEmpty())
            put("action", action)
            put("target_type", targetType)
            put("target_id", targetId)
            put("note", note.trim().take(400))
        }
        client.postReturnArray("admin_logs", logBody, prefer = "return=minimal")
        client.realtime.notifyLocalChange("admin_logs")
    }
}
