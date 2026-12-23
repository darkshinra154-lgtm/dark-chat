package com.example.data

import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.toTimestampOrNull(key: String): AppTimestamp? {
    val ms = optLong(key, 0L)
    return if (ms > 0L) AppTimestamp.fromMillis(ms) else null
}

private fun JSONObject.stringList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return buildList {
        for (i in 0 until arr.length()) {
            val v = arr.optString(i)
            if (v.isNotBlank()) add(v)
        }
    }
}

private fun JSONObject.stringMap(key: String): Map<String, String> {
    val obj = optJSONObject(key) ?: return emptyMap()
    val out = linkedMapOf<String, String>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        out[k] = obj.optString(k)
    }
    return out
}

private fun JSONObject.longMap(key: String): Map<String, Long> {
    val obj = optJSONObject(key) ?: return emptyMap()
    val out = linkedMapOf<String, Long>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        out[k] = obj.optLong(k, 0L)
    }
    return out
}

private fun JSONObject.intMap(key: String): Map<String, Int> {
    val obj = optJSONObject(key) ?: return emptyMap()
    val out = linkedMapOf<String, Int>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        out[k] = obj.optInt(k, 0)
    }
    return out
}

fun JSONArray.mapObjects(): List<JSONObject> = buildList {
    for (i in 0 until length()) {
        optJSONObject(i)?.let { add(it) }
    }
}

fun JSONObject.toUserProfile(): UserProfile = UserProfile(
    id = optString("id", optString("userId")),
    userId = optString("userId", optString("id")),
    displayName = optString("displayName"),
    username = optString("username"),
    bio = optString("bio"),
    email = optString("email"),
    photoUrl = optString("photoUrl"),
    avatarColorHex = optString("avatarColorHex", "#00A884"),
    accountStatus = optString("accountStatus", "active"),
    privacyLastSeen = optString("privacyLastSeen", "everyone"),
    privacyPhoto = optString("privacyPhoto", "everyone"),
    privacyAbout = optString("privacyAbout", "everyone"),
    privacyReadReceipts = optBoolean("privacyReadReceipts", true),
    privacyGroups = optString("privacyGroups", "everyone"),
    silenceUnknownCalls = optBoolean("silenceUnknownCalls", false),
    discoverable = optBoolean("discoverable", true),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toPublicProfile(): PublicProfile = PublicProfile(
    id = optString("id", optString("userId")),
    userId = optString("userId", optString("id")),
    displayName = optString("displayName"),
    username = optString("username"),
    bio = optString("bio"),
    avatarColorHex = optString("avatarColorHex", "#00A884"),
    onlineState = optString("onlineState", "online"),
    discoverable = optBoolean("discoverable", true),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toBlockedUser(): BlockedUser = BlockedUser(
    id = optString("id"),
    blockedUid = optString("blockedUid"),
    displayName = optString("displayName"),
    createdAt = toTimestampOrNull("createdAt")
)

fun JSONObject.toLinkedDevice(): LinkedDevice = LinkedDevice(
    id = optString("id"),
    deviceName = optString("deviceName"),
    platform = optString("platform", "Android"),
    appVersion = optString("appVersion", "2.0"),
    activeSession = optBoolean("activeSession", true),
    createdAt = toTimestampOrNull("createdAt"),
    lastActiveAt = toTimestampOrNull("lastActiveAt")
)

fun JSONObject.toConversation(): Conversation = Conversation(
    id = optString("id"),
    conversationType = optString("conversationType", "direct"),
    title = optString("title"),
    description = optString("description"),
    memberUids = stringList("memberUids"),
    adminUids = stringList("adminUids"),
    creatorUid = optString("creatorUid"),
    inviteCode = optString("inviteCode"),
    inviteLink = optString("inviteLink"),
    communityId = optString("communityId"),
    lastMessageText = optString("lastMessageText"),
    lastMessageSenderUid = optString("lastMessageSenderUid"),
    lastMessageKind = optString("lastMessageKind", "text"),
    pinnedFlag = optBoolean("pinnedFlag", false),
    mutedFlag = optBoolean("mutedFlag", false),
    archivedFlag = optBoolean("archivedFlag", false),
    favoriteFlag = optBoolean("favoriteFlag", false),
    unreadCount = optLong("unreadCount", 0L),
    onlyAdminsPost = optBoolean("onlyAdminsPost", false),
    onlyAdminsAddMembers = optBoolean("onlyAdminsAddMembers", false),
    requireApproval = optBoolean("requireApproval", false),
    allowAllMentionAdminsOnly = optBoolean("allowAllMentionAdminsOnly", false),
    disappearingHours = optLong("disappearingHours", 0L),
    avatarColorHex = optString("avatarColorHex", "#00A884"),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toChatMessage(): ChatMessage = ChatMessage(
    id = optString("id"),
    clientMessageId = optString("clientMessageId"),
    conversationId = optString("conversationId"),
    senderUid = optString("senderUid"),
    senderName = optString("senderName"),
    memberUids = stringList("memberUids"),
    body = optString("body"),
    kind = optString("kind", "text"),
    mediaUri = optString("mediaUri"),
    mediaId = optString("mediaId"),
    mediaMime = optString("mediaMime"),
    mediaName = optString("mediaName"),
    mediaSize = optLong("mediaSize", 0L),
    voiceDurationMs = optLong("voiceDurationMs", 0L),
    viewOnce = optBoolean("viewOnce", false),
    viewOnceOpenedBy = longMap("viewOnceOpenedBy"),
    forwarded = optBoolean("forwarded", false),
    replyToMessageId = optString("replyToMessageId"),
    replyToPreview = optString("replyToPreview"),
    deliveryState = optString("deliveryState", "sent"),
    readBy = longMap("readBy"),
    starredBy = stringList("starredBy"),
    keptBy = stringList("keptBy"),
    editedFlag = optBoolean("editedFlag", false),
    deletedForAll = optBoolean("deletedForAll", false),
    pinnedFlag = optBoolean("pinnedFlag", false),
    expiresAtMillis = optLong("expiresAtMillis", 0L),
    reactions = stringMap("reactions"),
    pollQuestion = optString("pollQuestion"),
    pollOptions = stringList("pollOptions"),
    pollAllowMultiple = optBoolean("pollAllowMultiple", false),
    pollAnonymous = optBoolean("pollAnonymous", false),
    pollExpiresAt = optLong("pollExpiresAt", 0L),
    pollVoterMap = stringMap("pollVoterMap"),
    pollOptionCounts = intMap("pollOptionCounts"),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toGroupMemberInfo(): GroupMemberInfo = GroupMemberInfo(
    userId = optString("userId"),
    displayName = optString("displayName"),
    username = optString("username"),
    avatarColorHex = optString("avatarColorHex", "#00A884"),
    isAdmin = optBoolean("isAdmin", false),
    isCreator = optBoolean("isCreator", false),
    memberTag = optString("memberTag"),
    onlineState = optString("onlineState", "offline")
)

fun JSONObject.toJoinRequest(): JoinRequest = JoinRequest(
    id = optString("id"),
    conversationId = optString("conversationId"),
    requesterUid = optString("requesterUid"),
    requesterName = optString("requesterName"),
    status = optString("status", "pending"),
    createdAt = toTimestampOrNull("createdAt")
)

fun JSONObject.toChatEvent(): ChatEvent = ChatEvent(
    id = optString("id"),
    conversationId = optString("conversationId"),
    creatorUid = optString("creatorUid"),
    creatorName = optString("creatorName"),
    title = optString("title"),
    description = optString("description"),
    location = optString("location"),
    callLink = optString("callLink"),
    allowGuests = optBoolean("allowGuests", false),
    startsAt = optLong("startsAt", 0L),
    endsAt = optLong("endsAt", 0L),
    rsvps = stringMap("rsvps"),
    createdAt = toTimestampOrNull("createdAt")
)

fun JSONObject.toUploadedMedia(): UploadedMedia = UploadedMedia(
    id = optString("id"),
    mimeType = optString("mimeType"),
    kind = optString("kind"),
    originalName = optString("originalName"),
    sizeBytes = optLong("sizeBytes", 0L),
    durationMs = optLong("durationMs", 0L),
    viewOnce = optBoolean("viewOnce", false)
)

fun JSONObject.toCallSignal(): CallSignal = CallSignal(
    id = optString("id"),
    callerUid = optString("callerUid"),
    callerName = optString("callerName"),
    calleeUid = optString("calleeUid"),
    peerName = optString("peerName"),
    callType = optString("callType", "voice"),
    roomName = optString("roomName"),
    status = optString("status", "ringing"),
    createdAt = optLong("createdAt", 0L)
)

fun JSONObject.toVoiceChatState(): VoiceChatState = VoiceChatState(
    id = optString("id"),
    conversationId = optString("conversationId"),
    hostUid = optString("hostUid"),
    roomName = optString("roomName"),
    participantUids = stringList("participantUids"),
    active = optBoolean("active", false),
    startedAt = optLong("startedAt", 0L)
)

fun JSONObject.toLinkChallenge(): LinkChallenge = LinkChallenge(
    id = optString("id"),
    code = optString("code"),
    challengeToken = optString("challengeToken"),
    qrPayload = optString("qrPayload"),
    expiresAt = optLong("expiresAt", 0L)
)

fun JSONObject.toChannelStats(): ChannelStats = ChannelStats(
    channelId = optString("channelId"),
    followerCount = optLong("followerCount", 0L),
    postCount = optLong("postCount", 0L),
    pinnedPostCount = optLong("pinnedPostCount", 0L),
    totalReactions = optLong("totalReactions", 0L)
)

fun JSONObject.toTypingEntry(): TypingEntry = TypingEntry(
    userId = optString("userId"),
    name = optString("name"),
    state = optString("state", "typing")
)

fun JSONObject.toCommunity(): Community = Community(
    id = optString("id"),
    name = optString("name"),
    description = optString("description"),
    creatorUid = optString("creatorUid"),
    adminUids = stringList("adminUids"),
    memberUids = stringList("memberUids"),
    subGroupIds = stringList("subGroupIds"),
    inviteCode = optString("inviteCode"),
    inviteLink = optString("inviteLink"),
    avatarColorHex = optString("avatarColorHex", "#2B7DE9"),
    announcementText = optString("announcementText"),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toChannel(): Channel = Channel(
    id = optString("id"),
    name = optString("name"),
    description = optString("description"),
    creatorUid = optString("creatorUid"),
    adminUids = stringList("adminUids"),
    followerUids = stringList("followerUids"),
    followerCount = optLong("followerCount", 0L),
    publicFlag = optBoolean("publicFlag", true),
    verifiedFlag = optBoolean("verifiedFlag", false),
    category = optString("category", "General"),
    avatarColorHex = optString("avatarColorHex", "#8B5CF6"),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toChannelPost(): ChannelPost = ChannelPost(
    id = optString("id"),
    channelId = optString("channelId"),
    authorUid = optString("authorUid"),
    authorName = optString("authorName"),
    body = optString("body"),
    kind = optString("kind", "text"),
    mediaUri = optString("mediaUri"),
    pinnedFlag = optBoolean("pinnedFlag", false),
    reactionCount = optLong("reactionCount", 0L),
    publicFlag = optBoolean("publicFlag", true),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toStatusUpdate(): StatusUpdate = StatusUpdate(
    id = optString("id"),
    authorUid = optString("authorUid"),
    authorName = optString("authorName"),
    caption = optString("caption"),
    mediaId = optString("mediaId"),
    groupId = optString("groupId"),
    bgColorHex = optString("bgColorHex", "#0B3F36"),
    privacy = optString("privacy", "contacts"),
    viewerUids = stringList("viewerUids"),
    reactionCount = optLong("reactionCount", 0L),
    activeFlag = optBoolean("activeFlag", true),
    expiresAtMillis = optLong("expiresAtMillis", 0L),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toCallLog(): CallLog = CallLog(
    id = optString("id"),
    userId = optString("userId"),
    peerName = optString("peerName"),
    peerUid = optString("peerUid"),
    callType = optString("callType", "voice"),
    direction = optString("direction", "outgoing"),
    durationSeconds = optLong("durationSeconds", 0L),
    statusLabel = optString("statusLabel", "Logged"),
    createdAt = toTimestampOrNull("createdAt")
)

fun JSONObject.toModerationReport(): ModerationReport = ModerationReport(
    id = optString("id"),
    reporterUid = optString("reporterUid"),
    reporterName = optString("reporterName"),
    targetType = optString("targetType", "user"),
    targetId = optString("targetId"),
    targetLabel = optString("targetLabel"),
    reason = optString("reason", "spam"),
    details = optString("details"),
    attachedSnippet = optString("attachedSnippet"),
    reviewStatus = optString("reviewStatus", "open"),
    decisionNote = optString("decisionNote"),
    reviewerUid = optString("reviewerUid"),
    createdAt = toTimestampOrNull("createdAt"),
    updatedAt = toTimestampOrNull("updatedAt")
)

fun JSONObject.toAdminLog(): AdminLog = AdminLog(
    id = optString("id"),
    actorUid = optString("actorUid"),
    actorEmail = optString("actorEmail"),
    action = optString("action"),
    targetType = optString("targetType"),
    targetId = optString("targetId"),
    note = optString("note"),
    createdAt = toTimestampOrNull("createdAt")
)
