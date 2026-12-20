package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.AdminLog
import com.example.data.AppTimestamp
import com.example.data.BlockedUser
import com.example.data.CallLog
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.ChatMessage
import com.example.data.Community
import com.example.data.Conversation
import com.example.data.LinkedDevice
import com.example.data.ModerationReport
import com.example.data.PublicProfile
import com.example.data.StatusUpdate
import com.example.data.UserProfile
import org.json.JSONArray
import org.json.JSONObject

object JsonCodec {
    fun encodeList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "")
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun decodeMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optString(key, "")
            }
            result
        }.getOrDefault(emptyMap())
    }
}

@Entity(tableName = "local_accounts")
data class LocalAccountEntity(
    @PrimaryKey val userId: String,
    val email: String,
    val displayName: String,
    val username: String,
    val bio: String = "Available on Dark Chat",
    val photoUrl: String = "",
    val avatarColorHex: String = "#00A884",
    val accountStatus: String = "active",
    val isAdmin: Boolean = false,
    val passwordSalt: String,
    val passwordHash: String,
    val privacyLastSeen: String = "everyone",
    val privacyPhoto: String = "everyone",
    val privacyAbout: String = "everyone",
    val privacyReadReceipts: Boolean = true,
    val privacyGroups: String = "everyone",
    val silenceUnknownCalls: Boolean = false,
    val discoverable: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toUserProfile(): UserProfile = UserProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        username = username,
        bio = bio,
        email = email,
        photoUrl = photoUrl,
        avatarColorHex = avatarColorHex,
        accountStatus = accountStatus,
        privacyLastSeen = privacyLastSeen,
        privacyPhoto = privacyPhoto,
        privacyAbout = privacyAbout,
        privacyReadReceipts = privacyReadReceipts,
        privacyGroups = privacyGroups,
        silenceUnknownCalls = silenceUnknownCalls,
        discoverable = discoverable,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )

    fun toPublicProfile(): PublicProfile = PublicProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        username = username,
        bio = bio,
        avatarColorHex = avatarColorHex,
        onlineState = "online",
        discoverable = discoverable,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "blocked_users")
data class BlockedUserEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val blockedUid: String,
    val displayName: String,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): BlockedUser = BlockedUser(
        id = id,
        blockedUid = blockedUid,
        displayName = displayName,
        createdAt = AppTimestamp.fromMillis(createdAtMillis)
    )
}

@Entity(tableName = "linked_devices")
data class LinkedDeviceEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val deviceName: String,
    val platform: String = "Android",
    val appVersion: String = "2.5",
    val activeSession: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastActiveAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): LinkedDevice = LinkedDevice(
        id = id,
        deviceName = deviceName,
        platform = platform,
        appVersion = appVersion,
        activeSession = activeSession,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        lastActiveAt = AppTimestamp.fromMillis(lastActiveAtMillis)
    )
}

@Entity(tableName = "invite_codes")
data class InviteCodeEntity(
    @PrimaryKey val code: String,
    val targetType: String,
    val targetId: String,
    val creatorUid: String,
    val activeFlag: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val conversationType: String = "direct",
    val title: String = "",
    val description: String = "",
    val memberUidsJson: String = "[]",
    val adminUidsJson: String = "[]",
    val creatorUid: String = "",
    val inviteCode: String = "",
    val communityId: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderUid: String = "",
    val lastMessageKind: String = "text",
    val pinnedFlag: Boolean = false,
    val mutedFlag: Boolean = false,
    val archivedFlag: Boolean = false,
    val favoriteFlag: Boolean = false,
    val unreadCount: Long = 0L,
    val onlyAdminsPost: Boolean = false,
    val disappearingHours: Long = 0L,
    val avatarColorHex: String = "#00A884",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun memberUids(): List<String> = JsonCodec.decodeList(memberUidsJson)

    fun toModel(): Conversation = Conversation(
        id = id,
        conversationType = conversationType,
        title = title,
        description = description,
        memberUids = memberUids(),
        adminUids = JsonCodec.decodeList(adminUidsJson),
        creatorUid = creatorUid,
        inviteCode = inviteCode,
        communityId = communityId,
        lastMessageText = lastMessageText,
        lastMessageSenderUid = lastMessageSenderUid,
        lastMessageKind = lastMessageKind,
        pinnedFlag = pinnedFlag,
        mutedFlag = mutedFlag,
        archivedFlag = archivedFlag,
        favoriteFlag = favoriteFlag,
        unreadCount = unreadCount,
        onlyAdminsPost = onlyAdminsPost,
        disappearingHours = disappearingHours,
        avatarColorHex = avatarColorHex,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderUid: String,
    val senderName: String,
    val memberUidsJson: String = "[]",
    val body: String = "",
    val kind: String = "text",
    val mediaUri: String = "",
    val replyToMessageId: String = "",
    val replyToPreview: String = "",
    val deliveryState: String = "delivered",
    val editedFlag: Boolean = false,
    val deletedForAll: Boolean = false,
    val pinnedFlag: Boolean = false,
    val reactionsJson: String = "{}",
    val pollQuestion: String = "",
    val pollOptionsJson: String = "[]",
    val pollVoterMapJson: String = "{}",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): ChatMessage = ChatMessage(
        id = id,
        conversationId = conversationId,
        senderUid = senderUid,
        senderName = senderName,
        memberUids = JsonCodec.decodeList(memberUidsJson),
        body = body,
        kind = kind,
        mediaUri = mediaUri,
        replyToMessageId = replyToMessageId,
        replyToPreview = replyToPreview,
        deliveryState = deliveryState,
        editedFlag = editedFlag,
        deletedForAll = deletedForAll,
        pinnedFlag = pinnedFlag,
        reactions = JsonCodec.decodeMap(reactionsJson),
        pollQuestion = pollQuestion,
        pollOptions = JsonCodec.decodeList(pollOptionsJson),
        pollVoterMap = JsonCodec.decodeMap(pollVoterMapJson),
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "communities")
data class CommunityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val creatorUid: String = "",
    val adminUidsJson: String = "[]",
    val memberUidsJson: String = "[]",
    val subGroupIdsJson: String = "[]",
    val inviteCode: String = "",
    val avatarColorHex: String = "#2B7DE9",
    val announcementText: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun memberUids(): List<String> = JsonCodec.decodeList(memberUidsJson)

    fun toModel(): Community = Community(
        id = id,
        name = name,
        description = description,
        creatorUid = creatorUid,
        adminUids = JsonCodec.decodeList(adminUidsJson),
        memberUids = memberUids(),
        subGroupIds = JsonCodec.decodeList(subGroupIdsJson),
        inviteCode = inviteCode,
        avatarColorHex = avatarColorHex,
        announcementText = announcementText,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val creatorUid: String = "",
    val adminUidsJson: String = "[]",
    val followerUidsJson: String = "[]",
    val followerCount: Long = 0L,
    val publicFlag: Boolean = true,
    val verifiedFlag: Boolean = false,
    val category: String = "General",
    val avatarColorHex: String = "#8B5CF6",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): Channel = Channel(
        id = id,
        name = name,
        description = description,
        creatorUid = creatorUid,
        adminUids = JsonCodec.decodeList(adminUidsJson),
        followerUids = JsonCodec.decodeList(followerUidsJson),
        followerCount = followerCount,
        publicFlag = publicFlag,
        verifiedFlag = verifiedFlag,
        category = category,
        avatarColorHex = avatarColorHex,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "channel_posts")
data class ChannelPostEntity(
    @PrimaryKey val id: String,
    val channelId: String,
    val authorUid: String,
    val authorName: String,
    val body: String,
    val kind: String = "text",
    val mediaUri: String = "",
    val pinnedFlag: Boolean = false,
    val reactionCount: Long = 0L,
    val publicFlag: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): ChannelPost = ChannelPost(
        id = id,
        channelId = channelId,
        authorUid = authorUid,
        authorName = authorName,
        body = body,
        kind = kind,
        mediaUri = mediaUri,
        pinnedFlag = pinnedFlag,
        reactionCount = reactionCount,
        publicFlag = publicFlag,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "statuses")
data class StatusEntity(
    @PrimaryKey val id: String,
    val authorUid: String,
    val authorName: String,
    val caption: String,
    val bgColorHex: String = "#0B3F36",
    val privacy: String = "everyone",
    val viewerUidsJson: String = "[]",
    val reactionCount: Long = 0L,
    val activeFlag: Boolean = true,
    val expiresAtMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): StatusUpdate = StatusUpdate(
        id = id,
        authorUid = authorUid,
        authorName = authorName,
        caption = caption,
        bgColorHex = bgColorHex,
        privacy = privacy,
        viewerUids = JsonCodec.decodeList(viewerUidsJson),
        reactionCount = reactionCount,
        activeFlag = activeFlag,
        expiresAtMillis = expiresAtMillis,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "calls")
data class CallEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val peerName: String,
    val peerUid: String = "",
    val callType: String = "voice",
    val direction: String = "outgoing",
    val durationSeconds: Long = 0L,
    val statusLabel: String = "Logged locally",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): CallLog = CallLog(
        id = id,
        userId = userId,
        peerName = peerName,
        peerUid = peerUid,
        callType = callType,
        direction = direction,
        durationSeconds = durationSeconds,
        statusLabel = statusLabel,
        createdAt = AppTimestamp.fromMillis(createdAtMillis)
    )
}

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val reporterUid: String,
    val reporterName: String,
    val targetType: String = "user",
    val targetId: String,
    val targetLabel: String,
    val reason: String = "spam",
    val details: String = "",
    val attachedSnippet: String = "",
    val reviewStatus: String = "open",
    val decisionNote: String = "",
    val reviewerUid: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): ModerationReport = ModerationReport(
        id = id,
        reporterUid = reporterUid,
        reporterName = reporterName,
        targetType = targetType,
        targetId = targetId,
        targetLabel = targetLabel,
        reason = reason,
        details = details,
        attachedSnippet = attachedSnippet,
        reviewStatus = reviewStatus,
        decisionNote = decisionNote,
        reviewerUid = reviewerUid,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "admin_logs")
data class AdminLogEntity(
    @PrimaryKey val id: String,
    val actorUid: String,
    val actorEmail: String,
    val action: String,
    val targetType: String,
    val targetId: String,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toModel(): AdminLog = AdminLog(
        id = id,
        actorUid = actorUid,
        actorEmail = actorEmail,
        action = action,
        targetType = targetType,
        targetId = targetId,
        note = note,
        createdAt = AppTimestamp.fromMillis(createdAtMillis)
    )
}
