package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.UiState
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.formatMessageText
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    conversation: Conversation,
    messagesState: UiState<List<ChatMessage>>,
    currentUserId: String,
    onBack: () -> Unit,
    onSendMessage: (body: String, replyToId: String?, replyPreview: String?) -> Unit,
    onSendPoll: (question: String, options: List<String>) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onEditMessage: (messageId: String, newBody: String) -> Unit,
    onDeleteMessageForAll: (messageId: String) -> Unit,
    onTogglePinMessage: (messageId: String, pinned: Boolean) -> Unit,
    onReact: (ChatMessage, String) -> Unit,
    onUpdateConversationSettings: (disappearingHours: Long, onlyAdminsPost: Boolean, description: String) -> Unit,
    onReportMessage: (ChatMessage) -> Unit,
    onRetry: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalStrings.current
    val context = LocalContext.current
    val extras = DarkChatThemeDefaults.colors
    val scope = rememberCoroutineScope()

    var composerText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showFormatBar by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val allMessages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val displayedMessages by remember(allMessages, searchQuery, showSearchBar) {
        derivedStateOf {
            val q = if (showSearchBar) searchQuery.trim().lowercase() else ""
            if (q.isEmpty()) allMessages
            else allMessages.filter {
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

    LaunchedEffect(allMessages.size) {
        if (allMessages.isNotEmpty() && !showSearchBar) {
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
                                .clickable { showInfoSheet = true }
                                .padding(end = 6.dp)
                        ) {
                            InitialsAvatar(
                                name = conversation.title,
                                colorHex = conversation.avatarColorHex,
                                size = 38.dp,
                                onlineDot = conversation.conversationType == "direct"
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = conversation.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${conversation.memberUids.size} ${strings.membersLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        IconButton(
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) searchQuery = ""
                            },
                            modifier = Modifier.testTag("chat_search_toggle")
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = strings.searchMessagesHint)
                        }
                        IconButton(
                            onClick = { showPollDialog = true },
                            modifier = Modifier.testTag("chat_create_poll_button")
                        ) {
                            Icon(Icons.Outlined.Poll, contentDescription = strings.pollTitle)
                        }
                        IconButton(onClick = { showInfoSheet = true }) {
                            Icon(Icons.Outlined.Info, contentDescription = strings.chatInfoTitle)
                        }
                    }
                )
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
                            shape = RoundedCornerShape(14.dp),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Brush.verticalGradient(listOf(extras.chatCanvasTop, extras.chatCanvasBottom)))
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (pinnedMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val idx = displayedMessages.indexOfFirst { it.id == pinnedMessage.id }
                            if (idx >= 0) scope.launch { listState.animateScrollToItem(idx) }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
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

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (messagesState) {
                    is UiState.Loading -> LoadingStatePanel()
                    is UiState.Error -> ErrorRetryPanel(message = messagesState.message, onRetry = onRetry)
                    is UiState.Success -> {
                        if (displayedMessages.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = if (showSearchBar && searchQuery.isNotBlank()) "0 results" else strings.messageHintNoMessages,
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(displayedMessages, key = { _, it -> it.id }) { idx, msg ->
                                    val curDay = msg.createdAt?.toDate()?.let { dayKey(it) }
                                    val prevDay = if (idx > 0) displayedMessages[idx - 1].createdAt?.toDate()?.let { dayKey(it) } else null
                                    if (curDay != null && curDay != prevDay) {
                                        DateSeparatorPill(
                                            date = msg.createdAt.toDate(),
                                            todayLabel = strings.todayLabel,
                                            yesterdayLabel = strings.yesterdayLabel
                                        )
                                    }
                                    MessageBubbleItem(
                                        message = msg,
                                        isMine = msg.senderUid == currentUserId,
                                        isGroup = conversation.conversationType != "direct",
                                        currentUserId = currentUserId,
                                        onVotePoll = { optIdx -> onVotePoll(msg, optIdx) },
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
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp)
                            .testTag("chat_scroll_bottom_fab")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                    }
                }
            }

            // Reply / Edit Preview Strip
            val bannerMsg = editingMessage ?: replyingTo
            if (bannerMsg != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (editingMessage != null) Icons.Outlined.Edit else Icons.AutoMirrored.Outlined.Reply,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = bannerMsg.body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            replyingTo = null
                            editingMessage = null
                            composerText = ""
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                        }
                    }
                }
            }

            // Formatting Quick Toolbar
            AnimatedVisibility(visible = showFormatBar && canPost) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { composerText += "*bold*" },
                            label = { Text("B", fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { composerText += "_italic_" },
                            label = { Text("I", fontStyle = FontStyle.Italic) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { composerText += "`code`" },
                            label = { Text("<>", fontFamily = JetBrainsMonoFamily) }
                        )
                    }
                }
            }

            // Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!canPost) {
                    Text(
                        text = strings.onlyAdminsPostLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showFormatBar = !showFormatBar }) {
                            Icon(
                                Icons.Outlined.FormatBold,
                                contentDescription = "Format",
                                tint = if (showFormatBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = composerText,
                            onValueChange = { composerText = it },
                            placeholder = { Text(strings.typeMessage, style = MaterialTheme.typography.bodySmall) },
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_composer_input")
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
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
                                            onSendMessage(text, replyingTo?.id, replyingTo?.body?.take(120))
                                            replyingTo = null
                                        }
                                        composerText = ""
                                    }
                                },
                                modifier = Modifier.testTag("chat_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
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

    selectedMessage?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(modifier = Modifier.padding(bottom = 26.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("👍", "❤️", "😂", "🔥", "🙏").forEach { reaction ->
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

    if (showInfoSheet) {
        var desc by remember(conversation.id) { mutableStateOf(conversation.description) }
        var disappearing by remember(conversation.id) { mutableLongStateOf(conversation.disappearingHours) }
        var onlyAdmins by remember(conversation.id) { mutableStateOf(conversation.onlyAdminsPost) }
        ModalBottomSheet(onDismissRequest = { showInfoSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InitialsAvatar(name = conversation.title, colorHex = conversation.avatarColorHex, size = 54.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(conversation.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${conversation.memberUids.size} ${strings.membersLabel} • ${conversation.conversationType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (conversation.inviteCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(conversation.inviteCode, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            TextButton(onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Invite Code", conversation.inviteCode))
                                Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                            }) {
                                Text(strings.copyBtn)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(strings.descriptionLabel) },
                    enabled = isConvAdmin,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(strings.disappearingLabel, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0L to strings.disappearingOff, 24L to "24h", 168L to "7d").forEach { (h, label) ->
                        FilterChip(
                            selected = disappearing == h,
                            onClick = { if (isConvAdmin) disappearing = h },
                            label = { Text(label) }
                        )
                    }
                }
                if (conversation.conversationType != "direct") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.onlyAdminsPostLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = onlyAdmins, onCheckedChange = { if (isConvAdmin) onlyAdmins = it })
                    }
                }
                if (isConvAdmin) {
                    Button(
                        onClick = {
                            onUpdateConversationSettings(disappearing, onlyAdmins, desc)
                            showInfoSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }

    if (showPollDialog) {
        var question by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text(strings.pollTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text(strings.pollQuestionLabel) }, singleLine = true)
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("${strings.pollOptionHint} 1") }, singleLine = true)
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("${strings.pollOptionHint} 2") }, singleLine = true)
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("${strings.pollOptionHint} 3") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val opts = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotEmpty() }
                    if (question.isNotBlank() && opts.size >= 2) {
                        onSendPoll(question.trim(), opts)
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
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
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
    currentUserId: String,
    onVotePoll: (Int) -> Unit,
    onLongClick: () -> Unit
) {
    val strings = LocalStrings.current
    val extras = DarkChatThemeDefaults.colors
    val bubbleColor = if (isMine) extras.sentBubble else extras.receivedBubble
    val textColor = if (isMine) extras.onSentBubble else extras.onReceivedBubble

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            border = BorderStroke(
                0.75.dp,
                if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(onClick = {}, onLongClick = onLongClick)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (isGroup && !isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                }
                if (message.replyToPreview.isNotBlank() && !message.deletedForAll) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp)
                    ) {
                        Text(
                            text = message.replyToPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                    val totalVotes = message.pollVoterMap.size
                    val myVote = message.pollVoterMap[currentUserId]
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = message.pollQuestion.ifBlank { message.body },
                            style = MaterialTheme.typography.titleSmall,
                            color = textColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    message.pollOptions.forEachIndexed { idx, option ->
                        val count = message.pollVoterMap.values.count { it == idx.toString() }
                        val ratio = if (totalVotes > 0) count.toFloat() / totalVotes.toFloat() else 0f
                        val isSelected = myVote == idx.toString()
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onVotePoll(idx) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                        if (isSelected) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                        }
                                        Text(option, style = MaterialTheme.typography.bodySmall, color = textColor)
                                    }
                                    Text(
                                        text = if (totalVotes > 0) "${(ratio * 100).toInt()}% ($count)" else "0",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (totalVotes > 0) {
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$totalVotes ${strings.votesLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = formatMessageText(message.body, MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }

                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (message.editedFlag && !message.deletedForAll) {
                        Text(strings.editedLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(formatTimestamp(message.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (isMine) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = message.deliveryState,
                            tint = if (message.deliveryState == "read") MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        if (message.reactions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp)
            ) {
                Text(
                    text = message.reactions.values.groupingBy { it }.eachCount()
                        .entries.joinToString(" ") { "${it.key}${if (it.value > 1) it.value else ""}" },
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
