package com.example.data

import com.example.core.SupabaseRestClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.time.Instant

class ModerationRepository(private val client: SupabaseRestClient) {

    fun observeMyReports(): Flow<List<ModerationReport>> = client.observeTable("reports", pollIntervalMs = 10000L) {
        val uid = client.currentUserId() ?: return@observeTable emptyList()
        client.getArray("reports", "reporter_uid=eq.$uid&order=created_at.desc&limit=50")
            .mapObjects { it.toModerationReport() }
    }

    fun observeAllReportsAdmin(): Flow<List<ModerationReport>> = client.observeTable("reports", pollIntervalMs = 8000L) {
        client.getArray("reports", "order=created_at.desc&limit=150")
            .mapObjects { it.toModerationReport() }
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = client.observeTable("profiles", pollIntervalMs = 10000L) {
        client.getArray("profiles", "order=updated_at.desc&limit=150")
            .mapObjects { it.toUserProfile() }
    }

    fun observeAdminLogs(): Flow<List<AdminLog>> = client.observeTable("admin_logs", pollIntervalMs = 10000L) {
        client.getArray("admin_logs", "order=created_at.desc&limit=150")
            .mapObjects { it.toAdminLog() }
    }

    suspend fun submitReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String,
        attachedSnippet: String?
    ): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        client.insertRow(
            "reports",
            JSONObject()
                .put("reporter_uid", uid)
                .put("reporter_name", reporterName.trim().ifBlank { "Dark Chat User" })
                .put("target_type", targetType)
                .put("target_id", targetId)
                .put("target_label", targetLabel.take(80))
                .put("reason", reason)
                .put("details", details.trim().take(500))
                .put("attached_snippet", attachedSnippet.orEmpty().take(200))
                .put("review_status", "open")
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun resolveReportAdmin(
        reportId: String,
        newStatus: String,
        decisionNote: String
    ): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val email = client.authManager.session.value?.email.orEmpty()
        client.patchRows(
            "reports",
            "id=eq.$reportId",
            JSONObject()
                .put("review_status", newStatus)
                .put("decision_note", decisionNote.trim().take(300))
                .put("reviewer_uid", uid)
                .put("updated_at", Instant.now().toString())
        )
        client.insertRow(
            "admin_logs",
            JSONObject()
                .put("actor_uid", uid)
                .put("actor_email", email)
                .put("action", "report_$newStatus")
                .put("target_type", "report")
                .put("target_id", reportId)
                .put("note", decisionNote.trim().take(200))
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateUserAccountStatusAdmin(
        targetUid: String,
        newStatus: String,
        reasonNote: String
    ): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val email = client.authManager.session.value?.email.orEmpty()
        client.patchRows(
            "profiles",
            "user_id=eq.$targetUid",
            JSONObject()
                .put("account_status", newStatus)
                .put("updated_at", Instant.now().toString())
        )
        client.insertRow(
            "admin_logs",
            JSONObject()
                .put("actor_uid", uid)
                .put("actor_email", email)
                .put("action", "user_status_$newStatus")
                .put("target_type", "user")
                .put("target_id", targetUid)
                .put("note", reasonNote.trim().take(200))
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun toggleChannelVerifiedAdmin(channelId: String, verified: Boolean): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val email = client.authManager.session.value?.email.orEmpty()
        client.patchRows(
            "channels",
            "id=eq.$channelId",
            JSONObject()
                .put("verified_flag", verified)
                .put("updated_at", Instant.now().toString())
        )
        client.insertRow(
            "admin_logs",
            JSONObject()
                .put("actor_uid", uid)
                .put("actor_email", email)
                .put("action", if (verified) "channel_verified" else "channel_unverified")
                .put("target_type", "channel")
                .put("target_id", channelId)
                .put("note", "")
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }
}
