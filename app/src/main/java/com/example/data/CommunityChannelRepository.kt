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
import java.util.UUID

class CommunityChannelRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun observeCommunities(): Flow<List<Community>> = flow {
        val uid = requireUserId()
        val path = "communities"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChannels(): Flow<List<Channel>> = flow {
        val uid = requireUserId()
        val path = "channels"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicFlag", true)
                .orderBy("followerCount", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChannelPosts(channelId: String): Flow<List<ChannelPost>> = flow {
        val uid = requireUserId()
        val path = "channels/$channelId/posts"
        emitAll(
            db.collection("channels").document(channelId).collection("posts")
                .whereEqualTo("publicFlag", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(ChannelPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeStatuses(): Flow<List<StatusUpdate>> = flow {
        val uid = requireUserId()
        val path = "statuses"
        emitAll(
            db.collection(path)
                .whereEqualTo("activeFlag", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    val now = System.currentTimeMillis()
                    snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtMillis > now }
                }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCallLogs(): Flow<List<CallLog>> = flow {
        val uid = requireUserId()
        val path = "calls"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(CallLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        announcementText: String,
        avatarColorHex: String = "#2B7DE9"
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Name required"))
        val ref = db.collection("communities").document()
        return try {
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(400),
                    "creatorUid" to uid,
                    "adminUids" to listOf(uid),
                    "memberUids" to listOf(uid),
                    "subGroupIds" to emptyList<String>(),
                    "inviteCode" to UUID.randomUUID().toString().take(8).uppercase(),
                    "avatarColorHex" to avatarColorHex.take(16),
                    "announcementText" to announcementText.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createChannel(
        name: String,
        description: String,
        category: String = "General",
        avatarColorHex: String = "#8B5CF6"
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Name required"))
        val ref = db.collection("channels").document()
        return try {
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(400),
                    "creatorUid" to uid,
                    "adminUids" to listOf(uid),
                    "followerUids" to listOf(uid),
                    "followerCount" to 1,
                    "publicFlag" to true,
                    "verifiedFlag" to false,
                    "category" to category.trim().take(32).ifBlank { "General" },
                    "avatarColorHex" to avatarColorHex.take(16),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val isFollowing = uid in channel.followerUids
        val updatedFollowers = if (isFollowing) {
            channel.followerUids.filter { it != uid }
        } else {
            (channel.followerUids + uid).distinct().take(500)
        }
        val path = "channels/${channel.id}"
        return try {
            db.document(path).update(
                mapOf(
                    "followerUids" to updatedFollowers,
                    "followerCount" to updatedFollowers.size,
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
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanBody = body.trim().take(2000)
        if (cleanBody.isBlank()) return Result.failure(IllegalArgumentException("Post body required"))
        val ref = db.collection("channels").document(channelId).collection("posts").document()
        return try {
            ref.set(
                mapOf(
                    "channelId" to channelId,
                    "authorUid" to uid,
                    "authorName" to authorName.trim().take(60).ifBlank { "Admin" },
                    "body" to cleanBody,
                    "kind" to "text",
                    "pinnedFlag" to false,
                    "reactionCount" to 0,
                    "publicFlag" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun reactToChannelPost(channelId: String, postId: String): Result<Unit> {
        val path = "channels/$channelId/posts/$postId"
        return try {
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

    suspend fun postStatus(
        authorName: String,
        caption: String,
        bgColorHex: String,
        privacy: String = "everyone"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanCaption = caption.trim().take(400)
        if (cleanCaption.isBlank()) return Result.failure(IllegalArgumentException("Caption required"))
        val ref = db.collection("statuses").document()
        val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
        return try {
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.trim().take(60).ifBlank { "User" },
                    "caption" to cleanCaption,
                    "bgColorHex" to bgColorHex.take(16),
                    "privacy" to (privacy.takeIf { it in setOf("everyone", "contacts", "selected") } ?: "everyone"),
                    "viewerUids" to listOf(uid),
                    "reactionCount" to 0,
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
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markStatusViewedAndReact(status: StatusUpdate, addReaction: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val viewers = (status.viewerUids + uid).distinct().take(100)
        val path = "statuses/${status.id}"
        return try {
            val updates = mutableMapOf<String, Any>(
                "viewerUids" to viewers,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (addReaction) {
                updates["reactionCount"] = FieldValue.increment(1L)
            }
            db.document(path).update(updates).await()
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
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("calls").document()
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "peerName" to peerName.trim().take(60).ifBlank { "Contact" },
                    "callType" to (callType.takeIf { it in setOf("voice", "video") } ?: "voice"),
                    "direction" to "outgoing",
                    "durationSeconds" to 0,
                    "statusLabel" to "WebRTC TURN Required",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }
}
