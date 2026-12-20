package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import org.json.JSONArray
import org.json.JSONObject

data class LocalDbSummary(
    val dbName: String,
    val schemaVersion: Int,
    val accountsCount: Int,
    val conversationsCount: Int,
    val messagesCount: Int,
    val communitiesCount: Int,
    val channelsCount: Int,
    val statusesCount: Int,
    val reportsCount: Int,
    val sizeBytes: Long
)

@Database(
    entities = [
        LocalAccountEntity::class,
        BlockedUserEntity::class,
        LinkedDeviceEntity::class,
        InviteCodeEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        CommunityEntity::class,
        ChannelEntity::class,
        ChannelPostEntity::class,
        StatusEntity::class,
        CallEntity::class,
        ReportEntity::class,
        AdminLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun profileExtrasDao(): ProfileExtrasDao
    abstract fun messagingDao(): MessagingDao
    abstract fun communityChannelDao(): CommunityChannelDao
    abstract fun moderationDao(): ModerationDao

    suspend fun getSummary(context: Context): LocalDbSummary {
        val dbFile = context.getDatabasePath(DB_NAME)
        return LocalDbSummary(
            dbName = DB_NAME,
            schemaVersion = 1,
            accountsCount = accountDao().count(),
            conversationsCount = messagingDao().countConversations(),
            messagesCount = messagingDao().countMessages(),
            communitiesCount = communityChannelDao().countCommunities(),
            channelsCount = communityChannelDao().countChannels(),
            statusesCount = communityChannelDao().countStatuses(),
            reportsCount = moderationDao().countReports(),
            sizeBytes = if (dbFile.exists()) dbFile.length() else 0L
        )
    }

    /**
     * Exports non-sensitive workspace data as JSON backup (omits password hashes/salts for security).
     */
    suspend fun exportWorkspaceAsJson(): String {
        val root = JSONObject()
            .put("app", "Dark Chat")
            .put("engine", "Room/SQLite")
            .put("schema_version", 1)
            .put("exported_at_millis", System.currentTimeMillis())

        val conversationsArr = JSONArray()
        messagingDao().getAllConversationsOnce().forEach { c ->
            conversationsArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("conversationType", c.conversationType)
                    .put("title", c.title)
                    .put("description", c.description)
                    .put("memberUidsJson", c.memberUidsJson)
                    .put("adminUidsJson", c.adminUidsJson)
                    .put("creatorUid", c.creatorUid)
                    .put("inviteCode", c.inviteCode)
                    .put("communityId", c.communityId)
                    .put("lastMessageText", c.lastMessageText)
                    .put("lastMessageSenderUid", c.lastMessageSenderUid)
                    .put("lastMessageKind", c.lastMessageKind)
                    .put("pinnedFlag", c.pinnedFlag)
                    .put("mutedFlag", c.mutedFlag)
                    .put("archivedFlag", c.archivedFlag)
                    .put("favoriteFlag", c.favoriteFlag)
                    .put("unreadCount", c.unreadCount)
                    .put("onlyAdminsPost", c.onlyAdminsPost)
                    .put("disappearingHours", c.disappearingHours)
                    .put("avatarColorHex", c.avatarColorHex)
                    .put("createdAtMillis", c.createdAtMillis)
                    .put("updatedAtMillis", c.updatedAtMillis)
            )
        }
        root.put("conversations", conversationsArr)

        val messagesArr = JSONArray()
        messagingDao().getAllMessagesOnce().forEach { m ->
            messagesArr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("conversationId", m.conversationId)
                    .put("senderUid", m.senderUid)
                    .put("senderName", m.senderName)
                    .put("memberUidsJson", m.memberUidsJson)
                    .put("body", m.body)
                    .put("kind", m.kind)
                    .put("replyToMessageId", m.replyToMessageId)
                    .put("replyToPreview", m.replyToPreview)
                    .put("deliveryState", m.deliveryState)
                    .put("editedFlag", m.editedFlag)
                    .put("deletedForAll", m.deletedForAll)
                    .put("pinnedFlag", m.pinnedFlag)
                    .put("reactionsJson", m.reactionsJson)
                    .put("pollQuestion", m.pollQuestion)
                    .put("pollOptionsJson", m.pollOptionsJson)
                    .put("pollVoterMapJson", m.pollVoterMapJson)
                    .put("createdAtMillis", m.createdAtMillis)
                    .put("updatedAtMillis", m.updatedAtMillis)
            )
        }
        root.put("messages", messagesArr)

        val communitiesArr = JSONArray()
        communityChannelDao().getAllCommunitiesOnce().forEach { cm ->
            communitiesArr.put(
                JSONObject()
                    .put("id", cm.id)
                    .put("name", cm.name)
                    .put("description", cm.description)
                    .put("creatorUid", cm.creatorUid)
                    .put("adminUidsJson", cm.adminUidsJson)
                    .put("memberUidsJson", cm.memberUidsJson)
                    .put("subGroupIdsJson", cm.subGroupIdsJson)
                    .put("inviteCode", cm.inviteCode)
                    .put("avatarColorHex", cm.avatarColorHex)
                    .put("announcementText", cm.announcementText)
                    .put("createdAtMillis", cm.createdAtMillis)
                    .put("updatedAtMillis", cm.updatedAtMillis)
            )
        }
        root.put("communities", communitiesArr)

        val channelsArr = JSONArray()
        communityChannelDao().getAllChannelsOnce().forEach { ch ->
            channelsArr.put(
                JSONObject()
                    .put("id", ch.id)
                    .put("name", ch.name)
                    .put("description", ch.description)
                    .put("creatorUid", ch.creatorUid)
                    .put("adminUidsJson", ch.adminUidsJson)
                    .put("followerUidsJson", ch.followerUidsJson)
                    .put("followerCount", ch.followerCount)
                    .put("publicFlag", ch.publicFlag)
                    .put("verifiedFlag", ch.verifiedFlag)
                    .put("category", ch.category)
                    .put("avatarColorHex", ch.avatarColorHex)
                    .put("createdAtMillis", ch.createdAtMillis)
                    .put("updatedAtMillis", ch.updatedAtMillis)
            )
        }
        root.put("channels", channelsArr)

        val postsArr = JSONArray()
        communityChannelDao().getAllChannelPostsOnce().forEach { p ->
            postsArr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("channelId", p.channelId)
                    .put("authorUid", p.authorUid)
                    .put("authorName", p.authorName)
                    .put("body", p.body)
                    .put("kind", p.kind)
                    .put("pinnedFlag", p.pinnedFlag)
                    .put("reactionCount", p.reactionCount)
                    .put("publicFlag", p.publicFlag)
                    .put("createdAtMillis", p.createdAtMillis)
                    .put("updatedAtMillis", p.updatedAtMillis)
            )
        }
        root.put("channel_posts", postsArr)

        val statusesArr = JSONArray()
        communityChannelDao().getAllStatusesOnce().forEach { s ->
            statusesArr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("authorUid", s.authorUid)
                    .put("authorName", s.authorName)
                    .put("caption", s.caption)
                    .put("bgColorHex", s.bgColorHex)
                    .put("privacy", s.privacy)
                    .put("viewerUidsJson", s.viewerUidsJson)
                    .put("reactionCount", s.reactionCount)
                    .put("activeFlag", s.activeFlag)
                    .put("expiresAtMillis", s.expiresAtMillis)
                    .put("createdAtMillis", s.createdAtMillis)
                    .put("updatedAtMillis", s.updatedAtMillis)
            )
        }
        root.put("statuses", statusesArr)

        return root.toString(2)
    }

    /**
     * Imports a previously exported JSON backup safely and returns count of restored records.
     */
    suspend fun importWorkspaceFromJson(rawJson: String, currentUserId: String): Result<Int> = runCatching {
        val root = JSONObject(rawJson.trim())
        require(root.optString("app") == "Dark Chat" || root.has("conversations") || root.has("messages")) {
            "Invalid Dark Chat backup JSON"
        }
        var count = 0

        val conversations = root.optJSONArray("conversations")
        if (conversations != null) {
            val list = buildList {
                for (i in 0 until conversations.length()) {
                    val o = conversations.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val members = JsonCodec.decodeList(o.optString("memberUidsJson", "[]"))
                        .let { if (currentUserId.isNotBlank() && currentUserId !in it) it + currentUserId else it }
                    add(
                        ConversationEntity(
                            id = id,
                            conversationType = o.optString("conversationType", "direct"),
                            title = o.optString("title"),
                            description = o.optString("description"),
                            memberUidsJson = JsonCodec.encodeList(members),
                            adminUidsJson = o.optString("adminUidsJson", "[]"),
                            creatorUid = o.optString("creatorUid", currentUserId),
                            inviteCode = o.optString("inviteCode"),
                            communityId = o.optString("communityId"),
                            lastMessageText = o.optString("lastMessageText"),
                            lastMessageSenderUid = o.optString("lastMessageSenderUid"),
                            lastMessageKind = o.optString("lastMessageKind", "text"),
                            pinnedFlag = o.optBoolean("pinnedFlag"),
                            mutedFlag = o.optBoolean("mutedFlag"),
                            archivedFlag = o.optBoolean("archivedFlag"),
                            favoriteFlag = o.optBoolean("favoriteFlag"),
                            unreadCount = o.optLong("unreadCount"),
                            onlyAdminsPost = o.optBoolean("onlyAdminsPost"),
                            disappearingHours = o.optLong("disappearingHours"),
                            avatarColorHex = o.optString("avatarColorHex", "#00A884"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            messagingDao().upsertConversations(list)
            count += list.size
        }

        val messages = root.optJSONArray("messages")
        if (messages != null) {
            val list = buildList {
                for (i in 0 until messages.length()) {
                    val o = messages.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val convId = o.optString("conversationId").ifBlank { continue }
                    add(
                        MessageEntity(
                            id = id,
                            conversationId = convId,
                            senderUid = o.optString("senderUid"),
                            senderName = o.optString("senderName", "Dark Chat User"),
                            memberUidsJson = o.optString("memberUidsJson", "[]"),
                            body = o.optString("body"),
                            kind = o.optString("kind", "text"),
                            replyToMessageId = o.optString("replyToMessageId"),
                            replyToPreview = o.optString("replyToPreview"),
                            deliveryState = o.optString("deliveryState", "delivered"),
                            editedFlag = o.optBoolean("editedFlag"),
                            deletedForAll = o.optBoolean("deletedForAll"),
                            pinnedFlag = o.optBoolean("pinnedFlag"),
                            reactionsJson = o.optString("reactionsJson", "{}"),
                            pollQuestion = o.optString("pollQuestion"),
                            pollOptionsJson = o.optString("pollOptionsJson", "[]"),
                            pollVoterMapJson = o.optString("pollVoterMapJson", "{}"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            messagingDao().upsertMessages(list)
            count += list.size
        }

        val communities = root.optJSONArray("communities")
        if (communities != null) {
            val list = buildList {
                for (i in 0 until communities.length()) {
                    val o = communities.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val members = JsonCodec.decodeList(o.optString("memberUidsJson", "[]"))
                        .let { if (currentUserId.isNotBlank() && currentUserId !in it) it + currentUserId else it }
                    add(
                        CommunityEntity(
                            id = id,
                            name = o.optString("name"),
                            description = o.optString("description"),
                            creatorUid = o.optString("creatorUid", currentUserId),
                            adminUidsJson = o.optString("adminUidsJson", "[]"),
                            memberUidsJson = JsonCodec.encodeList(members),
                            subGroupIdsJson = o.optString("subGroupIdsJson", "[]"),
                            inviteCode = o.optString("inviteCode"),
                            avatarColorHex = o.optString("avatarColorHex", "#2B7DE9"),
                            announcementText = o.optString("announcementText"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            communityChannelDao().upsertCommunities(list)
            count += list.size
        }

        val channels = root.optJSONArray("channels")
        if (channels != null) {
            val list = buildList {
                for (i in 0 until channels.length()) {
                    val o = channels.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    add(
                        ChannelEntity(
                            id = id,
                            name = o.optString("name"),
                            description = o.optString("description"),
                            creatorUid = o.optString("creatorUid", currentUserId),
                            adminUidsJson = o.optString("adminUidsJson", "[]"),
                            followerUidsJson = o.optString("followerUidsJson", "[]"),
                            followerCount = o.optLong("followerCount"),
                            publicFlag = o.optBoolean("publicFlag", true),
                            verifiedFlag = o.optBoolean("verifiedFlag", false),
                            category = o.optString("category", "General"),
                            avatarColorHex = o.optString("avatarColorHex", "#8B5CF6"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            communityChannelDao().upsertChannels(list)
            count += list.size
        }

        val posts = root.optJSONArray("channel_posts")
        if (posts != null) {
            val list = buildList {
                for (i in 0 until posts.length()) {
                    val o = posts.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val channelId = o.optString("channelId").ifBlank { continue }
                    add(
                        ChannelPostEntity(
                            id = id,
                            channelId = channelId,
                            authorUid = o.optString("authorUid"),
                            authorName = o.optString("authorName", "Admin"),
                            body = o.optString("body"),
                            kind = o.optString("kind", "text"),
                            pinnedFlag = o.optBoolean("pinnedFlag"),
                            reactionCount = o.optLong("reactionCount"),
                            publicFlag = o.optBoolean("publicFlag", true),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            communityChannelDao().upsertChannelPosts(list)
            count += list.size
        }

        val statuses = root.optJSONArray("statuses")
        if (statuses != null) {
            val list = buildList {
                for (i in 0 until statuses.length()) {
                    val o = statuses.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    add(
                        StatusEntity(
                            id = id,
                            authorUid = o.optString("authorUid"),
                            authorName = o.optString("authorName", "Dark Chat User"),
                            caption = o.optString("caption"),
                            bgColorHex = o.optString("bgColorHex", "#0B3F36"),
                            privacy = o.optString("privacy", "everyone"),
                            viewerUidsJson = o.optString("viewerUidsJson", "[]"),
                            reactionCount = o.optLong("reactionCount"),
                            activeFlag = o.optBoolean("activeFlag", true),
                            expiresAtMillis = o.optLong("expiresAtMillis"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            communityChannelDao().upsertStatuses(list)
            count += list.size
        }

        count
    }

    companion object {
        const val DB_NAME = "dark_chat_local.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
