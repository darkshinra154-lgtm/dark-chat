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
    val inviteLink: String = "",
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
    val onlyAdminsAddMembers: Boolean = false,
    val requireApproval: Boolean = false,
    val allowAllMentionAdminsOnly: Boolean = false,
    val disappearingHours: Long = 0L,
    val avatarColorHex: String = "#00A884",
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class ChatMessage(
    val id: String = "",
    val clientMessageId: String = "",
    val conversationId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val body: String = "",
    val kind: String = "text",
    val mediaUri: String = "",
    val mediaId: String = "",
    val mediaMime: String = "",
    val mediaName: String = "",
    val mediaSize: Long = 0L,
    val voiceDurationMs: Long = 0L,
    val viewOnce: Boolean = false,
    val viewOnceOpenedBy: Map<String, Long> = emptyMap(),
    val forwarded: Boolean = false,
    val replyToMessageId: String = "",
    val replyToPreview: String = "",
    val deliveryState: String = "sent",
    val readBy: Map<String, Long> = emptyMap(),
    val starredBy: List<String> = emptyList(),
    val keptBy: List<String> = emptyList(),
    val editedFlag: Boolean = false,
    val deletedForAll: Boolean = false,
    val pinnedFlag: Boolean = false,
    val expiresAtMillis: Long = 0L,
    val reactions: Map<String, String> = emptyMap(),
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val pollAllowMultiple: Boolean = false,
    val pollAnonymous: Boolean = false,
    val pollExpiresAt: Long = 0L,
    val pollVoterMap: Map<String, String> = emptyMap(),
    val pollOptionCounts: Map<String, Int> = emptyMap(),
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

@Keep
data class GroupMemberInfo(
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarColorHex: String = "#00A884",
    val isAdmin: Boolean = false,
    val isCreator: Boolean = false,
    val memberTag: String = "",
    val onlineState: String = "offline"
)

@Keep
data class JoinRequest(
    val id: String = "",
    val conversationId: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val status: String = "pending",
    val createdAt: AppTimestamp? = null
)

@Keep
data class ChatEvent(
    val id: String = "",
    val conversationId: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val callLink: String = "",
    val allowGuests: Boolean = false,
    val startsAt: Long = 0L,
    val endsAt: Long = 0L,
    val rsvps: Map<String, String> = emptyMap(),
    val createdAt: AppTimestamp? = null
)

@Keep
data class UploadedMedia(
    val id: String = "",
    val mimeType: String = "",
    val kind: String = "",
    val originalName: String = "",
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val viewOnce: Boolean = false
)

@Keep
data class CallSignal(
    val id: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val calleeUid: String = "",
    val peerName: String = "",
    val callType: String = "voice",
    val roomName: String = "",
    val status: String = "ringing",
    val createdAt: Long = 0L
)

@Keep
data class VoiceChatState(
    val id: String = "",
    val conversationId: String = "",
    val hostUid: String = "",
    val roomName: String = "",
    val participantUids: List<String> = emptyList(),
    val active: Boolean = false,
    val startedAt: Long = 0L
)

@Keep
data class LinkChallenge(
    val id: String = "",
    val code: String = "",
    val challengeToken: String = "",
    val qrPayload: String = "",
    val expiresAt: Long = 0L
)

@Keep
data class ChannelStats(
    val channelId: String = "",
    val followerCount: Long = 0L,
    val postCount: Long = 0L,
    val pinnedPostCount: Long = 0L,
    val totalReactions: Long = 0L
)

@Keep
data class TypingEntry(
    val userId: String = "",
    val name: String = "",
    val state: String = "typing"
)

@Keep
data class GlobalSearchResult(
    val conversations: List<Conversation> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val channels: List<Channel> = emptyList(),
    val events: List<ChatEvent> = emptyList()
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
    val inviteLink: String = "",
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
    val mediaId: String = "",
    val groupId: String = "",
    val bgColorHex: String = "#0B3F36",
    val privacy: String = "contacts",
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
