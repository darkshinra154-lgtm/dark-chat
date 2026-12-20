package com.example.data

import com.example.core.SupabaseRestClient.Companion.parseTimestamp
import com.example.core.SupabaseRestClient.Companion.stringList
import com.example.core.SupabaseRestClient.Companion.stringMap
import org.json.JSONArray
import org.json.JSONObject

internal fun JSONObject.toUserProfile(): UserProfile {
    val uid = optString("user_id", optString("id", ""))
    return UserProfile(
        id = uid,
        userId = uid,
        displayName = optString("display_name", ""),
        username = optString("username", ""),
        bio = optString("bio", ""),
        email = optString("email", ""),
        photoUrl = optString("photo_url", ""),
        avatarColorHex = optString("avatar_color_hex", "#00A884"),
        accountStatus = optString("account_status", "active"),
        privacyLastSeen = optString("privacy_last_seen", "everyone"),
        privacyPhoto = optString("privacy_photo", "everyone"),
        privacyAbout = optString("privacy_about", "everyone"),
        privacyReadReceipts = optBoolean("privacy_read_receipts", true),
        privacyGroups = optString("privacy_groups", "everyone"),
        silenceUnknownCalls = optBoolean("silence_unknown_calls", false),
        discoverable = optBoolean("discoverable", true),
        createdAt = parseTimestamp(optString("created_at", "")),
        updatedAt = parseTimestamp(optString("updated_at", ""))
    )
}

internal fun JSONObject.toPublicProfile(): PublicProfile {
    val uid = optString("user_id", optString("id", ""))
    return PublicProfile(
        id = uid,
        userId = uid,
        displayName = optString("display_name", ""),
        username = optString("username", ""),
        bio = optString("bio", ""),
        avatarColorHex = optString("avatar_color_hex", "#00A884"),
        onlineState = optString("online_state", "online"),
        discoverable = optBoolean("discoverable", true),
        createdAt = parseTimestamp(optString("created_at", "")),
        updatedAt = parseTimestamp(optString("updated_at", ""))
    )
}

internal fun JSONObject.toBlockedUser(): BlockedUser = BlockedUser(
    id = optString("id", ""),
    blockedUid = optString("blocked_uid", ""),
    displayName = optString("display_name", ""),
    createdAt = parseTimestamp(optString("created_at", ""))
)

internal fun JSONObject.toLinkedDevice(): LinkedDevice = LinkedDevice(
    id = optString("id", ""),
    deviceName = optString("device_name", ""),
    platform = optString("platform", "Android"),
    appVersion = optString("app_version", "2.0"),
    activeSession = optBoolean("active_session", true),
    createdAt = parseTimestamp(optString("created_at", "")),
    lastActiveAt = parseTimestamp(optString("last_active_at", ""))
)

internal fun JSONObject.toConversation(): Conversation = Conversation(
    id = optString("id", ""),
    conversationType = optString("conversation_type", "direct"),
    title = optString("title", ""),
    description = optString("description", ""),
    memberUids = stringList(this, "member_uids"),
    adminUids = stringList(this, "admin_uids"),
    creatorUid = optString("creator_uid", ""),
    inviteCode = optString("invite_code", ""),
    communityId = optString("community_id", ""),
    lastMessageText = optString("last_message_text", ""),
    lastMessageSenderUid = optString("last_message_sender_uid", ""),
    lastMessageKind = optString("last_message_kind", "text"),
    pinnedFlag = optBoolean("pinned_flag", false),
    mutedFlag = optBoolean("muted_flag", false),
    archivedFlag = optBoolean("archived_flag", false),
    favoriteFlag = optBoolean("favorite_flag", false),
    unreadCount = optLong("unread_count", 0L),
    onlyAdminsPost = optBoolean("only_admins_post", false),
    disappearingHours = optLong("disappearing_hours", 0L),
    avatarColorHex = optString("avatar_color_hex", "#00A884"),
    createdAt = parseTimestamp(optString("created_at", "")),
    updatedAt = parseTimestamp(optString("updated_at", ""))
)

internal fun JSONObject.toChatMessage(): ChatMessage = ChatMessage(
    id = optString("id", ""),
    conversationId = optString("conversation_id", ""),
    senderUid = optString("sender_uid", ""),
    senderName = optString("sender_name", ""),
    memberUids = stringList(this, "member_uids"),
    body = optString("body", ""),
    kind = optString("kind", "text"),
    mediaUri = optString("media_uri", ""),
    replyToMessageId = optString("reply_to_message_id", ""),
    replyToPreview = optString("reply_to_preview", ""),
    deliveryState = optString("delivery_state", "sent"),
    editedFlag = optBoolean("edited_flag", false),
    deletedForAll = optBoolean("deleted_for_all", false),
    pinnedFlag = optBoolean("pinned_flag", false),
    reactions = stringMap(this, "reactions"),
    pollQuestion = optString("poll_question", ""),
    pollOptions = stringList(this, "poll_options"),
    pollVoterMap = stringMap(this, "poll_voter_map"),
    createdAt = parseTimestamp(optString("created_at", "")),
    updatedAt = parseTimestamp(optString("updated_at", ""))
)

internal fun JSONObject.toCommunity(): Community = Community(
    id = optString("id", ""),
    name = optString("name", ""),
    description = optString("description", ""),
    creatorUid = optString("creator_uid", ""),
    adminUids = stringList(this, "admin_uids"),
    memberUids = stringList(this, "member_uids"),
    subGroupIds = stringList(this, "sub_group_ids"),
    inviteCode = optString("invite_code", ""),
    avatarColorHex = optString("avatar_color_hex", "#2B7DE9"),
    announcementText = optString("announcement_text", ""),
    createdAt = parseTimestamp(optString("created_at", "")),
    updatedAt = parseTimestamp(optString("updated_at", ""))
)

internal fun JSONObject.toChannel(): Channel = Channel(
    id = optString("id", ""),
    name = optString("name", ""),
    description = optString("description", ""),
    creatorUid = optString("creator_uid", ""),
    adminUids = stringList(this, "admin_uids"),
    followerUids = stringList(this, "follower_uids"),
    followerCount = optLong("follower_count", 0L),
    publicFlag = optBoolean("public_flag", true),
    verifiedFlag = optBoolean("verified_flag", false),
    category = optString("category", "General"),
    avatarColorHex = optString("avatar_color_hex", "#8B5CF6"),
    createdAt = parseTimestamp(optString("created_at", "")),
    updatedAt = parseTimestamp(optString("updated_at", ""))
)

internal fun JSONObject.toChannelPost(): ChannelPost = ChannelPost(
    id = optString("id", ""),
    channelId = optString("channel_id", ""),
    authorUid = optString("author_uid", ""),
    authorName = optString("author_name", ""),
    body = optString("body", ""),
    kind = optString("kind", "text"),
    mediaUri = optString("media_uri", ""),
    pinnedFlag = optBoolean("pinned_flag", false),
    reactionCount = optLong("reaction_count", 0L),
    publicFlag = optBoolean("public_flag", true),
    createdAt = parseTimestamp(optString("created_at", "")),
    updatedAt = parseTimestamp(optString("updated_at", ""))
)

internal fun JSONObject.toStatusUpdate(): StatusUpdate = StatusUpdate(
    id = optString("id", ""),
    authorUid = optString("author_uid", ""),
    authorName = optString("author_name", ""),
    caption = optString("caption", ""),
    bgColorHex = optString("bg_color_hex", "#0B3F36"),
    privacy = optString("privacy", "everyone"),
    viewerUids = stringList(this, "viewer_uids"),
    reactionCount = optLong("reaction_count", 0L),
    activeFlag = optBoolean("active_flag", true),
    expiresAtMillis = optLong("expires_at_millis", 0L),
    createdAt = parseTimestamp(optString("created_at", "")),
    updatedAt = parseTimestamp(optString("updated_at", ""))
)

internal fun JSONObject.toCallLog(): CallLog = CallLog(
    id = optString("id", ""),
    userId = optString("user_id", ""),
    peerName = optString("peer_name", ""),
    peerUid = optString("peer_uid", ""),
    callType = optString("call_type", "voice"),
    direction = optString("direction", "outgoing"),
    durationSeconds = optLong("duration_seconds", 0L),
    statusLabel = optString("status_label", "Ready"),
    createdAt = parseTimestamp(optString("created_at", ""))
)

internal fun JSONObject.toModerationReport(): ModerationReport = ModerationReport(
    id = optString("id", ""),
    reporterUid = optString("reporter_uid", ""),
    reporterName = optString("reporter_name", ""),
    targetType = optString("target_type", "user"),
    targetId = optString("target_id", ""),
    targetLabel = optString("target_label", ""),
    reason = optString("reason", "spam"),
    details = optString("details", ""),
    attachedSnippet = optString("attached_snippet", ""),
    reviewStatus = optString("review_status", "open"),
    decisionNote = optString("decision_note", ""),
    reviewerUid = optString("reviewer_uid", ""),
    createdAt = parseTimestamp(optString("created_at", "")),
    updatedAt = parseTimestamp(optString("updated_at", ""))
)

internal fun JSONObject.toAdminLog(): AdminLog = AdminLog(
    id = optString("id", ""),
    actorUid = optString("actor_uid", ""),
    actorEmail = optString("actor_email", ""),
    action = optString("action", ""),
    targetType = optString("target_type", ""),
    targetId = optString("target_id", ""),
    note = optString("note", ""),
    createdAt = parseTimestamp(optString("created_at", ""))
)

internal fun <T> JSONArray.mapObjects(mapper: (JSONObject) -> T): List<T> = buildList {
    for (i in 0 until length()) {
        add(mapper(getJSONObject(i)))
    }
}
