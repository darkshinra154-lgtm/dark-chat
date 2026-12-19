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
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String, pageLimit: Long = 60L): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(pageLimit)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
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
        communityId: String? = null,
        onlyAdminsPost: Boolean = false
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Title cannot be empty"))
        val members = (memberUids + uid).distinct().take(50)
        val docRef = db.collection("conversations").document()
        val convType = type.takeIf { it in setOf("direct", "group", "announcement") } ?: "group"
        val inviteCode = if (convType != "direct") UUID.randomUUID().toString().take(8).uppercase() else null
        return try {
            val payload = mapOf(
                "conversationType" to convType,
                "title" to cleanTitle,
                "description" to description.trim().take(300),
                "memberUids" to members,
                "adminUids" to listOf(uid),
                "creatorUid" to uid,
                "inviteCode" to inviteCode,
                "communityId" to communityId,
                "lastMessageText" to "",
                "lastMessageSenderUid" to uid,
                "lastMessageKind" to "system",
                "pinnedFlag" to false,
                "mutedFlag" to false,
                "archivedFlag" to false,
                "favoriteFlag" to false,
                "unreadCount" to 0,
                "onlyAdminsPost" to onlyAdminsPost,
                "disappearingHours" to 0,
                "avatarColorHex" to avatarColorHex.take(16),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanBody = body.trim().take(2000)
        if (cleanBody.isBlank() && kind != "poll") {
            return Result.failure(IllegalArgumentException("Message cannot be empty"))
        }
        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()
        val safeKind = kind.takeIf { it in setOf("text", "image", "poll", "link", "contact", "system") } ?: "text"
        val displayPreview = when (safeKind) {
            "poll" -> (pollQuestion ?: cleanBody).take(240)
            else -> cleanBody.take(240)
        }
        return try {
            val batch = db.batch()
            val msgPayload = mapOf(
                "conversationId" to conversation.id,
                "senderUid" to uid,
                "senderName" to senderName.trim().take(60).ifBlank { "User" },
                "memberUids" to conversation.memberUids.take(50).ifEmpty { listOf(uid) },
                "body" to (if (safeKind == "poll") (pollQuestion ?: cleanBody) else cleanBody).take(2000),
                "kind" to safeKind,
                "replyToMessageId" to replyToId?.take(128),
                "replyToPreview" to replyToPreview?.take(200),
                "deliveryState" to "sent",
                "editedFlag" to false,
                "deletedForAll" to false,
                "pinnedFlag" to false,
                "pollQuestion" to pollQuestion?.take(200),
                "pollOptions" to pollOptions?.take(6),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(msgRef, msgPayload)
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to displayPreview,
                    "lastMessageSenderUid" to uid,
                    "lastMessageKind" to safeKind,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun editMessage(conversationId: String, messageId: String, newBody: String): Result<Unit> {
        val clean = newBody.trim().take(2000)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            db.document(path).update(
                mapOf(
                    "body" to clean,
                    "editedFlag" to true,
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

    suspend fun deleteMessageForAll(conversationId: String, messageId: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            db.document(path).update(
                mapOf(
                    "body" to "",
                    "deletedForAll" to true,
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

    suspend fun togglePinMessage(conversationId: String, messageId: String, pinned: Boolean): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            db.document(path).update(
                mapOf(
                    "pinnedFlag" to pinned,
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

    suspend fun reactToMessage(
        conversationId: String,
        message: ChatMessage,
        emoji: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/$conversationId/messages/${message.id}"
        return try {
            val updatedReactions = message.reactions.toMutableMap()
            if (updatedReactions[uid] == emoji) {
                updatedReactions.remove(uid)
            } else {
                updatedReactions[uid] = emoji
            }
            db.document(path).update(
                mapOf(
                    "reactions" to updatedReactions,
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

    suspend fun updateConversationFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        archived: Boolean? = null,
        favorite: Boolean? = null
    ): Result<Unit> {
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        pinned?.let { updates["pinnedFlag"] = it }
        muted?.let { updates["mutedFlag"] = it }
        archived?.let { updates["archivedFlag"] = it }
        favorite?.let { updates["favoriteFlag"] = it }
        val path = "conversations/$conversationId"
        return try {
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        val path = "conversations/$conversationId"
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
}
