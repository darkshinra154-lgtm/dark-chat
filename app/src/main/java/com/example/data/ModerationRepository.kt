package com.example.data

import com.example.core.LocalAuthManager
import com.example.data.local.AccountDao
import com.example.data.local.AdminLogEntity
import com.example.data.local.CommunityChannelDao
import com.example.data.local.ModerationDao
import com.example.data.local.ReportEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class ModerationRepository(
    private val authManager: LocalAuthManager,
    private val moderationDao: ModerationDao,
    private val accountDao: AccountDao,
    private val communityDao: CommunityChannelDao
) {

    fun observeMyReports(): Flow<List<ModerationReport>> {
        val uid = authManager.currentUserId() ?: return flowOf(emptyList())
        return moderationDao.observeMyReports(uid).map { list -> list.map { it.toModel() } }
    }

    fun observeAllReportsAdmin(): Flow<List<ModerationReport>> =
        moderationDao.observeAllReports().map { list -> list.map { it.toModel() } }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        accountDao.observeAll().map { list -> list.map { it.toUserProfile() } }

    fun observeAdminLogs(): Flow<List<AdminLog>> =
        moderationDao.observeAdminLogs().map { list -> list.map { it.toModel() } }

    suspend fun submitReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String,
        attachedSnippet: String?
    ): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val now = System.currentTimeMillis()
        moderationDao.upsertReport(
            ReportEntity(
                id = "rep_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                reporterUid = uid,
                reporterName = reporterName.trim().ifBlank { "Dark Chat User" },
                targetType = targetType,
                targetId = targetId,
                targetLabel = targetLabel.take(80),
                reason = reason,
                details = details.trim().take(500),
                attachedSnippet = attachedSnippet.orEmpty().take(200),
                reviewStatus = "open",
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun resolveReportAdmin(
        reportId: String,
        newStatus: String,
        decisionNote: String
    ): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val email = authManager.currentEmail()
        val now = System.currentTimeMillis()
        moderationDao.resolveReport(
            reportId = reportId,
            newStatus = newStatus,
            decisionNote = decisionNote.trim().take(300),
            reviewerUid = uid,
            updatedAt = now
        )
        moderationDao.upsertAdminLog(
            AdminLogEntity(
                id = "log_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                actorUid = uid,
                actorEmail = email,
                action = "report_$newStatus",
                targetType = "report",
                targetId = reportId,
                note = decisionNote.trim().take(200),
                createdAtMillis = now
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateUserAccountStatusAdmin(
        targetUid: String,
        newStatus: String,
        reasonNote: String
    ): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val email = authManager.currentEmail()
        val now = System.currentTimeMillis()
        accountDao.updateStatus(targetUid, newStatus, now)
        moderationDao.upsertAdminLog(
            AdminLogEntity(
                id = "log_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                actorUid = uid,
                actorEmail = email,
                action = "user_status_$newStatus",
                targetType = "user",
                targetId = targetUid,
                note = reasonNote.trim().take(200),
                createdAtMillis = now
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun toggleChannelVerifiedAdmin(channelId: String, verified: Boolean): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val email = authManager.currentEmail()
        val now = System.currentTimeMillis()
        communityDao.updateChannelVerified(channelId, verified, now)
        moderationDao.upsertAdminLog(
            AdminLogEntity(
                id = "log_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                actorUid = uid,
                actorEmail = email,
                action = if (verified) "channel_verified" else "channel_unverified",
                targetType = "channel",
                targetId = channelId,
                note = "",
                createdAtMillis = now
            )
        )
    }.onFailure { if (it is CancellationException) throw it }
}
