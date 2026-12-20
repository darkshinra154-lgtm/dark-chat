package com.example.data

import com.example.core.SupabaseRestClient
import com.example.core.SupabaseRestClient.Companion.toJsonArray
import com.example.core.SupabaseRestClient.Companion.toJsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

class MessagingRepository(private val client: SupabaseRestClient) {

    fun observeConversations(): Flow<List<Conversation>> = client.observeTable("conversations", pollIntervalMs = 4000L) {
        val uid = client.currentUserId() ?: return@observeTable emptyList()
        val filter = "member_uids=cs.{${client.encode(uid)}}&order=updated_at.desc&limit=100"
        client.getArray("conversations", filter).mapObjects { it.toConversation() }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = client.observeTable("messages", pollIntervalMs = 2500L) {
        if (conversationId.isBlank()) return@observeTable emptyList()
        val filter = "conversation_id=eq.$conversationId&order=created_at.asc&limit=300"
        client.getArray("messages", filter).mapObjects { it.toChatMessage() }
    }

    suspend fun createConversation(
        title: String,
        type: String,
        memberUids: List<String>,
        description: String,
        avatarColorHex: String
    ): Result<String> = runCatching {
        val uid = client.requireUserId()
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
        val members = (memberUids + uid).distinct()
        val inviteCode = if (type == "group" || type == "announcement") {
            "DC-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
        } else ""
        val payload = JSONObject()
            .put("conversation_type", type)
            .put("title", cleanTitle)
            .put("description", description.trim().take(240))
            .put("member_uids", toJsonArray(members))
            .put("admin_uids", toJsonArray(listOf(uid)))
            .put("creator_uid", uid)
            .put("invite_code", inviteCode)
            .put("avatar_color_hex", avatarColorHex)
            .put("last_message_text", "")
            .put("last_message_kind", "text")
            .put("updated_at", Instant.now().toString())
        val created = client.insertRow("conversations", payload)
        val convId = created.getString("id")
        if (inviteCode.isNotEmpty()) {
            val inv = JSONObject()
                .put("code", inviteCode)
                .put("target_type", "group")
                .put("target_id", convId)
                .put("creator_uid", uid)
                .put("active_flag", true)
            client.insertRow("invite_codes", inv)
        }
        convId
    }.onFailure { if (it is CancellationException) throw it }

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
        val uid = client.requireUserId()
        val cleanBody = body.trim().take(2000)
        require(cleanBody.isNotEmpty() || kind == "poll") { "Message cannot be empty" }
        val members = (conversation.memberUids + uid).distinct()
        val payload = JSONObject()
            .put("conversation_id", conversation.id)
            .put("sender_uid", uid)
            .put("sender_name", senderName.trim().ifBlank { "Dark Chat User" })
            .put("member_uids", toJsonArray(members))
            .put("body", if (kind == "poll") pollQuestion.orEmpty().trim() else cleanBody)
            .put("kind", kind)
            .put("reply_to_message_id", replyToId.orEmpty())
            .put("reply_to_preview", replyToPreview.orEmpty().take(120))
            .put("delivery_state", "sent")
            .put("poll_question", pollQuestion.orEmpty().trim())
            .put("poll_options", toJsonArray(pollOptions ?: emptyList()))
            .put("poll_voter_map", JSONObject())
            .put("reactions", JSONObject())
        client.insertRow("messages", payload)
        val preview = if (kind == "poll") "📊 ${pollQuestion.orEmpty().trim()}" else cleanBody
        val convUpdate = JSONObject()
            .put("last_message_text", preview.take(120))
            .put("last_message_sender_uid", uid)
            .put("last_message_kind", kind)
            .put("unread_count", conversation.unreadCount + 1L)
            .put("updated_at", Instant.now().toString())
        client.patchRows("conversations", "id=eq.${conversation.id}", convUpdate)
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun editMessage(conversationId: String, messageId: String, newBody: String): Result<Unit> = runCatching {
        client.requireUserId()
        val clean = newBody.trim().take(2000)
        require(clean.isNotEmpty()) { "Message cannot be empty" }
        client.patchRows(
            "messages",
            "id=eq.$messageId&conversation_id=eq.$conversationId",
            JSONObject()
                .put("body", clean)
                .put("edited_flag", true)
                .put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteMessageForAll(conversationId: String, messageId: String): Result<Unit> = runCatching {
        client.requireUserId()
        client.patchRows(
            "messages",
            "id=eq.$messageId&conversation_id=eq.$conversationId",
            JSONObject()
                .put("body", "")
                .put("deleted_for_all", true)
                .put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun togglePinMessage(conversationId: String, messageId: String, pinned: Boolean): Result<Unit> = runCatching {
        client.requireUserId()
        client.patchRows(
            "messages",
            "id=eq.$messageId&conversation_id=eq.$conversationId",
            JSONObject()
                .put("pinned_flag", pinned)
                .put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun reactToMessage(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val updated = message.reactions.toMutableMap()
        if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
        client.patchRows(
            "messages",
            "id=eq.${message.id}&conversation_id=eq.$conversationId",
            JSONObject()
                .put("reactions", toJsonObject(updated))
                .put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun voteOnPoll(conversationId: String, message: ChatMessage, optionIndex: Int): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val updated = message.pollVoterMap.toMutableMap()
        updated[uid] = optionIndex.toString()
        client.patchRows(
            "messages",
            "id=eq.${message.id}&conversation_id=eq.$conversationId",
            JSONObject()
                .put("poll_voter_map", toJsonObject(updated))
                .put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun markConversationRead(conversationId: String): Result<Unit> = runCatching {
        client.requireUserId()
        client.patchRows(
            "conversations",
            "id=eq.$conversationId",
            JSONObject().put("unread_count", 0L).put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateConversationFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        archived: Boolean? = null,
        favorite: Boolean? = null
    ): Result<Unit> = runCatching {
        client.requireUserId()
        val payload = JSONObject().put("updated_at", Instant.now().toString())
        pinned?.let { payload.put("pinned_flag", it) }
        muted?.let { payload.put("muted_flag", it) }
        archived?.let { payload.put("archived_flag", it) }
        favorite?.let { payload.put("favorite_flag", it) }
        client.patchRows("conversations", "id=eq.$conversationId", payload)
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateConversationSettings(
        conversationId: String,
        disappearingHours: Long,
        onlyAdminsPost: Boolean,
        description: String
    ): Result<Unit> = runCatching {
        client.requireUserId()
        client.patchRows(
            "conversations",
            "id=eq.$conversationId",
            JSONObject()
                .put("disappearing_hours", disappearingHours)
                .put("only_admins_post", onlyAdminsPost)
                .put("description", description.trim().take(240))
                .put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun joinByInviteCode(rawCode: String): Result<Pair<String, String>> = runCatching {
        client.requireUserId()
        val code = rawCode.trim().uppercase()
        require(code.length >= 4) { "Invalid invite code" }
        val raw = client.rpc("join_by_invite_code", JSONObject().put("raw_code", code))
        val obj = JSONObject(raw)
        obj.optString("target_type", "group") to obj.optString("target_id", "")
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = runCatching {
        client.requireUserId()
        client.deleteRows("conversations", "id=eq.$conversationId")
        Unit
    }.onFailure { if (it is CancellationException) throw it }
}
