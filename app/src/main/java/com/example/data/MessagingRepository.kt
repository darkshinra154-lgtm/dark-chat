package com.example.data

import com.example.core.ServerApiClient
import com.example.core.ServerEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import org.json.JSONArray
import org.json.JSONObject

class MessagingRepository(private val api: ServerApiClient) {

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val triggers = api.events
            .filter { it.topic == "conversations" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) {
                emit(emptyList())
            } else {
                val resp = api.getJson("/api/conversations")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toConversation() }.orEmpty())
            }
        }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        if (conversationId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val encId = ServerApiClient.encodeSegment(conversationId)
        val triggers = api.events
            .filter {
                it.topic == "refresh_all" ||
                    (it.topic == "messages" && (it.conversationId.isBlank() || it.conversationId == conversationId))
            }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) {
                emit(emptyList())
            } else {
                val resp = api.getJson("/api/conversations/$encId/messages")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toChatMessage() }.orEmpty())
            }
        }
    }

    suspend fun createConversation(
        title: String,
        type: String,
        memberUids: List<String>,
        description: String,
        avatarColorHex: String
    ): Result<String> = runCatching {
        val members = JSONArray()
        memberUids.forEach { members.put(it) }
        val resp = api.postJson(
            "/api/conversations",
            JSONObject()
                .put("title", title.trim())
                .put("conversationType", type)
                .put("memberUids", members)
                .put("description", description.trim())
                .put("avatarColorHex", avatarColorHex)
        )
        resp.optJSONObject("item")?.optString("id").orEmpty()
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        body: String,
        kind: String = "text",
        replyToId: String? = null,
        replyToPreview: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String>? = null,
        clientMessageId: String = "",
        mediaId: String = "",
        voiceDurationMs: Long = 0L,
        viewOnce: Boolean = false,
        forwarded: Boolean = false,
        pollAllowMultiple: Boolean = false,
        pollAnonymous: Boolean = false,
        pollExpiresAt: Long = 0L
    ): Result<Unit> = runCatching {
        val encId = ServerApiClient.encodeSegment(conversation.id)
        val opts = JSONArray()
        pollOptions?.forEach { opts.put(it) }
        val payload = JSONObject()
            .put("senderName", senderName)
            .put("body", body)
            .put("kind", kind)
            .put("replyToMessageId", replyToId.orEmpty())
            .put("replyToPreview", replyToPreview.orEmpty())
            .put("pollQuestion", pollQuestion.orEmpty())
            .put("pollOptions", opts)
            .put("forwarded", forwarded)
            .put("viewOnce", viewOnce)
            .put("pollAllowMultiple", pollAllowMultiple)
            .put("pollAnonymous", pollAnonymous)
        if (clientMessageId.isNotBlank()) payload.put("clientMessageId", clientMessageId)
        if (mediaId.isNotBlank()) payload.put("mediaId", mediaId)
        if (voiceDurationMs > 0L) payload.put("voiceDurationMs", voiceDurationMs)
        if (pollExpiresAt > 0L) payload.put("pollExpiresAt", pollExpiresAt)
        api.postJson("/api/conversations/$encId/messages", payload)
    }.map { }

    suspend fun toggleStarMessage(conversationId: String, messageId: String, starred: Boolean): Result<Unit> = runCatching {
        api.patchJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/messages/${ServerApiClient.encodeSegment(messageId)}",
            JSONObject().put("starred", starred)
        )
    }.map { }

    suspend fun toggleKeepMessage(conversationId: String, messageId: String, kept: Boolean): Result<Unit> = runCatching {
        api.patchJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/messages/${ServerApiClient.encodeSegment(messageId)}",
            JSONObject().put("kept", kept)
        )
    }.map { }

    suspend fun editPollQuestion(conversationId: String, messageId: String, newQuestion: String): Result<Unit> = runCatching {
        api.patchJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/messages/${ServerApiClient.encodeSegment(messageId)}/poll",
            JSONObject().put("pollQuestion", newQuestion.trim())
        )
    }.map { }

    suspend fun editMessage(conversationId: String, messageId: String, newBody: String): Result<Unit> = runCatching {
        api.patchJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/messages/${ServerApiClient.encodeSegment(messageId)}",
            JSONObject().put("body", newBody.trim())
        )
    }.map { }

    suspend fun deleteMessageForAll(conversationId: String, messageId: String): Result<Unit> = runCatching {
        api.patchJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/messages/${ServerApiClient.encodeSegment(messageId)}",
            JSONObject().put("deletedForAll", true)
        )
    }.map { }

    suspend fun togglePinMessage(conversationId: String, messageId: String, pinned: Boolean): Result<Unit> = runCatching {
        api.patchJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/messages/${ServerApiClient.encodeSegment(messageId)}",
            JSONObject().put("pinnedFlag", pinned)
        )
    }.map { }

    suspend fun reactToMessage(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> = runCatching {
        api.postJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/messages/${ServerApiClient.encodeSegment(message.id)}/react",
            JSONObject().put("emoji", emoji)
        )
    }.map { }

    suspend fun voteOnPoll(conversationId: String, message: ChatMessage, optionIndex: Int): Result<Unit> = runCatching {
        api.postJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/messages/${ServerApiClient.encodeSegment(message.id)}/vote",
            JSONObject().put("optionIndex", optionIndex)
        )
    }.map { }

    suspend fun updateConversationFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        archived: Boolean? = null,
        favorite: Boolean? = null
    ): Result<Unit> = runCatching {
        val body = JSONObject()
        pinned?.let { body.put("pinnedFlag", it) }
        muted?.let { body.put("mutedFlag", it) }
        archived?.let { body.put("archivedFlag", it) }
        favorite?.let { body.put("favoriteFlag", it) }
        api.patchJson("/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/flags", body)
    }.map { }

    suspend fun updateConversationSettings(
        conversationId: String,
        disappearingHours: Long,
        onlyAdminsPost: Boolean,
        description: String,
        requireApproval: Boolean? = null,
        onlyAdminsAddMembers: Boolean? = null,
        allowAllMentionAdminsOnly: Boolean? = null,
        title: String? = null
    ): Result<Unit> = runCatching {
        val payload = JSONObject()
            .put("disappearingHours", disappearingHours)
            .put("onlyAdminsPost", onlyAdminsPost)
            .put("description", description.trim())
        requireApproval?.let { payload.put("requireApproval", it) }
        onlyAdminsAddMembers?.let { payload.put("onlyAdminsAddMembers", it) }
        allowAllMentionAdminsOnly?.let { payload.put("allowAllMentionAdminsOnly", it) }
        if (!title.isNullOrBlank()) payload.put("title", title.trim())
        api.patchJson(
            "/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/settings",
            payload
        )
    }.map { }

    suspend fun markConversationRead(conversationId: String): Result<Unit> = runCatching {
        api.postJson("/api/conversations/${ServerApiClient.encodeSegment(conversationId)}/read")
    }.map { }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = runCatching {
        api.deleteJson("/api/conversations/${ServerApiClient.encodeSegment(conversationId)}")
    }.map { }

    suspend fun joinByInviteCode(code: String): Result<Pair<String, String>> = runCatching {
        val extracted = ServerApiClient.extractInviteCode(code)
        val resp = api.postJson(
            "/api/invites/join",
            JSONObject().put("code", extracted.ifBlank { code.trim().uppercase() })
        )
        resp.optString("targetType") to resp.optString("targetId")
    }
}
