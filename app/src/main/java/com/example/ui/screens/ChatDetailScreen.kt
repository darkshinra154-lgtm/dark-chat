package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import com.example.core.SecurityUtils
import com.example.data.ChatDraftStore
import com.example.data.ChatEvent
import com.example.data.ChatMessage
import com.example.data.ChatThemePreset
import com.example.data.Conversation
import com.example.data.GroupMemberInfo
import com.example.data.JoinRequest
import com.example.data.PublicProfile
import com.example.data.TypingEntry
import com.example.data.UiState
import com.example.data.VoiceChatState
import com.example.data.ChatNotificationPref
import com.example.data.WorkspaceCodecs
import com.example.ui.PendingOutboxItem
import com.example.ui.components.ChatExportDialog
import com.example.ui.components.ChatNotificationsDialog
import com.example.ui.components.ChatThemePickerDialog
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.SharedMediaGalleryDialog
import com.example.ui.components.StickerArtwork
import com.example.ui.components.VoiceMessageBubble
import com.example.ui.components.VoiceRecorderBar
import com.example.ui.components.WhatsAppBubbleShape
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.formatMessageText
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import androidx.compose.ui.graphics.luminance
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    conversation: Conversation,
    allConversations: List<Conversation>,
    messagesState: UiState<List<ChatMessage>>,
    currentUserId: String,
    isAr: Boolean,
    onBack: () -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onSendMessage: (body: String, kind: String, replyToId: String?, replyPreview: String?) -> Unit,
    onForwardMessage: (targetConversation: Conversation, body: String) -> Unit,
    onSendPoll: (question: String, options: List<String>) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onEditMessage: (messageId: String, newBody: String) -> Unit,
    onDeleteMessageForAll: (messageId: String) -> Unit,
    onTogglePinMessage: (messageId: String, pinned: Boolean) -> Unit,
    onReact: (ChatMessage, String) -> Unit,
    onUpdateConversationSettings: (disappearingHours: Long, onlyAdminsPost: Boolean, description: String) -> Unit,
    onReportMessage: (ChatMessage) -> Unit,
    onRetry: () -> Unit,
    directory: List<PublicProfile> = emptyList(),
    typingEntries: List<TypingEntry> = emptyList(),
    failedOutbox: List<PendingOutboxItem> = emptyList(),
    onRetryOutbox: (PendingOutboxItem) -> Unit = {},
    onDismissOutbox: (String) -> Unit = {},
    onTypingState: (String) -> Unit = {},
    onUploadMedia: (bytes: ByteArray, fileName: String, mimeType: String, kind: String, viewOnce: Boolean, durationMs: Long) -> Unit = { _, _, _, _, _, _ -> },
    onDownloadMedia: suspend (String) -> Result<Pair<ByteArray, String>> = { Result.failure(Exception("Unavailable")) },
    onToggleStarMessage: (messageId: String, starred: Boolean) -> Unit = { _, _ -> },
    onToggleKeepMessage: (messageId: String, kept: Boolean) -> Unit = { _, _ -> },
    onSendPollEnhanced: (question: String, options: List<String>, allowMultiple: Boolean, anonymous: Boolean, expiresAt: Long) -> Unit = { q, opts, _, _, _ -> onSendPoll(q, opts) },
    onEditPollQuestion: (messageId: String, newQuestion: String) -> Unit = { _, _ -> },
    onLoadGroupDetails: suspend () -> Result<Triple<Conversation, List<GroupMemberInfo>, Int>> = { Result.failure(Exception("Unavailable")) },
    onLoadJoinRequests: suspend () -> Result<List<JoinRequest>> = { Result.failure(Exception("Unavailable")) },
    onDecideJoinRequest: suspend (String, Boolean) -> Result<Unit> = { _, _ -> Result.failure(Exception("Unavailable")) },
    onAddGroupMember: suspend (String) -> Result<Unit> = { Result.failure(Exception("Unavailable")) },
    onRemoveGroupMember: suspend (String) -> Result<Unit> = { Result.failure(Exception("Unavailable")) },
    onSetGroupAdmin: suspend (String, Boolean) -> Result<Unit> = { _, _ -> Result.failure(Exception("Unavailable")) },
    onSetMyMemberTag: suspend (String) -> Result<String> = { Result.failure(Exception("Unavailable")) },
    onRotateInvite: suspend () -> Result<String> = { Result.failure(Exception("Unavailable")) },
    onUpdateGroupSettingsFull: (Long, Boolean, Boolean, Boolean, Boolean, String) -> Unit = { d, oap, _, _, _, desc -> onUpdateConversationSettings(d, oap, desc) },
    onLoadGallery: suspend () -> Result<Pair<List<ChatMessage>, List<String>>> = { Result.failure(Exception("Unavailable")) },
    onLoadEvents: suspend () -> Result<List<ChatEvent>> = { Result.failure(Exception("Unavailable")) },
    onCreateEvent: suspend (String, String, String, Long, Boolean) -> Result<ChatEvent> = { _, _, _, _, _ -> Result.failure(Exception("Unavailable")) },
    onRsvpEvent: suspend (String, String) -> Result<Unit> = { _, _ -> Result.failure(Exception("Unavailable")) },
    onDeleteEvent: suspend (String) -> Result<Unit> = { Result.failure(Exception("Unavailable")) },
    onFetchVoiceChat: suspend () -> VoiceChatState? = { null },
    onVoiceChatAction: suspend (String) -> Result<VoiceChatState?> = { Result.failure(Exception("Unavailable")) },
    onJoinVoiceChatRoom: (String) -> Unit = { onStartVoiceCall() },
    onSummarizeChat: suspend () -> Result<String> = { Result.failure(Exception("Unavailable")) },
    onOpenStickers: (() -> Unit)? = null,
    enterIsSend: Boolean = false,
    chatThemeKey: String = "classic",
    onChangeChatTheme: (String) -> Unit = {},
    chatNotificationPref: ChatNotificationPref = ChatNotificationPref(conversation.id),
    onSaveChatNotificationPref: (ChatNotificationPref) -> Unit = {},
    reactionPalette: List<String> = WorkspaceCodecs.DEFAULT_REACTIONS,
    isRestrictedChat: Boolean = false,
    isTrustedChat: Boolean = false,
    onToggleRestrictedChat: (Boolean) -> Unit = {},
    onToggleTrustedChat: (Boolean) -> Unit = {},
    onAddTaskFromMessage: (ChatMessage) -> Unit = {},
    compactBubbles: Boolean = false,
    onOpenSnippets: () -> Unit = {},
    pendingComposerInsert: String? = null,
    onConsumedComposerInsert: () -> Unit = {}
) {
    BackHandler { onBack() }

    val strings = LocalStrings.current
    val context = LocalContext.current
    val extras = DarkChatThemeDefaults.colors
    val scope = rememberCoroutineScope()

    var composerText by remember(conversation.id) {
        mutableStateOf(ChatDraftStore.getDraft(context, conversation.id))
    }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    LaunchedEffect(conversation.id, composerText, editingMessage) {
        if (editingMessage == null) {
            ChatDraftStore.saveDraft(context, conversation.id, composerText)
        }
    }
    LaunchedEffect(pendingComposerInsert) {
        if (!pendingComposerInsert.isNullOrBlank()) {
            composerText = if (composerText.isBlank()) pendingComposerInsert else "$composerText\n$pendingComposerInsert"
            onConsumedComposerInsert()
        }
    }
    var editingPollMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var messageInfoTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var viewingMediaMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showContactPickerDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showGroupInfoScreen by remember { mutableStateOf(false) }
    var showEventsSheet by remember { mutableStateOf(false) }
    var showQuickReplies by remember { mutableStateOf(false) }
    var showChatThemeDialog by remember { mutableStateOf(false) }
    var showMediaGalleryDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showExportChatDialog by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    val activeChatTheme = remember(chatThemeKey) { ChatThemePreset.byKey(chatThemeKey) }
    val isDarkChatTheme = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val customSentBubble = remember(activeChatTheme, isDarkChatTheme) {
        if (activeChatTheme.key == "classic") null
        else parseHexColor(if (isDarkChatTheme) activeChatTheme.sentDarkHex else activeChatTheme.sentLightHex)
    }
    val customCanvasColor = remember(activeChatTheme, isDarkChatTheme) {
        if (activeChatTheme.key == "classic") null
        else parseHexColor(if (isDarkChatTheme) activeChatTheme.canvasDarkHex else activeChatTheme.canvasLightHex)
    }
    var searchQuery by remember { mutableStateOf("") }
    var searchMatchPos by remember(searchQuery, showSearchBar) { mutableIntStateOf(0) }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showStarredOnly by remember { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var pendingViewOncePhoto by remember { mutableStateOf(false) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var pinnedIndex by remember(conversation.id) { mutableIntStateOf(0) }
    var activeVoiceChat by remember(conversation.id) { mutableStateOf<VoiceChatState?>(null) }
    var voiceChatBusy by remember { mutableStateOf(false) }
    var showSummaryDialog by remember { mutableStateOf(false) }
    var summaryText by remember { mutableStateOf("") }
    var summaryError by remember { mutableStateOf<String?>(null) }
    var summaryLoading by remember { mutableStateOf(false) }

    LaunchedEffect(conversation.id, conversation.conversationType) {
        if (conversation.conversationType != "direct") {
            while (true) {
                activeVoiceChat = onFetchVoiceChat()
                delay(12_000L)
            }
        }
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1400L)
            highlightedMessageId = null
        }
    }

    // Helper to read bytes & metadata from content URI safely on IO dispatcher
    fun readUriAndSend(uri: Uri, kind: String, viewOnce: Boolean) {
        scope.launch {
            val pair = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = context.contentResolver
                    val mime = cr.getType(uri) ?: if (kind == "image") "image/jpeg" else "application/octet-stream"
                    var fileName = if (kind == "image") "photo.jpg" else "document"
                    cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) fileName = c.getString(idx) ?: fileName
                        }
                    }
                    val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    Triple(bytes, fileName, mime)
                }.getOrNull()
            }
            if (pair == null || pair.first.isEmpty()) {
                Toast.makeText(context, if (isAr) "تعذر قراءة الملف." else "Could not read file.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (pair.first.size > 15 * 1024 * 1024) {
                Toast.makeText(context, if (isAr) "الحد الأقصى لحجم الملف 15 ميجابايت." else "Max file size is 15 MB.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            onUploadMedia(pair.first, pair.second, pair.third, kind, viewOnce, 0L)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val vo = pendingViewOncePhoto
        pendingViewOncePhoto = false
        if (uri != null) readUriAndSend(uri, "image", vo)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) readUriAndSend(uri, "document", false)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isRecordingVoice = true
            onTypingState("recording")
        } else {
            Toast.makeText(
                context,
                if (isAr) "يلزم إذن الميكروفون لتسجيل الرسائل الصوتية." else "Microphone permission is required for voice messages.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Typing indicator heartbeat
    LaunchedEffect(composerText) {
        if (composerText.isNotBlank()) {
            onTypingState("typing")
            delay(4000L)
            onTypingState("idle")
        }
    }

    // Full-screen Group Info screen
    if (showGroupInfoScreen) {
        GroupInfoScreen(
            conversation = conversation,
            currentUserId = currentUserId,
            directory = directory,
            isAr = isAr,
            onBack = { showGroupInfoScreen = false },
            onLoadDetails = onLoadGroupDetails,
            onLoadJoinRequests = onLoadJoinRequests,
            onDecideJoinRequest = onDecideJoinRequest,
            onAddMember = onAddGroupMember,
            onRemoveMember = onRemoveGroupMember,
            onSetAdmin = onSetGroupAdmin,
            onSetMyTag = onSetMyMemberTag,
            onRotateInvite = onRotateInvite,
            onUpdateSettings = onUpdateGroupSettingsFull,
            onLoadGallery = onLoadGallery,
            onOpenMedia = { msg ->
                showGroupInfoScreen = false
                viewingMediaMessage = msg
            }
        )
        return
    }

    val listState = rememberLazyListState()
    val allMessages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val starredCount = allMessages.count { currentUserId in it.starredBy && !it.deletedForAll }
    val displayedMessages by remember(allMessages, searchQuery, showSearchBar, showStarredOnly, currentUserId) {
        derivedStateOf {
            val base = if (showStarredOnly) allMessages.filter { currentUserId in it.starredBy && !it.deletedForAll } else allMessages
            val q = if (showSearchBar) searchQuery.trim().lowercase() else ""
            if (q.isEmpty()) base
            else base.filter {
                !it.deletedForAll && (
                    it.body.lowercase().contains(q) ||
                        it.pollQuestion.lowercase().contains(q) ||
                        it.senderName.lowercase().contains(q)
                    )
            }
        }
    }
    val pinnedMessages = remember(allMessages) {
        allMessages.filter { it.pinnedFlag && !it.deletedForAll }.reversed()
    }
    val pinnedMessage = pinnedMessages.getOrNull(if (pinnedMessages.isEmpty()) 0 else pinnedIndex % pinnedMessages.size)
    val directPeer = remember(conversation, currentUserId, directory) {
        if (conversation.conversationType == "direct") {
            val peerUid = conversation.memberUids.firstOrNull { it != currentUserId }
            directory.firstOrNull { it.userId == peerUid || it.id == peerUid }
        } else null
    }
    val isPeerOnline = directPeer?.onlineState == "online"
    val showScrollDown by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            displayedMessages.isNotEmpty() && lastVisible < displayedMessages.lastIndex - 1
        }
    }
    val isConvAdmin = currentUserId in conversation.adminUids || conversation.creatorUid == currentUserId
    val canPost = !conversation.onlyAdminsPost || isConvAdmin || conversation.conversationType == "direct"
    val convOutbox = failedOutbox.filter { it.conversation.id == conversation.id }

    LaunchedEffect(allMessages.size) {
        if (allMessages.isNotEmpty() && !showSearchBar && !showStarredOnly) {
            listState.animateScrollToItem(allMessages.lastIndex)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showGroupInfoScreen = true }
                                .padding(end = 6.dp)
                        ) {
                            InitialsAvatar(
                                name = conversation.title,
                                colorHex = conversation.avatarColorHex,
                                size = 38.dp,
                                onlineDot = isPeerOnline
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = conversation.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val typingLabel = typingEntries.firstOrNull()?.let { entry ->
                                        if (entry.state == "recording") {
                                            if (isAr) "${entry.name} يسجل صوتية..." else "${entry.name} recording audio..."
                                        } else {
                                            if (isAr) "${entry.name} يكتب..." else "${entry.name} typing..."
                                        }
                                    }
                                    val subtitleText = typingLabel ?: when {
                                        conversation.conversationType == "direct" && isPeerOnline -> if (isAr) "متصل الآن" else "Online"
                                        conversation.conversationType == "direct" -> if (isAr) "اضغط للمعلومات والوسائط" else "Tap for info & media"
                                        else -> "${conversation.memberUids.size} ${strings.membersLabel}"
                                    }
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (typingLabel != null || isPeerOnline) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (conversation.disappearingHours > 0L) {
                                        Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text("${conversation.disappearingHours}h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (conversation.mutedFlag || chatNotificationPref.isMutedNow()) {
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsOff,
                                            contentDescription = if (isAr) "الإشعارات مكتومة" else "Muted",
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isRestrictedChat) {
                                        Icon(
                                            imageVector = Icons.Outlined.Shield,
                                            contentDescription = if (isAr) "محادثة مقيدة" else "Restricted chat",
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    } else if (isTrustedChat) {
                                        Icon(
                                            imageVector = Icons.Outlined.VerifiedUser,
                                            contentDescription = if (isAr) "جهة موثوقة" else "Trusted sender",
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        // Authentic WhatsApp LiveKit Video & Voice Call Buttons
                        IconButton(
                            onClick = onStartVideoCall,
                            modifier = Modifier.testTag("chat_video_call_button")
                        ) {
                            Icon(Icons.Outlined.Videocam, contentDescription = "Video Call")
                        }
                        IconButton(
                            onClick = onStartVoiceCall,
                            modifier = Modifier.testTag("chat_voice_call_button")
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = "Voice Call")
                        }
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Menu")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.searchMessagesHint) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                    onClick = {
                                        showSearchBar = !showSearchBar
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "تلخيص المحادثة (Gemini AI)" else "Summarize chat (Gemini AI)") },
                                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary) },
                                    modifier = Modifier.testTag("chat_summarize_ai_menu_item"),
                                    onClick = {
                                        showOverflowMenu = false
                                        showSummaryDialog = true
                                        summaryText = ""
                                        summaryError = null
                                        summaryLoading = true
                                        scope.launch {
                                            onSummarizeChat()
                                                .onSuccess { summaryText = it }
                                                .onFailure { err ->
                                                    summaryError = err.localizedMessage
                                                        ?: if (isAr) "تعذر تلخيص المحادثة." else "Could not summarize chat."
                                                }
                                            summaryLoading = false
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (showStarredOnly) (if (isAr) "عرض كل الرسائل" else "All messages") else (if (isAr) "الرسائل المميزة بنجمة ($starredCount)" else "Starred ($starredCount)")) },
                                    leadingIcon = { Icon(Icons.Rounded.Star, null, tint = extras.warning) },
                                    onClick = {
                                        showStarredOnly = !showStarredOnly
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "الفعاليات" else "Events") },
                                    leadingIcon = { Icon(Icons.Outlined.CalendarMonth, null) },
                                    onClick = {
                                        showEventsSheet = true
                                        showOverflowMenu = false
                                    }
                                )
                                if (conversation.conversationType != "direct") {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (activeVoiceChat?.active == true) {
                                                    if (isAr) "انضمام للمحادثة الصوتية" else "Join Voice Chat"
                                                } else {
                                                    if (isAr) "بدء محادثة صوتية جماعية" else "Start Voice Chat"
                                                }
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.primary) },
                                        onClick = {
                                            showOverflowMenu = false
                                            if (!voiceChatBusy) {
                                                voiceChatBusy = true
                                                scope.launch {
                                                    val act = if (activeVoiceChat?.active == true) "join" else "start"
                                                    onVoiceChatAction(act)
                                                        .onSuccess { vc ->
                                                            activeVoiceChat = vc
                                                            vc?.roomName?.takeIf { it.isNotBlank() }?.let(onJoinVoiceChatRoom)
                                                        }
                                                        .onFailure { err ->
                                                            Toast.makeText(context, err.localizedMessage ?: "Failed", Toast.LENGTH_SHORT).show()
                                                        }
                                                    voiceChatBusy = false
                                                }
                                            }
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(strings.pollTitle) },
                                    leadingIcon = { Icon(Icons.Outlined.Poll, null) },
                                    onClick = {
                                        showPollDialog = true
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "تصدير المحادثة" else "Export chat") },
                                    leadingIcon = { Icon(Icons.Outlined.Description, null) },
                                    modifier = Modifier.testTag("chat_export_menu_item"),
                                    onClick = {
                                        showOverflowMenu = false
                                        if (isRestrictedChat) {
                                            Toast.makeText(
                                                context,
                                                if (isAr) "المحادثة مقيدة — التصدير معطّل لحماية الخصوصية"
                                                else "Restricted chat — export is disabled",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            showExportChatDialog = true
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isRestrictedChat) (if (isAr) "إلغاء تقييد المحادثة" else "Disable restricted mode")
                                            else (if (isAr) "تقييد المحادثة (منع التصدير)" else "Restrict chat (block export)")
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Shield,
                                            null,
                                            tint = if (isRestrictedChat) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    modifier = Modifier.testTag("chat_restrict_menu_item"),
                                    onClick = {
                                        onToggleRestrictedChat(!isRestrictedChat)
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isTrustedChat) (if (isAr) "إزالة من الموثوقين" else "Remove trusted badge")
                                            else (if (isAr) "تمييز كجهة موثوقة" else "Mark sender trusted")
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.VerifiedUser,
                                            null,
                                            tint = if (isTrustedChat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    modifier = Modifier.testTag("chat_trust_menu_item"),
                                    onClick = {
                                        onToggleTrustedChat(!isTrustedChat)
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "إشعارات المحادثة والكتم" else "Notifications & mute") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (chatNotificationPref.isMutedNow()) Icons.Outlined.NotificationsOff else Icons.Outlined.NotificationsActive,
                                            contentDescription = null
                                        )
                                    },
                                    modifier = Modifier.testTag("chat_notifications_menu_item"),
                                    onClick = {
                                        showNotificationsDialog = true
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "الوسائط والروابط والمستندات" else "Media, links & docs") },
                                    leadingIcon = { Icon(Icons.Outlined.PermMedia, null) },
                                    modifier = Modifier.testTag("chat_media_gallery_menu_item"),
                                    onClick = {
                                        showMediaGalleryDialog = true
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "سمة المحادثة" else "Chat theme") },
                                    leadingIcon = { Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.primary) },
                                    modifier = Modifier.testTag("chat_theme_menu_item"),
                                    onClick = {
                                        showChatThemeDialog = true
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.chatInfoTitle) },
                                    leadingIcon = { Icon(Icons.Outlined.Info, null) },
                                    onClick = {
                                        showGroupInfoScreen = true
                                        showOverflowMenu = false
                                    }
                                )
                            }
                        }
                    }
                )
                WhatsAppHairlineDivider()
                AnimatedVisibility(visible = showSearchBar) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                strings.searchMessagesHint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth().testTag("chat_in_search_input")
                                        )
                                    }
                                    if (searchQuery.isNotBlank()) {
                                        val count = displayedMessages.size
                                        val curLabel = if (count > 0) "${(searchMatchPos % count) + 1}/$count" else "0/0"
                                        Text(
                                            curLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (searchQuery.isNotBlank() && displayedMessages.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        val count = displayedMessages.size
                                        searchMatchPos = (searchMatchPos - 1 + count) % count
                                        val target = displayedMessages[searchMatchPos]
                                        highlightedMessageId = target.id
                                        scope.launch { listState.animateScrollToItem(searchMatchPos) }
                                    }
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous")
                                }
                                IconButton(
                                    onClick = {
                                        val count = displayedMessages.size
                                        searchMatchPos = (searchMatchPos + 1) % count
                                        val target = displayedMessages[searchMatchPos]
                                        highlightedMessageId = target.id
                                        scope.launch { listState.animateScrollToItem(searchMatchPos) }
                                    }
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next")
                                }
                            }
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    showSearchBar = false
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    if (customCanvasColor != null) {
                        Brush.verticalGradient(colors = listOf(customCanvasColor, customCanvasColor.copy(alpha = 0.94f)))
                    } else {
                        Brush.verticalGradient(colors = listOf(extras.chatCanvasTop, extras.chatCanvasBottom))
                    }
                )
        ) {
            // Subtle WhatsApp-style vector doodle wallpaper
            WhatsAppWallpaperPattern(color = extras.wallpaperDoodle)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                if (conversation.conversationType != "direct" && activeVoiceChat?.active == true) {
                    val vc = activeVoiceChat!!
                    val joined = currentUserId in vc.participantUids
                    val isHost = vc.hostUid == currentUserId || isConvAdmin
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth().testTag("voice_chat_live_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "محادثة صوتية نشطة (${vc.participantUids.size})" else "Live Voice Chat (${vc.participantUids.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val names = vc.participantUids.take(3).map { pid ->
                                    if (pid == currentUserId) {
                                        if (isAr) "أنت" else "You"
                                    } else {
                                        directory.firstOrNull { it.userId == pid || it.id == pid }?.displayName?.ifBlank { pid.take(6) } ?: pid.take(6)
                                    }
                                }.joinToString(", ")
                                Text(
                                    text = names,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (joined) {
                                TextButton(
                                    onClick = { onJoinVoiceChatRoom(vc.roomName) }
                                ) {
                                    Text(if (isAr) "فتح" else "Open", fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    enabled = !voiceChatBusy,
                                    onClick = {
                                        voiceChatBusy = true
                                        scope.launch {
                                            val act = if (isHost && vc.participantUids.size <= 1) "end" else "leave"
                                            onVoiceChatAction(act).onSuccess { updated -> activeVoiceChat = updated }
                                            voiceChatBusy = false
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.CallEnd,
                                        contentDescription = if (isAr) "مغادرة" else "Leave",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                Button(
                                    enabled = !voiceChatBusy,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    onClick = {
                                        voiceChatBusy = true
                                        scope.launch {
                                            onVoiceChatAction("join")
                                                .onSuccess { updated ->
                                                    activeVoiceChat = updated
                                                    onJoinVoiceChatRoom(vc.roomName)
                                                }
                                                .onFailure { err ->
                                                    Toast.makeText(context, com.example.core.friendlyUserErrorMessage(err, isAr), Toast.LENGTH_SHORT).show()
                                                }
                                            voiceChatBusy = false
                                        }
                                    }
                                ) {
                                    Text(if (isAr) "انضمام" else "Join", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                if (pinnedMessage != null && !showStarredOnly) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val idx = displayedMessages.indexOfFirst { it.id == pinnedMessage.id }
                                if (idx >= 0) {
                                    highlightedMessageId = pinnedMessage.id
                                    scope.launch { listState.animateScrollToItem(idx) }
                                }
                                if (pinnedMessages.size > 1) {
                                    pinnedIndex = (pinnedIndex + 1) % pinnedMessages.size
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (pinnedMessages.size > 1) {
                                    Text(
                                        text = if (isAr) "رسالة مثبّتة ${(pinnedIndex % pinnedMessages.size) + 1}/${pinnedMessages.size}"
                                        else "Pinned ${(pinnedIndex % pinnedMessages.size) + 1}/${pinnedMessages.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = pinnedMessage.body.ifBlank { pinnedMessage.pollQuestion },
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onTogglePinMessage(pinnedMessage.id, false) }
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = strings.unpin,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (showStarredOnly) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Star, null, tint = extras.warning, modifier = Modifier.size(16.dp))
                                Text(
                                    if (isAr) "الرسائل المميزة بنجمة فقط" else "Starred messages filter",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            TextButton(onClick = { showStarredOnly = false }) {
                                Text(strings.close)
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (messagesState) {
                        is UiState.Loading -> LoadingStatePanel()
                        is UiState.Error -> ErrorRetryPanel(message = messagesState.message, onRetry = onRetry)
                        is UiState.Success -> {
                            if (displayedMessages.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                    ) {
                                        Text(
                                            text = if (showStarredOnly) (if (isAr) "لا توجد رسائل مميزة بنجمة" else "No starred messages")
                                            else if (showSearchBar && searchQuery.isNotBlank()) "0 results"
                                            else strings.messageHintNoMessages,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    // Honest official WhatsApp-style security transparency banner
                                    if (!showSearchBar && !showStarredOnly) {
                                        item(key = "security_notice_pill") {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                                    modifier = Modifier.widthIn(max = 310.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Lock,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = if (isAr) {
                                                                "الرسائل والمكالمات محمية داخل ديجيتال شات."
                                                            } else {
                                                                "Messages and calls are protected in Digital Chat."
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    itemsIndexed(displayedMessages, key = { _, it -> it.id }) { idx, msg ->
                                        val curDay = msg.createdAt?.toDate()?.let { dayKey(it) }
                                        val prevMsg = if (idx > 0) displayedMessages[idx - 1] else null
                                        val prevDay = prevMsg?.createdAt?.toDate()?.let { dayKey(it) }
                                        val newDay = curDay != null && curDay != prevDay
                                        if (newDay) {
                                            DateSeparatorPill(
                                                date = msg.createdAt.toDate(),
                                                todayLabel = strings.todayLabel,
                                                yesterdayLabel = strings.yesterdayLabel
                                            )
                                        }
                                        val isSystemEvent = msg.kind == "system" || msg.senderUid == "system"
                                        val isPrevSystem = prevMsg != null && (prevMsg.kind == "system" || prevMsg.senderUid == "system")
                                        if (isSystemEvent) {
                                            SystemEventPill(text = msg.body)
                                            return@itemsIndexed
                                        }
                                        val isFirstInGroup = prevMsg == null || newDay || isPrevSystem || prevMsg.senderUid != msg.senderUid
                                        if (!newDay && isFirstInGroup && idx > 0) {
                                            Spacer(Modifier.height(6.dp))
                                        }
                                        if (msg.kind == "sticker" && !msg.deletedForAll) {
                                            FramelessStickerItem(
                                                message = msg,
                                                isMine = msg.senderUid == currentUserId,
                                                isGroup = conversation.conversationType != "direct",
                                                showSenderName = isFirstInGroup,
                                                currentUserId = currentUserId,
                                                onDoubleTapReact = { onReact(msg, "❤️") },
                                                onTapReactionPill = {
                                                    val myEmoji = msg.reactions[currentUserId]
                                                    if (myEmoji != null) onReact(msg, myEmoji) else selectedMessage = msg
                                                },
                                                onLongClick = { selectedMessage = msg }
                                            )
                                            return@itemsIndexed
                                        }
                                        MessageBubbleItem(
                                            message = msg,
                                            isMine = msg.senderUid == currentUserId,
                                            isGroup = conversation.conversationType != "direct",
                                            showTail = isFirstInGroup,
                                            showSenderName = isFirstInGroup,
                                            isStarred = currentUserId in msg.starredBy,
                                            isKept = currentUserId in msg.keptBy,
                                            isHighlighted = msg.id == highlightedMessageId,
                                            isTrustedSender = isTrustedChat,
                                            compactBubbles = compactBubbles,
                                            currentUserId = currentUserId,
                                            sentBubbleOverride = customSentBubble,
                                            onVotePoll = { optIdx -> onVotePoll(msg, optIdx) },
                                            onOpenMedia = { viewingMediaMessage = msg },
                                            onDownloadMedia = onDownloadMedia,
                                            onSwipeReply = {
                                                if (!msg.deletedForAll) replyingTo = msg
                                            },
                                            onDoubleTapReact = {
                                                if (!msg.deletedForAll) onReact(msg, "❤️")
                                            },
                                            onTapReactionPill = {
                                                if (!msg.deletedForAll) {
                                                    val myEmoji = msg.reactions[currentUserId]
                                                    if (myEmoji != null) onReact(msg, myEmoji) else selectedMessage = msg
                                                }
                                            },
                                            onTapReplyQuote = {
                                                val targetId = msg.replyToMessageId
                                                if (targetId.isNotBlank()) {
                                                    val targetIdx = displayedMessages.indexOfFirst { it.id == targetId }
                                                    if (targetIdx >= 0) {
                                                        scope.launch {
                                                            listState.animateScrollToItem(targetIdx)
                                                            highlightedMessageId = targetId
                                                        }
                                                    } else {
                                                        Toast.makeText(
                                                            context,
                                                            if (isAr) "الرسالة الأصلية غير ظاهرة في القائمة الحالية" else "Original message not in current view",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            },
                                            onLongClick = { selectedMessage = msg }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showScrollDown) {
                        SmallFloatingActionButton(
                            onClick = {
                                scope.launch {
                                    if (displayedMessages.isNotEmpty()) {
                                        listState.animateScrollToItem(displayedMessages.lastIndex)
                                    }
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .testTag("chat_scroll_bottom_fab")
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                }

                // Failed offline outbox retry banner
                if (convOutbox.isNotEmpty()) {
                    convOutbox.forEach { pending ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${if (isAr) "فشل الإرسال:" else "Failed:"} ${pending.body.take(40)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = { onRetryOutbox(pending) }) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "إعادة" else "Retry")
                                }
                                IconButton(onClick = { onDismissOutbox(pending.clientMessageId) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Quick Emoji / Formatting / @all Bar
                AnimatedVisibility(visible = showEmojiBar && canPost) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onOpenStickers != null) {
                                FilterChip(
                                    shape = RoundedCornerShape(999.dp),
                                    selected = false,
                                    onClick = { onOpenStickers() },
                                    label = { Text(if (isAr) "ملصقات" else "Stickers", fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.testTag("chat_stickers_chip")
                                )
                            }
                            listOf("😀", "😂", "❤️", "🔥", "👍", "🙏", "👏", "🎉", "😎", "😍", "🤔", "✅").forEach { emoji ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clickable { composerText += emoji }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(emoji, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                            if (conversation.conversationType != "direct") {
                                FilterChip(selected = false, onClick = { composerText += "@all " }, label = { Text("@all", fontWeight = FontWeight.Bold) })
                            }
                            FilterChip(shape = RoundedCornerShape(999.dp), selected = false, onClick = { composerText += "*bold*" }, label = { Text("B", fontWeight = FontWeight.Bold) })
                            FilterChip(shape = RoundedCornerShape(999.dp), selected = false, onClick = { composerText += "_italic_" }, label = { Text("I", fontStyle = FontStyle.Italic) })
                            FilterChip(shape = RoundedCornerShape(999.dp), selected = false, onClick = { composerText += "~strike~" }, label = { Text("S") })
                            FilterChip(shape = RoundedCornerShape(999.dp), selected = false, onClick = { composerText += "`code`" }, label = { Text("<>", fontFamily = JetBrainsMonoFamily) })
                            FilterChip(shape = RoundedCornerShape(999.dp), selected = false, onClick = { composerText += "```block```" }, label = { Text("{ }", fontFamily = JetBrainsMonoFamily) })
                            FilterChip(shape = RoundedCornerShape(999.dp), selected = false, onClick = { composerText += (if (composerText.isEmpty() || composerText.endsWith("\n")) "> " else "\n> ") }, label = { Text("❝") })
                            FilterChip(shape = RoundedCornerShape(999.dp), selected = false, onClick = { composerText += (if (composerText.isEmpty() || composerText.endsWith("\n")) "• " else "\n• ") }, label = { Text("• List") })
                            FilterChip(shape = RoundedCornerShape(999.dp), selected = false, onClick = { composerText += (if (composerText.isEmpty() || composerText.endsWith("\n")) "1. " else "\n1. ") }, label = { Text("1.") })
                        }
                    }
                }

                // Quick 1-tap smart replies & @ai assistant chip above composer
                AnimatedVisibility(visible = canPost && !isRecordingVoice && composerText.isBlank() && editingMessage == null && !showEmojiBar) {
                    val lastIncoming = allMessages.lastOrNull { !it.deletedForAll && it.kind == "text" && it.senderUid != currentUserId && it.senderUid != "system" }
                    val quickChips = if (isAr) {
                        listOf("👍", "تمام", "حاضر، ثواني", "شكراً لك", "ممتاز 🔥")
                    } else {
                        listOf("👍", "Got it", "One moment", "Thanks!", "Sounds good")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(
                                1.2.dp,
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(Color(0xFF00D4AA), Color(0xFF4F8CFF), Color(0xFF9B5CFF))
                                )
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    composerText = "@ai "
                                }
                                .testTag("quick_ai_mention_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFF4F8CFF),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isAr) "اسأل @ai" else "Ask @ai",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onOpenSnippets() }
                                .testTag("quick_snippets_chip")
                        ) {
                            Text(
                                text = if (isAr) "⚡ قوالب" else "⚡ Snippets",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        if (lastIncoming != null) {
                            quickChips.forEach { chip ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            onSendMessage(chip, "text", replyingTo?.id, replyingTo?.body?.take(120))
                                            replyingTo = null
                                        }
                                ) {
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Live @mention suggestion strip when typing '@'
                val showMentionSuggestions = canPost && !isRecordingVoice && editingMessage == null &&
                    composerText.substringAfterLast(' ', composerText).startsWith("@")
                AnimatedVisibility(visible = showMentionSuggestions) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val suggestions = buildList {
                            add(Triple("@ai", if (isAr) "مساعد الذكاء الاصطناعي" else "AI Assistant", true))
                            if (isAr) add(Triple("@ذكاء", "مساعد ذكي بالعربية", true))
                            if (conversation.conversationType != "direct") {
                                add(Triple("@all", if (isAr) "تنبيه جميع الأعضاء" else "Mention everyone", false))
                            }
                        }
                        suggestions.forEach { (handle, desc, isAi) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    0.9.dp,
                                    if (isAi) extras.auroraAccent.copy(alpha = 0.55f) else extras.glassStroke
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        val prefix = composerText.substringBeforeLast('@', "")
                                        composerText = "$prefix$handle "
                                    }
                                    .testTag("mention_suggestion_${handle.removePrefix("@")}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isAi) {
                                        Icon(Icons.Outlined.AutoAwesome, null, tint = extras.auroraAccent, modifier = Modifier.size(14.dp))
                                    }
                                    Text(handle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (isAi) extras.auroraAccent else MaterialTheme.colorScheme.primary)
                                    Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Floating frosted pill composer OR live VoiceRecorderBar
                if (!canPost) {
                    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = strings.onlyAdminsPostLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        )
                    }
                } else if (isRecordingVoice) {
                    VoiceRecorderBar(
                        isAr = isAr,
                        onCancel = {
                            isRecordingVoice = false
                            onTypingState("idle")
                        },
                        onRecorded = { bytes, durationMs ->
                            isRecordingVoice = false
                            onTypingState("idle")
                            onUploadMedia(bytes, "voice_${System.currentTimeMillis()}.m4a", "audio/mp4", "voice", false, durationMs)
                        },
                        onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                    )
                } else {
                    val bannerMsg = editingMessage ?: replyingTo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            shadowElevation = 0.8.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column {
                                if (bannerMsg != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(38.dp)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                                            Text(
                                                text = if (editingMessage != null) strings.edit else bannerMsg.senderName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = bannerMsg.body.ifBlank { bannerMsg.pollQuestion },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = {
                                            replyingTo = null
                                            editingMessage = null
                                            composerText = ""
                                        }) {
                                            Icon(Icons.Rounded.Close, contentDescription = strings.cancel, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { showEmojiBar = !showEmojiBar }) {
                                        Icon(
                                            if (showEmojiBar) Icons.Outlined.FormatBold else Icons.Outlined.EmojiEmotions,
                                            contentDescription = "Emoji & Format",
                                            tint = if (showEmojiBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (composerText.isEmpty()) {
                                            Text(
                                                text = if (isAr) "مراسلة" else "Message",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        BasicTextField(
                                            value = composerText,
                                            onValueChange = { next ->
                                                if (enterIsSend && next.endsWith("\n") && next.length == composerText.length + 1) {
                                                    val text = composerText.trim()
                                                    if (text.isNotEmpty()) {
                                                        val edit = editingMessage
                                                        if (edit != null) {
                                                            onEditMessage(edit.id, text)
                                                            editingMessage = null
                                                        } else {
                                                            onSendMessage(text, "text", replyingTo?.id, replyingTo?.body?.take(120))
                                                            replyingTo = null
                                                        }
                                                        composerText = ""
                                                    }
                                                } else {
                                                    composerText = next
                                                }
                                            },
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            maxLines = 5,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("chat_composer_input")
                                        )
                                    }
                                    IconButton(
                                        onClick = { showQuickReplies = true },
                                        modifier = Modifier.testTag("chat_quick_replies_button")
                                    ) {
                                        Icon(
                                            Icons.Outlined.Bolt,
                                            contentDescription = if (isAr) "الردود السريعة" else "Quick replies",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { showAttachSheet = true },
                                        modifier = Modifier.testTag("chat_attach_button")
                                    ) {
                                        Icon(
                                            Icons.Outlined.AttachFile,
                                            contentDescription = "Attach",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (composerText.isEmpty() && editingMessage == null) {
                                        IconButton(
                                            onClick = {
                                                pendingViewOncePhoto = false
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            modifier = Modifier.testTag("chat_quick_camera_button")
                                        ) {
                                            Icon(
                                                Icons.Outlined.CameraAlt,
                                                contentDescription = if (isAr) "إرسال صورة" else "Pick photo",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // WhatsApp circular Send / Mic action button
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 1.dp,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val text = composerText.trim()
                                    if (text.isNotEmpty()) {
                                        val edit = editingMessage
                                        if (edit != null) {
                                            onEditMessage(edit.id, text)
                                            editingMessage = null
                                        } else {
                                            onSendMessage(text, "text", replyingTo?.id, replyingTo?.body?.take(120))
                                            replyingTo = null
                                        }
                                        composerText = ""
                                    } else {
                                        // Start REAL MediaRecorder voice note (runtime permission checked)
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            isRecordingVoice = true
                                            onTypingState("recording")
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("chat_send_button")
                            ) {
                                Icon(
                                    imageVector = if (composerText.isNotBlank() || editingMessage != null) {
                                        Icons.AutoMirrored.Rounded.Send
                                    } else {
                                        Icons.Rounded.Mic
                                    },
                                    contentDescription = strings.send,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Real Attachment Bottom Sheet (Zero-permission Photo Picker, View Once, Document, Voice, Poll, Events)
    if (showAttachSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    if (isAr) "إرسال مرفق حقيقي" else "Share Attachment",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    AttachTile(Icons.Outlined.Image, if (isAr) "صورة" else "Photo", Color(0xFF8B5CF6)) {
                        showAttachSheet = false
                        pendingViewOncePhoto = false
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachTile(Icons.Outlined.VisibilityOff, if (isAr) "مرة واحدة" else "View Once", Color(0xFFEF4444)) {
                        showAttachSheet = false
                        pendingViewOncePhoto = true
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachTile(Icons.Outlined.Description, if (isAr) "مستند" else "Document", Color(0xFF3B82F6)) {
                        showAttachSheet = false
                        documentPickerLauncher.launch(arrayOf("*/*"))
                    }
                    AttachTile(Icons.Outlined.Mic, if (isAr) "صوتية" else "Voice", Color(0xFFF59E0B)) {
                        showAttachSheet = false
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            isRecordingVoice = true
                            onTypingState("recording")
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    AttachTile(Icons.Outlined.Poll, if (isAr) "استطلاع" else "Poll", Color(0xFF00A884)) {
                        showAttachSheet = false
                        showPollDialog = true
                    }
                    AttachTile(Icons.Outlined.CalendarMonth, if (isAr) "فعالية" else "Event", Color(0xFF10B981)) {
                        showAttachSheet = false
                        showEventsSheet = true
                    }
                    AttachTile(Icons.Outlined.LocationOn, if (isAr) "موقع" else "Location", Color(0xFF25D366)) {
                        showAttachSheet = false
                        showLocationDialog = true
                    }
                    AttachTile(Icons.Outlined.Person, if (isAr) "جهة اتصال" else "Contact", Color(0xFF53BDEB)) {
                        showAttachSheet = false
                        showContactPickerDialog = true
                    }
                }
            }
        }
    }

    // Message Long-press Actions Sheet
    selectedMessage?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(modifier = Modifier.padding(bottom = 26.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    reactionPalette.ifEmpty { WorkspaceCodecs.DEFAULT_REACTIONS }.take(6).forEach { reaction ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    onReact(msg, reaction)
                                    selectedMessage = null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(reaction, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text(strings.reply) },
                    leadingContent = { Icon(Icons.AutoMirrored.Outlined.Reply, contentDescription = null) },
                    modifier = Modifier.clickable {
                        replyingTo = msg
                        selectedMessage = null
                    }
                )
                if (!msg.deletedForAll) {
                    if (!msg.viewOnce) {
                        ListItem(
                            headlineContent = { Text(if (isAr) "إعادة توجيه" else "Forward") },
                            leadingContent = { Icon(Icons.AutoMirrored.Outlined.Forward, contentDescription = null) },
                            modifier = Modifier.clickable {
                                forwardingMessage = msg
                                selectedMessage = null
                            }
                        )
                    }
                    val isStarred = currentUserId in msg.starredBy
                    val isKept = currentUserId in msg.keptBy
                    ListItem(
                        headlineContent = { Text(if (isStarred) (if (isAr) "إزالة النجمة" else "Unstar") else (if (isAr) "تمييز بنجمة (على الخادم)" else "Star message")) },
                        leadingContent = {
                            Icon(
                                if (isStarred) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = extras.warning
                            )
                        },
                        modifier = Modifier.clickable {
                            onToggleStarMessage(msg.id, !isStarred)
                            selectedMessage = null
                        }
                    )
                    ListItem(
                        headlineContent = { Text(if (isKept) (if (isAr) "إلغاء الاحتفاظ" else "Unkeep") else (if (isAr) "الاحتفاظ في الدردشة" else "Keep in Chat")) },
                        leadingContent = {
                            Icon(
                                if (isKept) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier.clickable {
                            onToggleKeepMessage(msg.id, !isKept)
                            selectedMessage = null
                        }
                    )
                    ListItem(
                        headlineContent = { Text(if (isAr) "تحويل إلى مهمة" else "Convert to task") },
                        leadingContent = {
                            Icon(
                                Icons.Outlined.TaskAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier.clickable {
                            onAddTaskFromMessage(msg)
                            selectedMessage = null
                        }
                    )
                    ListItem(
                        headlineContent = { Text(if (isAr) "معلومات الرسالة (readBy)" else "Message Info (readBy)") },
                        leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                        modifier = Modifier.clickable {
                            messageInfoTarget = msg
                            selectedMessage = null
                        }
                    )
                    if (msg.kind == "poll" && msg.senderUid == currentUserId) {
                        ListItem(
                            headlineContent = { Text(if (isAr) "تعديل سؤال الاستطلاع" else "Edit Poll Question") },
                            leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            modifier = Modifier.clickable {
                                editingPollMessage = msg
                                selectedMessage = null
                            }
                        )
                    }
                    ListItem(
                        headlineContent = { Text(strings.copy) },
                        leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        modifier = Modifier.clickable {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Message", msg.body.ifBlank { msg.pollQuestion }))
                            Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                            selectedMessage = null
                        }
                    )
                    if (!msg.viewOnce && (msg.body.isNotBlank() || msg.pollQuestion.isNotBlank())) {
                        ListItem(
                            headlineContent = { Text(if (isAr) "مشاركة الرسالة" else "Share message") },
                            leadingContent = { Icon(Icons.Outlined.Share, contentDescription = null) },
                            modifier = Modifier.clickable {
                                val textToShare = msg.body.ifBlank { msg.pollQuestion }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, textToShare)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, if (isAr) "مشاركة" else "Share"))
                                }.onFailure {
                                    Toast.makeText(context, if (isAr) "المشاركة غير متاحة" else "Share unavailable", Toast.LENGTH_SHORT).show()
                                }
                                selectedMessage = null
                            }
                        )
                    }
                }
                ListItem(
                    headlineContent = { Text(if (msg.pinnedFlag) strings.unpin else strings.pin) },
                    leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onTogglePinMessage(msg.id, !msg.pinnedFlag)
                        selectedMessage = null
                    }
                )
                if (msg.senderUid == currentUserId && !msg.deletedForAll) {
                    ListItem(
                        headlineContent = { Text(strings.edit) },
                        leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        modifier = Modifier.clickable {
                            editingMessage = msg
                            composerText = msg.body
                            selectedMessage = null
                        }
                    )
                    ListItem(
                        headlineContent = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                        leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        modifier = Modifier.clickable {
                            onDeleteMessageForAll(msg.id)
                            selectedMessage = null
                        }
                    )
                }
                if (msg.senderUid != currentUserId) {
                    ListItem(
                        headlineContent = { Text(strings.report) },
                        leadingContent = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onReportMessage(msg)
                            selectedMessage = null
                        }
                    )
                }
            }
        }
    }

    // Forward Message Dialog (searchable, viewOnce blocked)
    forwardingMessage?.let { msg ->
        var fwdQuery by remember { mutableStateOf("") }
        val targets = remember(allConversations, conversation.id, fwdQuery) {
            val q = fwdQuery.trim().lowercase()
            allConversations.filter { it.id != conversation.id && (q.isEmpty() || it.title.lowercase().contains(q)) }
        }
        AlertDialog(
            onDismissRequest = { forwardingMessage = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "إعادة توجيه إلى..." else "Forward to...", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fwdQuery,
                        onValueChange = { fwdQuery = it },
                        placeholder = { Text(if (isAr) "ابحث عن محادثة..." else "Search chat...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (targets.isEmpty()) {
                        Text(if (isAr) "لا توجد محادثات مطابقة." else "No matching conversations.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 400.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            targets.forEach { target ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (!msg.viewOnce) {
                                                onForwardMessage(target, msg.body.ifBlank { msg.pollQuestion })
                                                Toast.makeText(context, if (isAr) "تمت إعادة التوجيه" else "Forwarded", Toast.LENGTH_SHORT).show()
                                            }
                                            forwardingMessage = null
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    InitialsAvatar(name = target.title, colorHex = target.avatarColorHex, size = 36.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(target.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { forwardingMessage = null }) { Text(strings.cancel) }
            }
        )
    }

    // Real Contact Picker Dialog (from server directory)
    if (showContactPickerDialog) {
        var contactQuery by remember { mutableStateOf("") }
        var manualName by remember { mutableStateOf("") }
        val filteredContacts = remember(directory, currentUserId, contactQuery) {
            val q = contactQuery.trim().lowercase()
            directory.filter { p ->
                p.userId != currentUserId && p.id != currentUserId &&
                    (q.isEmpty() || p.displayName.lowercase().contains(q) || p.username.lowercase().contains(q))
            }
        }
        AlertDialog(
            onDismissRequest = { showContactPickerDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "مشاركة جهة اتصال" else "Share Contact", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contactQuery,
                        onValueChange = { contactQuery = it },
                        placeholder = { Text(if (isAr) "ابحث بالاسم أو @المستخدم..." else "Search name or @username...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("contact_picker_search")
                    )
                    if (filteredContacts.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .height(200.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            filteredContacts.forEach { profile ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val handle = if (profile.username.isNotBlank()) " (@${profile.username})" else ""
                                            onSendMessage("${profile.displayName}$handle", "contact", null, null)
                                            showContactPickerDialog = false
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    InitialsAvatar(
                                        name = profile.displayName,
                                        colorHex = profile.avatarColorHex,
                                        size = 38.dp,
                                        onlineDot = profile.onlineState == "online"
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(profile.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (profile.username.isNotBlank()) {
                                            Text("@${profile.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (isAr) "أدخل اسم جهة اتصال أو رقم لإرساله:" else "Enter a contact name or phone to share:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = manualName,
                            onValueChange = { manualName = it },
                            label = { Text(if (isAr) "الاسم / الرقم" else "Name / Phone") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (filteredContacts.isEmpty()) {
                    Button(
                        shape = RoundedCornerShape(999.dp),
                        enabled = manualName.isNotBlank(),
                        onClick = {
                            onSendMessage(manualName.trim(), "contact", null, null)
                            showContactPickerDialog = false
                        }
                    ) { Text(strings.send) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showContactPickerDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Real Location / Map Place Link Dialog (opens in Google Maps)
    if (showLocationDialog) {
        var placeTitle by remember { mutableStateOf("") }
        var placeQuery by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "مشاركة موقع جغرافي" else "Share Location", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = placeTitle,
                        onValueChange = { placeTitle = it },
                        label = { Text(if (isAr) "اسم المكان (اختياري)" else "Place name (optional)") },
                        leadingIcon = { Icon(Icons.Outlined.LocationOn, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = placeQuery,
                        onValueChange = { placeQuery = it },
                        label = { Text(if (isAr) "العنوان أو الإحداثيات" else "Address or lat,lng") },
                        placeholder = { Text("30.0444,31.2357") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("location_query_input")
                    )
                    Text(
                        text = if (isAr) "سيتم إرسال رابط خريطة مباشر قابل للفتح في Google Maps." else "Sends a clickable map link that opens in Google Maps.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    enabled = placeQuery.isNotBlank(),
                    onClick = {
                        val cleanQuery = placeQuery.trim()
                        val mapsUrl = "https://maps.google.com/?q=${Uri.encode(cleanQuery)}"
                        val label = placeTitle.trim().ifBlank { cleanQuery }
                        onSendMessage("$label\n$mapsUrl", "location", null, null)
                        showLocationDialog = false
                    }
                ) { Text(strings.send) }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Full-screen Media Viewer Dialog (FLAG_SECURE for View Once)
    viewingMediaMessage?.let { mediaMsg ->
        MediaViewerDialog(
            message = mediaMsg,
            isAr = isAr,
            onDownloadMedia = onDownloadMedia,
            onDismiss = { viewingMediaMessage = null }
        )
    }

    // Chat Events Bottom Sheet
    if (showEventsSheet) {
        ChatEventsSheet(
            conversationId = conversation.id,
            currentUserId = currentUserId,
            isAdmin = isConvAdmin,
            isAr = isAr,
            onLoadEvents = onLoadEvents,
            onCreateEvent = onCreateEvent,
            onRsvp = onRsvpEvent,
            onDelete = onDeleteEvent,
            onDismiss = { showEventsSheet = false }
        )
    }

    if (showChatThemeDialog) {
        ChatThemePickerDialog(
            selectedKey = chatThemeKey,
            isAr = isAr,
            onSelect = onChangeChatTheme,
            onDismiss = { showChatThemeDialog = false }
        )
    }

    if (showMediaGalleryDialog) {
        SharedMediaGalleryDialog(
            messages = allMessages,
            isAr = isAr,
            onOpenMediaMessage = { msg -> viewingMediaMessage = msg },
            onDismiss = { showMediaGalleryDialog = false }
        )
    }

    if (showNotificationsDialog) {
        ChatNotificationsDialog(
            conversationTitle = conversation.title,
            conversationId = conversation.id,
            currentPref = chatNotificationPref,
            isAr = isAr,
            onSave = onSaveChatNotificationPref,
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showExportChatDialog) {
        ChatExportDialog(
            conversationTitle = conversation.title,
            messages = allMessages,
            isAr = isAr,
            onDismiss = { showExportChatDialog = false }
        )
    }

    if (showQuickReplies) {
        QuickRepliesSheet(
            isAr = isAr,
            onInsert = { snippet ->
                composerText = if (composerText.isBlank()) snippet else "$composerText $snippet"
            },
            onSendNow = { snippet ->
                onSendMessage(snippet, "text", replyingTo?.id, replyingTo?.body?.take(120))
                replyingTo = null
            },
            onDismiss = { showQuickReplies = false }
        )
    }

    // Message Info Dialog (showing readBy resolved to real display names from directory)
    messageInfoTarget?.let { infoMsg ->
        AlertDialog(
            onDismissRequest = { messageInfoTarget = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "معلومات الرسالة" else "Message Info", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${if (isAr) "المرسل:" else "Sender:"} ${infoMsg.senderName}", style = MaterialTheme.typography.bodyMedium)
                    Text("${if (isAr) "الحالة:" else "State:"} ${infoMsg.deliveryState}", style = MaterialTheme.typography.bodyMedium)
                    Text("${if (isAr) "الوقت:" else "Sent:"} ${formatTimestamp(infoMsg.createdAt)}", style = MaterialTheme.typography.bodySmall)
                    if (infoMsg.expiresAtMillis > 0L) {
                        val remH = ((infoMsg.expiresAtMillis - System.currentTimeMillis()) / 3_600_000L).coerceAtLeast(0L)
                        Text("${if (isAr) "تختفي بعد:" else "Expires in:"} ${remH}h", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider()
                    Text(
                        text = if (isAr) "قرأها (${infoMsg.readBy.size}):" else "Read by (${infoMsg.readBy.size}):",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (infoMsg.readBy.isEmpty()) {
                        Text(if (isAr) "لم تُقرأ بعد أو إيصالات القراءة مخفية." else "Not read yet or read receipts disabled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        infoMsg.readBy.keys.forEach { uid ->
                            val reader = directory.firstOrNull { it.userId == uid || it.id == uid }
                            val rName = if (uid == currentUserId) {
                                if (isAr) "أنت" else "You"
                            } else {
                                reader?.displayName?.ifBlank { uid } ?: uid
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InitialsAvatar(
                                    name = rName,
                                    colorHex = reader?.avatarColorHex ?: "#00A884",
                                    size = 28.dp
                                )
                                Column {
                                    Text(rName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    reader?.username?.takeIf { it.isNotBlank() }?.let { uname ->
                                        Text("@$uname", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { messageInfoTarget = null }) { Text(strings.close) } }
        )
    }

    // Edit Poll Question Dialog (within 15 min enforced server-side)
    editingPollMessage?.let { pollMsg ->
        var qDraft by remember(pollMsg.id) { mutableStateOf(pollMsg.pollQuestion) }
        AlertDialog(
            onDismissRequest = { editingPollMessage = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "تعديل سؤال الاستطلاع" else "Edit Poll Question", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = qDraft,
                    onValueChange = { qDraft = it },
                    label = { Text(strings.pollQuestionLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    enabled = qDraft.isNotBlank(),
                    onClick = {
                        onEditPollQuestion(pollMsg.id, qDraft.trim())
                        editingPollMessage = null
                    }
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { editingPollMessage = null }) { Text(strings.cancel) } }
        )
    }

    // Enhanced Dynamic Poll Creation Dialog (2-6 options, multi-choice, anonymous, expiry)
    if (showPollDialog) {
        var question by remember { mutableStateOf("") }
        var pollOptions by remember { mutableStateOf(listOf("", "", "")) }
        var allowMultiple by remember { mutableStateOf(false) }
        var anonymous by remember { mutableStateOf(false) }
        var expiryHours by remember { mutableLongStateOf(0L) }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(strings.pollTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text(strings.pollQuestionLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    pollOptions.forEachIndexed { idx, optVal ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedTextField(
                                value = optVal,
                                onValueChange = { updated ->
                                    pollOptions = pollOptions.toMutableList().also { it[idx] = updated }
                                },
                                label = { Text("${strings.pollOptionHint} ${idx + 1}") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            if (pollOptions.size > 2) {
                                IconButton(onClick = {
                                    pollOptions = pollOptions.toMutableList().also { it.removeAt(idx) }
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.delete)
                                }
                            }
                        }
                    }
                    if (pollOptions.size < 6) {
                        TextButton(onClick = { pollOptions = pollOptions + "" }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "إضافة خيار" else "Add option")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowMultiple, onCheckedChange = { allowMultiple = it })
                        Text(if (isAr) "السماح باختيار متعدد" else "Allow multiple answers", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = anonymous, onCheckedChange = { anonymous = it })
                        Text(if (isAr) "تصويت سري (إخفاء أسماء المصوّتين)" else "Anonymous poll (hide voter IDs)", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(if (isAr) "مدة الانتهاء:" else "Expiry:", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0L to if (isAr) "دائم" else "None", 24L to "24h", 168L to "7d").forEach { (h, lbl) ->
                            FilterChip(
                                shape = RoundedCornerShape(999.dp),
                                selected = expiryHours == h,
                                onClick = { expiryHours = h },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val validOpts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }
                Button(
                    shape = RoundedCornerShape(999.dp),
                    enabled = question.isNotBlank() && validOpts.size >= 2,
                    onClick = {
                        val expAt = if (expiryHours > 0L) System.currentTimeMillis() + expiryHours * 3_600_000L else 0L
                        onSendPollEnhanced(question.trim(), validOpts, allowMultiple, anonymous, expAt)
                        showPollDialog = false
                    }
                ) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showPollDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showSummaryDialog) {
        AlertDialog(
            onDismissRequest = { if (!summaryLoading) showSummaryDialog = false },
            icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(if (isAr) "ملخص المحادثة" else "Chat Summary") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (summaryLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = if (isAr) "جاري تحليل الرسائل باستخدام Gemini AI..." else "Analyzing messages with Gemini AI...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (!summaryError.isNullOrBlank()) {
                        Text(
                            text = summaryError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = summaryText.ifBlank {
                                if (isAr) "لا توجد رسائل كافية للتلخيص." else "Not enough messages to summarize."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!summaryLoading && summaryText.isNotBlank()) {
                        TextButton(
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText(conversation.title, summaryText))
                                Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(if (isAr) "نسخ" else "Copy")
                        }
                    }
                    Button(
                        shape = RoundedCornerShape(999.dp),
                        onClick = { showSummaryDialog = false },
                        modifier = Modifier.testTag("chat_summary_close_button")
                    ) {
                        Text(strings.close)
                    }
                }
            }
        )
    }
}

@Composable
private fun AttachTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Surface(shape = RoundedCornerShape(20.dp), color = tint, modifier = Modifier.size(54.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(25.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

/**
 * Lightweight vector doodle pattern inspired by WhatsApp's signature chat background.
 */
@Composable
private fun WhatsAppWallpaperPattern(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = color.copy(alpha = 0.34f)
        val softFill = color.copy(alpha = 0.14f)
        val stepX = 94.dp.toPx()
        val stepY = 92.dp.toPx()
        var y = 20f
        var row = 0
        while (y < size.height + stepY) {
            var x = if (row % 2 == 0) 14f else 56f
            while (x < size.width + stepX) {
                // Mini chat bubble motif
                drawRoundRect(
                    color = stroke,
                    topLeft = Offset(x, y),
                    size = androidx.compose.ui.geometry.Size(17.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Voice ring motif
                drawCircle(
                    color = stroke,
                    radius = 6.5.dp.toPx(),
                    center = Offset(x + 42.dp.toPx(), y + 10.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = softFill,
                    radius = 2.dp.toPx(),
                    center = Offset(x + 42.dp.toPx(), y + 10.dp.toPx())
                )
                // 4-point sparkle star motif
                val sx = x + 22.dp.toPx()
                val sy = y + 40.dp.toPx()
                val sr = 6.dp.toPx()
                drawLine(stroke, Offset(sx - sr, sy), Offset(sx + sr, sy), strokeWidth = 1.dp.toPx())
                drawLine(stroke, Offset(sx, sy - sr), Offset(sx, sy + sr), strokeWidth = 1.dp.toPx())
                // Sound wave bars motif
                val wx = x + 56.dp.toPx()
                val wy = y + 42.dp.toPx()
                drawLine(stroke, Offset(wx, wy - 4.dp.toPx()), Offset(wx, wy + 4.dp.toPx()), strokeWidth = 1.2.dp.toPx())
                drawLine(stroke, Offset(wx + 5.dp.toPx(), wy - 8.dp.toPx()), Offset(wx + 5.dp.toPx(), wy + 8.dp.toPx()), strokeWidth = 1.2.dp.toPx())
                drawLine(stroke, Offset(wx + 10.dp.toPx(), wy - 5.dp.toPx()), Offset(wx + 10.dp.toPx(), wy + 5.dp.toPx()), strokeWidth = 1.2.dp.toPx())
                // Diagonal paper-plane / leaf line
                drawLine(
                    color = stroke,
                    start = Offset(x - 12.dp.toPx(), y + 54.dp.toPx()),
                    end = Offset(x + 2.dp.toPx(), y + 46.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = stroke,
                    start = Offset(x + 2.dp.toPx(), y + 46.dp.toPx()),
                    end = Offset(x - 4.dp.toPx(), y + 60.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                x += stepX
            }
            y += stepY
            row += 1
        }
    }
}

@Composable
private fun DateSeparatorPill(date: Date, todayLabel: String, yesterdayLabel: String) {
    val label = remember(date, todayLabel, yesterdayLabel) {
        val nowCal = Calendar.getInstance()
        val msgCal = Calendar.getInstance().apply { time = date }
        when {
            nowCal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR) -> todayLabel
            nowCal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.DAY_OF_YEAR) - 1 == msgCal.get(Calendar.DAY_OF_YEAR) -> yesterdayLabel
            else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
        }
    }
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            shadowElevation = 0.4.dp
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

private fun dayKey(date: Date): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(date)

/**
 * Centered WhatsApp-style group/channel event notification pill
 * (e.g. promoted to admin, member joined/left, invite link rotated).
 */
@Composable
private fun SystemEventPill(text: String) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            shadowElevation = 0.5.dp,
            modifier = Modifier.widthIn(max = 316.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = clean,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Frameless borderless WhatsApp-style visual sticker message with pop-in art,
 * compact translucent timestamp/read-tick pill, and reaction support.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FramelessStickerItem(
    message: ChatMessage,
    isMine: Boolean,
    isGroup: Boolean,
    showSenderName: Boolean,
    currentUserId: String,
    onDoubleTapReact: () -> Unit,
    onTapReactionPill: () -> Unit,
    onLongClick: () -> Unit
) {
    val extras = DarkChatThemeDefaults.colors
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp, horizontal = 8.dp),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (isGroup && !isMine && showSenderName) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
                modifier = Modifier.padding(bottom = 3.dp, start = 6.dp, end = 6.dp)
            ) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .combinedClickable(
                    onClick = {},
                    onDoubleClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDoubleTapReact()
                    },
                    onLongClick = onLongClick
                )
        ) {
            StickerArtwork(
                payload = message.body,
                size = 152.dp,
                emojiSize = 68.sp,
                animateEntrance = true
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 4.dp, end = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = formatTimestamp(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    if (isMine) {
                        val isReadByOther = message.readBy.keys.any { it != currentUserId }
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = message.deliveryState,
                            tint = if (isReadByOther) extras.readTickBlue else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        if (message.reactions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .padding(top = 2.dp, start = 8.dp, end = 8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onTapReactionPill)
            ) {
                Text(
                    text = message.reactions.values.groupingBy { it }.eachCount()
                        .entries.joinToString(" ") { "${it.key}${if (it.value > 1) it.value else ""}" },
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleItem(
    message: ChatMessage,
    isMine: Boolean,
    isGroup: Boolean,
    showTail: Boolean = true,
    showSenderName: Boolean = true,
    isStarred: Boolean,
    isKept: Boolean,
    isHighlighted: Boolean = false,
    isTrustedSender: Boolean = false,
    compactBubbles: Boolean = false,
    currentUserId: String,
    sentBubbleOverride: Color? = null,
    onVotePoll: (Int) -> Unit,
    onOpenMedia: () -> Unit,
    onDownloadMedia: suspend (String) -> Result<Pair<ByteArray, String>>,
    onSwipeReply: () -> Unit = {},
    onDoubleTapReact: () -> Unit = {},
    onTapReactionPill: () -> Unit = {},
    onTapReplyQuote: () -> Unit = {},
    onLongClick: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val extras = DarkChatThemeDefaults.colors
    val bubbleColor = if (isMine) (sentBubbleOverride ?: extras.sentBubble) else extras.receivedBubble
    val textColor = if (isMine) extras.onSentBubble else extras.onReceivedBubble
    val isAr = strings.filterAll == "الكل"
    val startPad = if (showTail && !isMine) (if (compactBubbles) 13.dp else 16.dp) else (if (compactBubbles) 7.dp else 10.dp)
    val endPad = if (showTail && isMine) (if (compactBubbles) 13.dp else 16.dp) else (if (compactBubbles) 7.dp else 10.dp)

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val maxSwipePx = remember(density) { with(density) { 68.dp.toPx() } }
    val triggerPx = remember(density) { with(density) { 48.dp.toPx() } }
    val offsetX = remember { Animatable(0f) }
    var triggeredHaptic by remember { mutableStateOf(false) }

    val highlightBg by animateColorAsState(
        targetValue = if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent,
        animationSpec = tween(durationMillis = 320),
        label = "msg_highlight"
    )

    val swipeFraction = (abs(offsetX.value) / triggerPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(highlightBg, RoundedCornerShape(10.dp))
            .pointerInput(message.id, message.deletedForAll, isRtl) {
                if (message.deletedForAll) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(offsetX.value) >= triggerPx) {
                            onSwipeReply()
                        }
                        triggeredHaptic = false
                        scope.launch { offsetX.animateTo(0f, tween(180)) }
                    },
                    onDragCancel = {
                        triggeredHaptic = false
                        scope.launch { offsetX.animateTo(0f, tween(180)) }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = if (isRtl) {
                            (offsetX.value + dragAmount).coerceIn(-maxSwipePx, 0f)
                        } else {
                            (offsetX.value + dragAmount).coerceIn(0f, maxSwipePx)
                        }
                        scope.launch { offsetX.snapTo(next) }
                        if (!triggeredHaptic && abs(next) >= triggerPx) {
                            triggeredHaptic = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                )
            }
    ) {
        if (swipeFraction > 0.08f) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(34.dp)
                    .alpha(swipeFraction)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Reply,
                        contentDescription = strings.reply,
                        tint = if (swipeFraction >= 1f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .padding(
                    start = if (isMine) 48.dp else if (showTail) 0.dp else 7.dp,
                    end = if (isMine) if (showTail) 0.dp else 7.dp else 48.dp
                ),
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            val isGeminiMessage = !message.deletedForAll && (
                message.senderUid == "ai" ||
                    message.body.trimStart().startsWith("✨ Gemini AI:")
                )
            val bubbleBorder = when {
                isGeminiMessage -> BorderStroke(
                    1.1.dp,
                    Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, extras.auroraAccent)
                    )
                )
                else -> null
            }
            Surface(
                color = if (isGeminiMessage) MaterialTheme.colorScheme.surfaceContainerHigh else bubbleColor,
                shadowElevation = if (isGeminiMessage) 2.dp else 0.6.dp,
                border = bubbleBorder,
                shape = WhatsAppBubbleShape(isMine = isMine, showTail = showTail),
                modifier = Modifier
                    .widthIn(max = 318.dp)
                    .combinedClickable(
                        onClick = {
                            if (message.mediaId.isNotBlank() && message.kind != "voice" && message.kind != "audio" && !message.deletedForAll) {
                                onOpenMedia()
                            }
                        },
                        onDoubleClick = {
                            if (!message.deletedForAll) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDoubleTapReact()
                            }
                        },
                        onLongClick = onLongClick
                    )
            ) {
                Column(modifier = Modifier.padding(start = startPad, end = endPad, top = 7.dp, bottom = 6.dp)) {
                    if (isGeminiMessage) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(
                                            Color(0xFF00D4AA).copy(alpha = 0.18f),
                                            Color(0xFF4F8CFF).copy(alpha = 0.18f),
                                            Color(0xFF9B5CFF).copy(alpha = 0.18f)
                                        )
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF4F8CFF),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Gemini AI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4F8CFF)
                            )
                        }
                    } else if (isGroup && !isMine && showSenderName) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    if (message.forwarded && !message.deletedForAll) {
                        Text(
                            text = if (isAr) "↪ مُعاد توجيهها" else "↪ Forwarded",
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = textColor.copy(alpha = 0.65f)
                        )
                    }
                    if (message.replyToPreview.isNotBlank() && !message.deletedForAll) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 5.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(textColor.copy(alpha = 0.08f))
                                .clickable(enabled = message.replyToMessageId.isNotBlank()) { onTapReplyQuote() }
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(34.dp)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = message.replyToPreview,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }

                if (message.deletedForAll) {
                    Text(
                        text = strings.deletedMsgLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (message.kind == "poll") {
                    val totalVotes = if (message.pollAnonymous && message.pollOptionCounts.isNotEmpty()) {
                        message.pollOptionCounts.values.sum()
                    } else {
                        message.pollVoterMap.values.sumOf { raw -> raw.split(",").filter { it.isNotBlank() }.size }
                    }
                    val myVotes = message.pollVoterMap[currentUserId].orEmpty().split(",").filter { it.isNotBlank() }.toSet()
                    val isExpired = message.pollExpiresAt > 0L && System.currentTimeMillis() > message.pollExpiresAt
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = message.pollQuestion.ifBlank { message.body },
                            style = MaterialTheme.typography.titleSmall,
                            color = textColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (message.pollAnonymous || message.pollAllowMultiple || isExpired) {
                        Text(
                            text = listOfNotNull(
                                if (message.pollAnonymous) (if (isAr) "سري" else "Anonymous") else null,
                                if (message.pollAllowMultiple) (if (isAr) "متعدد" else "Multi-choice") else null,
                                if (isExpired) (if (isAr) "منتهي" else "Closed") else null
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.65f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    message.pollOptions.forEachIndexed { idx, option ->
                        val count = if (message.pollAnonymous && message.pollOptionCounts.isNotEmpty()) {
                            message.pollOptionCounts[idx.toString()] ?: 0
                        } else {
                            message.pollVoterMap.values.count { raw -> idx.toString() in raw.split(",") }
                        }
                        val ratio = if (totalVotes > 0) count.toFloat() / totalVotes.toFloat() else 0f
                        val isSelected = idx.toString() in myVotes
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !isExpired) { onVotePoll(idx) }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Outlined.StarOutline,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else textColor.copy(alpha = 0.5f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(option, style = MaterialTheme.typography.bodyMedium, color = textColor)
                                }
                                Text(count.toString(), style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.7f))
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.Black.copy(alpha = 0.14f)
                            )
                        }
                    }
                    Text(
                        text = "$totalVotes ${strings.votesLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.65f)
                    )
                } else if ((message.kind == "voice" || message.kind == "audio") && message.mediaId.isNotBlank()) {
                    VoiceMessageBubble(
                        mediaId = message.mediaId,
                        durationMs = message.voiceDurationMs,
                        isMine = isMine,
                        isAr = isAr,
                        onDownloadMedia = onDownloadMedia,
                        onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                    )
                } else if (message.mediaId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenMedia() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    message.viewOnce -> Icons.Outlined.Lock
                                    message.kind == "image" -> Icons.Outlined.Image
                                    else -> Icons.Outlined.Description
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (message.viewOnce) {
                                        if (currentUserId in message.viewOnceOpenedBy.keys) {
                                            if (isAr) "تم الفتح (عرض لمرة واحدة)" else "Opened (View Once)"
                                        } else {
                                            if (isAr) "وسائط لمرة واحدة — اضغط للعرض" else "View Once media — tap to open"
                                        }
                                    } else {
                                        message.mediaName.ifBlank { message.body }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = SecurityUtils.formatBytes(message.mediaSize).takeIf { message.mediaSize > 0 } ?: message.mediaMime,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                } else if (message.kind == "location") {
                    val lines = message.body.lines()
                    val title = lines.firstOrNull().orEmpty().ifBlank { if (isAr) "موقع جغرافي" else "Shared Location" }
                    val url = lines.firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
                        ?: "https://maps.google.com/?q=${Uri.encode(title)}"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure {
                                    Toast.makeText(context, if (isAr) "تعذر فتح الخرائط" else "Could not open maps", Toast.LENGTH_SHORT).show()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF25D366).copy(alpha = 0.22f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(if (isAr) "اضغط للفتح في الخرائط" else "Tap to open in Maps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = textColor.copy(alpha = 0.65f), modifier = Modifier.size(16.dp))
                        }
                    }
                } else if (message.kind == "contact") {
                    val contactLabel = message.body.removePrefix("👤 جهة اتصال:").removePrefix("👤 Contact:").trim()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Contact", contactLabel))
                                Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InitialsAvatar(name = contactLabel, colorHex = "#53BDEB", size = 36.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contactLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (isAr) "بطاقة جهة اتصال — اضغط للنسخ" else "Contact card — tap to copy", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.7f))
                            }
                            Icon(Icons.Outlined.ContentCopy, contentDescription = strings.copy, tint = textColor.copy(alpha = 0.65f), modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    val extractedUrl = remember(message.body) {
                        Regex("https?://\\S+").find(message.body)?.value
                    }
                    val safetyResult = remember(message.body, isMine, isTrustedSender) {
                        if (!isMine && !message.deletedForAll && !isTrustedSender) {
                            SecurityUtils.analyzeMessageSafety(message.body)
                        } else {
                            null
                        }
                    }
                    Text(
                        text = formatMessageText(message.body, Color.Black.copy(alpha = 0.18f)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                    if (safetyResult != null && safetyResult.isSuspicious) {
                        val isHigh = safetyResult.severity == "high"
                        val warnColor = if (isHigh) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                        val reasonText = (if (isAr) safetyResult.reasonsAr else safetyResult.reasonsEn).firstOrNull().orEmpty()
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = warnColor.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = if (isAr) "تنبيه أمان" else "Safety warning",
                                    tint = warnColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isHigh) {
                                            if (isAr) "تنبيه احتيال محتمل (فحص محلي)" else "Possible scam alert (on-device)"
                                        } else {
                                            if (isAr) "انتبه قبل فتح الرابط (فحص محلي)" else "Review link carefully (on-device)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = warnColor
                                    )
                                    if (reasonText.isNotBlank()) {
                                        Text(
                                            text = reasonText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (extractedUrl != null) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(extractedUrl)))
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                Text(
                                    text = extractedUrl.removePrefix("https://").removePrefix("http://").take(36),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isKept) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = "Kept", tint = textColor.copy(alpha = 0.7f), modifier = Modifier.size(12.dp))
                    }
                    if (isStarred) {
                        Icon(Icons.Rounded.Star, contentDescription = "Starred", tint = textColor.copy(alpha = 0.65f), modifier = Modifier.size(12.dp))
                    }
                    if (message.pinnedFlag && !message.deletedForAll) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = textColor.copy(alpha = 0.65f), modifier = Modifier.size(12.dp))
                    }
                    if (message.editedFlag && !message.deletedForAll) {
                        Text(strings.editedLabel, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.65f))
                    }
                    Text(formatTimestamp(message.createdAt), style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.68f))
                    if (isMine && !message.deletedForAll) {
                        val isReadByOther = message.readBy.keys.any { it != currentUserId }
                        val state = message.deliveryState.lowercase()
                        val tickIcon = when {
                            isReadByOther || state == "read" || state == "delivered" -> Icons.Rounded.DoneAll
                            state == "pending" || state == "sending" || state == "queued" -> Icons.Rounded.Schedule
                            else -> Icons.Rounded.Done
                        }
                        Icon(
                            imageVector = tickIcon,
                            contentDescription = message.deliveryState,
                            tint = if (isReadByOther || state == "read") extras.readTickBlue else textColor.copy(alpha = 0.58f),
                            modifier = Modifier.size(if (tickIcon == Icons.Rounded.Schedule) 13.dp else 15.dp)
                        )
                    }
                }
            }
        }
        if (message.reactions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 1.dp,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onTapReactionPill)
            ) {
                Text(
                    text = message.reactions.values.groupingBy { it }.eachCount()
                        .entries.joinToString(" ") { "${it.key}${if (it.value > 1) it.value else ""}" },
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }
        }
        }
    }
}
