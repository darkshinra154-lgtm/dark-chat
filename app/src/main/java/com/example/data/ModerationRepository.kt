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
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeMyReports(): Flow<List<ModerationReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("reporterUid", uid)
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

    fun observeAllReportsAdmin(): Flow<List<ModerationReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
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
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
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
                .limit(100)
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
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeTargetType = targetType.takeIf { it in listOf("user", "message", "group", "channel") } ?: "user"
        val safeReason = reason.takeIf {
            it in listOf("spam", "fraud", "impersonation", "abuse", "illegal", "harassment", "fake")
        } ?: "spam"

        val data = buildMap<String, Any> {
            put("reporterUid", uid)
            put("reporterName", reporterName.ifBlank { "Dark Chat User" })
            put("targetType", safeTargetType)
            put("targetId", targetId.ifBlank { "unknown" })
            put("targetLabel", targetLabel.ifBlank { "Target" }.take(80))
            put("reason", safeReason)
            put("details", details.trim().take(600))
            if (!attachedSnippet.isNullOrBlank()) put("attachedSnippet", attachedSnippet.take(300))
            put("reviewStatus", "open")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("reports").add(data).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "reports")
    }

    suspend fun resolveReportAdmin(
        reportId: String,
        newStatus: String,
        decisionNote: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeStatus = newStatus.takeIf { it in listOf("reviewing", "resolved", "dismissed") } ?: "resolved"
        val reportRef = db.collection("reports").document(reportId)
        val logRef = db.collection("adminLogs").document()
        db.runBatch { batch ->
            batch.update(
                reportRef,
                mapOf(
                    "reviewStatus" to safeStatus,
                    "decisionNote" to decisionNote.trim().take(400),
                    "reviewerUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                logRef,
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to (auth.currentUser?.email ?: ""),
                    "action" to "report_$safeStatus",
                    "targetType" to "report",
                    "targetId" to reportId,
                    "note" to decisionNote.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "reports/$reportId")
    }

    suspend fun updateUserAccountStatusAdmin(
        targetUid: String,
        newStatus: String,
        reasonNote: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeStatus = newStatus.takeIf { it in listOf("active", "suspended", "banned") } ?: "active"
        val userRef = db.collection("users").document(targetUid)
        val logRef = db.collection("adminLogs").document()
        db.runBatch { batch ->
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
                    "actorUid" to uid,
                    "actorEmail" to (auth.currentUser?.email ?: ""),
                    "action" to "user_status_$safeStatus",
                    "targetType" to "user",
                    "targetId" to targetUid,
                    "note" to reasonNote.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/$targetUid")
    }

    suspend fun toggleChannelVerifiedAdmin(channelId: String, verified: Boolean): Result<Unit> =
        runCatching {
            val uid = requireUserId()
            val chRef = db.collection("channels").document(channelId)
            val logRef = db.collection("adminLogs").document()
            db.runBatch { batch ->
                batch.update(
                    chRef,
                    mapOf(
                        "verifiedFlag" to verified,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    logRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorEmail" to (auth.currentUser?.email ?: ""),
                        "action" to (if (verified) "channel_verified" else "channel_unverified"),
                        "targetType" to "channel",
                        "targetId" to channelId,
                        "note" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "channels/$channelId")
        }
}
