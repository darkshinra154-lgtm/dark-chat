package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM local_accounts WHERE userId = :userId LIMIT 1")
    fun observeById(userId: String): Flow<LocalAccountEntity?>

    @Query("SELECT * FROM local_accounts WHERE userId = :userId LIMIT 1")
    suspend fun getById(userId: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE discoverable = 1 ORDER BY displayName ASC")
    fun observeDiscoverable(): Flow<List<LocalAccountEntity>>

    @Query("SELECT * FROM local_accounts ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<LocalAccountEntity>>

    @Query("SELECT * FROM local_accounts ORDER BY updatedAtMillis DESC")
    suspend fun getAllOnce(): List<LocalAccountEntity>

    @Query("SELECT COUNT(*) FROM local_accounts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: LocalAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(accounts: List<LocalAccountEntity>)

    @Query(
        """
        UPDATE local_accounts
        SET displayName = :displayName, username = :username, bio = :bio,
            avatarColorHex = :avatarColorHex, updatedAtMillis = :updatedAtMillis
        WHERE userId = :userId
        """
    )
    suspend fun updateProfile(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        avatarColorHex: String,
        updatedAtMillis: Long
    )

    @Query(
        """
        UPDATE local_accounts
        SET privacyLastSeen = :lastSeen, privacyPhoto = :photo, privacyAbout = :about,
            privacyReadReceipts = :readReceipts, privacyGroups = :groups,
            silenceUnknownCalls = :silenceUnknownCalls, discoverable = :discoverable,
            updatedAtMillis = :updatedAtMillis
        WHERE userId = :userId
        """
    )
    suspend fun updatePrivacy(
        userId: String,
        lastSeen: String,
        photo: String,
        about: String,
        readReceipts: Boolean,
        groups: String,
        silenceUnknownCalls: Boolean,
        discoverable: Boolean,
        updatedAtMillis: Long
    )

    @Query(
        """
        UPDATE local_accounts
        SET passwordSalt = :salt, passwordHash = :hash, updatedAtMillis = :updatedAtMillis
        WHERE userId = :userId
        """
    )
    suspend fun updatePassword(userId: String, salt: String, hash: String, updatedAtMillis: Long)

    @Query(
        """
        UPDATE local_accounts
        SET accountStatus = :status, updatedAtMillis = :updatedAtMillis
        WHERE userId = :userId
        """
    )
    suspend fun updateStatus(userId: String, status: String, updatedAtMillis: Long)
}

@Dao
interface ProfileExtrasDao {
    @Query("SELECT * FROM blocked_users WHERE ownerId = :ownerId ORDER BY createdAtMillis DESC")
    fun observeBlocked(ownerId: String): Flow<List<BlockedUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlocked(entity: BlockedUserEntity)

    @Query("DELETE FROM blocked_users WHERE ownerId = :ownerId AND blockedUid = :blockedUid")
    suspend fun deleteBlocked(ownerId: String, blockedUid: String)

    @Query("SELECT * FROM linked_devices WHERE userId = :userId ORDER BY lastActiveAtMillis DESC")
    fun observeDevices(userId: String): Flow<List<LinkedDeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(entity: LinkedDeviceEntity)

    @Query("DELETE FROM linked_devices WHERE id = :deviceId AND userId = :userId")
    suspend fun deleteDevice(deviceId: String, userId: String)
}

@Dao
interface MessagingDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAtMillis DESC")
    fun observeAllConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY updatedAtMillis DESC")
    suspend fun getAllConversationsOnce(): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversation(id: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(entity: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(entities: List<ConversationEntity>)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    @Query(
        """
        UPDATE conversations
        SET lastMessageText = :lastText, lastMessageSenderUid = :senderUid,
            lastMessageKind = :kind, unreadCount = :unreadCount, updatedAtMillis = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateConversationPreview(
        id: String,
        lastText: String,
        senderUid: String,
        kind: String,
        unreadCount: Long,
        updatedAt: Long
    )

    @Query("UPDATE conversations SET unreadCount = 0, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun markConversationRead(id: String, updatedAt: Long)

    @Query(
        """
        UPDATE conversations
        SET disappearingHours = :disappearingHours, onlyAdminsPost = :onlyAdminsPost,
            description = :description, updatedAtMillis = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateConversationSettings(
        id: String,
        disappearingHours: Long,
        onlyAdminsPost: Boolean,
        description: String,
        updatedAt: Long
    )

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAtMillis ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages ORDER BY createdAtMillis ASC")
    suspend fun getAllMessagesOnce(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :id AND conversationId = :conversationId LIMIT 1")
    suspend fun getMessage(id: String, conversationId: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(entity: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(entities: List<MessageEntity>)

    @Query(
        """
        UPDATE messages
        SET body = :body, editedFlag = 1, updatedAtMillis = :updatedAt
        WHERE id = :id AND conversationId = :conversationId
        """
    )
    suspend fun editMessage(id: String, conversationId: String, body: String, updatedAt: Long)

    @Query(
        """
        UPDATE messages
        SET body = '', deletedForAll = 1, updatedAtMillis = :updatedAt
        WHERE id = :id AND conversationId = :conversationId
        """
    )
    suspend fun deleteMessageForAll(id: String, conversationId: String, updatedAt: Long)

    @Query(
        """
        UPDATE messages
        SET pinnedFlag = :pinned, updatedAtMillis = :updatedAt
        WHERE id = :id AND conversationId = :conversationId
        """
    )
    suspend fun togglePinMessage(id: String, conversationId: String, pinned: Boolean, updatedAt: Long)

    @Query(
        """
        UPDATE messages
        SET reactionsJson = :reactionsJson, updatedAtMillis = :updatedAt
        WHERE id = :id AND conversationId = :conversationId
        """
    )
    suspend fun updateReactions(id: String, conversationId: String, reactionsJson: String, updatedAt: Long)

    @Query(
        """
        UPDATE messages
        SET pollVoterMapJson = :voterMapJson, updatedAtMillis = :updatedAt
        WHERE id = :id AND conversationId = :conversationId
        """
    )
    suspend fun updatePollVotes(id: String, conversationId: String, voterMapJson: String, updatedAt: Long)

    @Query("SELECT * FROM invite_codes WHERE UPPER(code) = UPPER(:code) AND activeFlag = 1 LIMIT 1")
    suspend fun findInviteCode(code: String): InviteCodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInviteCode(entity: InviteCodeEntity)

    @Query("SELECT COUNT(*) FROM conversations")
    suspend fun countConversations(): Int

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun countMessages(): Int
}

@Dao
interface CommunityChannelDao {
    @Query("SELECT * FROM communities ORDER BY updatedAtMillis DESC")
    fun observeCommunities(): Flow<List<CommunityEntity>>

    @Query("SELECT * FROM communities ORDER BY updatedAtMillis DESC")
    suspend fun getAllCommunitiesOnce(): List<CommunityEntity>

    @Query("SELECT * FROM communities WHERE id = :id LIMIT 1")
    suspend fun getCommunity(id: String): CommunityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCommunity(entity: CommunityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCommunities(entities: List<CommunityEntity>)

    @Query("UPDATE communities SET announcementText = :announcement, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateAnnouncement(id: String, announcement: String, updatedAt: Long)

    @Query("SELECT * FROM channels WHERE publicFlag = 1 ORDER BY followerCount DESC")
    fun observePublicChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels ORDER BY followerCount DESC")
    suspend fun getAllChannelsOnce(): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE id = :id LIMIT 1")
    suspend fun getChannel(id: String): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(entity: ChannelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannels(entities: List<ChannelEntity>)

    @Query(
        """
        UPDATE channels
        SET followerUidsJson = :followerUidsJson, followerCount = :count, updatedAtMillis = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateChannelFollowers(id: String, followerUidsJson: String, count: Long, updatedAt: Long)

    @Query("UPDATE channels SET verifiedFlag = :verified, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateChannelVerified(id: String, verified: Boolean, updatedAt: Long)

    @Query("SELECT * FROM channel_posts WHERE channelId = :channelId ORDER BY createdAtMillis DESC")
    fun observeChannelPosts(channelId: String): Flow<List<ChannelPostEntity>>

    @Query("SELECT * FROM channel_posts ORDER BY createdAtMillis DESC")
    suspend fun getAllChannelPostsOnce(): List<ChannelPostEntity>

    @Query("SELECT * FROM channel_posts WHERE id = :postId AND channelId = :channelId LIMIT 1")
    suspend fun getChannelPost(channelId: String, postId: String): ChannelPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannelPost(entity: ChannelPostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannelPosts(entities: List<ChannelPostEntity>)

    @Query(
        """
        UPDATE channel_posts
        SET reactionCount = reactionCount + 1, updatedAtMillis = :updatedAt
        WHERE id = :postId AND channelId = :channelId
        """
    )
    suspend fun incrementChannelPostReaction(channelId: String, postId: String, updatedAt: Long)

    @Query("DELETE FROM channel_posts WHERE id = :postId AND channelId = :channelId")
    suspend fun deleteChannelPost(channelId: String, postId: String)

    @Query("SELECT * FROM statuses WHERE activeFlag = 1 ORDER BY createdAtMillis DESC")
    fun observeStatuses(): Flow<List<StatusEntity>>

    @Query("SELECT * FROM statuses ORDER BY createdAtMillis DESC")
    suspend fun getAllStatusesOnce(): List<StatusEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatus(entity: StatusEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatuses(entities: List<StatusEntity>)

    @Query(
        """
        UPDATE statuses
        SET viewerUidsJson = :viewerUidsJson, reactionCount = :reactionCount, updatedAtMillis = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateStatusView(id: String, viewerUidsJson: String, reactionCount: Long, updatedAt: Long)

    @Query("DELETE FROM statuses WHERE id = :id")
    suspend fun deleteStatus(id: String)

    @Query("SELECT * FROM calls WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeCalls(userId: String): Flow<List<CallEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCall(entity: CallEntity)

    @Query("DELETE FROM calls WHERE id = :id AND userId = :userId")
    suspend fun deleteCall(id: String, userId: String)

    @Query("SELECT COUNT(*) FROM communities")
    suspend fun countCommunities(): Int

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countChannels(): Int

    @Query("SELECT COUNT(*) FROM statuses")
    suspend fun countStatuses(): Int
}

@Dao
interface ModerationDao {
    @Query("SELECT * FROM reports WHERE reporterUid = :reporterUid ORDER BY createdAtMillis DESC")
    fun observeMyReports(reporterUid: String): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports ORDER BY createdAtMillis DESC")
    fun observeAllReports(): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(entity: ReportEntity)

    @Query(
        """
        UPDATE reports
        SET reviewStatus = :newStatus, decisionNote = :decisionNote,
            reviewerUid = :reviewerUid, updatedAtMillis = :updatedAt
        WHERE id = :reportId
        """
    )
    suspend fun resolveReport(
        reportId: String,
        newStatus: String,
        decisionNote: String,
        reviewerUid: String,
        updatedAt: Long
    )

    @Query("SELECT * FROM admin_logs ORDER BY createdAtMillis DESC")
    fun observeAdminLogs(): Flow<List<AdminLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdminLog(entity: AdminLogEntity)

    @Query("SELECT COUNT(*) FROM reports")
    suspend fun countReports(): Int
}
