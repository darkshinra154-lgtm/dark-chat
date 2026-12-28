package com.example.data

import org.json.JSONObject

data class UserProfile(
    val id: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val avatarUrl: String = "",
    val about: String = "",
    val role: String = "user",
    val status: String = "active",
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L,
    val hasGoogleLinked: Boolean = false,
    val twoFactorEnabled: Boolean = false,
    val banReason: String = "",
    val banUntil: Long = 0L,
    val privacy: PrivacyPrefs = PrivacyPrefs()
)

data class PrivacyPrefs(
    val lastSeen: String = "everyone",
    val profilePhoto: String = "everyone",
    val about: String = "everyone",
    val status: String = "everyone",
    val readReceipts: Boolean = true,
    val groupsAdd: String = "everyone",
    val blockUnknown: Boolean = false,
    val scamAlert: Boolean = true,
    val linkPreviews: Boolean = true
)

data class AccountRestriction(
    val code: String = "ACCOUNT_BANNED",
    val status: String = "banned",
    val reason: String = "تم تقييد هذا الحساب مؤقتًا للمراجعة.",
    val until: Long = 0L
)

data class AppealItem(
    val id: String,
    val status: String,
    val message: String,
    val adminReply: String = "",
    val createdAt: Long = 0L
)

data class LastMessagePreview(
    val id: String = "",
    val type: String = "text",
    val text: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val createdAt: Long = 0L
)

data class PinnedPreview(
    val id: String,
    val text: String,
    val senderName: String
)

data class ChatItem(
    val id: String,
    val type: String, // direct, group, announcement
    val title: String,
    val description: String = "",
    val avatarUrl: String = "",
    val peer: UserProfile? = null,
    val memberIds: List<String> = emptyList(),
    val adminIds: List<String> = emptyList(),
    val memberTags: Map<String, String> = emptyMap(),
    val inviteCode: String = "",
    val disappearingSeconds: Int = 0,
    val advancedPrivacy: Boolean = false,
    val sendMessagesPerm: String = "all",
    val editInfoPerm: String = "admins",
    val addMembersPerm: String = "all",
    val approvalRequired: Boolean = false,
    val joinRequests: List<JoinRequestItem> = emptyList(),
    val lastMessage: LastMessagePreview? = null,
    val unreadCount: Int = 0,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val locked: Boolean = false,
    val mutedUntil: Long = 0L,
    val favorite: Boolean = false,
    val draft: String = "",
    val pinnedMessages: List<PinnedPreview> = emptyList(),
    val safetyNumber: String = "",
    val updatedAt: Long = 0L
)

data class JoinRequestItem(
    val userId: String,
    val displayName: String,
    val username: String = "",
    val avatarUrl: String = "",
    val requestedAt: Long = 0L
)

data class GroupInvitePreview(
    val chatId: String,
    val title: String,
    val description: String = "",
    val membersCount: Int = 0,
    val approvalRequired: Boolean = false,
    val isMember: Boolean = false,
    val hasPendingRequest: Boolean = false,
    val inviteCode: String = ""
)

data class BusinessProfile(
    val userId: String = "",
    val businessName: String = "",
    val category: String = "خدمات عامة",
    val description: String = "",
    val address: String = "",
    val website: String = "",
    val businessHours: String = "",
    val greetingEnabled: Boolean = false,
    val greetingMessage: String = "",
    val awayEnabled: Boolean = false,
    val awayMessage: String = ""
)

data class QuickReplyItem(
    val id: String,
    val shortcut: String,
    val message: String,
    val createdAt: Long = 0L
)

data class CatalogItem(
    val id: String,
    val title: String,
    val price: Double = 0.0,
    val currency: String = "ر.س",
    val description: String = "",
    val category: String = "عام",
    val inStock: Boolean = true,
    val createdAt: Long = 0L
)

data class ReplyPreview(
    val id: String,
    val senderName: String,
    val text: String
)

data class PollOption(
    val id: String,
    val text: String,
    val voterIds: List<String> = emptyList()
)

data class PollData(
    val id: String,
    val question: String,
    val allowMultiple: Boolean = false,
    val anonymous: Boolean = false,
    val options: List<PollOption> = emptyList()
)

data class EventData(
    val id: String,
    val title: String,
    val description: String = "",
    val location: String = "",
    val startsAt: Long = 0L,
    val rsvp: Map<String, String> = emptyMap()
)

data class MessageItem(
    val id: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val type: String, // text, system, ai, image, video, audio, video_note, sticker, document, location, poll, event, view_once
    val text: String,
    val mediaUrl: String = "",
    val mediaName: String = "",
    val durationSec: Int = 0,
    val caption: String = "",
    val viewOnce: Boolean = false,
    val viewedBy: List<String> = emptyList(),
    val replyTo: ReplyPreview? = null,
    val forwarded: Boolean = false,
    val status: String = "sent", // pending, sent, delivered, read, failed
    val deliveredTo: List<String> = emptyList(),
    val readBy: List<String> = emptyList(),
    val edited: Boolean = false,
    val deletedForEveryone: Boolean = false,
    val starredBy: List<String> = emptyList(),
    val pinned: Boolean = false,
    val kept: Boolean = false,
    val reactions: Map<String, List<String>> = emptyMap(),
    val poll: PollData? = null,
    val event: EventData? = null,
    val createdAt: Long = 0L
)

data class StatusItem(
    val id: String,
    val userId: String,
    val userName: String,
    val type: String,
    val text: String,
    val bgColor: String = "#065F46",
    val mediaUrl: String = "",
    val viewerIds: List<String> = emptyList(),
    val likedBy: List<String> = emptyList(),
    val createdAt: Long = 0L
)

data class CommunityItem(
    val id: String,
    val name: String,
    val description: String = "",
    val memberIds: List<String> = emptyList(),
    val groupIds: List<String> = emptyList(),
    val createdAt: Long = 0L
)

data class ChannelItem(
    val id: String,
    val name: String,
    val handle: String = "",
    val description: String = "",
    val verified: Boolean = false,
    val isFollowing: Boolean = false,
    val isAdmin: Boolean = false,
    val followersCount: Int = 0,
    val viewsTotal: Int = 0
)

data class ChannelPost(
    val id: String,
    val channelId: String,
    val text: String,
    val views: Int = 0,
    val reactions: Map<String, List<String>> = emptyMap(),
    val createdAt: Long = 0L
)

data class BroadcastListItem(
    val id: String,
    val name: String,
    val recipientIds: List<String> = emptyList(),
    val createdAt: Long = 0L
)

data class CallItem(
    val id: String,
    val roomName: String,
    val type: String, // audio, video
    val engine: String = "webrtc_mesh",
    val callerId: String,
    val callerName: String,
    val participantIds: List<String> = emptyList(),
    val activeParticipantIds: List<String> = emptyList(),
    val status: String, // ringing, active, ended, reject, busy
    val createdAt: Long = 0L
)

data class StickerItem(
    val id: String,
    val label: String,
    val imageUrl: String
)

data class StickerPack(
    val id: String,
    val title: String,
    val coverUrl: String,
    val stickers: List<StickerItem> = emptyList()
)

data class CustomList(
    val id: String,
    val name: String,
    val chatIds: List<String> = emptyList()
)

data class DeviceSession(
    val id: String,
    val deviceName: String,
    val platform: String,
    val lastActiveAt: Long,
    val current: Boolean
)

data class ScheduledItem(
    val id: String,
    val chatId: String,
    val text: String,
    val sendAt: Long
)

data class ServerProviders(
    val googleEnabled: Boolean = false,
    val phoneOptional: Boolean = true,
    val aiConfigured: Boolean = false,
    val livekitConfigured: Boolean = false,
    val webrtcSignaling: Boolean = true,
    val callEngine: String = "webrtc_mesh",
    val meshMaxParticipants: Int = 4,
    val announcementBanner: String = ""
)

sealed class UiNotice {
    data class Info(val text: String, val undoLabel: String? = null, val onUndo: (() -> Unit)? = null) : UiNotice()
    data class Warning(val text: String) : UiNotice()
}

fun JSONObject.optStr(key: String, fallback: String = ""): String =
    if (isNull(key)) fallback else optString(key, fallback)
