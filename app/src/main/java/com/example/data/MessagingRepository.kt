package com.example.data

import com.example.core.LocalAuthManager
import com.example.data.local.CommunityChannelDao
import com.example.data.local.ConversationEntity
import com.example.data.local.InviteCodeEntity
import com.example.data.local.JsonCodec
import com.example.data.local.MessageEntity
import com.example.data.local.MessagingDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class MessagingRepository(
    private val authManager: LocalAuthManager,
    private val messagingDao: MessagingDao,
    private val communityDao: CommunityChannelDao
) {

    fun observeConversations(): Flow<List<Conversation>> {
        val uid = authManager.currentUserId() ?: return flowOf(emptyList())
        return messagingDao.observeAllConversations().map { entities ->
            entities.filter { uid in it.memberUids() }.map { it.toModel() }
        }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> {
        if (conversationId.isBlank()) return flowOf(emptyList())
        return messagingDao.observeMessages(conversationId).map { list -> list.map { it.toModel() } }
    }

    suspend fun createConversation(
        title: String,
        type: String,
        memberUids: List<String>,
        description: String,
        avatarColorHex: String
    ): Result<String> = runCatching {
        val uid = authManager.requireUserId()
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
        val members = (memberUids + uid).distinct()
        val convId = "conv_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val now = System.currentTimeMillis()
        val inviteCode = if (type == "group" || type == "announcement") {
            "DC-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
        } else ""

        messagingDao.upsertConversation(
            ConversationEntity(
                id = convId,
                conversationType = type,
                title = cleanTitle,
                description = description.trim().take(240),
                memberUidsJson = JsonCodec.encodeList(members),
                adminUidsJson = JsonCodec.encodeList(listOf(uid)),
                creatorUid = uid,
                inviteCode = inviteCode,
                avatarColorHex = avatarColorHex,
                lastMessageText = "",
                lastMessageKind = "text",
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        if (inviteCode.isNotEmpty()) {
            messagingDao.upsertInviteCode(
                InviteCodeEntity(
                    code = inviteCode,
                    targetType = "group",
                    targetId = convId,
                    creatorUid = uid,
                    activeFlag = true,
                    createdAtMillis = now
                )
            )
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
        val uid = authManager.requireUserId()
        val cleanBody = body.trim().take(2000)
        require(cleanBody.isNotEmpty() || kind == "poll") { "Message cannot be empty" }
        val members = (conversation.memberUids + uid).distinct()
        val now = System.currentTimeMillis()
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        messagingDao.upsertMessage(
            MessageEntity(
                id = msgId,
                conversationId = conversation.id,
                senderUid = uid,
                senderName = senderName.trim().ifBlank { "Dark Chat User" },
                memberUidsJson = JsonCodec.encodeList(members),
                body = if (kind == "poll") pollQuestion.orEmpty().trim() else cleanBody,
                kind = kind,
                replyToMessageId = replyToId.orEmpty(),
                replyToPreview = replyToPreview.orEmpty().take(120),
                deliveryState = "delivered",
                pollQuestion = pollQuestion.orEmpty().trim(),
                pollOptionsJson = JsonCodec.encodeList(pollOptions ?: emptyList()),
                pollVoterMapJson = "{}",
                reactionsJson = "{}",
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        val preview = if (kind == "poll") "📊 ${pollQuestion.orEmpty().trim()}" else cleanBody
        messagingDao.updateConversationPreview(
            id = conversation.id,
            lastText = preview.take(120),
            senderUid = uid,
            kind = kind,
            unreadCount = 0L,
            updatedAt = now
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun editMessage(conversationId: String, messageId: String, newBody: String): Result<Unit> = runCatching {
        authManager.requireUserId()
        val clean = newBody.trim().take(2000)
        require(clean.isNotEmpty()) { "Message cannot be empty" }
        messagingDao.editMessage(messageId, conversationId, clean, System.currentTimeMillis())
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteMessageForAll(conversationId: String, messageId: String): Result<Unit> = runCatching {
        authManager.requireUserId()
        messagingDao.deleteMessageForAll(messageId, conversationId, System.currentTimeMillis())
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun togglePinMessage(conversationId: String, messageId: String, pinned: Boolean): Result<Unit> = runCatching {
        authManager.requireUserId()
        messagingDao.togglePinMessage(messageId, conversationId, pinned, System.currentTimeMillis())
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun reactToMessage(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val current = messagingDao.getMessage(message.id, conversationId)?.let { JsonCodec.decodeMap(it.reactionsJson) }
            ?: message.reactions
        val updated = current.toMutableMap()
        if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
        messagingDao.updateReactions(
            id = message.id,
            conversationId = conversationId,
            reactionsJson = JsonCodec.encodeMap(updated),
            updatedAt = System.currentTimeMillis()
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun voteOnPoll(conversationId: String, message: ChatMessage, optionIndex: Int): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val current = messagingDao.getMessage(message.id, conversationId)?.let { JsonCodec.decodeMap(it.pollVoterMapJson) }
            ?: message.pollVoterMap
        val updated = current.toMutableMap()
        updated[uid] = optionIndex.toString()
        messagingDao.updatePollVotes(
            id = message.id,
            conversationId = conversationId,
            voterMapJson = JsonCodec.encodeMap(updated),
            updatedAt = System.currentTimeMillis()
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun markConversationRead(conversationId: String): Result<Unit> = runCatching {
        authManager.requireUserId()
        messagingDao.markConversationRead(conversationId, System.currentTimeMillis())
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateConversationFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        archived: Boolean? = null,
        favorite: Boolean? = null
    ): Result<Unit> = runCatching {
        authManager.requireUserId()
        val existing = messagingDao.getConversation(conversationId) ?: error("Conversation not found")
        messagingDao.upsertConversation(
            existing.copy(
                pinnedFlag = pinned ?: existing.pinnedFlag,
                mutedFlag = muted ?: existing.mutedFlag,
                archivedFlag = archived ?: existing.archivedFlag,
                favoriteFlag = favorite ?: existing.favoriteFlag,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateConversationSettings(
        conversationId: String,
        disappearingHours: Long,
        onlyAdminsPost: Boolean,
        description: String
    ): Result<Unit> = runCatching {
        authManager.requireUserId()
        messagingDao.updateConversationSettings(
            id = conversationId,
            disappearingHours = disappearingHours,
            onlyAdminsPost = onlyAdminsPost,
            description = description.trim().take(240),
            updatedAt = System.currentTimeMillis()
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun joinByInviteCode(rawCode: String): Result<Pair<String, String>> = runCatching {
        val uid = authManager.requireUserId()
        val code = rawCode.trim().uppercase()
        require(code.length >= 4) { "Invalid invite code" }
        val invite = messagingDao.findInviteCode(code) ?: error("Invite code not found")
        val now = System.currentTimeMillis()
        if (invite.targetType == "community") {
            val community = communityDao.getCommunity(invite.targetId) ?: error("Community not found")
            val members = (community.memberUids() + uid).distinct()
            communityDao.upsertCommunity(
                community.copy(memberUidsJson = JsonCodec.encodeList(members), updatedAtMillis = now)
            )
        } else {
            val conv = messagingDao.getConversation(invite.targetId) ?: error("Group not found")
            val members = (conv.memberUids() + uid).distinct()
            messagingDao.upsertConversation(
                conv.copy(memberUidsJson = JsonCodec.encodeList(members), updatedAtMillis = now)
            )
        }
        invite.targetType to invite.targetId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = runCatching {
        authManager.requireUserId()
        messagingDao.deleteMessagesForConversation(conversationId)
        messagingDao.deleteConversation(conversationId)
    }.onFailure { if (it is CancellationException) throw it }
}
