package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.LiveKitTokenResponse
import com.example.core.extractApiRootError
import com.example.core.friendlyUserErrorMessage
import com.example.data.AdminLog
import com.example.data.AuthProfileRepository
import com.example.data.BlockedUser
import com.example.data.CallLog
import com.example.data.CallSignal
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.ChannelStats
import com.example.data.ChatEvent
import com.example.data.ChatMessage
import com.example.data.Community
import com.example.data.CommunityChannelRepository
import com.example.data.Conversation
import com.example.data.GlobalSearchResult
import com.example.data.GroupAndMediaRepository
import com.example.data.GroupMemberInfo
import com.example.data.JoinRequest
import com.example.data.LinkChallenge
import com.example.data.LinkedDevice
import com.example.data.MessagingRepository
import com.example.data.ModerationReport
import com.example.data.ModerationRepository
import com.example.data.PublicProfile
import com.example.data.StatusUpdate
import com.example.data.TypingEntry
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceChatState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class PendingOutboxItem(
    val clientMessageId: String,
    val conversation: Conversation,
    val body: String,
    val kind: String = "text",
    val replyToId: String? = null,
    val replyToPreview: String? = null,
    val error: String = ""
)

sealed class IncomingNotif {
    data class NewMessage(
        val conversationId: String,
        val title: String,
        val preview: String
    ) : IncomingNotif()

    data class IncomingCall(
        val signalId: String,
        val callerName: String,
        val callType: String
    ) : IncomingNotif()
}

@OptIn(ExperimentalCoroutinesApi::class)
class DarkChatViewModel(
    val currentUserId: String,
    private val profileRepo: AuthProfileRepository,
    private val messagingRepo: MessagingRepository,
    private val communityRepo: CommunityChannelRepository,
    private val moderationRepo: ModerationRepository,
    private val groupMediaRepo: GroupAndMediaRepository
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _incomingNotifications = MutableSharedFlow<IncomingNotif>(extraBufferCapacity = 8)
    val incomingNotifications: SharedFlow<IncomingNotif> = _incomingNotifications.asSharedFlow()

    private val lastNotifiedMessageByConv = mutableMapOf<String, String>()
    private var conversationsInitialized = false
    private val notifiedCallSignalIds = mutableSetOf<String>()

    private val _isAdmin = MutableStateFlow(profileRepo.isVerifiedOwnerAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeChannelId = MutableStateFlow<String?>(null)
    val activeChannelId: StateFlow<String?> = _activeChannelId.asStateFlow()

    data class ActiveCallState(
        val peerName: String,
        val callType: String,
        val roomName: String,
        val liveKitUrl: String = "",
        val liveKitToken: String = "",
        val isConnecting: Boolean = true,
        val isLiveKitReady: Boolean = false,
        val statusNote: String = ""
    )

    private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
    val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()

    private val _activeIncomingCall = MutableStateFlow<CallSignal?>(null)
    val activeIncomingCall: StateFlow<CallSignal?> = _activeIncomingCall.asStateFlow()

    private val _typingEntries = MutableStateFlow<List<TypingEntry>>(emptyList())
    val typingEntries: StateFlow<List<TypingEntry>> = _typingEntries.asStateFlow()

    private val _failedOutbox = MutableStateFlow<List<PendingOutboxItem>>(emptyList())
    val failedOutbox: StateFlow<List<PendingOutboxItem>> = _failedOutbox.asStateFlow()

    private val _retryTrigger = MutableStateFlow(0)

    fun retryAll() {
        _retryTrigger.value += 1
        viewModelScope.launch {
            profileRepo.ensureUserProfileExists()
            _isAdmin.value = profileRepo.checkIsAdmin()
        }
    }

    init {
        viewModelScope.launch {
            profileRepo.ensureUserProfileExists()
                .onFailure { err ->
                    val msg = friendlyUserErrorMessage(err, true)
                    if (msg.isNotBlank()) _toastMessage.tryEmit(msg)
                }
            _isAdmin.value = profileRepo.checkIsAdmin()
        }
        // Lightweight polling for active incoming call signals and typing indicators
        viewModelScope.launch {
            while (isActive) {
                runCatching {
                    val calls = groupMediaRepo.fetchActiveCallSignals()
                    val incoming = calls.firstOrNull {
                        it.calleeUid == currentUserId && it.status == "ringing"
                    }
                    _activeIncomingCall.value = incoming
                    if (incoming != null && notifiedCallSignalIds.add(incoming.id)) {
                        _incomingNotifications.tryEmit(
                            IncomingNotif.IncomingCall(
                                signalId = incoming.id,
                                callerName = incoming.callerName.ifBlank { incoming.peerName },
                                callType = incoming.callType
                            )
                        )
                    }
                }
                val convId = _activeConversationId.value
                if (!convId.isNullOrBlank()) {
                    _typingEntries.value = groupMediaRepo.fetchTypingEntries(convId)
                        .filter { it.userId != currentUserId && it.state != "idle" }
                } else {
                    _typingEntries.value = emptyList()
                }
                delay(3000L)
            }
        }
    }

    val myProfile: StateFlow<UiState<UserProfile?>> = profileRepo.observeMyProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = extractApiRootError(error) ?: throw error
            emit(UiState.Error(friendlyUserErrorMessage(root, true)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicDirectory: StateFlow<List<PublicProfile>> = profileRepo.observePublicDirectory()
        .catch { error ->
            extractApiRootError(error) ?: throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedUsers: StateFlow<List<BlockedUser>> = profileRepo.observeBlockedUsers()
        .catch { error ->
            extractApiRootError(error) ?: throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val devices: StateFlow<List<LinkedDevice>> = profileRepo.observeDevices()
        .catch { error ->
            extractApiRootError(error) ?: throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val conversations: StateFlow<UiState<List<Conversation>>> = _retryTrigger
        .flatMapLatest {
            messagingRepo.observeConversations()
                .map<List<Conversation>, UiState<List<Conversation>>> { list ->
                    val openConvId = _activeConversationId.value
                    if (!conversationsInitialized) {
                        list.forEach { lastNotifiedMessageByConv[it.id] = "${it.updatedAt?.toMillis() ?: 0L}_${it.lastMessageText}" }
                        conversationsInitialized = true
                    } else {
                        list.forEach { conv ->
                            val sig = "${conv.updatedAt?.toMillis() ?: 0L}_${conv.lastMessageText}"
                            val prev = lastNotifiedMessageByConv[conv.id]
                            lastNotifiedMessageByConv[conv.id] = sig
                            val isFromOther = conv.lastMessageSenderUid.isNotBlank() &&
                                conv.lastMessageSenderUid != currentUserId &&
                                conv.lastMessageSenderUid != "system"
                            if (sig != prev && isFromOther && conv.id != openConvId && !conv.mutedFlag && conv.lastMessageText.isNotBlank()) {
                                _incomingNotifications.tryEmit(
                                    IncomingNotif.NewMessage(
                                        conversationId = conv.id,
                                        title = conv.title.ifBlank { "ديجيتال شات" },
                                        preview = conv.lastMessageText
                                    )
                                )
                            }
                        }
                    }
                    UiState.Success(list)
                }
                .catch { error ->
                    val root = extractApiRootError(error) ?: throw error
                    emit(UiState.Error(friendlyUserErrorMessage(root, true)))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeMessages: StateFlow<UiState<List<ChatMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                _retryTrigger.flatMapLatest {
                    messagingRepo.observeMessages(convId)
                        .map<List<ChatMessage>, UiState<List<ChatMessage>>> { msgs ->
                            if (msgs.any { it.senderUid != currentUserId && it.senderUid != "system" && !it.readBy.containsKey(currentUserId) }) {
                                viewModelScope.launch { messagingRepo.markConversationRead(convId) }
                            }
                            UiState.Success(msgs)
                        }
                        .catch { error ->
                            val root = extractApiRootError(error) ?: throw error
                            emit(UiState.Error(friendlyUserErrorMessage(root, true)))
                        }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val communities: StateFlow<UiState<List<Community>>> = _retryTrigger
        .flatMapLatest {
            communityRepo.observeCommunities()
                .map<List<Community>, UiState<List<Community>>> { UiState.Success(it) }
                .catch { error ->
                    val root = extractApiRootError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Failed to load communities"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val channels: StateFlow<UiState<List<Channel>>> = _retryTrigger
        .flatMapLatest {
            communityRepo.observeChannels()
                .map<List<Channel>, UiState<List<Channel>>> { UiState.Success(it) }
                .catch { error ->
                    val root = extractApiRootError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Failed to load channels"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeChannelPosts: StateFlow<UiState<List<ChannelPost>>> = _activeChannelId
        .flatMapLatest { chId ->
            if (chId.isNullOrBlank()) {
                flowOf<UiState<List<ChannelPost>>>(UiState.Success(emptyList()))
            } else {
                communityRepo.observeChannelPosts(chId)
                    .map<List<ChannelPost>, UiState<List<ChannelPost>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = extractApiRootError(error) ?: throw error
                        emit(UiState.Error(root.localizedMessage ?: "Failed to load posts"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val statuses: StateFlow<UiState<List<StatusUpdate>>> = _retryTrigger
        .flatMapLatest {
            communityRepo.observeStatuses()
                .map<List<StatusUpdate>, UiState<List<StatusUpdate>>> { UiState.Success(it) }
                .catch { error ->
                    val root = extractApiRootError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Failed to load statuses"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val callLogs: StateFlow<UiState<List<CallLog>>> = _retryTrigger
        .flatMapLatest {
            communityRepo.observeCallLogs()
                .map<List<CallLog>, UiState<List<CallLog>>> { UiState.Success(it) }
                .catch { error ->
                    val root = extractApiRootError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Failed to load call logs"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myReports: StateFlow<List<ModerationReport>> = moderationRepo.observeMyReports()
        .catch { error ->
            extractApiRootError(error) ?: throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminReports: StateFlow<UiState<List<ModerationReport>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<UiState<List<ModerationReport>>>(UiState.Success(emptyList()))
            } else {
                moderationRepo.observeAllReportsAdmin()
                    .map<List<ModerationReport>, UiState<List<ModerationReport>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = extractApiRootError(error) ?: throw error
                        emit(UiState.Error(root.localizedMessage ?: "Failed to load reports"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val adminUsers: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<UiState<List<UserProfile>>>(UiState.Success(emptyList()))
            } else {
                moderationRepo.observeAllUsersAdmin()
                    .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = extractApiRootError(error) ?: throw error
                        emit(UiState.Error(root.localizedMessage ?: "Failed to load users"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val adminLogs: StateFlow<UiState<List<AdminLog>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<UiState<List<AdminLog>>>(UiState.Success(emptyList()))
            } else {
                moderationRepo.observeAdminLogs()
                    .map<List<AdminLog>, UiState<List<AdminLog>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = extractApiRootError(error) ?: throw error
                        emit(UiState.Error(root.localizedMessage ?: "Failed to load audit logs"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private fun currentDisplayName(): String {
        val state = myProfile.value
        return if (state is UiState.Success) {
            state.data?.displayName?.ifBlank { "مستخدم" } ?: "مستخدم"
        } else "مستخدم"
    }

    fun openConversation(conversationId: String?) {
        val previous = _activeConversationId.value
        _activeConversationId.value = conversationId
        // Clear unread when leaving a chat AND when entering a chat
        if (!previous.isNullOrBlank() && previous != conversationId) {
            viewModelScope.launch { messagingRepo.markConversationRead(previous) }
        }
        if (!conversationId.isNullOrBlank()) {
            viewModelScope.launch { messagingRepo.markConversationRead(conversationId) }
        }
    }

    fun openChannel(channelId: String?) {
        _activeChannelId.value = channelId
    }

    fun createConversation(
        title: String,
        type: String,
        peerUid: String?,
        description: String,
        colorHex: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val members = if (!peerUid.isNullOrBlank()) listOf(peerUid) else emptyList()
            messagingRepo.createConversation(
                title = title,
                type = type,
                memberUids = members,
                description = description,
                avatarColorHex = colorHex
            ).onSuccess { id -> onCreated(id) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Create failed") }
        }
    }

    fun sendMessage(
        conversation: Conversation,
        body: String,
        kind: String = "text",
        replyToId: String? = null,
        replyToPreview: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String>? = null,
        mediaId: String = "",
        voiceDurationMs: Long = 0L,
        viewOnce: Boolean = false,
        forwarded: Boolean = false,
        pollAllowMultiple: Boolean = false,
        pollAnonymous: Boolean = false,
        pollExpiresAt: Long = 0L,
        existingClientMsgId: String = ""
    ) {
        val clientId = existingClientMsgId.ifBlank { UUID.randomUUID().toString() }
        viewModelScope.launch {
            messagingRepo.sendMessage(
                conversation = conversation,
                senderName = currentDisplayName(),
                body = body,
                kind = kind,
                replyToId = replyToId,
                replyToPreview = replyToPreview,
                pollQuestion = pollQuestion,
                pollOptions = pollOptions,
                clientMessageId = clientId,
                mediaId = mediaId,
                voiceDurationMs = voiceDurationMs,
                viewOnce = viewOnce,
                forwarded = forwarded,
                pollAllowMultiple = pollAllowMultiple,
                pollAnonymous = pollAnonymous,
                pollExpiresAt = pollExpiresAt
            ).onSuccess {
                _failedOutbox.value = _failedOutbox.value.filterNot { it.clientMessageId == clientId }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Send failed"
                _toastMessage.tryEmit(msg)
                if (kind == "text" && mediaId.isBlank()) {
                    val already = _failedOutbox.value.any { it.clientMessageId == clientId }
                    if (!already) {
                        _failedOutbox.value = _failedOutbox.value + PendingOutboxItem(
                            clientMessageId = clientId,
                            conversation = conversation,
                            body = body,
                            kind = kind,
                            replyToId = replyToId,
                            replyToPreview = replyToPreview,
                            error = msg
                        )
                    }
                }
            }
        }
    }

    fun retryOutboxItem(item: PendingOutboxItem) {
        _failedOutbox.value = _failedOutbox.value.filterNot { it.clientMessageId == item.clientMessageId }
        sendMessage(
            conversation = item.conversation,
            body = item.body,
            kind = item.kind,
            replyToId = item.replyToId,
            replyToPreview = item.replyToPreview,
            existingClientMsgId = item.clientMessageId
        )
    }

    fun dismissOutboxItem(clientMessageId: String) {
        _failedOutbox.value = _failedOutbox.value.filterNot { it.clientMessageId == clientMessageId }
    }

    fun uploadAndSendMedia(
        conversation: Conversation,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        kind: String,
        viewOnce: Boolean = false,
        durationMs: Long = 0L,
        caption: String = "",
        replyToId: String? = null,
        replyToPreview: String? = null,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val uploadRes = groupMediaRepo.uploadMedia(
                bytes = bytes,
                fileName = fileName,
                mimeType = mimeType,
                conversationId = conversation.id,
                viewOnce = viewOnce,
                durationMs = durationMs
            )
            uploadRes.onSuccess { uploaded ->
                val displayBody = caption.ifBlank {
                    when (kind) {
                        "image" -> if (viewOnce) "📷 View Once Photo" else "📷 $fileName"
                        "voice", "audio" -> "🎤 Voice message"
                        else -> "📎 $fileName"
                    }
                }
                sendMessage(
                    conversation = conversation,
                    body = displayBody,
                    kind = kind,
                    replyToId = replyToId,
                    replyToPreview = replyToPreview,
                    mediaId = uploaded.id,
                    voiceDurationMs = durationMs,
                    viewOnce = viewOnce
                )
                onDone(Result.success(Unit))
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Media upload failed")
                onDone(Result.failure(err))
            }
        }
    }

    suspend fun downloadMedia(mediaId: String): Result<Pair<ByteArray, String>> =
        groupMediaRepo.downloadMedia(mediaId)

    fun toggleStarMessage(conversationId: String, messageId: String, starred: Boolean) {
        viewModelScope.launch {
            messagingRepo.toggleStarMessage(conversationId, messageId, starred)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Star update failed") }
        }
    }

    fun toggleKeepMessage(conversationId: String, messageId: String, kept: Boolean) {
        viewModelScope.launch {
            messagingRepo.toggleKeepMessage(conversationId, messageId, kept)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Keep update failed") }
        }
    }

    fun editPollQuestion(conversationId: String, messageId: String, newQuestion: String) {
        viewModelScope.launch {
            messagingRepo.editPollQuestion(conversationId, messageId, newQuestion)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Poll edit failed") }
        }
    }

    fun editMessage(conversationId: String, messageId: String, newBody: String) {
        viewModelScope.launch {
            messagingRepo.editMessage(conversationId, messageId, newBody)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Edit failed") }
        }
    }

    fun deleteMessageForAll(conversationId: String, messageId: String) {
        viewModelScope.launch {
            messagingRepo.deleteMessageForAll(conversationId, messageId)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun togglePinMessage(conversationId: String, messageId: String, pinned: Boolean) {
        viewModelScope.launch {
            messagingRepo.togglePinMessage(conversationId, messageId, pinned)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Pin failed") }
        }
    }

    fun reactToMessage(conversationId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            messagingRepo.reactToMessage(conversationId, message, emoji)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Reaction failed") }
        }
    }

    fun updateConversationFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        archived: Boolean? = null,
        favorite: Boolean? = null
    ) {
        viewModelScope.launch {
            messagingRepo.updateConversationFlags(conversationId, pinned, muted, archived, favorite)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            messagingRepo.deleteConversation(conversationId)
                .onSuccess { if (_activeConversationId.value == conversationId) _activeConversationId.value = null }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun voteOnPoll(conversationId: String, message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            messagingRepo.voteOnPoll(conversationId, message, optionIndex)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Vote failed") }
        }
    }

    fun markConversationRead(conversationId: String) {
        viewModelScope.launch {
            messagingRepo.markConversationRead(conversationId)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun updateConversationSettings(
        conversationId: String,
        disappearingHours: Long,
        onlyAdminsPost: Boolean,
        description: String,
        successMsg: String,
        requireApproval: Boolean? = null,
        onlyAdminsAddMembers: Boolean? = null,
        allowAllMentionAdminsOnly: Boolean? = null,
        title: String? = null
    ) {
        viewModelScope.launch {
            messagingRepo.updateConversationSettings(
                conversationId = conversationId,
                disappearingHours = disappearingHours,
                onlyAdminsPost = onlyAdminsPost,
                description = description,
                requireApproval = requireApproval,
                onlyAdminsAddMembers = onlyAdminsAddMembers,
                allowAllMentionAdminsOnly = allowAllMentionAdminsOnly,
                title = title
            )
                .onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun joinByInviteCode(code: String, successMsg: String, onJoined: (String, String) -> Unit) {
        viewModelScope.launch {
            messagingRepo.joinByInviteCode(code)
                .onSuccess { (type, id) ->
                    _toastMessage.tryEmit(successMsg)
                    onJoined(type, id)
                }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Invalid invite code") }
        }
    }

    fun createCommunity(name: String, description: String, announcement: String, colorHex: String) {
        viewModelScope.launch {
            communityRepo.createCommunity(name, description, announcement, colorHex)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Create community failed") }
        }
    }

    fun updateCommunityAnnouncement(communityId: String, announcement: String, successMsg: String) {
        viewModelScope.launch {
            communityRepo.updateCommunityAnnouncement(communityId, announcement)
                .onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun createChannel(name: String, description: String, category: String, colorHex: String) {
        viewModelScope.launch {
            communityRepo.createChannel(name, description, category, colorHex)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Create channel failed") }
        }
    }

    fun toggleFollowChannel(channel: Channel) {
        viewModelScope.launch {
            communityRepo.toggleFollowChannel(channel)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Follow update failed") }
        }
    }

    fun publishChannelPost(channelId: String, body: String) {
        viewModelScope.launch {
            communityRepo.publishChannelPost(channelId, currentDisplayName(), body)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Publish failed") }
        }
    }

    fun reactToChannelPost(channelId: String, postId: String) {
        viewModelScope.launch {
            communityRepo.reactToChannelPost(channelId, postId)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Reaction failed") }
        }
    }

    fun deleteChannelPost(channelId: String, postId: String) {
        viewModelScope.launch {
            communityRepo.deleteChannelPost(channelId, postId)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun postStatus(caption: String, bgColorHex: String, privacy: String) {
        viewModelScope.launch {
            communityRepo.postStatus(currentDisplayName(), caption, bgColorHex, privacy)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Status post failed") }
        }
    }

    fun markStatusViewed(status: StatusUpdate, addReaction: Boolean) {
        viewModelScope.launch {
            communityRepo.markStatusViewedAndReact(status, addReaction)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Status update failed") }
        }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch {
            communityRepo.deleteStatus(statusId)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun logCallAttempt(peerName: String, callType: String) {
        viewModelScope.launch {
            communityRepo.logCallAttempt(peerName, callType)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Log call failed") }
        }
    }

    fun deleteCallLog(callId: String) {
        viewModelScope.launch {
            communityRepo.deleteCallLog(callId)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun startLiveKitCall(peerName: String, callType: String, roomName: String = "", peerUid: String = "") {
        val cleanType = if (callType == "video") "video" else "voice"
        val cleanPeer = peerName.trim().ifBlank { "مكالمة" }
        val resolvedRoom = roomName.ifBlank { "dc-${System.currentTimeMillis().toString(36)}" }
        _activeCall.value = ActiveCallState(
            peerName = cleanPeer,
            callType = cleanType,
            roomName = resolvedRoom,
            isConnecting = true,
            isLiveKitReady = false
        )
        viewModelScope.launch {
            // Also notify the peer immediately via call signaling so they receive the ringing overlay
            if (peerUid.isNotBlank()) {
                runCatching {
                    groupMediaRepo.sendCallSignal(
                        action = "start",
                        peerUid = peerUid,
                        peerName = cleanPeer,
                        callType = cleanType,
                        roomName = resolvedRoom
                    )
                }
            }
            val result: Result<LiveKitTokenResponse> = communityRepo.requestLiveKitToken(
                peerName = cleanPeer,
                callType = cleanType,
                roomName = resolvedRoom,
                peerUid = peerUid,
                logCall = true
            )
            result.onSuccess { info ->
                _activeCall.value = ActiveCallState(
                    peerName = cleanPeer,
                    callType = info.callType,
                    roomName = info.roomName,
                    liveKitUrl = info.url,
                    liveKitToken = info.token,
                    isConnecting = false,
                    isLiveKitReady = true
                )
            }.onFailure { err ->
                communityRepo.logCallAttempt(cleanPeer, cleanType)
                val friendly = friendlyUserErrorMessage(err, true)
                _activeCall.value = ActiveCallState(
                    peerName = cleanPeer,
                    callType = cleanType,
                    roomName = resolvedRoom,
                    isConnecting = false,
                    isLiveKitReady = false,
                    statusNote = if (friendly.contains("LiveKit", true) || friendly.isBlank()) {
                        "جارٍ رنين الطرف الآخر — خدمة الصوت المباشر قيد التجهيز حالياً."
                    } else {
                        friendly
                    }
                )
            }
        }
    }

    fun endActiveCall() {
        _activeCall.value = null
    }

    fun updateProfile(displayName: String, username: String, bio: String, colorHex: String, successMsg: String) {
        viewModelScope.launch {
            profileRepo.updateProfile(displayName, username, bio, colorHex)
                .onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Profile update failed") }
        }
    }

    fun updatePrivacy(
        lastSeen: String,
        photo: String,
        about: String,
        readReceipts: Boolean,
        groups: String,
        silenceUnknownCalls: Boolean,
        discoverable: Boolean,
        successMsg: String
    ) {
        viewModelScope.launch {
            profileRepo.updatePrivacy(lastSeen, photo, about, readReceipts, groups, silenceUnknownCalls, discoverable)
                .onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Privacy update failed") }
        }
    }

    fun blockUser(targetUid: String, displayName: String) {
        viewModelScope.launch {
            profileRepo.blockUser(targetUid, displayName)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Block failed") }
        }
    }

    fun unblockUser(blockedUid: String) {
        viewModelScope.launch {
            profileRepo.unblockUser(blockedUid)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Unblock failed") }
        }
    }

    fun linkNewDevice(deviceName: String) {
        viewModelScope.launch {
            profileRepo.linkNewDeviceSession(deviceName)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Device link failed") }
        }
    }

    fun revokeDevice(deviceId: String) {
        viewModelScope.launch {
            profileRepo.revokeDevice(deviceId)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Revoke failed") }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String,
        attachedSnippet: String?,
        successMsg: String
    ) {
        viewModelScope.launch {
            moderationRepo.submitReport(
                reporterName = currentDisplayName(),
                targetType = targetType,
                targetId = targetId,
                targetLabel = targetLabel,
                reason = reason,
                details = details,
                attachedSnippet = attachedSnippet
            ).onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Report failed") }
        }
    }

    fun resolveReportAdmin(reportId: String, newStatus: String, decisionNote: String) {
        viewModelScope.launch {
            moderationRepo.resolveReportAdmin(reportId, newStatus, decisionNote)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun updateUserStatusAdmin(targetUid: String, newStatus: String, reasonNote: String) {
        viewModelScope.launch {
            moderationRepo.updateUserAccountStatusAdmin(targetUid, newStatus, reasonNote)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun toggleChannelVerifiedAdmin(channelId: String, verified: Boolean) {
        viewModelScope.launch {
            moderationRepo.toggleChannelVerifiedAdmin(channelId, verified)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun deleteChannelAdmin(channelId: String, successMsg: String) {
        viewModelScope.launch {
            moderationRepo.deleteChannelAdmin(channelId)
                .onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete channel failed") }
        }
    }

    fun deleteUserAdmin(targetUid: String, successMsg: String) {
        viewModelScope.launch {
            moderationRepo.deleteUserAdmin(targetUid)
                .onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete user failed") }
        }
    }

    fun sendEmailInvite(toEmail: String, inviteCode: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onResult(profileRepo.sendEmailInvite(toEmail, inviteCode))
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, successMsg: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            profileRepo.changePassword(currentPassword, newPassword)
                .onSuccess {
                    _toastMessage.tryEmit(successMsg)
                    onDone(true)
                }
                .onFailure {
                    _toastMessage.tryEmit(it.localizedMessage ?: "Password update failed")
                    onDone(false)
                }
        }
    }

    // ---- Typing, Group Management, Events, Calls, Voice Chats, Link QR, Search, Channel Stats, Export/Delete ----
    fun sendTypingState(conversationId: String, state: String) {
        viewModelScope.launch { groupMediaRepo.sendTypingState(conversationId, state) }
    }

    suspend fun fetchGroupDetails(conversationId: String): Result<Triple<Conversation, List<GroupMemberInfo>, Int>> =
        groupMediaRepo.fetchGroupDetails(conversationId)

    suspend fun addGroupMember(conversationId: String, userId: String): Result<Unit> =
        groupMediaRepo.addGroupMember(conversationId, userId)

    suspend fun removeGroupMember(conversationId: String, userId: String): Result<Unit> =
        groupMediaRepo.removeGroupMember(conversationId, userId)

    suspend fun setMemberAdmin(conversationId: String, userId: String, isAdmin: Boolean): Result<Unit> =
        groupMediaRepo.setMemberAdmin(conversationId, userId, isAdmin)

    suspend fun setMyMemberTag(conversationId: String, tag: String): Result<String> =
        groupMediaRepo.setMyMemberTag(conversationId, tag)

    suspend fun rotateInviteCode(conversationId: String): Result<String> =
        groupMediaRepo.rotateInviteCode(conversationId)

    suspend fun fetchJoinRequests(conversationId: String): Result<List<JoinRequest>> =
        groupMediaRepo.fetchJoinRequests(conversationId)

    suspend fun decideJoinRequest(conversationId: String, requestId: String, approve: Boolean): Result<Unit> =
        groupMediaRepo.decideJoinRequest(conversationId, requestId, approve)

    suspend fun fetchConversationGallery(conversationId: String): Result<Pair<List<ChatMessage>, List<String>>> =
        groupMediaRepo.fetchConversationGallery(conversationId)

    suspend fun fetchEvents(conversationId: String): Result<List<ChatEvent>> =
        groupMediaRepo.fetchEvents(conversationId)

    suspend fun createEvent(
        conversationId: String,
        title: String,
        desc: String,
        location: String,
        startsAt: Long,
        allowGuests: Boolean
    ): Result<ChatEvent> = groupMediaRepo.createEvent(conversationId, title, desc, location, startsAt, allowGuests)

    suspend fun rsvpEvent(conversationId: String, eventId: String, status: String): Result<Unit> =
        groupMediaRepo.rsvpEvent(conversationId, eventId, status)

    suspend fun deleteEvent(conversationId: String, eventId: String): Result<Unit> =
        groupMediaRepo.deleteEvent(conversationId, eventId)

    fun startCallSignal(peerUid: String, peerName: String, callType: String, roomName: String) {
        viewModelScope.launch {
            groupMediaRepo.sendCallSignal(
                action = "start",
                peerUid = peerUid,
                peerName = peerName,
                callType = callType,
                roomName = roomName
            )
        }
    }

    fun respondCallSignal(signal: CallSignal, action: String) {
        viewModelScope.launch {
            groupMediaRepo.sendCallSignal(
                action = action,
                signalId = signal.id,
                peerUid = signal.callerUid,
                peerName = signal.callerName,
                callType = signal.callType,
                roomName = signal.roomName
            )
            _activeIncomingCall.value = null
            if (action == "accept") {
                startLiveKitCall(signal.callerName.ifBlank { signal.peerName }, signal.callType, signal.roomName, signal.callerUid)
            }
        }
    }

    suspend fun fetchVoiceChat(conversationId: String): VoiceChatState? =
        groupMediaRepo.fetchVoiceChat(conversationId)

    suspend fun voiceChatAction(conversationId: String, action: String): Result<VoiceChatState?> =
        groupMediaRepo.voiceChatAction(conversationId, action)

    suspend fun createLinkChallenge(): Result<LinkChallenge> =
        groupMediaRepo.createLinkChallenge()

    suspend fun approveLinkCode(codeOrPayload: String): Result<String> =
        groupMediaRepo.approveLinkCode(codeOrPayload)

    suspend fun globalSearch(query: String): Result<GlobalSearchResult> =
        groupMediaRepo.globalSearch(query)

    suspend fun fetchChannelStats(channelId: String): Result<ChannelStats> =
        groupMediaRepo.fetchChannelStats(channelId)

    fun togglePinChannelPost(channelId: String, postId: String, pinned: Boolean) {
        viewModelScope.launch {
            groupMediaRepo.togglePinChannelPost(channelId, postId, pinned)
                .onFailure { _toastMessage.tryEmit(com.example.core.friendlyUserErrorMessage(it, true)) }
        }
    }

    suspend fun exportMyDataJson(): Result<String> =
        groupMediaRepo.exportMyDataJson()

    suspend fun deleteMyAccount(password: String): Result<String> =
        groupMediaRepo.deleteMyAccount(password)
}
