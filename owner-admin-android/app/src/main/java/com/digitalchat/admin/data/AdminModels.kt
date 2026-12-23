package com.digitalchat.admin.data

data class OwnerSession(
    val serverUrl: String,
    val token: String,
    val userId: String,
    val email: String,
    val displayName: String,
    val isOwner: Boolean,
)

data class AdminOverview(
    val uptimeSec: Long = 0L,
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val bannedUsers: Int = 0,
    val groups: Int = 0,
    val directChats: Int = 0,
    val channels: Int = 0,
    val communities: Int = 0,
    val messages: Int = 0,
    val openReports: Int = 0,
    val aiReady: Boolean = false,
    val emailReady: Boolean = false,
    val callsReady: Boolean = false,
)

data class AdminUser(
    val userId: String,
    val email: String,
    val displayName: String,
    val bio: String = "",
    val accountStatus: String = "active",
    val isOwner: Boolean = false,
    val isAdmin: Boolean = false,
    val updatedAt: Long = 0L,
)

data class ChatMember(
    val userId: String,
    val displayName: String,
    val email: String,
    val accountStatus: String = "active",
    val isAdmin: Boolean = false,
)

data class AdminChat(
    val id: String,
    val conversationType: String,
    val title: String,
    val description: String = "",
    val memberCount: Int = 0,
    val members: List<ChatMember> = emptyList(),
    val messageCount: Int = 0,
    val lastMessageText: String = "",
    val adminOnlyMessages: Boolean = false,
    val updatedAt: Long = 0L,
)

data class AdminMessage(
    val id: String,
    val conversationId: String,
    val senderUid: String,
    val senderName: String,
    val senderEmail: String = "",
    val senderStatus: String = "active",
    val body: String,
    val kind: String = "text",
    val createdAt: Long = 0L,
)

data class LiveChatSnapshot(
    val conversationId: String,
    val conversationType: String,
    val title: String,
    val description: String,
    val adminOnlyMessages: Boolean,
    val members: List<ChatMember>,
    val messages: List<AdminMessage>,
)

data class AdminGroup(
    val id: String,
    val title: String,
    val description: String = "",
    val memberCount: Int = 0,
    val adminCount: Int = 0,
    val inviteCode: String = "",
    val lastMessageText: String = "",
    val updatedAt: Long = 0L,
)

data class AdminChannel(
    val id: String,
    val name: String,
    val description: String = "",
    val category: String = "General",
    val followerCount: Int = 0,
    val verifiedFlag: Boolean = false,
    val updatedAt: Long = 0L,
)

data class AdminChannelPost(
    val id: String,
    val channelId: String,
    val authorName: String,
    val body: String,
    val pinnedFlag: Boolean = false,
    val reactionCount: Int = 0,
    val createdAt: Long = 0L,
)

data class AdminReport(
    val id: String,
    val reporterUid: String,
    val reporterName: String,
    val targetType: String,
    val targetId: String,
    val targetLabel: String,
    val reason: String,
    val details: String,
    val attachedSnippet: String,
    val reviewStatus: String,
    val decisionNote: String,
    val createdAt: Long = 0L,
)

data class AdminLogItem(
    val id: String,
    val actorEmail: String,
    val action: String,
    val targetType: String,
    val targetId: String,
    val note: String,
    val createdAt: Long = 0L,
)
