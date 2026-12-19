package com.example.data

import com.example.core.OperationType
import com.example.core.extractFirestoreRootError
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ModerationRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun observeMyReports(): Flow<List<ModerationReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("reporterUid", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllReportsAdmin(): Flow<List<ModerationReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .limit(50)
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAdminLogs(): Flow<List<AdminLog>> = flow {
        val uid = requireUserId()
        val path = "adminLogs"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(AdminLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun submitReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String,
        attachedSnippet: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("reports").document()
        val safeTargetType = targetType.takeIf { it in setOf("user", "message", "group", "channel") } ?: "user"
        val safeReason = reason.takeIf {
            it in setOf("spam", "fraud", "impersonation", "abuse", "illegal", "harassment", "fake")
        } ?: "spam"
        return try {
            val payload = mapOf(
                "reporterUid" to uid,
                "reporterName" to reporterName.trim().take(60).ifBlank { "User" },
                "targetType" to safeTargetType,
                "targetId" to targetId.trim().take(128).ifBlank { "unknown" },
                "targetLabel" to targetLabel.trim().take(80).ifBlank { "Target" },
                "reason" to safeReason,
                "details" to details.trim().take(600),
                "attachedSnippet" to attachedSnippet?.trim()?.take(500),
                "reviewStatus" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun resolveReportAdmin(
        reportId: String,
        newStatus: String,
        decisionNote: String
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeStatus = newStatus.takeIf { it in setOf("reviewing", "resolved", "dismissed") } ?: "resolved"
        val reportRef = db.collection("reports").document(reportId)
        val logRef = db.collection("adminLogs").document()
        return try {
            val batch = db.batch()
            batch.update(
                reportRef,
                mapOf(
                    "reviewStatus" to safeStatus,
                    "decisionNote" to decisionNote.trim().take(400),
                    "reviewerUid" to user.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                logRef,
                mapOf(
                    "actorUid" to user.uid,
                    "actorEmail" to (user.email ?: "").take(120),
                    "action" to "REPORT_${safeStatus.uppercase()}",
                    "targetType" to "report",
                    "targetId" to reportId,
                    "note" to decisionNote.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reportRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserAccountStatusAdmin(
        targetUid: String,
        newStatus: String,
        reasonNote: String
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeStatus = newStatus.takeIf { it in setOf("active", "suspended", "banned") } ?: return Result.failure(
            IllegalArgumentException("Invalid status")
        )
        val userRef = db.collection("users").document(targetUid)
        val logRef = db.collection("adminLogs").document()
        return try {
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "accountStatus" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                logRef,
                mapOf(
                    "actorUid" to user.uid,
                    "actorEmail" to (user.email ?: "").take(120),
                    "action" to "USER_${safeStatus.uppercase()}",
                    "targetType" to "user",
                    "targetId" to targetUid,
                    "note" to reasonNote.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleChannelVerifiedAdmin(channelId: String, verified: Boolean): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val channelRef = db.collection("channels").document(channelId)
        val logRef = db.collection("adminLogs").document()
        return try {
            val batch = db.batch()
            batch.update(
                channelRef,
                mapOf(
                    "verifiedFlag" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                logRef,
                mapOf(
                    "actorUid" to user.uid,
                    "actorEmail" to (user.email ?: "").take(120),
                    "action" to if (verified) "CHANNEL_VERIFY" else "CHANNEL_UNVERIFY",
                    "targetType" to "channel",
                    "targetId" to channelId,
                    "note" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, channelRef.path)
            Result.failure(e)
        }
    }
}
