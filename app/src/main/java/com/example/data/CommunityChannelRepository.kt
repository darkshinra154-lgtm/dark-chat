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
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeCommunities(): Flow<List<Community>> = flow {
        val uid = requireUserId()
        val path = "communities"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .limit(50)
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
                .limit(100)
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
                .limit(60)
                .snapshots()
                .map { snap ->
                    val now = System.currentTimeMillis()
                    snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtMillis == 0L || it.expiresAtMillis > now }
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
                .limit(50)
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
        announcement: String,
        colorHex: String
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val inviteCode = "CM-${UUID.randomUUID().toString().take(6).uppercase()}"
        val ref = db.collection("communities").document()
        val data = mapOf(
            "name" to name.trim().take(80),
            "description" to description.trim().take(400),
            "creatorUid" to uid,
            "adminUids" to listOf(uid),
            "memberUids" to listOf(uid),
            "subGroupIds" to emptyList<String>(),
            "inviteCode" to inviteCode,
            "avatarColorHex" to colorHex.ifBlank { "#2B7DE9" },
            "announcementText" to announcement.trim().take(400),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val inviteData = mapOf(
            "targetType" to "community",
            "targetId" to ref.id,
            "title" to name.trim().take(80),
            "creatorUid" to uid,
            "activeFlag" to true,
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.runBatch { batch ->
            batch.set(ref, data)
            batch.set(db.collection("inviteCodes").document(inviteCode), inviteData)
        }.await()
        ref.id
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "communities")
    }

    suspend fun updateCommunityAnnouncement(communityId: String, announcement: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("communities").document(communityId)
            .update(
                mapOf(
                    "announcementText" to announcement.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "communities/$communityId")
    }

    suspend fun createChannel(
        name: String,
        description: String,
        category: String,
        colorHex: String
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val data = mapOf(
            "name" to name.trim().take(80),
            "description" to description.trim().take(400),
            "creatorUid" to uid,
            "adminUids" to listOf(uid),
            "followerUids" to listOf(uid),
            "followerCount" to 1L,
            "publicFlag" to true,
            "verifiedFlag" to false,
            "category" to category.trim().ifBlank { "General" },
            "avatarColorHex" to colorHex.ifBlank { "#8B5CF6" },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("channels").add(data).await().id
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "channels")
    }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> = runCatching {
        val uid = requireUserId()
        val followers = channel.followerUids.toMutableList()
        val nowFollowing = !followers.contains(uid)
        if (nowFollowing) followers.add(uid) else followers.remove(uid)
        val distinct = followers.distinct()
        db.collection("channels").document(channel.id)
            .update(
                mapOf(
                    "followerUids" to distinct,
                    "followerCount" to distinct.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "channels/${channel.id}")
    }

    suspend fun publishChannelPost(channelId: String, authorName: String, body: String): Result<Unit> =
        runCatching {
            val uid = requireUserId()
            val clean = body.trim().take(2000)
            require(clean.isNotEmpty()) { "Post body required" }
            val data = mapOf(
                "channelId" to channelId,
                "authorUid" to uid,
                "authorName" to authorName.ifBlank { "Admin" },
                "body" to clean,
                "kind" to "text",
                "mediaUri" to "",
                "pinnedFlag" to false,
                "reactionCount" to 0L,
                "publicFlag" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("channels").document(channelId).collection("posts").add(data).await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "channels/$channelId/posts")
        }

    suspend fun reactToChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("channels").document(channelId).collection("posts").document(postId)
            .update(
                mapOf(
                    "reactionCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "channels/$channelId/posts/$postId")
    }

    suspend fun deleteChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("channels").document(channelId).collection("posts").document(postId)
            .delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "channels/$channelId/posts/$postId")
    }

    suspend fun postStatus(
        authorName: String,
        caption: String,
        bgColorHex: String,
        privacy: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val clean = caption.trim().take(400)
        require(clean.isNotEmpty()) { "Status text required" }
        val safePrivacy = privacy.takeIf { it in listOf("everyone", "contacts", "selected") } ?: "everyone"
        val data = mapOf(
            "authorUid" to uid,
            "authorName" to authorName.ifBlank { "Dark Chat User" },
            "caption" to clean,
            "bgColorHex" to bgColorHex.ifBlank { "#0B3F36" },
            "privacy" to safePrivacy,
            "viewerUids" to emptyList<String>(),
            "reactionCount" to 0L,
            "activeFlag" to true,
            "expiresAtMillis" to (System.currentTimeMillis() + 86_400_000L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("statuses").add(data).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "statuses")
    }

    suspend fun markStatusViewedAndReact(status: StatusUpdate, addReaction: Boolean): Result<Unit> =
        runCatching {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "viewerUids" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (addReaction) {
                updates["reactionCount"] = FieldValue.increment(1L)
            }
            db.collection("statuses").document(status.id).update(updates).await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "statuses/${status.id}")
        }

    suspend fun deleteStatus(statusId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("statuses").document(statusId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "statuses/$statusId")
    }

    suspend fun logCallAttempt(peerName: String, callType: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeType = if (callType == "video") "video" else "voice"
        val data = mapOf(
            "userId" to uid,
            "peerName" to peerName.trim().ifBlank { "Contact" }.take(60),
            "callType" to safeType,
            "direction" to "outgoing",
            "durationSeconds" to 0L,
            "statusLabel" to "WebRTC TURN Required",
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("calls").add(data).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "calls")
    }

    suspend fun deleteCallLog(callId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("calls").document(callId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "calls/$callId")
    }
}
