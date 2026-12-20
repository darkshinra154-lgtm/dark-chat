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

class MessagingRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toConversation() }
                        .sortedByDescending { it.updatedAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        if (conversationId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toChatMessage() }
                        .sortedBy { it.createdAt?.toMillis() ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createConversation(
        title: String,
        type: String,
        memberUids: List<String>,
        description: String,
        avatarColorHex: String
    ): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
            val members = (memberUids + uid).distinct()
            val inviteCode = if (type == "group" || type == "announcement") {
                "DC-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
            } else ""

            val ref = db.collection("conversations").document()
            path = ref.path
            val payload = mapOf(
                "conversationType" to type,
                "title" to cleanTitle,
                "description" to description.trim().take(240),
                "memberUids" to members,
                "adminUids" to listOf(uid),
                "creatorUid" to uid,
                "inviteCode" to inviteCode,
                "communityId" to "",
                "lastMessageText" to "",
                "lastMessageSenderUid" to "",
                "lastMessageKind" to "text",
                "pinnedFlag" to false,
                "mutedFlag" to false,
                "archivedFlag" to false,
                "favoriteFlag" to false,
                "unreadCount" to 0L,
                "onlyAdminsPost" to false,
                "disappearingHours" to 0L,
                "avatarColorHex" to avatarColorHex,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()

            if (inviteCode.isNotEmpty()) {
                db.collection("inviteCodes").document(inviteCode).set(
                    mapOf(
                        "code" to inviteCode,
                        "targetType" to "group",
                        "targetId" to ref.id,
                        "creatorUid" to uid,
                        "activeFlag" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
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
        var path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim().take(2000)
            require(cleanBody.isNotEmpty() || kind == "poll") { "Message cannot be empty" }
            val members = (conversation.memberUids + uid).distinct()
            val msgRef = db.collection("conversations").document(conversation.id).collection("messages").document()
            path = msgRef.path
            val payload = mapOf(
                "conversationId" to conversation.id,
                "senderUid" to uid,
                "senderName" to senderName.trim().ifBlank { "Dark Chat User" },
                "memberUids" to members,
                "body" to if (kind == "poll") pollQuestion.orEmpty().trim() else cleanBody,
                "kind" to kind,
                "mediaUri" to "",
                "replyToMessageId" to replyToId.orEmpty(),
                "replyToPreview" to replyToPreview.orEmpty().take(120),
                "deliveryState" to "sent",
                "editedFlag" to false,
                "deletedForAll" to false,
                "pinnedFlag" to false,
                "reactions" to emptyMap<String, String>(),
                "pollQuestion" to pollQuestion.orEmpty().trim(),
                "pollOptions" to (pollOptions ?: emptyList()),
                "pollVoterMap" to emptyMap<String, String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(payload).await()

            val preview = if (kind == "poll") "Poll: ${pollQuestion.orEmpty().trim()}" else cleanBody
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessageText" to preview.take(120),
                    "lastMessageSenderUid" to uid,
                    "lastMessageKind" to kind,
                    "unreadCount" to FieldValue.increment(1L),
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

    suspend fun editMessage(conversationId: String, messageId: String, newBody: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            val clean = newBody.trim().take(2000)
            require(clean.isNotEmpty()) { "Message cannot be empty" }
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
            requireUserId()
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
            requireUserId()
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

    suspend fun reactToMessage(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = message.reactions.toMutableMap()
            if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
            db.document(path).update(
                mapOf(
                    "reactions" to updated,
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

    suspend fun voteOnPoll(conversationId: String, message: ChatMessage, optionIndex: Int): Result<Unit> {
        val path = "conversations/$conversationId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = message.pollVoterMap.toMutableMap()
            updated[uid] = optionIndex.toString()
            db.document(path).update(
                mapOf(
                    "pollVoterMap" to updated,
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

    suspend fun markConversationRead(conversationId: String): Result<Unit> {
        val path = "conversations/$conversationId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "unreadCount" to 0L,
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
        val path = "conversations/$conversationId"
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            pinned?.let { map["pinnedFlag"] = it }
            muted?.let { map["mutedFlag"] = it }
            archived?.let { map["archivedFlag"] = it }
            favorite?.let { map["favoriteFlag"] = it }
            db.document(path).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversationSettings(
        conversationId: String,
        disappearingHours: Long,
        onlyAdminsPost: Boolean,
        description: String
    ): Result<Unit> {
        val path = "conversations/$conversationId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "disappearingHours" to disappearingHours,
                    "onlyAdminsPost" to onlyAdminsPost,
                    "description" to description.trim().take(240),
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

    suspend fun joinByInviteCode(rawCode: String): Result<Pair<String, String>> {
        var path = "inviteCodes"
        return try {
            val uid = requireUserId()
            val code = rawCode.trim().uppercase()
            require(code.length >= 4) { "Invalid invite code" }
            path = "inviteCodes/$code"
            val invSnap = db.collection("inviteCodes").document(code).get().await()
            require(invSnap.exists() && (invSnap.getBoolean("activeFlag") == true)) { "Invite code not found or inactive" }
            val targetType = invSnap.getString("targetType") ?: "group"
            val targetId = invSnap.getString("targetId").orEmpty()
            require(targetId.isNotBlank()) { "Invite target missing" }

            val col = if (targetType == "community") "communities" else "conversations"
            path = "$col/$targetId"
            db.collection(col).document(targetId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(targetType to targetId)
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
