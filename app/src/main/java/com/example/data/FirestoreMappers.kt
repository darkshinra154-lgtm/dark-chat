package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

private val EST = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

internal fun Timestamp?.toAppTimestamp(): AppTimestamp? =
    this?.let { AppTimestamp(seconds = it.seconds, nanoseconds = it.nanoseconds) }

private fun DocumentSnapshot.ts(field: String): AppTimestamp? =
    getTimestamp(field, EST).toAppTimestamp()

private fun DocumentSnapshot.longVal(field: String, default: Long = 0L): Long =
    (get(field) as? Number)?.toLong() ?: default

private fun DocumentSnapshot.strList(field: String): List<String> =
    (get(field) as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

private fun DocumentSnapshot.strMap(field: String): Map<String, String> =
    (get(field) as? Map<*, *>)?.mapNotNull { (k, v) ->
        val key = k as? String ?: return@mapNotNull null
        key to (v?.toString() ?: "")
    }?.toMap() ?: emptyMap()

internal fun DocumentSnapshot.toUserProfile(): UserProfile = UserProfile(
    id = id,
    userId = getString("userId") ?: id,
    displayName = getString("displayName") ?: "",
    username = getString("username") ?: "",
    bio = getString("bio") ?: "",
    email = getString("email") ?: "",
    photoUrl = getString("photoUrl") ?: "",
    avatarColorHex = getString("avatarColorHex") ?: "#00A884",
    accountStatus = getString("accountStatus") ?: "active",
    privacyLastSeen = getString("privacyLastSeen") ?: "everyone",
    privacyPhoto = getString("privacyPhoto") ?: "everyone",
    privacyAbout = getString("privacyAbout") ?: "everyone",
    privacyReadReceipts = getBoolean("privacyReadReceipts") ?: true,
    privacyGroups = getString("privacyGroups") ?: "everyone",
    silenceUnknownCalls = getBoolean("silenceUnknownCalls") ?: false,
    discoverable = getBoolean("discoverable") ?: true,
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toPublicProfile(): PublicProfile = PublicProfile(
    id = id,
    userId = getString("userId") ?: id,
    displayName = getString("displayName") ?: "",
    username = getString("username") ?: "",
    bio = getString("bio") ?: "",
    avatarColorHex = getString("avatarColorHex") ?: "#00A884",
    onlineState = getString("onlineState") ?: "online",
    discoverable = getBoolean("discoverable") ?: true,
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toBlockedUser(): BlockedUser = BlockedUser(
    id = id,
    blockedUid = getString("blockedUid") ?: id,
    displayName = getString("displayName") ?: "",
    createdAt = ts("createdAt")
)

internal fun DocumentSnapshot.toLinkedDevice(): LinkedDevice = LinkedDevice(
    id = id,
    deviceName = getString("deviceName") ?: "",
    platform = getString("platform") ?: "Android",
    appVersion = getString("appVersion") ?: "2.0",
    activeSession = getBoolean("activeSession") ?: true,
    createdAt = ts("createdAt"),
    lastActiveAt = ts("lastActiveAt")
)

internal fun DocumentSnapshot.toConversation(): Conversation = Conversation(
    id = id,
    conversationType = getString("conversationType") ?: "direct",
    title = getString("title") ?: "",
    description = getString("description") ?: "",
    memberUids = strList("memberUids"),
    adminUids = strList("adminUids"),
    creatorUid = getString("creatorUid") ?: "",
    inviteCode = getString("inviteCode") ?: "",
    communityId = getString("communityId") ?: "",
    lastMessageText = getString("lastMessageText") ?: "",
    lastMessageSenderUid = getString("lastMessageSenderUid") ?: "",
    lastMessageKind = getString("lastMessageKind") ?: "text",
    pinnedFlag = getBoolean("pinnedFlag") ?: false,
    mutedFlag = getBoolean("mutedFlag") ?: false,
    archivedFlag = getBoolean("archivedFlag") ?: false,
    favoriteFlag = getBoolean("favoriteFlag") ?: false,
    unreadCount = longVal("unreadCount"),
    onlyAdminsPost = getBoolean("onlyAdminsPost") ?: false,
    disappearingHours = longVal("disappearingHours"),
    avatarColorHex = getString("avatarColorHex") ?: "#00A884",
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toChatMessage(): ChatMessage = ChatMessage(
    id = id,
    conversationId = getString("conversationId") ?: "",
    senderUid = getString("senderUid") ?: "",
    senderName = getString("senderName") ?: "",
    memberUids = strList("memberUids"),
    body = getString("body") ?: "",
    kind = getString("kind") ?: "text",
    mediaUri = getString("mediaUri") ?: "",
    replyToMessageId = getString("replyToMessageId") ?: "",
    replyToPreview = getString("replyToPreview") ?: "",
    deliveryState = getString("deliveryState") ?: "sent",
    editedFlag = getBoolean("editedFlag") ?: false,
    deletedForAll = getBoolean("deletedForAll") ?: false,
    pinnedFlag = getBoolean("pinnedFlag") ?: false,
    reactions = strMap("reactions"),
    pollQuestion = getString("pollQuestion") ?: "",
    pollOptions = strList("pollOptions"),
    pollVoterMap = strMap("pollVoterMap"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toCommunity(): Community = Community(
    id = id,
    name = getString("name") ?: "",
    description = getString("description") ?: "",
    creatorUid = getString("creatorUid") ?: "",
    adminUids = strList("adminUids"),
    memberUids = strList("memberUids"),
    subGroupIds = strList("subGroupIds"),
    inviteCode = getString("inviteCode") ?: "",
    avatarColorHex = getString("avatarColorHex") ?: "#2B7DE9",
    announcementText = getString("announcementText") ?: "",
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toChannel(): Channel = Channel(
    id = id,
    name = getString("name") ?: "",
    description = getString("description") ?: "",
    creatorUid = getString("creatorUid") ?: "",
    adminUids = strList("adminUids"),
    followerUids = strList("followerUids"),
    followerCount = longVal("followerCount"),
    publicFlag = getBoolean("publicFlag") ?: true,
    verifiedFlag = getBoolean("verifiedFlag") ?: false,
    category = getString("category") ?: "General",
    avatarColorHex = getString("avatarColorHex") ?: "#8B5CF6",
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toChannelPost(): ChannelPost = ChannelPost(
    id = id,
    channelId = getString("channelId") ?: "",
    authorUid = getString("authorUid") ?: "",
    authorName = getString("authorName") ?: "",
    body = getString("body") ?: "",
    kind = getString("kind") ?: "text",
    mediaUri = getString("mediaUri") ?: "",
    pinnedFlag = getBoolean("pinnedFlag") ?: false,
    reactionCount = longVal("reactionCount"),
    publicFlag = getBoolean("publicFlag") ?: true,
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toStatusUpdate(): StatusUpdate = StatusUpdate(
    id = id,
    authorUid = getString("authorUid") ?: "",
    authorName = getString("authorName") ?: "",
    caption = getString("caption") ?: "",
    bgColorHex = getString("bgColorHex") ?: "#0B3F36",
    privacy = getString("privacy") ?: "everyone",
    viewerUids = strList("viewerUids"),
    reactionCount = longVal("reactionCount"),
    activeFlag = getBoolean("activeFlag") ?: true,
    expiresAtMillis = longVal("expiresAtMillis"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toCallLog(): CallLog = CallLog(
    id = id,
    userId = getString("userId") ?: "",
    peerName = getString("peerName") ?: "",
    peerUid = getString("peerUid") ?: "",
    callType = getString("callType") ?: "voice",
    direction = getString("direction") ?: "outgoing",
    durationSeconds = longVal("durationSeconds"),
    statusLabel = getString("statusLabel") ?: "Ready",
    createdAt = ts("createdAt")
)

internal fun DocumentSnapshot.toModerationReport(): ModerationReport = ModerationReport(
    id = id,
    reporterUid = getString("reporterUid") ?: "",
    reporterName = getString("reporterName") ?: "",
    targetType = getString("targetType") ?: "user",
    targetId = getString("targetId") ?: "",
    targetLabel = getString("targetLabel") ?: "",
    reason = getString("reason") ?: "spam",
    details = getString("details") ?: "",
    attachedSnippet = getString("attachedSnippet") ?: "",
    reviewStatus = getString("reviewStatus") ?: "open",
    decisionNote = getString("decisionNote") ?: "",
    reviewerUid = getString("reviewerUid") ?: "",
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toAdminLog(): AdminLog = AdminLog(
    id = id,
    actorUid = getString("actorUid") ?: "",
    actorEmail = getString("actorEmail") ?: "",
    action = getString("action") ?: "",
    targetType = getString("targetType") ?: "",
    targetId = getString("targetId") ?: "",
    note = getString("note") ?: "",
    createdAt = ts("createdAt")
)
