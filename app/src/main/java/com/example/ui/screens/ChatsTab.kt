package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.ChatDraftStore
import com.example.data.ChatLabel
import com.example.data.Conversation
import com.example.data.CustomChatList
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults

private enum class ChatFilter { ALL, UNREAD, FAVORITES, GROUPS, ARCHIVED }

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatsTab(
    conversationsState: UiState<List<Conversation>>,
    currentUserId: String,
    directory: List<PublicProfile> = emptyList(),
    lockedChatIds: Set<String> = emptySet(),
    manualUnreadIds: Set<String> = emptySet(),
    customLists: List<CustomChatList> = emptyList(),
    chatLabels: List<ChatLabel> = emptyList(),
    activeStatusAuthorUids: Set<String> = emptySet(),
    aiEnabled: Boolean = true,
    onOpenAiAssistant: () -> Unit = {},
    onOpenCustomListsManager: () -> Unit = {},
    onToggleChatLabel: (chatId: String, labelId: String) -> Unit = { _, _ -> },
    onToggleManualUnread: (Conversation) -> Unit = {},
    onOpenConversation: (Conversation) -> Unit,
    onStartVoiceCall: (Conversation) -> Unit = {},
    onStartVideoCall: (Conversation) -> Unit = {},
    onTogglePin: (Conversation) -> Unit,
    onToggleMute: (Conversation) -> Unit,
    onToggleFavorite: (Conversation) -> Unit,
    onToggleArchive: (Conversation) -> Unit,
    onToggleLockChat: (Conversation) -> Unit = {},
    onOpenLockedFolder: () -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
    onMarkRead: (Conversation) -> Unit,
    onDeleteConversation: (Conversation) -> Unit,
    onReportConversation: (Conversation) -> Unit,
    onOpenJoinInvite: () -> Unit,
    onRetry: () -> Unit,
    activeTasksCount: Int = 0,
    notesCount: Int = 0,
    dndActiveNow: Boolean = false,
    focusMoodEmoji: String = "🟢",
    focusMoodLabel: String = "",
    onOpenPersonalNotes: () -> Unit = {},
    onOpenChatTasks: () -> Unit = {},
    onOpenNotificationCenter: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenFocusMood: () -> Unit = {},
    onQuickChatWithContact: (PublicProfile) -> Unit = {}
) {
    val strings = LocalStrings.current
    val isAr = strings.filterAll == "الكل"
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ChatFilter.ALL) }
    var activeCustomListId by remember { mutableStateOf<String?>(null) }
    var selectedForActions by remember { mutableStateOf<Conversation?>(null) }
    var quickProfileConv by remember { mutableStateOf<Conversation?>(null) }
    var multiSelectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val inMultiSelect = multiSelectedIds.isNotEmpty()

    val onlineUids = remember(directory) {
        directory.filter { it.onlineState.equals("online", ignoreCase = true) }.map { it.userId }.toSet()
    }

    val allData = (conversationsState as? UiState.Success)?.data ?: emptyList()
    val unlockedData = allData.filter { it.id !in lockedChatIds }
    val countUnread = unlockedData.count { (it.unreadCount > 0 || it.id in manualUnreadIds) && !it.archivedFlag }
    val countFav = unlockedData.count { it.favoriteFlag }
    val countGroups = unlockedData.count { it.conversationType == "group" || it.conversationType == "announcement" }
    val countArchived = unlockedData.count { it.archivedFlag }
    val archivedUnread = unlockedData.count { it.archivedFlag && (it.unreadCount > 0 || it.id in manualUnreadIds) }
    val countLocked = allData.count { it.id in lockedChatIds }

    val extras = DarkChatThemeDefaults.colors

    Column(modifier = Modifier.fillMaxSize()) {
        // Multi-select Bulk Actions Header OR WhatsApp Search Pill
        if (inMultiSelect) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { multiSelectedIds = emptySet() }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(
                        text = if (isAr) "${multiSelectedIds.size} محدد" else "${multiSelectedIds.size} selected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    val targets = allData.filter { it.id in multiSelectedIds }
                    IconButton(onClick = {
                        targets.forEach(onTogglePin)
                        multiSelectedIds = emptySet()
                    }) {
                        Icon(Icons.Outlined.PushPin, contentDescription = strings.pin, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    IconButton(onClick = {
                        targets.forEach(onToggleMute)
                        multiSelectedIds = emptySet()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.VolumeOff, contentDescription = strings.mute, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    IconButton(onClick = {
                        targets.forEach(onToggleArchive)
                        multiSelectedIds = emptySet()
                    }) {
                        Icon(Icons.Outlined.Archive, contentDescription = strings.archive, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    IconButton(onClick = {
                        targets.forEach(onToggleLockChat)
                        multiSelectedIds = emptySet()
                    }) {
                        Icon(Icons.Outlined.Lock, contentDescription = if (isAr) "قفل" else "Lock", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    IconButton(onClick = {
                        targets.forEach(onMarkRead)
                        multiSelectedIds = emptySet()
                    }) {
                        Icon(Icons.Outlined.DoneAll, contentDescription = strings.markRead, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        } else {
            // Modern WhatsApp 2025/2026 Rounded Pill Search Bar ("Ask AI or search...")
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = extras.searchPill,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (aiEnabled) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.4.dp,
                                    brush = Brush.linearGradient(
                                        listOf(Color(0xFF00D4AA), Color(0xFF3B82F6), Color(0xFF8B5CF6))
                                    ),
                                    shape = CircleShape
                                )
                                .clickable { onOpenAiAssistant() }
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (aiEnabled) {
                                    if (isAr) "اسأل الذكاء الاصطناعي أو ابحث..." else "Ask AI or search..."
                                } else strings.searchPlaceholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chats_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = strings.close,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenGlobalSearch,
                        modifier = Modifier.testTag("open_global_search_button")
                    ) {
                        Icon(
                            Icons.Outlined.TravelExplore,
                            contentDescription = if (isAr) "بحث في الخادم" else "Server Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Authentic WhatsApp Filter Pills + Custom Lists
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple(ChatFilter.ALL, strings.filterAll, 0),
                Triple(ChatFilter.UNREAD, strings.filterUnread, countUnread),
                Triple(ChatFilter.FAVORITES, strings.filterFavorites, countFav),
                Triple(ChatFilter.GROUPS, strings.filterGroups, countGroups)
            ).forEach { (filter, label, count) ->
                val isSelected = activeCustomListId == null && activeFilter == filter
                val chipText = if (count > 0) "$label $count" else label
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        activeCustomListId = null
                        activeFilter = filter
                    },
                    label = {
                        Text(
                            chipText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = extras.searchPill,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                )
            }

            // Custom User-Created Lists (WhatsApp 2025 feature)
            customLists.forEach { list ->
                val selected = activeCustomListId == list.id
                FilterChip(
                    selected = selected,
                    onClick = {
                        activeCustomListId = if (selected) null else list.id
                    },
                    label = {
                        val txt = if (list.chatIds.isNotEmpty()) "${list.name} ${list.chatIds.size}" else list.name
                        Text(txt, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                    },
                    shape = RoundedCornerShape(999.dp),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = extras.searchPill,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }

            // Add / Manage Custom Lists "+" pill
            FilterChip(
                selected = false,
                onClick = onOpenCustomListsManager,
                label = {
                    Icon(Icons.Rounded.Add, contentDescription = if (isAr) "قائمة جديدة" else "New list", modifier = Modifier.size(18.dp))
                },
                shape = RoundedCornerShape(999.dp),
                border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = extras.searchPill,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("manage_custom_lists_chip")
            )

            if (countUnread > 0) {
                FilterChip(
                    selected = false,
                    onClick = {
                        unlockedData.filter { (it.unreadCount > 0 || it.id in manualUnreadIds) && !it.archivedFlag }.forEach(onMarkRead)
                        Toast.makeText(
                            context,
                            if (isAr) "تم تعليم جميع المحادثات كمقروءة" else "All chats marked as read",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    leadingIcon = { Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text(if (isAr) "قراءة الكل" else "Read all", style = MaterialTheme.typography.labelMedium) },
                    shape = RoundedCornerShape(999.dp),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("chats_mark_all_read_chip")
                )
            }
            FilterChip(
                selected = false,
                onClick = onOpenJoinInvite,
                leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text(strings.joinBtn, style = MaterialTheme.typography.labelMedium) },
                shape = RoundedCornerShape(999.dp),
                border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = extras.searchPill,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("chats_join_invite_chip")
            )
        }

        when (conversationsState) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> ErrorRetryPanel(message = conversationsState.message, onRetry = onRetry)
            is UiState.Success -> {
                val activeCustomList = customLists.firstOrNull { it.id == activeCustomListId }
                val filtered by remember(conversationsState.data, searchQuery, activeFilter, activeCustomList, lockedChatIds, manualUnreadIds) {
                    derivedStateOf {
                        conversationsState.data
                            .filter { conv ->
                                if (conv.id in lockedChatIds) return@filter false
                                val matchesFilter = if (activeCustomList != null) {
                                    conv.id in activeCustomList.chatIds
                                } else {
                                    when (activeFilter) {
                                        ChatFilter.ALL -> !conv.archivedFlag
                                        ChatFilter.UNREAD -> (conv.unreadCount > 0 || conv.id in manualUnreadIds) && !conv.archivedFlag
                                        ChatFilter.FAVORITES -> conv.favoriteFlag
                                        ChatFilter.GROUPS -> conv.conversationType == "group" || conv.conversationType == "announcement"
                                        ChatFilter.ARCHIVED -> conv.archivedFlag
                                    }
                                }
                                val q = searchQuery.trim().lowercase()
                                val matchesQuery = q.isEmpty() ||
                                    conv.title.lowercase().contains(q) ||
                                    conv.lastMessageText.lowercase().contains(q)
                                matchesFilter && matchesQuery
                            }
                            .sortedWith(compareByDescending<Conversation> { it.pinnedFlag })
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 104.dp)
                ) {
                    // Online Now Story-Style Strip (100% real directory onlineState)
                    val onlinePeople = directory.filter { it.onlineState.equals("online", ignoreCase = true) && it.userId != currentUserId }
                    if (onlinePeople.isNotEmpty() && searchQuery.isBlank() && activeCustomList == null) {
                        item(key = "online_now_strip") {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp)) {
                                Text(
                                    text = if (isAr) "متصلون الآن (${onlinePeople.size})" else "Online now (${onlinePeople.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extras.onlineDot,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    onlinePeople.take(16).forEach { person ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(58.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onQuickChatWithContact(person) }
                                                .padding(vertical = 4.dp)
                                        ) {
                                            InitialsAvatar(
                                                name = person.displayName,
                                                colorHex = person.avatarColorHex,
                                                size = 46.dp,
                                                onlineDot = true,
                                                ringColor = extras.onlineDot.copy(alpha = 0.7f)
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = person.displayName.substringBefore(" "),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Sleek Personal Workspace Quick Dock (100% real actions & live badges)
                    if (searchQuery.isBlank() && activeCustomList == null && activeFilter == ChatFilter.ALL) {
                        item(key = "workspace_quick_dock") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onOpenFocusMood() }
                                ) {
                                    Text(
                                        text = if (focusMoodLabel.isNotBlank()) "$focusMoodEmoji $focusMoodLabel" else "$focusMoodEmoji",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onOpenPersonalNotes() }
                                ) {
                                    Text(
                                        text = if (notesCount > 0) (if (isAr) "📝 ملاحظات ($notesCount)" else "📝 Notes ($notesCount)")
                                        else (if (isAr) "📝 ملاحظاتي" else "📝 Notes"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (activeTasksCount > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onOpenChatTasks() }
                                ) {
                                    Text(
                                        text = if (activeTasksCount > 0) (if (isAr) "✅ مهام ($activeTasksCount)" else "✅ Tasks ($activeTasksCount)")
                                        else (if (isAr) "✅ المهام" else "✅ Tasks"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                                if (dndActiveNow) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onOpenNotificationCenter() }
                                    ) {
                                        Text(
                                            text = if (isAr) "🌙 وضع الهدوء" else "🌙 DND Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onOpenInsights() }
                                ) {
                                    Text(
                                        text = if (isAr) "📊 الإحصائيات" else "📊 Insights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Authentic flat WhatsApp Locked Chats inline row
                    if (countLocked > 0 && searchQuery.isBlank() && activeCustomList == null) {
                        item(key = "locked_chats_banner") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenLockedFolder() }
                                    .padding(horizontal = 24.dp, vertical = 14.dp)
                                    .testTag("locked_chats_folder_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.width(24.dp))
                                Text(
                                    text = if (isAr) "المحادثات المقفلة" else "Locked chats",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = countLocked.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Authentic flat WhatsApp Archived inline row
                    if (countArchived > 0 && searchQuery.isBlank() && activeCustomList == null) {
                        item(key = "archived_banner") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeFilter = if (activeFilter == ChatFilter.ARCHIVED) ChatFilter.ALL else ChatFilter.ARCHIVED
                                    }
                                    .padding(horizontal = 24.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Archive,
                                    contentDescription = null,
                                    tint = if (activeFilter == ChatFilter.ARCHIVED) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.width(24.dp))
                                Text(
                                    text = if (activeFilter == ChatFilter.ARCHIVED) "${strings.filterArchived} (← ${strings.filterAll})" else strings.filterArchived,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeFilter == ChatFilter.ARCHIVED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (archivedUnread > 0) archivedUnread.toString() else countArchived.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (archivedUnread > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = strings.emptyChatsTitle,
                                subtitle = strings.emptyChatsSubtitle,
                                drawableRes = R.drawable.img_empty_chats_1797699720987
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { conv ->
                            val peerUid = conv.memberUids.firstOrNull { it != currentUserId }
                            val isPeerOnline = conv.conversationType == "direct" && peerUid != null && peerUid in onlineUids
                            val hasUnviewedStatus = conv.conversationType == "direct" && peerUid != null && peerUid in activeStatusAuthorUids
                            val isSelected = conv.id in multiSelectedIds
                            val isManualUnread = conv.id in manualUnreadIds
                            val convLabels = chatLabels.filter { conv.id in it.chatIds }

                            ConversationRow(
                                conversation = conv,
                                currentUserId = currentUserId,
                                appName = strings.appName,
                                isPeerOnline = isPeerOnline,
                                hasUnviewedStatus = hasUnviewedStatus,
                                isSelected = isSelected,
                                isManualUnread = isManualUnread,
                                labels = convLabels,
                                onAvatarClick = {
                                    if (inMultiSelect) {
                                        multiSelectedIds = if (isSelected) multiSelectedIds - conv.id else multiSelectedIds + conv.id
                                    } else {
                                        quickProfileConv = conv
                                    }
                                },
                                onClick = {
                                    if (inMultiSelect) {
                                        multiSelectedIds = if (isSelected) multiSelectedIds - conv.id else multiSelectedIds + conv.id
                                    } else {
                                        onOpenConversation(conv)
                                    }
                                },
                                onLongClick = {
                                    if (inMultiSelect) {
                                        multiSelectedIds = if (isSelected) multiSelectedIds - conv.id else multiSelectedIds + conv.id
                                    } else {
                                        selectedForActions = conv
                                    }
                                }
                            )
                            WhatsAppHairlineDivider(startIndent = 80.dp)
                        }
                    }

                    // WhatsApp-style privacy footer
                    item(key = "privacy_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.authSecurityNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    selectedForActions?.let { conv ->
        val isManualUnread = conv.id in manualUnreadIds
        ModalBottomSheet(onDismissRequest = { selectedForActions = null }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = conv.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text(if (isAr) "تحديد متعدد" else "Select multiple") },
                    leadingContent = { Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable {
                        multiSelectedIds = setOf(conv.id)
                        selectedForActions = null
                    }
                )
                ListItem(
                    headlineContent = { Text(if (conv.pinnedFlag) strings.unpin else strings.pin) },
                    leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onTogglePin(conv)
                        selectedForActions = null
                    }
                )
                ListItem(
                    headlineContent = { Text(if (conv.favoriteFlag) strings.unfavorite else strings.favorite) },
                    leadingContent = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onToggleFavorite(conv)
                        selectedForActions = null
                    }
                )
                ListItem(
                    headlineContent = { Text(if (conv.mutedFlag) strings.unmute else strings.mute) },
                    leadingContent = { Icon(Icons.AutoMirrored.Outlined.VolumeOff, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onToggleMute(conv)
                        selectedForActions = null
                    }
                )
                ListItem(
                    headlineContent = { Text(if (conv.archivedFlag) strings.unarchive else strings.archive) },
                    leadingContent = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onToggleArchive(conv)
                        selectedForActions = null
                    }
                )
                ListItem(
                    headlineContent = {
                        val isLocked = conv.id in lockedChatIds
                        Text(
                            if (isAr) {
                                if (isLocked) "إلغاء قفل المحادثة" else "قفل المحادثة"
                            } else {
                                if (isLocked) "Unlock chat" else "Lock chat"
                            }
                        )
                    },
                    leadingContent = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onToggleLockChat(conv)
                        selectedForActions = null
                    }
                )
                ListItem(
                    headlineContent = {
                        Text(
                            if (conv.unreadCount > 0 || isManualUnread) strings.markRead
                            else if (isAr) "تعليم كغير مقروءة" else "Mark as unread"
                        )
                    },
                    leadingContent = {
                        Icon(
                            if (conv.unreadCount > 0 || isManualUnread) Icons.Outlined.DoneAll else Icons.Outlined.MarkChatUnread,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.clickable {
                        if (conv.unreadCount > 0 || isManualUnread) onMarkRead(conv)
                        else onToggleManualUnread(conv)
                        selectedForActions = null
                    }
                )
                if (chatLabels.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chatLabels.forEach { lbl ->
                            val assigned = conv.id in lbl.chatIds
                            FilterChip(
                                selected = assigned,
                                onClick = { onToggleChatLabel(conv.id, lbl.id) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Label, contentDescription = null, tint = parseHexColor(lbl.colorHex), modifier = Modifier.size(16.dp))
                                },
                                label = { Text(lbl.name, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }
                }
                if (conv.inviteCode.isNotBlank()) {
                    ListItem(
                        headlineContent = { Text("${strings.copyBtn} ${strings.inviteCodeLabel}: ${conv.inviteCode}") },
                        leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.clickable {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Invite Code", conv.inviteCode))
                            Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                            selectedForActions = null
                        }
                    )
                }
                ListItem(
                    headlineContent = { Text(strings.report) },
                    leadingContent = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onReportConversation(conv)
                        selectedForActions = null
                    }
                )
                if (conv.creatorUid == currentUserId) {
                    ListItem(
                        headlineContent = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                        leadingContent = {
                            Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        },
                        modifier = Modifier.clickable {
                            onDeleteConversation(conv)
                            selectedForActions = null
                        }
                    )
                }
            }
        }
    }

    // WhatsApp-style Quick Profile Popup on Avatar Tap
    quickProfileConv?.let { conv ->
        Dialog(onDismissRequest = { quickProfileConv = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                            .padding(vertical = 24.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InitialsAvatar(
                                name = conv.title,
                                colorHex = conv.avatarColorHex,
                                size = 96.dp,
                                onlineDot = conv.conversationType == "direct" &&
                                    conv.memberUids.firstOrNull { it != currentUserId }?.let { it in onlineUids } == true
                            )
                            Text(
                                text = conv.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (conv.description.isNotBlank() || conv.lastMessageText.isNotBlank()) {
                                Text(
                                    text = conv.description.ifBlank { conv.lastMessageText },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(onClick = {
                            quickProfileConv = null
                            onOpenConversation(conv)
                        }) {
                            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = strings.tabChats, tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            quickProfileConv = null
                            onStartVoiceCall(conv)
                        }) {
                            Icon(Icons.Outlined.Call, contentDescription = strings.callFilterVoice, tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            quickProfileConv = null
                            onStartVideoCall(conv)
                        }) {
                            Icon(Icons.Outlined.Videocam, contentDescription = strings.callFilterVideo, tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            onTogglePin(conv)
                            quickProfileConv = null
                        }) {
                            Icon(
                                if (conv.pinnedFlag) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = strings.pin,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    conversation: Conversation,
    currentUserId: String,
    appName: String,
    isPeerOnline: Boolean,
    hasUnviewedStatus: Boolean = false,
    isSelected: Boolean = false,
    isManualUnread: Boolean = false,
    labels: List<ChatLabel> = emptyList(),
    onAvatarClick: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val extras = DarkChatThemeDefaults.colors
    val rowContext = LocalContext.current
    val rowStrings = LocalStrings.current
    val isAr = rowStrings.filterAll == "الكل"
    val sentByMe = conversation.lastMessageSenderUid == currentUserId && conversation.lastMessageText.isNotBlank()
    val isAiLast = conversation.lastMessageSenderUid == "ai" || conversation.lastMessageText.trimStart().startsWith("✨ Gemini AI:")
    val isSystemLast = conversation.lastMessageSenderUid == "system" || conversation.lastMessageKind == "system"
    val showUnread = conversation.unreadCount > 0 || isManualUnread

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else Color.Transparent
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("conversation_row_${conversation.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onAvatarClick)
        ) {
            InitialsAvatar(
                name = conversation.title,
                colorHex = conversation.avatarColorHex,
                size = 52.dp,
                onlineDot = isPeerOnline && !isSelected,
                ringColor = if (hasUnviewedStatus && !isSelected) extras.onlineDot else null
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (conversation.conversationType != "direct") {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = conversation.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (labels.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            labels.take(3).forEach { lbl ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(lbl.colorHex))
                                )
                            }
                        }
                    }
                }
                Text(
                    text = formatTimestamp(conversation.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showUnread) extras.unreadBadge else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (showUnread) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (sentByMe && !isSystemLast) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            tint = extras.readTickBlue.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    } else if (isAiLast) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = extras.auroraAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    val kindIcon = when (conversation.lastMessageKind) {
                        "poll" -> Icons.Outlined.Poll
                        "voice", "audio" -> Icons.Outlined.Mic
                        "location" -> Icons.Outlined.LocationOn
                        "contact" -> Icons.Outlined.Person
                        else -> null
                    }
                    if (kindIcon != null) {
                        Icon(
                            imageVector = kindIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    val rowDraft = remember(conversation.id, conversation.updatedAt) {
                        ChatDraftStore.getDraft(rowContext, conversation.id)
                    }
                    if (rowDraft.isNotBlank()) {
                        Text(
                            text = "${if (isAr) "مسودة:" else "Draft:"} ${rowDraft.trim()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        val previewText = when {
                            conversation.lastMessageKind == "sticker" -> if (isAr) "ملصق" else "Sticker"
                            isAiLast -> conversation.lastMessageText.removePrefix("✨ Gemini AI:").trim()
                            else -> conversation.lastMessageText.ifBlank { conversation.description.ifBlank { appName } }
                        }
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                isAiLast -> extras.auroraAccent
                                isSystemLast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (showUnread) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (conversation.favoriteFlag) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                    }
                    if (conversation.mutedFlag) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                    if (conversation.pinnedFlag) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                    if (conversation.unreadCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = extras.unreadBadge
                        ) {
                            Text(
                                text = conversation.unreadCount.toString(),
                                color = extras.onUnreadBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isManualUnread) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(extras.unreadBadge)
                        )
                    }
                }
            }
        }
    }
}
