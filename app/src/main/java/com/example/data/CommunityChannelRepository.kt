package com.example.data

import com.example.core.SupabaseClient
import com.example.core.currentIsoTimestamp
import com.example.core.urlEncode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

class CommunityChannelRepository(private val client: SupabaseClient) {

    private fun currentUid(): String? = client.currentUserId
    private fun nowIso(): String = currentIsoTimestamp()

    fun observeCommunities(): Flow<List<Community>> =
        client.realtime.observeTable("communities", fallbackPollMs = 20_000L).map {
            val uid = currentUid() ?: return@map emptyList()
            val filter = urlEncode("{$uid}")
            val arr = client.getArray("communities?member_uids=cs.$filter&order=updated_at.desc&limit=50")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(Community.fromJson(arr.getJSONObject(i)))
            }
        }

    fun observeChannels(): Flow<List<Channel>> =
        client.realtime.observeTable("channels", fallbackPollMs = 15_000L).map {
            val arr = client.getArray("channels?public_flag=eq.true&order=follower_count.desc,updated_at.desc&limit=50")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(Channel.fromJson(arr.getJSONObject(i)))
            }
        }

    fun observeChannelPosts(channelId: String): Flow<List<ChannelPost>> =
        client.realtime.observeTable("channel_posts", fallbackPollMs = 12_000L).map {
            val arr = client.getArray(
                "channel_posts?channel_id=eq.${urlEncode(channelId)}&order=created_at.desc&limit=100"
            )
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(ChannelPost.fromJson(arr.getJSONObject(i)))
            }
        }

    fun observeStatuses(): Flow<List<StatusUpdate>> =
        client.realtime.observeTable("statuses", fallbackPollMs = 15_000L).map {
            val now = System.currentTimeMillis()
            val arr = client.getArray("statuses?active_flag=eq.true&order=created_at.desc&limit=60")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val s = StatusUpdate.fromJson(arr.getJSONObject(i))
                    if (s.expiresAtMillis == 0L || s.expiresAtMillis > now) add(s)
                }
            }
        }

    fun observeCallLogs(): Flow<List<CallLog>> =
        client.realtime.observeTable("calls", fallbackPollMs = 25_000L).map {
            val uid = currentUid() ?: return@map emptyList()
            val arr = client.getArray("calls?user_id=eq.${urlEncode(uid)}&order=created_at.desc&limit=50")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(CallLog.fromJson(arr.getJSONObject(i)))
            }
        }

    suspend fun createCommunity(
        name: String,
        description: String,
        announcement: String,
        colorHex: String
    ): Result<String> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val body = JSONObject().apply {
            put("name", name.trim().take(80))
            put("description", description.trim().take(400))
            put("creator_uid", uid)
            put("admin_uids", listOf(uid).toJsonArray())
            put("member_uids", listOf(uid).toJsonArray())
            put("sub_group_ids", emptyList<String>().toJsonArray())
            put("invite_code", "CM-${UUID.randomUUID().toString().take(6).uppercase()}")
            put("avatar_color_hex", colorHex.ifBlank { "#2B7DE9" })
            put("announcement_text", announcement.trim().take(400))
        }
        val created = client.postReturnArray("communities", body)
        client.realtime.notifyLocalChange("communities")
        created.getJSONObject(0).getString("id")
    }

    suspend fun createChannel(
        name: String,
        description: String,
        category: String,
        colorHex: String
    ): Result<String> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val body = JSONObject().apply {
            put("name", name.trim().take(80))
            put("description", description.trim().take(400))
            put("creator_uid", uid)
            put("admin_uids", listOf(uid).toJsonArray())
            put("follower_uids", listOf(uid).toJsonArray())
            put("follower_count", 1)
            put("public_flag", true)
            put("verified_flag", false)
            put("category", category.trim().ifBlank { "General" })
            put("avatar_color_hex", colorHex.ifBlank { "#8B5CF6" })
        }
        val created = client.postReturnArray("channels", body)
        client.realtime.notifyLocalChange("channels")
        created.getJSONObject(0).getString("id")
    }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val currentFollowers = channel.followerUids.toMutableList()
        val nowFollowing = !currentFollowers.contains(uid)
        if (nowFollowing) currentFollowers.add(uid) else currentFollowers.remove(uid)
        val distinctFollowers = currentFollowers.distinct()
        val patch = JSONObject().apply {
            put("follower_uids", distinctFollowers.toJsonArray())
            put("follower_count", distinctFollowers.size)
            put("updated_at", nowIso())
        }
        client.patch("channels?id=eq.${urlEncode(channel.id)}", patch)
        client.realtime.notifyLocalChange("channels")
    }

    suspend fun publishChannelPost(channelId: String, authorName: String, body: String): Result<Unit> =
        runCatching {
            val uid = currentUid() ?: error("Not authenticated")
            val clean = body.trim().take(2000)
            require(clean.isNotEmpty()) { "Post body required" }
            val payload = JSONObject().apply {
                put("channel_id", channelId)
                put("author_uid", uid)
                put("author_name", authorName.ifBlank { "Admin" })
                put("body", clean)
                put("kind", "text")
                put("media_uri", "")
                put("pinned_flag", false)
                put("reaction_count", 0)
                put("public_flag", true)
            }
            client.postReturnArray("channel_posts", payload, prefer = "return=minimal")
            client.realtime.notifyLocalChange("channel_posts")
        }

    suspend fun reactToChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        val params = JSONObject().apply { put("p_post_id", postId) }
        client.rpc("increment_channel_post_reaction", params)
        client.realtime.notifyLocalChange("channel_posts")
    }

    suspend fun postStatus(
        authorName: String,
        caption: String,
        bgColorHex: String,
        privacy: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val clean = caption.trim().take(400)
        require(clean.isNotEmpty()) { "Status text required" }
        val safePrivacy = privacy.takeIf { it in listOf("everyone", "contacts", "selected") } ?: "everyone"
        val body = JSONObject().apply {
            put("author_uid", uid)
            put("author_name", authorName.ifBlank { "Dark Chat User" })
            put("caption", clean)
            put("bg_color_hex", bgColorHex.ifBlank { "#0B3F36" })
            put("privacy", safePrivacy)
            put("viewer_uids", emptyList<String>().toJsonArray())
            put("reaction_count", 0)
            put("active_flag", true)
            put("expires_at_millis", System.currentTimeMillis() + 86_400_000L)
        }
        client.postReturnArray("statuses", body, prefer = "return=minimal")
        client.realtime.notifyLocalChange("statuses")
    }

    suspend fun markStatusViewedAndReact(status: StatusUpdate, addReaction: Boolean): Result<Unit> =
        runCatching {
            val uid = currentUid() ?: error("Not authenticated")
            val viewers = (status.viewerUids + uid).distinct()
            val patch = JSONObject().apply {
                put("viewer_uids", viewers.toJsonArray())
                if (addReaction) put("reaction_count", status.reactionCount + 1)
                put("updated_at", nowIso())
            }
            client.patch("statuses?id=eq.${urlEncode(status.id)}", patch)
            client.realtime.notifyLocalChange("statuses")
        }

    suspend fun deleteStatus(statusId: String): Result<Unit> = runCatching {
        client.delete("statuses?id=eq.${urlEncode(statusId)}")
        client.realtime.notifyLocalChange("statuses")
    }

    suspend fun logCallAttempt(peerName: String, callType: String): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val safeType = if (callType == "video") "video" else "voice"
        val body = JSONObject().apply {
            put("user_id", uid)
            put("peer_name", peerName.trim().ifBlank { "Contact" }.take(60))
            put("call_type", safeType)
            put("direction", "outgoing")
            put("duration_seconds", 0)
            put("status_label", "WebRTC TURN Required")
        }
        client.postReturnArray("calls", body, prefer = "return=minimal")
        client.realtime.notifyLocalChange("calls")
    }
}
