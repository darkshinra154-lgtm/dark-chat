package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarColorHex: String = "#00A884",
    val onlineState: String = "online",
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LinkedDevice(
    @DocumentId val id: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val appVersion: String = "1.0",
    val activeSession: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Community(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val creatorUid: String = "",
    val adminUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val subGroupIds: List<String> = emptyList(),
    val inviteCode: String = "",
    val avatarColorHex: String = "#2B7DE9",
    val announcementText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Channel(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChannelPost(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val body: String = "",
    val kind: String = "text",
    val mediaUri: String = "",
    val pinnedFlag: Boolean = false,
    val reactionCount: Long = 0L,
    val publicFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val caption: String = "",
    val bgColorHex: String = "#0B3F36",
    val privacy: String = "everyone",
    val viewerUids: List<String> = emptyList(),
    val reactionCount: Long = 0L,
    val activeFlag: Boolean = true,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerName: String = "",
    val peerUid: String = "",
    val callType: String = "voice",
    val direction: String = "outgoing",
    val durationSeconds: Long = 0L,
    val statusLabel: String = "Ready",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
