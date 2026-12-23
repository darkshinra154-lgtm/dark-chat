package com.example.data

import com.example.core.ServerApiClient
import org.json.JSONObject

class GroupAndMediaRepository(private val api: ServerApiClient) {

    // ---- Media Upload / Download ----
    suspend fun uploadMedia(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        conversationId: String = "",
        viewOnce: Boolean = false,
        durationMs: Long = 0L
    ): Result<UploadedMedia> = runCatching {
        val resp = api.uploadBinaryMedia(bytes, fileName, mimeType, conversationId, viewOnce, durationMs)
        val item = resp.optJSONObject("item") ?: throw IllegalStateException("Invalid upload response")
        item.toUploadedMedia()
    }

    suspend fun downloadMedia(mediaId: String): Result<Pair<ByteArray, String>> = runCatching {
        api.downloadMediaBytes(mediaId)
    }

    // ---- Group Details, Roles, Tags, Invite Rotation, Join Requests ----
    suspend fun fetchGroupDetails(conversationId: String): Result<Triple<Conversation, List<GroupMemberInfo>, Int>> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.getJson("/api/conversations/$enc/details")
        val conv = resp.optJSONObject("conversation")?.toConversation() ?: throw IllegalStateException("Missing conversation")
        val members = resp.optJSONArray("members")?.mapObjects()?.map { it.toGroupMemberInfo() }.orEmpty()
        val pending = resp.optInt("pendingRequestsCount", 0)
        Triple(conv, members, pending)
    }

    suspend fun addGroupMember(conversationId: String, userId: String): Result<Unit> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        api.postJson("/api/conversations/$enc/members", JSONObject().put("userId", userId))
    }.map { }

    suspend fun removeGroupMember(conversationId: String, userId: String): Result<Unit> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        api.deleteJson("/api/conversations/$enc/members/${ServerApiClient.encodeSegment(userId)}")
    }.map { }

    suspend fun setMemberAdmin(conversationId: String, userId: String, isAdmin: Boolean): Result<Unit> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        api.patchJson(
            "/api/conversations/$enc/members/${ServerApiClient.encodeSegment(userId)}/role",
            JSONObject().put("isAdmin", isAdmin)
        )
    }.map { }

    suspend fun setMyMemberTag(conversationId: String, tag: String): Result<String> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.putJson("/api/conversations/$enc/members/me/tag", JSONObject().put("tag", tag.trim()))
        resp.optString("tag")
    }

    suspend fun rotateInviteCode(conversationId: String): Result<String> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.postJson("/api/conversations/$enc/invite/rotate")
        resp.optString("inviteCode")
    }

    suspend fun fetchJoinRequests(conversationId: String): Result<List<JoinRequest>> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.getJson("/api/conversations/$enc/join-requests")
        resp.optJSONArray("items")?.mapObjects()?.map { it.toJoinRequest() }.orEmpty()
    }

    suspend fun decideJoinRequest(conversationId: String, requestId: String, approve: Boolean): Result<Unit> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        api.postJson(
            "/api/conversations/$enc/join-requests/${ServerApiClient.encodeSegment(requestId)}/decide",
            JSONObject().put("approve", approve)
        )
    }.map { }

    // ---- Media Gallery ----
    suspend fun fetchConversationGallery(conversationId: String): Result<Pair<List<ChatMessage>, List<String>>> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.getJson("/api/conversations/$enc/media")
        val media = resp.optJSONArray("media")?.mapObjects()?.map { it.toChatMessage() }.orEmpty()
        val links = resp.optJSONArray("links")?.mapObjects()?.mapNotNull { it.optString("url").ifBlank { null } }.orEmpty()
        media to links
    }

    // ---- Typing Presence ----
    suspend fun sendTypingState(conversationId: String, state: String) {
        runCatching {
            val enc = ServerApiClient.encodeSegment(conversationId)
            api.postJson("/api/conversations/$enc/typing", JSONObject().put("state", state))
        }
    }

    suspend fun fetchTypingEntries(conversationId: String): List<TypingEntry> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.getJson("/api/conversations/$enc/typing")
        resp.optJSONArray("items")?.mapObjects()?.map { it.toTypingEntry() }.orEmpty()
    }.getOrDefault(emptyList())

    // ---- Chat Events ----
    suspend fun fetchEvents(conversationId: String): Result<List<ChatEvent>> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.getJson("/api/conversations/$enc/events")
        resp.optJSONArray("items")?.mapObjects()?.map { it.toChatEvent() }.orEmpty()
    }

    suspend fun createEvent(
        conversationId: String,
        title: String,
        description: String,
        location: String,
        startsAt: Long,
        allowGuests: Boolean
    ): Result<ChatEvent> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.postJson(
            "/api/conversations/$enc/events",
            JSONObject()
                .put("title", title.trim())
                .put("description", description.trim())
                .put("location", location.trim())
                .put("startsAt", startsAt)
                .put("allowGuests", allowGuests)
        )
        resp.optJSONObject("item")?.toChatEvent() ?: throw IllegalStateException("Invalid event response")
    }

    suspend fun rsvpEvent(conversationId: String, eventId: String, status: String): Result<Unit> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        api.postJson(
            "/api/conversations/$enc/events/${ServerApiClient.encodeSegment(eventId)}/rsvp",
            JSONObject().put("status", status)
        )
    }.map { }

    suspend fun deleteEvent(conversationId: String, eventId: String): Result<Unit> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        api.deleteJson("/api/conversations/$enc/events/${ServerApiClient.encodeSegment(eventId)}")
    }.map { }

    // ---- Call Signaling & Group Voice Chats ----
    suspend fun sendCallSignal(
        action: String,
        peerUid: String = "",
        peerName: String = "",
        callType: String = "voice",
        roomName: String = "",
        signalId: String = ""
    ): Result<CallSignal> = runCatching {
        val body = JSONObject().put("action", action)
        if (peerUid.isNotBlank()) body.put("peerUid", peerUid)
        if (peerName.isNotBlank()) body.put("peerName", peerName)
        if (callType.isNotBlank()) body.put("callType", callType)
        if (roomName.isNotBlank()) body.put("roomName", roomName)
        if (signalId.isNotBlank()) body.put("signalId", signalId)
        val resp = api.postJson("/api/calls/signal", body)
        resp.optJSONObject("item")?.toCallSignal() ?: CallSignal()
    }

    suspend fun fetchActiveCallSignals(): List<CallSignal> = runCatching {
        val resp = api.getJson("/api/calls/active")
        resp.optJSONArray("items")?.mapObjects()?.map { it.toCallSignal() }.orEmpty()
    }.getOrDefault(emptyList())

    suspend fun fetchVoiceChat(conversationId: String): VoiceChatState? = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        api.getJson("/api/conversations/$enc/voice-chat").optJSONObject("item")?.toVoiceChatState()
    }.getOrNull()

    suspend fun voiceChatAction(conversationId: String, action: String): Result<VoiceChatState?> = runCatching {
        val enc = ServerApiClient.encodeSegment(conversationId)
        val resp = api.postJson("/api/conversations/$enc/voice-chat/$action")
        resp.optJSONObject("item")?.toVoiceChatState()
    }

    // ---- Linked Devices QR / Pairing Code ----
    suspend fun createLinkChallenge(): Result<LinkChallenge> = runCatching {
        val resp = api.postJson("/api/devices/link/challenge")
        resp.optJSONObject("item")?.toLinkChallenge() ?: throw IllegalStateException("Missing challenge")
    }

    suspend fun approveLinkCode(codeOrPayload: String): Result<String> = runCatching {
        val resp = api.postJson("/api/devices/link/approve", JSONObject().put("code", codeOrPayload.trim()))
        resp.optString("code")
    }

    // ---- Global Search ----
    suspend fun globalSearch(query: String): Result<GlobalSearchResult> = runCatching {
        val resp = api.getJson("/api/search?q=${ServerApiClient.encodeSegment(query.trim())}")
        GlobalSearchResult(
            conversations = resp.optJSONArray("conversations")?.mapObjects()?.map { it.toConversation() }.orEmpty(),
            messages = resp.optJSONArray("messages")?.mapObjects()?.map { it.toChatMessage() }.orEmpty(),
            channels = resp.optJSONArray("channels")?.mapObjects()?.map { it.toChannel() }.orEmpty(),
            events = resp.optJSONArray("events")?.mapObjects()?.map { it.toChatEvent() }.orEmpty()
        )
    }

    // ---- Channel Stats & Pin ----
    suspend fun fetchChannelStats(channelId: String): Result<ChannelStats> = runCatching {
        val resp = api.getJson("/api/channels/${ServerApiClient.encodeSegment(channelId)}/stats")
        resp.toChannelStats()
    }

    suspend fun togglePinChannelPost(channelId: String, postId: String, pinned: Boolean): Result<Unit> = runCatching {
        api.patchJson(
            "/api/channels/${ServerApiClient.encodeSegment(channelId)}/posts/${ServerApiClient.encodeSegment(postId)}/pin",
            JSONObject().put("pinnedFlag", pinned)
        )
    }.map { }

    // ---- Account Export & Delete ----
    suspend fun exportMyDataJson(): Result<String> = runCatching {
        api.getJson("/api/me/export").toString(2)
    }

    suspend fun deleteMyAccount(password: String): Result<String> = runCatching {
        val resp = api.deleteJsonWithBody("/api/me", JSONObject().put("password", password))
        resp.optString("message", "Deleted")
    }
}
