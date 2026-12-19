package com.example.data

import com.example.core.SupabaseClient
import com.example.core.currentIsoTimestamp
import com.example.core.urlEncode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

class MessagingRepository(private val client: SupabaseClient) {

    private fun currentUid(): String? = client.currentUserId
    private fun nowIso(): String = currentIsoTimestamp()

    fun observeConversations(): Flow<List<Conversation>> =
        client.realtime.observeTable("conversations", fallbackPollMs = 12_000L).map {
            val uid = currentUid() ?: return@map emptyList()
            val filter = urlEncode("{$uid}")
            val arr = client.getArray(
                "conversations?member_uids=cs.$filter&order=pinned_flag.desc,updated_at.desc&limit=100"
            )
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(Conversation.fromJson(arr.getJSONObject(i)))
                }
            }
        }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        client.realtime.observeTable("messages", fallbackPollMs = 10_000L).map {
            val arr = client.getArray(
                "messages?conversation_id=eq.${urlEncode(conversationId)}&order=created_at.asc&limit=300"
            )
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(ChatMessage.fromJson(arr.getJSONObject(i)))
                }
            }
        }

    suspend fun createConversation(
        title: String,
        type: String,
        memberUids: List<String>,
        description: String = "",
        avatarColorHex: String = "#00A884",
        communityId: String? = null
    ): Result<String> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val allMembers = (memberUids + uid).filter { it.isNotBlank() }.distinct()
        val inviteCode = if (type == "group" || type == "announcement") {
            "DC-${UUID.randomUUID().toString().take(6).uppercase()}"
        } else null

        val body = JSONObject().apply {
            put("conversation_type", type)
            put("title", title.trim().take(80).ifBlank { "Dark Chat" })
            put("description", description.trim().take(300))
            put("member_uids", allMembers.toJsonArray())
            put("admin_uids", listOf(uid).toJsonArray())
            put("creator_uid", uid)
            if (inviteCode != null) put("invite_code", inviteCode)
            if (!communityId.isNullOrBlank()) put("community_id", communityId)
            put("last_message_text", "")
            put("last_message_kind", "text")
            put("pinned_flag", false)
            put("muted_flag", false)
            put("archived_flag", false)
            put("favorite_flag", false)
            put("unread_count", 0)
            put("only_admins_post", false)
            put("disappearing_hours", 0)
            put("avatar_color_hex", avatarColorHex.ifBlank { "#00A884" })
        }

        val created = client.postReturnArray("conversations", body)
        val id = created.getJSONObject(0).getString("id")
        client.realtime.notifyLocalChange("conversations")
        id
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
        val uid = currentUid() ?: error("Not authenticated")
        val trimmedBody = body.trim().take(2000)
        if (trimmedBody.isEmpty() && kind == "text") error("Message cannot be empty")
        val members = (conversation.memberUids + uid).distinct()

        val msgBody = JSONObject().apply {
            put("conversation_id", conversation.id)
            put("sender_uid", uid)
            put("sender_name", senderName.ifBlank { "Dark Chat User" })
            put("member_uids", members.toJsonArray())
            put("body", trimmedBody)
            put("kind", kind)
            put("media_uri", "")
            if (!replyToId.isNullOrBlank()) put("reply_to_message_id", replyToId)
            if (!replyToPreview.isNullOrBlank()) put("reply_to_preview", replyToPreview.take(120))
            put("delivery_state", "sent")
            put("edited_flag", false)
            put("deleted_for_all", false)
            put("pinned_flag", false)
            put("reactions", JSONObject())
            if (!pollQuestion.isNullOrBlank()) put("poll_question", pollQuestion.trim().take(200))
            if (!pollOptions.isNullOrEmpty()) {
                put("poll_options", pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.toJsonArray())
            }
        }
        client.postReturnArray("messages", msgBody, prefer = "return=minimal")

        val preview = if (kind == "poll" && !pollQuestion.isNullOrBlank()) {
            "Poll: ${pollQuestion.take(80)}"
        } else {
            trimmedBody.take(100)
        }
        val convPatch = JSONObject().apply {
            put("last_message_text", preview)
            put("last_message_sender_uid", uid)
            put("last_message_kind", kind)
            put("updated_at", nowIso())
        }
        client.patch("conversations?id=eq.${urlEncode(conversation.id)}", convPatch)
        client.realtime.notifyLocalChange("messages")
        client.realtime.notifyLocalChange("conversations")
    }

    suspend fun editMessage(conversationId: String, messageId: String, newBody: String): Result<Unit> =
        runCatching {
            val clean = newBody.trim().take(2000)
            require(clean.isNotEmpty()) { "Message cannot be empty" }
            val patch = JSONObject().apply {
                put("body", clean)
                put("edited_flag", true)
                put("updated_at", nowIso())
            }
            client.patch("messages?id=eq.${urlEncode(messageId)}&conversation_id=eq.${urlEncode(conversationId)}", patch)
            client.realtime.notifyLocalChange("messages")
        }

    suspend fun deleteMessageForAll(conversationId: String, messageId: String): Result<Unit> =
        runCatching {
            val patch = JSONObject().apply {
                put("body", "")
                put("deleted_for_all", true)
                put("updated_at", nowIso())
            }
            client.patch("messages?id=eq.${urlEncode(messageId)}&conversation_id=eq.${urlEncode(conversationId)}", patch)
            client.realtime.notifyLocalChange("messages")
        }

    suspend fun togglePinMessage(conversationId: String, messageId: String, pinned: Boolean): Result<Unit> =
        runCatching {
            val patch = JSONObject().apply {
                put("pinned_flag", pinned)
                put("updated_at", nowIso())
            }
            client.patch("messages?id=eq.${urlEncode(messageId)}&conversation_id=eq.${urlEncode(conversationId)}", patch)
            client.realtime.notifyLocalChange("messages")
        }

    suspend fun reactToMessage(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> =
        runCatching {
            val uid = currentUid() ?: error("Not authenticated")
            val updated = LinkedHashMap(message.reactions)
            if (updated[uid] == emoji) {
                updated.remove(uid)
            } else {
                updated[uid] = emoji
            }
            val patch = JSONObject().apply {
                put("reactions", updated.toJsonObject())
                put("updated_at", nowIso())
            }
            client.patch("messages?id=eq.${urlEncode(message.id)}&conversation_id=eq.${urlEncode(conversationId)}", patch)
            client.realtime.notifyLocalChange("messages")
        }

    suspend fun updateConversationFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        archived: Boolean? = null,
        favorite: Boolean? = null
    ): Result<Unit> = runCatching {
        val patch = JSONObject().apply {
            put("updated_at", nowIso())
            if (pinned != null) put("pinned_flag", pinned)
            if (muted != null) put("muted_flag", muted)
            if (archived != null) put("archived_flag", archived)
            if (favorite != null) put("favorite_flag", favorite)
        }
        client.patch("conversations?id=eq.${urlEncode(conversationId)}", patch)
        client.realtime.notifyLocalChange("conversations")
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = runCatching {
        client.delete("conversations?id=eq.${urlEncode(conversationId)}")
        client.realtime.notifyLocalChange("conversations")
    }
}
