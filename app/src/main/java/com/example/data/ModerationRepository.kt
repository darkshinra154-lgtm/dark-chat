package com.example.data

import com.example.core.ServerApiClient
import com.example.core.ServerEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import org.json.JSONObject

class ModerationRepository(private val api: ServerApiClient) {

    fun observeMyReports(): Flow<List<ModerationReport>> = flow {
        val triggers = api.events
            .filter { it.topic == "reports" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) emit(emptyList())
            else {
                val resp = api.getJson("/api/reports/mine")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toModerationReport() }.orEmpty())
            }
        }
    }

    fun observeAllReportsAdmin(): Flow<List<ModerationReport>> = flow {
        val triggers = api.events
            .filter { it.topic == "admin" || it.topic == "reports" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated || !api.isAdmin) emit(emptyList())
            else {
                val resp = api.getJson("/api/admin/reports")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toModerationReport() }.orEmpty())
            }
        }
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val triggers = api.events
            .filter { it.topic == "admin" || it.topic == "directory" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated || !api.isAdmin) emit(emptyList())
            else {
                val resp = api.getJson("/api/admin/users")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toUserProfile() }.orEmpty())
            }
        }
    }

    fun observeAdminLogs(): Flow<List<AdminLog>> = flow {
        val triggers = api.events
            .filter { it.topic == "admin" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated || !api.isAdmin) emit(emptyList())
            else {
                val resp = api.getJson("/api/admin/logs")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toAdminLog() }.orEmpty())
            }
        }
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
        api.postJson(
            "/api/reports",
            JSONObject()
                .put("reporterName", reporterName.trim())
                .put("targetType", targetType)
                .put("targetId", targetId)
                .put("targetLabel", targetLabel)
                .put("reason", reason)
                .put("details", details.trim())
                .put("attachedSnippet", attachedSnippet.orEmpty())
        )
    }.map { }

    suspend fun resolveReportAdmin(reportId: String, newStatus: String, decisionNote: String): Result<Unit> = runCatching {
        api.patchJson(
            "/api/admin/reports/${ServerApiClient.encodeSegment(reportId)}",
            JSONObject()
                .put("reviewStatus", newStatus)
                .put("decisionNote", decisionNote.trim())
        )
    }.map { }

    suspend fun updateUserAccountStatusAdmin(targetUid: String, newStatus: String, reasonNote: String): Result<Unit> = runCatching {
        api.patchJson(
            "/api/admin/users/${ServerApiClient.encodeSegment(targetUid)}/status",
            JSONObject()
                .put("accountStatus", newStatus)
                .put("reasonNote", reasonNote.trim())
        )
    }.map { }

    suspend fun toggleChannelVerifiedAdmin(channelId: String, verified: Boolean): Result<Unit> = runCatching {
        api.patchJson(
            "/api/admin/channels/${ServerApiClient.encodeSegment(channelId)}/verify",
            JSONObject().put("verifiedFlag", verified)
        )
    }.map { }

    suspend fun deleteChannelAdmin(channelId: String): Result<Unit> = runCatching {
        api.deleteJson("/api/admin/channels/${ServerApiClient.encodeSegment(channelId)}")
    }.map { }

    suspend fun deleteUserAdmin(targetUid: String): Result<Unit> = runCatching {
        api.deleteJson("/api/admin/users/${ServerApiClient.encodeSegment(targetUid)}")
    }.map { }
}
