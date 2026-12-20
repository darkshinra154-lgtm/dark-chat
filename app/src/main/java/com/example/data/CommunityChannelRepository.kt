package com.example.data

import com.example.core.SupabaseRestClient
import com.example.core.SupabaseRestClient.Companion.toJsonArray
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

class CommunityChannelRepository(private val client: SupabaseRestClient) {

    fun observeCommunities(): Flow<List<Community>> = client.observeTable("communities", pollIntervalMs = 6000L) {
        val uid = client.currentUserId() ?: return@observeTable emptyList()
        client.getArray("communities", "member_uids=cs.{${client.encode(uid)}}&order=updated_at.desc")
            .mapObjects { it.toCommunity() }
    }

    fun observeChannels(): Flow<List<Channel>> = client.observeTable("channels", pollIntervalMs = 7000L) {
        client.getArray("channels", "public_flag=eq.true&order=follower_count.desc&limit=100")
            .mapObjects { it.toChannel() }
    }

    fun observeChannelPosts(channelId: String): Flow<List<ChannelPost>> = client.observeTable("channel_posts", pollIntervalMs = 4000L) {
        if (channelId.isBlank()) return@observeTable emptyList()
        client.getArray("channel_posts", "channel_id=eq.$channelId&order=created_at.desc&limit=100")
            .mapObjects { it.toChannelPost() }
    }

    fun observeStatuses(): Flow<List<StatusUpdate>> = client.observeTable("statuses", pollIntervalMs = 6000L) {
        val now = System.currentTimeMillis()
        client.getArray("statuses", "active_flag=eq.true&order=created_at.desc&limit=100")
            .mapObjects { it.toStatusUpdate() }
            .filter { it.expiresAtMillis == 0L || it.expiresAtMillis > now }
    }

    fun observeCallLogs(): Flow<List<CallLog>> = client.observeTable("calls", pollIntervalMs = 8000L) {
        val uid = client.currentUserId() ?: return@observeTable emptyList()
        client.getArray("calls", "user_id=eq.$uid&order=created_at.desc&limit=100")
            .mapObjects { it.toCallLog() }
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        announcement: String,
        colorHex: String
    ): Result<String> = runCatching {
        val uid = client.requireUserId()
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Community name cannot be empty" }
        val inviteCode = "CM-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
        val payload = JSONObject()
            .put("name", cleanName)
            .put("description", description.trim().take(240))
            .put("announcement_text", announcement.trim().take(300))
            .put("creator_uid", uid)
            .put("admin_uids", toJsonArray(listOf(uid)))
            .put("member_uids", toJsonArray(listOf(uid)))
            .put("invite_code", inviteCode)
            .put("avatar_color_hex", colorHex)
        val created = client.insertRow("communities", payload)
        val commId = created.getString("id")
        client.insertRow(
            "invite_codes",
            JSONObject()
                .put("code", inviteCode)
                .put("target_type", "community")
                .put("target_id", commId)
                .put("creator_uid", uid)
                .put("active_flag", true)
        )
        commId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateCommunityAnnouncement(communityId: String, announcement: String): Result<Unit> = runCatching {
        client.requireUserId()
        client.patchRows(
            "communities",
            "id=eq.$communityId",
            JSONObject()
                .put("announcement_text", announcement.trim().take(300))
                .put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun createChannel(
        name: String,
        description: String,
        category: String,
        colorHex: String
    ): Result<String> = runCatching {
        val uid = client.requireUserId()
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Channel name cannot be empty" }
        val payload = JSONObject()
            .put("name", cleanName)
            .put("description", description.trim().take(240))
            .put("category", category.trim().ifBlank { "General" })
            .put("creator_uid", uid)
            .put("admin_uids", toJsonArray(listOf(uid)))
            .put("follower_uids", toJsonArray(listOf(uid)))
            .put("follower_count", 1L)
            .put("public_flag", true)
            .put("verified_flag", false)
            .put("avatar_color_hex", colorHex)
        client.insertRow("channels", payload).getString("id")
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val updated = channel.followerUids.toMutableList()
        if (uid in updated) updated.remove(uid) else updated.add(uid)
        client.patchRows(
            "channels",
            "id=eq.${channel.id}",
            JSONObject()
                .put("follower_uids", toJsonArray(updated))
                .put("follower_count", updated.size.toLong())
                .put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun publishChannelPost(channelId: String, authorName: String, body: String): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val clean = body.trim().take(2000)
        require(clean.isNotEmpty()) { "Post cannot be empty" }
        client.insertRow(
            "channel_posts",
            JSONObject()
                .put("channel_id", channelId)
                .put("author_uid", uid)
                .put("author_name", authorName.trim().ifBlank { "Admin" })
                .put("body", clean)
                .put("kind", "text")
                .put("public_flag", true)
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun reactToChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        client.requireUserId()
        val arr = client.getArray("channel_posts", "id=eq.$postId&channel_id=eq.$channelId&select=reaction_count")
        val current = if (arr.length() > 0) arr.getJSONObject(0).optLong("reaction_count", 0L) else 0L
        client.patchRows(
            "channel_posts",
            "id=eq.$postId&channel_id=eq.$channelId",
            JSONObject().put("reaction_count", current + 1L).put("updated_at", Instant.now().toString())
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        client.requireUserId()
        client.deleteRows("channel_posts", "id=eq.$postId&channel_id=eq.$channelId")
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun postStatus(
        authorName: String,
        caption: String,
        bgColorHex: String,
        privacy: String
    ): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val clean = caption.trim().take(300)
        require(clean.isNotEmpty()) { "Status caption cannot be empty" }
        val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
        client.insertRow(
            "statuses",
            JSONObject()
                .put("author_uid", uid)
                .put("author_name", authorName.trim().ifBlank { "Dark Chat User" })
                .put("caption", clean)
                .put("bg_color_hex", bgColorHex)
                .put("privacy", privacy)
                .put("active_flag", true)
                .put("expires_at_millis", expiresAt)
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun markStatusViewedAndReact(status: StatusUpdate, addReaction: Boolean): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val viewers = (status.viewerUids + uid).distinct()
        val payload = JSONObject()
            .put("viewer_uids", toJsonArray(viewers))
            .put("updated_at", Instant.now().toString())
        if (addReaction) payload.put("reaction_count", status.reactionCount + 1L)
        client.patchRows("statuses", "id=eq.${status.id}", payload)
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteStatus(statusId: String): Result<Unit> = runCatching {
        client.requireUserId()
        client.deleteRows("statuses", "id=eq.$statusId")
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun logCallAttempt(peerName: String, callType: String): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val cleanPeer = peerName.trim().take(80)
        require(cleanPeer.isNotEmpty()) { "Peer name cannot be empty" }
        client.insertRow(
            "calls",
            JSONObject()
                .put("user_id", uid)
                .put("peer_name", cleanPeer)
                .put("call_type", callType)
                .put("direction", "outgoing")
                .put("status_label", "Logged (TURN required for live media)")
        )
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteCallLog(callId: String): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        client.deleteRows("calls", "id=eq.$callId&user_id=eq.$uid")
        Unit
    }.onFailure { if (it is CancellationException) throw it }
}
