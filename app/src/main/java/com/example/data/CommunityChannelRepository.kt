package com.example.data

import com.example.core.LocalAuthManager
import com.example.data.local.CallEntity
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelPostEntity
import com.example.data.local.CommunityChannelDao
import com.example.data.local.CommunityEntity
import com.example.data.local.InviteCodeEntity
import com.example.data.local.JsonCodec
import com.example.data.local.MessagingDao
import com.example.data.local.StatusEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class CommunityChannelRepository(
    private val authManager: LocalAuthManager,
    private val dao: CommunityChannelDao,
    private val messagingDao: MessagingDao
) {

    fun observeCommunities(): Flow<List<Community>> {
        val uid = authManager.currentUserId() ?: return flowOf(emptyList())
        return dao.observeCommunities().map { list ->
            list.filter { uid in it.memberUids() }.map { it.toModel() }
        }
    }

    fun observeChannels(): Flow<List<Channel>> =
        dao.observePublicChannels().map { list -> list.map { it.toModel() } }

    fun observeChannelPosts(channelId: String): Flow<List<ChannelPost>> {
        if (channelId.isBlank()) return flowOf(emptyList())
        return dao.observeChannelPosts(channelId).map { list -> list.map { it.toModel() } }
    }

    fun observeStatuses(): Flow<List<StatusUpdate>> =
        dao.observeStatuses().map { list ->
            val now = System.currentTimeMillis()
            list.map { it.toModel() }.filter { it.expiresAtMillis == 0L || it.expiresAtMillis > now }
        }

    fun observeCallLogs(): Flow<List<CallLog>> {
        val uid = authManager.currentUserId() ?: return flowOf(emptyList())
        return dao.observeCalls(uid).map { list -> list.map { it.toModel() } }
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        announcement: String,
        colorHex: String
    ): Result<String> = runCatching {
        val uid = authManager.requireUserId()
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Community name cannot be empty" }
        val commId = "comm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val inviteCode = "CM-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
        val now = System.currentTimeMillis()

        dao.upsertCommunity(
            CommunityEntity(
                id = commId,
                name = cleanName,
                description = description.trim().take(240),
                announcementText = announcement.trim().take(300),
                creatorUid = uid,
                adminUidsJson = JsonCodec.encodeList(listOf(uid)),
                memberUidsJson = JsonCodec.encodeList(listOf(uid)),
                inviteCode = inviteCode,
                avatarColorHex = colorHex,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        messagingDao.upsertInviteCode(
            InviteCodeEntity(
                code = inviteCode,
                targetType = "community",
                targetId = commId,
                creatorUid = uid,
                activeFlag = true,
                createdAtMillis = now
            )
        )
        commId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateCommunityAnnouncement(communityId: String, announcement: String): Result<Unit> = runCatching {
        authManager.requireUserId()
        dao.updateAnnouncement(communityId, announcement.trim().take(300), System.currentTimeMillis())
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun createChannel(
        name: String,
        description: String,
        category: String,
        colorHex: String
    ): Result<String> = runCatching {
        val uid = authManager.requireUserId()
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Channel name cannot be empty" }
        val chId = "ch_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val now = System.currentTimeMillis()

        dao.upsertChannel(
            ChannelEntity(
                id = chId,
                name = cleanName,
                description = description.trim().take(240),
                category = category.trim().ifBlank { "General" },
                creatorUid = uid,
                adminUidsJson = JsonCodec.encodeList(listOf(uid)),
                followerUidsJson = JsonCodec.encodeList(listOf(uid)),
                followerCount = 1L,
                publicFlag = true,
                verifiedFlag = false,
                avatarColorHex = colorHex,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        chId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val current = dao.getChannel(channel.id)?.let { JsonCodec.decodeList(it.followerUidsJson) }
            ?: channel.followerUids
        val updated = current.toMutableList()
        if (uid in updated) updated.remove(uid) else updated.add(uid)
        dao.updateChannelFollowers(
            id = channel.id,
            followerUidsJson = JsonCodec.encodeList(updated),
            count = updated.size.toLong(),
            updatedAt = System.currentTimeMillis()
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun publishChannelPost(channelId: String, authorName: String, body: String): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val clean = body.trim().take(2000)
        require(clean.isNotEmpty()) { "Post cannot be empty" }
        val now = System.currentTimeMillis()
        dao.upsertChannelPost(
            ChannelPostEntity(
                id = "post_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                channelId = channelId,
                authorUid = uid,
                authorName = authorName.trim().ifBlank { "Admin" },
                body = clean,
                kind = "text",
                publicFlag = true,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun reactToChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        authManager.requireUserId()
        dao.incrementChannelPostReaction(channelId, postId, System.currentTimeMillis())
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        authManager.requireUserId()
        dao.deleteChannelPost(channelId, postId)
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun postStatus(
        authorName: String,
        caption: String,
        bgColorHex: String,
        privacy: String
    ): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val clean = caption.trim().take(300)
        require(clean.isNotEmpty()) { "Status caption cannot be empty" }
        val now = System.currentTimeMillis()
        val expiresAt = now + 24L * 60L * 60L * 1000L
        dao.upsertStatus(
            StatusEntity(
                id = "st_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                authorUid = uid,
                authorName = authorName.trim().ifBlank { "Dark Chat User" },
                caption = clean,
                bgColorHex = bgColorHex,
                privacy = privacy,
                viewerUidsJson = "[]",
                reactionCount = 0L,
                activeFlag = true,
                expiresAtMillis = expiresAt,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun markStatusViewedAndReact(status: StatusUpdate, addReaction: Boolean): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val viewers = (status.viewerUids + uid).distinct()
        val newReactions = if (addReaction) status.reactionCount + 1L else status.reactionCount
        dao.updateStatusView(
            id = status.id,
            viewerUidsJson = JsonCodec.encodeList(viewers),
            reactionCount = newReactions,
            updatedAt = System.currentTimeMillis()
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteStatus(statusId: String): Result<Unit> = runCatching {
        authManager.requireUserId()
        dao.deleteStatus(statusId)
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun logCallAttempt(peerName: String, callType: String): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val cleanPeer = peerName.trim().take(80)
        require(cleanPeer.isNotEmpty()) { "Peer name cannot be empty" }
        dao.upsertCall(
            CallEntity(
                id = "call_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                userId = uid,
                peerName = cleanPeer,
                callType = callType,
                direction = "outgoing",
                statusLabel = "Logged locally (SQLite)",
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteCallLog(callId: String): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        dao.deleteCall(callId, uid)
    }.onFailure { if (it is CancellationException) throw it }
}
