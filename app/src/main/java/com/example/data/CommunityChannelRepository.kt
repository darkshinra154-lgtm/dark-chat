package com.example.data

import com.example.core.ServerApiClient
import com.example.core.ServerEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import org.json.JSONObject

class CommunityChannelRepository(private val api: ServerApiClient) {

    fun observeCommunities(): Flow<List<Community>> = flow {
        val triggers = api.events
            .filter { it.topic == "communities" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) emit(emptyList())
            else {
                val resp = api.getJson("/api/communities")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toCommunity() }.orEmpty())
            }
        }
    }

    fun observeChannels(): Flow<List<Channel>> = flow {
        val triggers = api.events
            .filter { it.topic == "channels" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) emit(emptyList())
            else {
                val resp = api.getJson("/api/channels")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toChannel() }.orEmpty())
            }
        }
    }

    fun observeChannelPosts(channelId: String): Flow<List<ChannelPost>> = flow {
        if (channelId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val encId = ServerApiClient.encodeSegment(channelId)
        val triggers = api.events
            .filter {
                it.topic == "refresh_all" ||
                    (it.topic == "channelPosts" && (it.channelId.isBlank() || it.channelId == channelId))
            }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) emit(emptyList())
            else {
                val resp = api.getJson("/api/channels/$encId/posts")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toChannelPost() }.orEmpty())
            }
        }
    }

    fun observeStatuses(): Flow<List<StatusUpdate>> = flow {
        val triggers = api.events
            .filter { it.topic == "statuses" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) emit(emptyList())
            else {
                val resp = api.getJson("/api/statuses")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toStatusUpdate() }.orEmpty())
            }
        }
    }

    fun observeCallLogs(): Flow<List<CallLog>> = flow {
        val triggers = api.events
            .filter { it.topic == "calls" || it.topic == "refresh_all" }
            .onStart { emit(ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) emit(emptyList())
            else {
                val resp = api.getJson("/api/calls")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toCallLog() }.orEmpty())
            }
        }
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        announcement: String,
        colorHex: String
    ): Result<String> = runCatching {
        val resp = api.postJson(
            "/api/communities",
            JSONObject()
                .put("name", name.trim())
                .put("description", description.trim())
                .put("announcementText", announcement.trim())
                .put("avatarColorHex", colorHex)
        )
        resp.optJSONObject("item")?.optString("id").orEmpty()
    }

    suspend fun updateCommunityAnnouncement(communityId: String, announcement: String): Result<Unit> = runCatching {
        api.patchJson(
            "/api/communities/${ServerApiClient.encodeSegment(communityId)}/announcement",
            JSONObject().put("announcementText", announcement.trim())
        )
        Unit
    }

    suspend fun createChannel(
        name: String,
        description: String,
        category: String,
        colorHex: String
    ): Result<String> = runCatching {
        val resp = api.postJson(
            "/api/channels",
            JSONObject()
                .put("name", name.trim())
                .put("description", description.trim())
                .put("category", category.trim().ifBlank { "General" })
                .put("avatarColorHex", colorHex)
        )
        resp.optJSONObject("item")?.optString("id").orEmpty()
    }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> = runCatching {
        api.postJson("/api/channels/${ServerApiClient.encodeSegment(channel.id)}/follow")
        Unit
    }

    suspend fun publishChannelPost(channelId: String, authorName: String, body: String): Result<Unit> = runCatching {
        api.postJson(
            "/api/channels/${ServerApiClient.encodeSegment(channelId)}/posts",
            JSONObject()
                .put("authorName", authorName.trim())
                .put("body", body.trim())
        )
        Unit
    }

    suspend fun reactToChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        api.postJson(
            "/api/channels/${ServerApiClient.encodeSegment(channelId)}/posts/${ServerApiClient.encodeSegment(postId)}/react"
        )
        Unit
    }

    suspend fun deleteChannelPost(channelId: String, postId: String): Result<Unit> = runCatching {
        api.deleteJson(
            "/api/channels/${ServerApiClient.encodeSegment(channelId)}/posts/${ServerApiClient.encodeSegment(postId)}"
        )
        Unit
    }

    suspend fun postStatus(authorName: String, caption: String, bgColorHex: String, privacy: String): Result<Unit> = runCatching {
        api.postJson(
            "/api/statuses",
            JSONObject()
                .put("authorName", authorName.trim())
                .put("caption", caption.trim())
                .put("bgColorHex", bgColorHex)
                .put("privacy", privacy)
        )
        Unit
    }

    suspend fun markStatusViewedAndReact(status: StatusUpdate, addReaction: Boolean): Result<Unit> = runCatching {
        api.postJson(
            "/api/statuses/${ServerApiClient.encodeSegment(status.id)}/view",
            JSONObject().put("addReaction", addReaction)
        )
        Unit
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> = runCatching {
        api.deleteJson("/api/statuses/${ServerApiClient.encodeSegment(statusId)}")
        Unit
    }

    suspend fun logCallAttempt(peerName: String, callType: String): Result<Unit> = runCatching {
        api.postJson(
            "/api/calls",
            JSONObject()
                .put("peerName", peerName.trim())
                .put("callType", callType)
        )
        Unit
    }

    suspend fun deleteCallLog(callId: String): Result<Unit> = runCatching {
        api.deleteJson("/api/calls/${ServerApiClient.encodeSegment(callId)}")
        Unit
    }
}
