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
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import com.example.core.SecurityUtils
import com.example.data.ChatEvent
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.GroupMemberInfo
import com.example.data.JoinRequest
import com.example.data.PublicProfile
import com.example.data.TypingEntry
import com.example.data.UiState
import com.example.ui.PendingOutboxItem
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.VoiceMessageBubble
import com.example.ui.components.VoiceRecorderBar
import com.example.ui.components.WhatsAppBubbleShape
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.formatMessageText
import com.example.ui.components.formatTimestamp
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
    onDeleteEvent: suspend (String) -> Result<Unit> = { Result.failure(Exception("Unavailable")) }
) {
    BackHandler { onBack() }

    val strings = LocalStrings.current
    val context = LocalContext.current
    val extras = DarkChatThemeDefaults.colors
    val scope = rememberCoroutineScope()

    var composerText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editingPollMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var messageInfoTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var viewingMediaMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showGroupInfoScreen by remember { mutableStateOf(false) }
    var showEventsSheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showStarredOnly by remember { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var pendingViewOncePhoto by remember { mutableStateOf(false) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }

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
    val pinnedMessage = allMessages.lastOrNull { it.pinnedFlag && !it.deletedForAll }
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
                                onlineDot = false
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
                                    Text(
                                        text = typingLabel ?: if (conversation.conversationType == "direct") {
                                            if (isAr) "اضغط للمعلومات والوسائط" else "Tap for info & media"
                                        } else {
                                            "${conversation.memberUids.size} ${strings.membersLabel}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (typingLabel != null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (conversation.disappearingHours > 0L) {
                                        Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text("${conversation.disappearingHours}h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
                                DropdownMenuItem(
                                    text = { Text(strings.pollTitle) },
                                    leadingIcon = { Icon(Icons.Outlined.Poll, null) },
                                    onClick = {
                                        showPollDialog = true
                                        showOverflowMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "نسخ سجل الدردشة" else "Export / Copy chat") },
                                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                    onClick = {
                                        val exportText = allMessages.filter { !it.deletedForAll }
                                            .joinToString("\n") { "[${formatTimestamp(it.createdAt)}] ${it.senderName}: ${it.body.ifBlank { it.pollQuestion }}" }
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText(conversation.title, exportText))
                                        Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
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
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(strings.searchMessagesHint, style = MaterialTheme.typography.bodySmall) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("chat_in_search_input")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(extras.chatCanvasTop)
        ) {
            // Subtle WhatsApp-style vector doodle wallpaper
            WhatsAppWallpaperPattern(color = extras.wallpaperDoodle)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                if (pinnedMessage != null && !showStarredOnly) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val idx = displayedMessages.indexOfFirst { it.id == pinnedMessage.id }
                                if (idx >= 0) scope.launch { listState.animateScrollToItem(idx) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = pinnedMessage.body.ifBlank { pinnedMessage.pollQuestion },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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
                                                            tint = extras.warning,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = if (isAr) {
                                                                "الرسائل محمية عبر الخادم (Bearer). التشفير التام E2EE غير مدمج حالياً."
                                                            } else {
                                                                "Messages protected by server Bearer auth. Signal E2EE not bundled yet."
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = extras.warning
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
                                        val isFirstInGroup = prevMsg == null || newDay || prevMsg.senderUid != msg.senderUid
                                        if (!newDay && isFirstInGroup && idx > 0) {
                                            Spacer(Modifier.height(6.dp))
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
                                            currentUserId = currentUserId,
                                            onVotePoll = { optIdx -> onVotePoll(msg, optIdx) },
                                            onOpenMedia = { viewingMediaMessage = msg },
                                            onDownloadMedia = onDownloadMedia,
                                            onSwipeReply = {
                                                if (!msg.deletedForAll) replyingTo = msg
                                            },
                                            onDoubleTapReact = {
                                                if (!msg.deletedForAll) onReact(msg, "❤️")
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
                            FilterChip(selected = false, onClick = { composerText += "*bold*" }, label = { Text("B", fontWeight = FontWeight.Bold) })
                            FilterChip(selected = false, onClick = { composerText += "_italic_" }, label = { Text("I", fontStyle = FontStyle.Italic) })
                            FilterChip(selected = false, onClick = { composerText += "`code`" }, label = { Text("<>", fontFamily = JetBrainsMonoFamily) })
                        }
                    }
                }

                // WhatsApp-authentic floating pill composer OR live VoiceRecorderBar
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
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(24.dp),
                            tonalElevation = 2.dp,
                            shadowElevation = 1.dp,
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
                                            onValueChange = { composerText = it },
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
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(50.dp)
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
                    AttachTile(Icons.Outlined.LocationOn, if (isAr) "موقع نصي" else "Location", Color(0xFF25D366)) {
                        onSendMessage(if (isAr) "📍 موقع مشارك (نص)" else "📍 Location note", "location", null, null)
                        showAttachSheet = false
                    }
                    AttachTile(Icons.Outlined.Person, if (isAr) "جهة اتصال" else "Contact", Color(0xFF53BDEB)) {
                        onSendMessage(if (isAr) "👤 جهة اتصال: ${conversation.title}" else "👤 Contact: ${conversation.title}", "contact", null, null)
                        showAttachSheet = false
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
                    listOf("👍", "❤️", "😂", "😮", "😢", "🙏").forEach { reaction ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(44.dp)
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
                    ListItem(
                        headlineContent = { Text(if (isAr) "إعادة توجيه" else "Forward") },
                        leadingContent = { Icon(Icons.AutoMirrored.Outlined.Forward, contentDescription = null) },
                        modifier = Modifier.clickable {
                            forwardingMessage = msg
                            selectedMessage = null
                        }
                    )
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

    // Forward Message Sheet
    forwardingMessage?.let { msg ->
        val targets = allConversations.filter { it.id != conversation.id }
        AlertDialog(
            onDismissRequest = { forwardingMessage = null },
            title = { Text(if (isAr) "إعادة توجيه إلى..." else "Forward to...") },
            text = {
                if (targets.isEmpty()) {
                    Text(if (isAr) "لا توجد محادثات أخرى بعد." else "No other conversations yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        targets.take(10).forEach { target ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onForwardMessage(target, msg.body.ifBlank { msg.pollQuestion })
                                        Toast.makeText(context, if (isAr) "تمت إعادة التوجيه" else "Forwarded", Toast.LENGTH_SHORT).show()
                                        forwardingMessage = null
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialsAvatar(name = target.title, colorHex = target.avatarColorHex, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(target.title, style = MaterialTheme.typography.titleSmall)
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

    // Message Info Dialog (showing readBy respecting privacy settings)
    messageInfoTarget?.let { infoMsg ->
        AlertDialog(
            onDismissRequest = { messageInfoTarget = null },
            title = { Text(if (isAr) "معلومات الرسالة" else "Message Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            Text("• $uid", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall)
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
            title = { Text(if (isAr) "تعديل سؤال الاستطلاع" else "Edit Poll Question") },
            text = {
                OutlinedTextField(
                    value = qDraft,
                    onValueChange = { qDraft = it },
                    label = { Text(strings.pollQuestionLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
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

    // Enhanced Poll Creation Dialog (multi-choice, anonymous, expiry)
    if (showPollDialog) {
        var question by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        var allowMultiple by remember { mutableStateOf(false) }
        var anonymous by remember { mutableStateOf(false) }
        var expiryHours by remember { mutableLongStateOf(0L) }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text(strings.pollTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text(strings.pollQuestionLabel) }, singleLine = true)
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("${strings.pollOptionHint} 1") }, singleLine = true)
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("${strings.pollOptionHint} 2") }, singleLine = true)
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("${strings.pollOptionHint} 3") }, singleLine = true)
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
                            FilterChip(selected = expiryHours == h, onClick = { expiryHours = h }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val opts = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotEmpty() }
                    if (question.isNotBlank() && opts.size >= 2) {
                        val expAt = if (expiryHours > 0L) System.currentTimeMillis() + expiryHours * 3_600_000L else 0L
                        onSendPollEnhanced(question.trim(), opts, allowMultiple, anonymous, expAt)
                        showPollDialog = false
                    }
                }) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showPollDialog = false }) { Text(strings.cancel) }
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
        Surface(shape = CircleShape, color = tint, modifier = Modifier.size(52.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Lightweight vector doodle pattern inspired by WhatsApp's signature chat background.
 */
@Composable
private fun WhatsAppWallpaperPattern(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = color.copy(alpha = 0.28f)
        val stepX = 86.dp.toPx()
        val stepY = 86.dp.toPx()
        var y = 24f
        var row = 0
        while (y < size.height + stepY) {
            var x = if (row % 2 == 0) 18f else 58f
            while (x < size.width + stepX) {
                drawCircle(
                    color = stroke,
                    radius = 7.dp.toPx(),
                    center = Offset(x, y),
                    style = Stroke(width = 1.1.dp.toPx())
                )
                drawRoundRect(
                    color = stroke,
                    topLeft = Offset(x + 28.dp.toPx(), y + 20.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(18.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.1.dp.toPx())
                )
                drawLine(
                    color = stroke,
                    start = Offset(x - 16.dp.toPx(), y + 36.dp.toPx()),
                    end = Offset(x - 4.dp.toPx(), y + 24.dp.toPx()),
                    strokeWidth = 1.1.dp.toPx()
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
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shadowElevation = 0.5.dp
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

private fun dayKey(date: Date): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(date)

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
    currentUserId: String,
    onVotePoll: (Int) -> Unit,
    onOpenMedia: () -> Unit,
    onDownloadMedia: suspend (String) -> Result<Pair<ByteArray, String>>,
    onSwipeReply: () -> Unit = {},
    onDoubleTapReact: () -> Unit = {},
    onTapReplyQuote: () -> Unit = {},
    onLongClick: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val extras = DarkChatThemeDefaults.colors
    val bubbleColor = if (isMine) extras.sentBubble else extras.receivedBubble
    val textColor = if (isMine) extras.onSentBubble else extras.onReceivedBubble
    val isAr = strings.filterAll == "الكل"
    val startPad = if (showTail && !isMine) 16.dp else 10.dp
    val endPad = if (showTail && isMine) 16.dp else 10.dp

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
            Surface(
                color = bubbleColor,
                shadowElevation = 0.7.dp,
                shape = WhatsAppBubbleShape(isMine = isMine, showTail = showTail),
                modifier = Modifier
                    .widthIn(max = 312.dp)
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
                Column(modifier = Modifier.padding(start = startPad, end = endPad, top = 6.dp, bottom = 6.dp)) {
                    if (isGroup && !isMine && showSenderName) {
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
                                .background(Color.Black.copy(alpha = 0.14f))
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
                } else {
                    Text(
                        text = formatMessageText(message.body, Color.Black.copy(alpha = 0.18f)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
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
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = message.deliveryState,
                            tint = if (isReadByOther) extras.readTickBlue else textColor.copy(alpha = 0.55f),
                            modifier = Modifier.size(15.dp)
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
                modifier = Modifier.padding(top = 2.dp, start = 8.dp, end = 8.dp)
            ) {
                Text(
                    text = message.reactions.values.groupingBy { it }.eachCount()
                        .entries.joinToString(" ") { "${it.key}${if (it.value > 1) it.value else ""}" },
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        }
    }
}
