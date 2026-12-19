package com.example.data

import androidx.annotation.Keep
import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.optStringOrEmpty(key: String): String =
    if (isNull(key)) "" else optString(key, "")

private fun JSONObject.optNullableString(key: String): String? =
    if (isNull(key)) null else optString(key, "").takeIf { it.isNotBlank() }

private fun JSONObject.optStringList(key: String): List<String> {
    val arr: JSONArray = optJSONArray(key) ?: return emptyList()
    return buildList(arr.length()) {
        for (i in 0 until arr.length()) {
            val v = arr.optString(i, "")
            if (v.isNotBlank()) add(v)
        }
    }
}

private fun JSONObject.optStringMap(key: String): Map<String, String> {
    val obj = optJSONObject(key) ?: return emptyMap()
    val out = LinkedHashMap<String, String>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        val v = if (obj.isNull(k)) "" else obj.optString(k, "")
        if (v.isNotBlank()) out[k] = v
    }
    return out
}

fun List<String>.toJsonArray(): JSONArray = JSONArray().also { arr ->
    forEach { arr.put(it) }
}

fun Map<String, String>.toJsonObject(): JSONObject = JSONObject().also { obj ->
    forEach { (k, v) -> obj.put(k, v) }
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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject): UserProfile {
            val id = o.optStringOrEmpty("id")
            return UserProfile(
                id = id,
                userId = id,
                displayName = o.optStringOrEmpty("display_name"),
                username = o.optStringOrEmpty("username"),
                bio = o.optStringOrEmpty("bio"),
                email = o.optStringOrEmpty("email"),
                photoUrl = o.optStringOrEmpty("photo_url"),
                avatarColorHex = o.optStringOrEmpty("avatar_color_hex").ifBlank { "#00A884" },
                accountStatus = o.optStringOrEmpty("account_status").ifBlank { "active" },
                privacyLastSeen = o.optStringOrEmpty("privacy_last_seen").ifBlank { "everyone" },
                privacyPhoto = o.optStringOrEmpty("privacy_photo").ifBlank { "everyone" },
                privacyAbout = o.optStringOrEmpty("privacy_about").ifBlank { "everyone" },
                privacyReadReceipts = o.optBoolean("privacy_read_receipts", true),
                privacyGroups = o.optStringOrEmpty("privacy_groups").ifBlank { "everyone" },
                silenceUnknownCalls = o.optBoolean("silence_unknown_calls", false),
                createdAt = o.optNullableString("created_at"),
                updatedAt = o.optNullableString("updated_at")
            )
        }
    }
}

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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject): PublicProfile {
            val id = o.optStringOrEmpty("id")
            return PublicProfile(
                id = id,
                userId = id,
                displayName = o.optStringOrEmpty("display_name"),
                username = o.optStringOrEmpty("username"),
                bio = o.optStringOrEmpty("bio"),
                avatarColorHex = o.optStringOrEmpty("avatar_color_hex").ifBlank { "#00A884" },
                onlineState = o.optStringOrEmpty("online_state").ifBlank { "online" },
                discoverable = o.optBoolean("discoverable", true),
                createdAt = o.optNullableString("created_at"),
                updatedAt = o.optNullableString("updated_at")
            )
        }
    }
}

@Keep
data class BlockedUser(
    val id: String = "",
    val blockedUid: String = "",
    val displayName: String = "",
    val createdAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject): BlockedUser {
            val bUid = o.optStringOrEmpty("blocked_uid")
            return BlockedUser(
                id = bUid,
                blockedUid = bUid,
                displayName = o.optStringOrEmpty("display_name"),
                createdAt = o.optNullableString("created_at")
            )
        }
    }
}

@Keep
data class LinkedDevice(
    val id: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val appVersion: String = "1.0",
    val activeSession: Boolean = true,
    val createdAt: String? = null,
    val lastActiveAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = LinkedDevice(
            id = o.optStringOrEmpty("id"),
            deviceName = o.optStringOrEmpty("device_name"),
            platform = o.optStringOrEmpty("platform").ifBlank { "Android" },
            appVersion = o.optStringOrEmpty("app_version").ifBlank { "1.0" },
            activeSession = o.optBoolean("active_session", true),
            createdAt = o.optNullableString("created_at"),
            lastActiveAt = o.optNullableString("last_active_at")
        )
    }
}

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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = Conversation(
            id = o.optStringOrEmpty("id"),
            conversationType = o.optStringOrEmpty("conversation_type").ifBlank { "direct" },
            title = o.optStringOrEmpty("title"),
            description = o.optStringOrEmpty("description"),
            memberUids = o.optStringList("member_uids"),
            adminUids = o.optStringList("admin_uids"),
            creatorUid = o.optStringOrEmpty("creator_uid"),
            inviteCode = o.optStringOrEmpty("invite_code"),
            communityId = o.optStringOrEmpty("community_id"),
            lastMessageText = o.optStringOrEmpty("last_message_text"),
            lastMessageSenderUid = o.optStringOrEmpty("last_message_sender_uid"),
            lastMessageKind = o.optStringOrEmpty("last_message_kind").ifBlank { "text" },
            pinnedFlag = o.optBoolean("pinned_flag", false),
            mutedFlag = o.optBoolean("muted_flag", false),
            archivedFlag = o.optBoolean("archived_flag", false),
            favoriteFlag = o.optBoolean("favorite_flag", false),
            unreadCount = o.optLong("unread_count", 0L),
            onlyAdminsPost = o.optBoolean("only_admins_post", false),
            disappearingHours = o.optLong("disappearing_hours", 0L),
            avatarColorHex = o.optStringOrEmpty("avatar_color_hex").ifBlank { "#00A884" },
            createdAt = o.optNullableString("created_at"),
            updatedAt = o.optNullableString("updated_at")
        )
    }
}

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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = ChatMessage(
            id = o.optStringOrEmpty("id"),
            conversationId = o.optStringOrEmpty("conversation_id"),
            senderUid = o.optStringOrEmpty("sender_uid"),
            senderName = o.optStringOrEmpty("sender_name"),
            memberUids = o.optStringList("member_uids"),
            body = o.optStringOrEmpty("body"),
            kind = o.optStringOrEmpty("kind").ifBlank { "text" },
            mediaUri = o.optStringOrEmpty("media_uri"),
            replyToMessageId = o.optStringOrEmpty("reply_to_message_id"),
            replyToPreview = o.optStringOrEmpty("reply_to_preview"),
            deliveryState = o.optStringOrEmpty("delivery_state").ifBlank { "sent" },
            editedFlag = o.optBoolean("edited_flag", false),
            deletedForAll = o.optBoolean("deleted_for_all", false),
            pinnedFlag = o.optBoolean("pinned_flag", false),
            reactions = o.optStringMap("reactions"),
            pollQuestion = o.optStringOrEmpty("poll_question"),
            pollOptions = o.optStringList("poll_options"),
            createdAt = o.optNullableString("created_at"),
            updatedAt = o.optNullableString("updated_at")
        )
    }
}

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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = Community(
            id = o.optStringOrEmpty("id"),
            name = o.optStringOrEmpty("name"),
            description = o.optStringOrEmpty("description"),
            creatorUid = o.optStringOrEmpty("creator_uid"),
            adminUids = o.optStringList("admin_uids"),
            memberUids = o.optStringList("member_uids"),
            subGroupIds = o.optStringList("sub_group_ids"),
            inviteCode = o.optStringOrEmpty("invite_code"),
            avatarColorHex = o.optStringOrEmpty("avatar_color_hex").ifBlank { "#2B7DE9" },
            announcementText = o.optStringOrEmpty("announcement_text"),
            createdAt = o.optNullableString("created_at"),
            updatedAt = o.optNullableString("updated_at")
        )
    }
}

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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = Channel(
            id = o.optStringOrEmpty("id"),
            name = o.optStringOrEmpty("name"),
            description = o.optStringOrEmpty("description"),
            creatorUid = o.optStringOrEmpty("creator_uid"),
            adminUids = o.optStringList("admin_uids"),
            followerUids = o.optStringList("follower_uids"),
            followerCount = o.optLong("follower_count", 0L),
            publicFlag = o.optBoolean("public_flag", true),
            verifiedFlag = o.optBoolean("verified_flag", false),
            category = o.optStringOrEmpty("category").ifBlank { "General" },
            avatarColorHex = o.optStringOrEmpty("avatar_color_hex").ifBlank { "#8B5CF6" },
            createdAt = o.optNullableString("created_at"),
            updatedAt = o.optNullableString("updated_at")
        )
    }
}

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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = ChannelPost(
            id = o.optStringOrEmpty("id"),
            channelId = o.optStringOrEmpty("channel_id"),
            authorUid = o.optStringOrEmpty("author_uid"),
            authorName = o.optStringOrEmpty("author_name"),
            body = o.optStringOrEmpty("body"),
            kind = o.optStringOrEmpty("kind").ifBlank { "text" },
            mediaUri = o.optStringOrEmpty("media_uri"),
            pinnedFlag = o.optBoolean("pinned_flag", false),
            reactionCount = o.optLong("reaction_count", 0L),
            publicFlag = o.optBoolean("public_flag", true),
            createdAt = o.optNullableString("created_at"),
            updatedAt = o.optNullableString("updated_at")
        )
    }
}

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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = StatusUpdate(
            id = o.optStringOrEmpty("id"),
            authorUid = o.optStringOrEmpty("author_uid"),
            authorName = o.optStringOrEmpty("author_name"),
            caption = o.optStringOrEmpty("caption"),
            bgColorHex = o.optStringOrEmpty("bg_color_hex").ifBlank { "#0B3F36" },
            privacy = o.optStringOrEmpty("privacy").ifBlank { "everyone" },
            viewerUids = o.optStringList("viewer_uids"),
            reactionCount = o.optLong("reaction_count", 0L),
            activeFlag = o.optBoolean("active_flag", true),
            expiresAtMillis = o.optLong("expires_at_millis", 0L),
            createdAt = o.optNullableString("created_at"),
            updatedAt = o.optNullableString("updated_at")
        )
    }
}

@Keep
data class CallLog(
    val id: String = "",
    val userId: String = "",
    val peerName: String = "",
    val peerUid: String = "",
    val callType: String = "voice",
    val direction: String = "outgoing",
    val durationSeconds: Long = 0L,
    val statusLabel: String = "WebRTC TURN Required",
    val createdAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = CallLog(
            id = o.optStringOrEmpty("id"),
            userId = o.optStringOrEmpty("user_id"),
            peerName = o.optStringOrEmpty("peer_name"),
            peerUid = o.optStringOrEmpty("peer_uid"),
            callType = o.optStringOrEmpty("call_type").ifBlank { "voice" },
            direction = o.optStringOrEmpty("direction").ifBlank { "outgoing" },
            durationSeconds = o.optLong("duration_seconds", 0L),
            statusLabel = o.optStringOrEmpty("status_label").ifBlank { "WebRTC TURN Required" },
            createdAt = o.optNullableString("created_at")
        )
    }
}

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
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = ModerationReport(
            id = o.optStringOrEmpty("id"),
            reporterUid = o.optStringOrEmpty("reporter_uid"),
            reporterName = o.optStringOrEmpty("reporter_name"),
            targetType = o.optStringOrEmpty("target_type").ifBlank { "user" },
            targetId = o.optStringOrEmpty("target_id"),
            targetLabel = o.optStringOrEmpty("target_label"),
            reason = o.optStringOrEmpty("reason").ifBlank { "spam" },
            details = o.optStringOrEmpty("details"),
            attachedSnippet = o.optStringOrEmpty("attached_snippet"),
            reviewStatus = o.optStringOrEmpty("review_status").ifBlank { "open" },
            decisionNote = o.optStringOrEmpty("decision_note"),
            reviewerUid = o.optStringOrEmpty("reviewer_uid"),
            createdAt = o.optNullableString("created_at"),
            updatedAt = o.optNullableString("updated_at")
        )
    }
}

@Keep
data class AdminLog(
    val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val note: String = "",
    val createdAt: String? = null
) {
    companion object {
        fun fromJson(o: JSONObject) = AdminLog(
            id = o.optStringOrEmpty("id"),
            actorUid = o.optStringOrEmpty("actor_uid"),
            actorEmail = o.optStringOrEmpty("actor_email"),
            action = o.optStringOrEmpty("action"),
            targetType = o.optStringOrEmpty("target_type"),
            targetId = o.optStringOrEmpty("target_id"),
            note = o.optStringOrEmpty("note"),
            createdAt = o.optNullableString("created_at")
        )
    }
}
