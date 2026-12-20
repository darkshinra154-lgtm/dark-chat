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

class MessagingRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Conversation> { it.pinnedFlag }
                                .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                        )
                }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(300)
                .snapshots()
                .map { it.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createConversation(
        title: String,
        type: String,
        memberUids: List<String>,
        description: String = "",
        avatarColorHex: String = "#00A884",
        communityId: String? = null
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val allMembers = (memberUids + uid).filter { it.isNotBlank() }.distinct()
        val inviteCode = if (type == "group" || type == "announcement") {
            "DC-${UUID.randomUUID().toString().take(6).uppercase()}"
        } else null

        val data = buildMap<String, Any> {
            put("conversationType", type)
            put("title", title.trim().take(80).ifBlank { "Dark Chat" })
            put("description", description.trim().take(300))
            put("memberUids", allMembers)
            put("adminUids", listOf(uid))
            put("creatorUid", uid)
            if (inviteCode != null) put("inviteCode", inviteCode)
            if (!communityId.isNullOrBlank()) put("communityId", communityId)
            put("lastMessageText", "")
            put("lastMessageKind", "text")
            put("pinnedFlag", false)
            put("mutedFlag", false)
            put("archivedFlag", false)
            put("favoriteFlag", false)
            put("unreadCount", 0L)
            put("onlyAdminsPost", false)
            put("disappearingHours", 0L)
            put("avatarColorHex", avatarColorHex.ifBlank { "#00A884" })
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val ref = db.collection("conversations").document()
        if (inviteCode != null) {
            val inviteData = mapOf(
                "targetType" to "conversation",
                "targetId" to ref.id,
                "title" to title.trim().take(80).ifBlank { "Dark Chat" },
                "creatorUid" to uid,
                "activeFlag" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(ref, data)
                batch.set(db.collection("inviteCodes").document(inviteCode), inviteData)
            }.await()
        } else {
            ref.set(data).await()
        }
        ref.id
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "conversations")
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        body: String,
        kind: String = "text",
        replyToId: String? = null,
        replyToPreview: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String>? = null
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val trimmedBody = body.trim().take(2000)
        if (trimmedBody.isEmpty() && kind == "text") error("Message cannot be empty")
        val members = (conversation.memberUids + uid).distinct()

        val msgData = buildMap<String, Any> {
            put("conversationId", conversation.id)
            put("senderUid", uid)
            put("senderName", senderName.ifBlank { "Dark Chat User" })
            put("memberUids", members)
            put("body", trimmedBody)
            put("kind", kind)
            put("mediaUri", "")
            if (!replyToId.isNullOrBlank()) put("replyToMessageId", replyToId)
            if (!replyToPreview.isNullOrBlank()) put("replyToPreview", replyToPreview.take(120))
            put("deliveryState", "sent")
            put("editedFlag", false)
            put("deletedForAll", false)
            put("pinnedFlag", false)
            put("reactions", emptyMap<String, String>())
            if (!pollQuestion.isNullOrBlank()) put("pollQuestion", pollQuestion.trim().take(200))
            if (!pollOptions.isNullOrEmpty()) {
                put("pollOptions", pollOptions.map { it.trim() }.filter { it.isNotEmpty() })
                put("pollVoterMap", emptyMap<String, String>())
            }
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()
        val preview = if (kind == "poll" && !pollQuestion.isNullOrBlank()) {
            "Poll: ${pollQuestion.take(80)}"
        } else {
            trimmedBody.take(100)
        }

        db.runBatch { batch ->
            batch.set(msgRef, msgData)
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageSenderUid" to uid,
                    "lastMessageKind" to kind,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "conversations/${conversation.id}/messages")
    }

    suspend fun editMessage(conversationId: String, messageId: String, newBody: String): Result<Unit> =
        runCatching {
            requireUserId()
            val clean = newBody.trim().take(2000)
            require(clean.isNotEmpty()) { "Message cannot be empty" }
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "body" to clean,
                        "editedFlag" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
        }

    suspend fun deleteMessageForAll(conversationId: String, messageId: String): Result<Unit> =
        runCatching {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "body" to "",
                        "deletedForAll" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
        }

    suspend fun togglePinMessage(conversationId: String, messageId: String, pinned: Boolean): Result<Unit> =
        runCatching {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "pinnedFlag" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
        }

    suspend fun reactToMessage(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> =
        runCatching {
            val uid = requireUserId()
            val updated = LinkedHashMap(message.reactions)
            if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
        }

    suspend fun updateConversationFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        archived: Boolean? = null,
        favorite: Boolean? = null
    ): Result<Unit> = runCatching {
        requireUserId()
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (pinned != null) updates["pinnedFlag"] = pinned
        if (muted != null) updates["mutedFlag"] = muted
        if (archived != null) updates["archivedFlag"] = archived
        if (favorite != null) updates["favoriteFlag"] = favorite
        db.collection("conversations").document(conversationId).update(updates).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
    }

    suspend fun voteOnPoll(
        conversationId: String,
        message: ChatMessage,
        optionIndex: Int
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val updated = LinkedHashMap(message.pollVoterMap)
        val idxStr = optionIndex.toString()
        if (updated[uid] == idxStr) updated.remove(uid) else updated[uid] = idxStr
        db.collection("conversations").document(conversationId)
            .collection("messages").document(message.id)
            .update(
                mapOf(
                    "pollVoterMap" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
    }

    suspend fun markConversationRead(conversationId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("conversations").document(conversationId)
            .update(mapOf("unreadCount" to 0L))
            .await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
    }

    suspend fun updateConversationSettings(
        conversationId: String,
        disappearingHours: Long,
        onlyAdminsPost: Boolean,
        description: String
    ): Result<Unit> = runCatching {
        requireUserId()
        db.collection("conversations").document(conversationId)
            .update(
                mapOf(
                    "disappearingHours" to disappearingHours,
                    "onlyAdminsPost" to onlyAdminsPost,
                    "description" to description.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
    }

    suspend fun joinByInviteCode(rawCode: String): Result<Pair<String, String>> = runCatching {
        val uid = requireUserId()
        val code = rawCode.trim().uppercase()
        require(code.length >= 4) { "Invalid invite code" }
        val inviteSnap = db.collection("inviteCodes").document(code).get().await()
        require(inviteSnap.exists()) { "Invite code not found" }
        require(inviteSnap.getBoolean("activeFlag") == true) { "Invite code is inactive" }
        val targetType = inviteSnap.getString("targetType") ?: "conversation"
        val targetId = inviteSnap.getString("targetId") ?: error("Malformed invite")
        val collection = if (targetType == "community") "communities" else "conversations"
        db.collection(collection).document(targetId)
            .update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        targetType to targetId
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "inviteCodes/$rawCode")
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("conversations").document(conversationId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "conversations/$conversationId")
    }
}
