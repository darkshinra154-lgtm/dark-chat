package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ModerationRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observeMyReports(): Flow<List<ModerationReport>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("reporterUid", uid)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toModerationReport() }.sortedByDescending { it.createdAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllReportsAdmin(): Flow<List<ModerationReport>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "reports"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toModerationReport() }.sortedByDescending { it.createdAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toUserProfile() }.sortedByDescending { it.updatedAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAdminLogs(): Flow<List<AdminLog>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "adminLogs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toAdminLog() }.sortedByDescending { it.createdAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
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
        attachedSnippet: String?
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterUid" to uid,
                    "reporterName" to reporterName.trim().ifBlank { "Dark Chat User" },
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "targetLabel" to targetLabel.take(80),
                    "reason" to reason,
                    "details" to details.trim().take(500),
                    "attachedSnippet" to attachedSnippet.orEmpty().take(200),
                    "reviewStatus" to "open",
                    "decisionNote" to "",
                    "reviewerUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReportAdmin(
        reportId: String,
        newStatus: String,
        decisionNote: String
    ): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            db.document(path).update(
                mapOf(
                    "reviewStatus" to newStatus,
                    "decisionNote" to decisionNote.trim().take(300),
                    "reviewerUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("adminLogs").add(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email,
                    "action" to "report_$newStatus",
                    "targetType" to "report",
                    "targetId" to reportId,
                    "note" to decisionNote.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserAccountStatusAdmin(
        targetUid: String,
        newStatus: String,
        reasonNote: String
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            db.document(path).update(
                mapOf(
                    "accountStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("adminLogs").add(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email,
                    "action" to "user_status_$newStatus",
                    "targetType" to "user",
                    "targetId" to targetUid,
                    "note" to reasonNote.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleChannelVerifiedAdmin(channelId: String, verified: Boolean): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            db.document(path).update(
                mapOf(
                    "verifiedFlag" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("adminLogs").add(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email,
                    "action" to if (verified) "channel_verified" else "channel_unverified",
                    "targetType" to "channel",
                    "targetId" to channelId,
                    "note" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
