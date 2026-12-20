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
import java.util.UUID

class CommunityChannelRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observeCommunities(): Flow<List<Community>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "communities"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toCommunity() }.sortedByDescending { it.updatedAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChannels(): Flow<List<Channel>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "channels"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicFlag", true)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toChannel() }.sortedByDescending { it.followerCount }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChannelPosts(channelId: String): Flow<List<ChannelPost>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        if (channelId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "channels/$channelId/posts"
        emitAll(
            db.collection("channels").document(channelId).collection("posts")
                .whereEqualTo("publicFlag", true)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toChannelPost() }.sortedByDescending { it.createdAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeStatuses(): Flow<List<StatusUpdate>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "statuses"
        emitAll(
            db.collection(path)
                .whereEqualTo("activeFlag", true)
                .snapshots()
                .map { qs ->
                    val now = System.currentTimeMillis()
                    qs.documents.map { it.toStatusUpdate() }
                        .filter { it.expiresAtMillis == 0L || it.expiresAtMillis > now }
                        .sortedByDescending { it.createdAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCallLogs(): Flow<List<CallLog>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "calls"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toCallLog() }.sortedByDescending { it.createdAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        announcement: String,
        colorHex: String
    ): Result<String> {
        var path = "communities"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Community name cannot be empty" }
            val inviteCode = "CM-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
            val ref = db.collection("communities").document()
            path = ref.path
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(240),
                    "announcementText" to announcement.trim().take(300),
                    "creatorUid" to uid,
                    "adminUids" to listOf(uid),
                    "memberUids" to listOf(uid),
                    "subGroupIds" to emptyList<String>(),
                    "inviteCode" to inviteCode,
                    "avatarColorHex" to colorHex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("inviteCodes").document(inviteCode).set(
                mapOf(
                    "code" to inviteCode,
                    "targetType" to "community",
                    "targetId" to ref.id,
                    "creatorUid" to uid,
                    "activeFlag" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCommunityAnnouncement(communityId: String, announcement: String): Result<Unit> {
        val path = "communities/$communityId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "announcementText" to announcement.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun createChannel(
        name: String,
        description: String,
        category: String,
        colorHex: String
    ): Result<String> {
        var path = "channels"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Channel name cannot be empty" }
            val ref = db.collection("channels").document()
            path = ref.path
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(240),
                    "category" to category.trim().ifBlank { "General" },
                    "creatorUid" to uid,
                    "adminUids" to listOf(uid),
                    "followerUids" to listOf(uid),
                    "followerCount" to 1L,
                    "publicFlag" to true,
                    "verifiedFlag" to false,
                    "avatarColorHex" to colorHex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> {
        val path = "channels/${channel.id}"
        return try {
            val uid = requireUserId()
            val updated = channel.followerUids.toMutableList()
            if (uid in updated) updated.remove(uid) else updated.add(uid)
            db.document(path).update(
                mapOf(
                    "followerUids" to updated,
                    "followerCount" to updated.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun publishChannelPost(channelId: String, authorName: String, body: String): Result<Unit> {
        var path = "channels/$channelId/posts"
        return try {
            val uid = requireUserId()
            val clean = body.trim().take(2000)
            require(clean.isNotEmpty()) { "Post cannot be empty" }
            val ref = db.collection("channels").document(channelId).collection("posts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "channelId" to channelId,
                    "authorUid" to uid,
                    "authorName" to authorName.trim().ifBlank { "Admin" },
                    "body" to clean,
                    "kind" to "text",
                    "mediaUri" to "",
                    "pinnedFlag" to false,
                    "reactionCount" to 0L,
                    "publicFlag" to true,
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

    suspend fun reactToChannelPost(channelId: String, postId: String): Result<Unit> {
        val path = "channels/$channelId/posts/$postId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "reactionCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteChannelPost(channelId: String, postId: String): Result<Unit> {
        val path = "channels/$channelId/posts/$postId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun postStatus(
        authorName: String,
        caption: String,
        bgColorHex: String,
        privacy: String
    ): Result<Unit> {
        var path = "statuses"
        return try {
            val uid = requireUserId()
            val clean = caption.trim().take(300)
            require(clean.isNotEmpty()) { "Status caption cannot be empty" }
            val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            val ref = db.collection("statuses").document()
            path = ref.path
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.trim().ifBlank { "Dark Chat User" },
                    "caption" to clean,
                    "bgColorHex" to bgColorHex,
                    "privacy" to privacy,
                    "viewerUids" to emptyList<String>(),
                    "reactionCount" to 0L,
                    "activeFlag" to true,
                    "expiresAtMillis" to expiresAt,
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

    suspend fun markStatusViewedAndReact(status: StatusUpdate, addReaction: Boolean): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            val updateMap = mutableMapOf<String, Any>(
                "viewerUids" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (addReaction) updateMap["reactionCount"] = FieldValue.increment(1L)
            db.document(path).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> {
        val path = "statuses/$statusId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logCallAttempt(peerName: String, callType: String): Result<Unit> {
        var path = "calls"
        return try {
            val uid = requireUserId()
            val cleanPeer = peerName.trim().take(80)
            require(cleanPeer.isNotEmpty()) { "Peer name cannot be empty" }
            val ref = db.collection("calls").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "peerName" to cleanPeer,
                    "peerUid" to "",
                    "callType" to callType,
                    "direction" to "outgoing",
                    "durationSeconds" to 0L,
                    "statusLabel" to "Logged (TURN required for live media)",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteCallLog(callId: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
