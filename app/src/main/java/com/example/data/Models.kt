package com.example.data

import androidx.annotation.Keep
import java.util.Date

@Keep
data class AppTimestamp(
    val seconds: Long = 0L,
    val nanoseconds: Int = 0
) : Comparable<AppTimestamp> {
    fun toDate(): Date = Date(seconds * 1000L + nanoseconds / 1_000_000L)
    fun toMillis(): Long = seconds * 1000L + nanoseconds / 1_000_000L

    override fun compareTo(other: AppTimestamp): Int {
        val sec = seconds.compareTo(other.seconds)
        return if (sec != 0) sec else nanoseconds.compareTo(other.nanoseconds)
    }

    companion object {
        fun fromMillis(millis: Long): AppTimestamp {
            val secs = millis / 1000L
            val nanos = ((millis % 1000L) * 1_000_000L).toInt()
            return AppTimestamp(secs, nanos)
        }

        fun now(): AppTimestamp = fromMillis(System.currentTimeMillis())
    }
}

@Keep
data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val avatarColorHex: String = "#00A884",
    val accountStatus: String = "active",
    val privacyLastSeen: String = "everyone",
    val privacyPhoto: String = "everyone",
    val privacyAbout: String = "everyone",
    val privacyReadReceipts: Boolean = true,
    val privacyGroups: String = "everyone",
    val silenceUnknownCalls: Boolean = false,
    val discoverable: Boolean = true,
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class PublicProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarColorHex: String = "#00A884",
    val onlineState: String = "online",
    val discoverable: Boolean = true,
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class BlockedUser(
    val id: String = "",
    val blockedUid: String = "",
    val displayName: String = "",
    val createdAt: AppTimestamp? = null
)

@Keep
data class LinkedDevice(
    val id: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val appVersion: String = "2.0",
    val activeSession: Boolean = true,
    val createdAt: AppTimestamp? = null,
    val lastActiveAt: AppTimestamp? = null
)

@Keep
data class Conversation(
    val id: String = "",
    val conversationType: String = "direct",
    val title: String = "",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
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
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class ChatMessage(
    val id: String = "",
    val conversationId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val body: String = "",
    val kind: String = "text",
    val mediaUri: String = "",
    val replyToMessageId: String = "",
    val replyToPreview: String = "",
    val deliveryState: String = "sent",
    val editedFlag: Boolean = false,
    val deletedForAll: Boolean = false,
    val pinnedFlag: Boolean = false,
    val reactions: Map<String, String> = emptyMap(),
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val pollVoterMap: Map<String, String> = emptyMap(),
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class Community(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val creatorUid: String = "",
    val adminUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val subGroupIds: List<String> = emptyList(),
    val inviteCode: String = "",
    val avatarColorHex: String = "#2B7DE9",
    val announcementText: String = "",
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class Channel(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val creatorUid: String = "",
    val adminUids: List<String> = emptyList(),
    val followerUids: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val publicFlag: Boolean = true,
    val verifiedFlag: Boolean = false,
    val category: String = "General",
    val avatarColorHex: String = "#8B5CF6",
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class ChannelPost(
    val id: String = "",
    val channelId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val body: String = "",
    val kind: String = "text",
    val mediaUri: String = "",
    val pinnedFlag: Boolean = false,
    val reactionCount: Long = 0L,
    val publicFlag: Boolean = true,
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class StatusUpdate(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val caption: String = "",
    val bgColorHex: String = "#0B3F36",
    val privacy: String = "everyone",
    val viewerUids: List<String> = emptyList(),
    val reactionCount: Long = 0L,
    val activeFlag: Boolean = true,
    val expiresAtMillis: Long = 0L,
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class CallLog(
    val id: String = "",
    val userId: String = "",
    val peerName: String = "",
    val peerUid: String = "",
    val callType: String = "voice",
    val direction: String = "outgoing",
    val durationSeconds: Long = 0L,
    val statusLabel: String = "Ready",
    val createdAt: AppTimestamp? = null
)

@Keep
data class ModerationReport(
    val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val targetType: String = "user",
    val targetId: String = "",
    val targetLabel: String = "",
    val reason: String = "spam",
    val details: String = "",
    val attachedSnippet: String = "",
    val reviewStatus: String = "open",
    val decisionNote: String = "",
    val reviewerUid: String = "",
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class AdminLog(
    val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val note: String = "",
    val createdAt: AppTimestamp? = null
)
