package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Conversation
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults

private enum class ChatFilter { ALL, UNREAD, FAVORITES, GROUPS, ARCHIVED }

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatsTab(
    conversationsState: UiState<List<Conversation>>,
    currentUserId: String,
    onOpenConversation: (Conversation) -> Unit,
    onTogglePin: (Conversation) -> Unit,
    onToggleMute: (Conversation) -> Unit,
    onToggleFavorite: (Conversation) -> Unit,
    onToggleArchive: (Conversation) -> Unit,
    onMarkRead: (Conversation) -> Unit,
    onDeleteConversation: (Conversation) -> Unit,
    onReportConversation: (Conversation) -> Unit,
    onOpenJoinInvite: () -> Unit,
    onRetry: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ChatFilter.ALL) }
    var selectedForActions by remember { mutableStateOf<Conversation?>(null) }

    val allData = (conversationsState as? UiState.Success)?.data ?: emptyList()
    val countAll = allData.count { !it.archivedFlag }
    val countUnread = allData.count { it.unreadCount > 0 && !it.archivedFlag }
    val countFav = allData.count { it.favoriteFlag }
    val countGroups = allData.count { it.conversationType == "group" || it.conversationType == "announcement" }
    val countArchived = allData.count { it.archivedFlag }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("chats_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(ChatFilter.ALL, strings.filterAll, countAll),
                Triple(ChatFilter.UNREAD, strings.filterUnread, countUnread),
                Triple(ChatFilter.FAVORITES, strings.filterFavorites, countFav),
                Triple(ChatFilter.GROUPS, strings.filterGroups, countGroups),
                Triple(ChatFilter.ARCHIVED, strings.filterArchived, countArchived)
            ).forEach { (filter, label, count) ->
                val chipText = if (count > 0) "$label ($count)" else label
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(chipText, style = MaterialTheme.typography.labelMedium) },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                )
            }
            FilterChip(
                selected = false,
                onClick = onOpenJoinInvite,
                leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(strings.joinBtn, style = MaterialTheme.typography.labelMedium) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("chats_join_invite_chip")
            )
        }

        Spacer(Modifier.height(4.dp))

        when (conversationsState) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> ErrorRetryPanel(message = conversationsState.message, onRetry = onRetry)
            is UiState.Success -> {
                val filtered by remember(conversationsState.data, searchQuery, activeFilter) {
                    derivedStateOf {
                        conversationsState.data
                            .filter { conv ->
                                val matchesFilter = when (activeFilter) {
                                    ChatFilter.ALL -> !conv.archivedFlag
                                    ChatFilter.UNREAD -> conv.unreadCount > 0 && !conv.archivedFlag
                                    ChatFilter.FAVORITES -> conv.favoriteFlag
                                    ChatFilter.GROUPS -> conv.conversationType == "group" || conv.conversationType == "announcement"
                                    ChatFilter.ARCHIVED -> conv.archivedFlag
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

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        title = strings.emptyChatsTitle,
                        subtitle = strings.emptyChatsSubtitle,
                        drawableRes = R.drawable.img_empty_chats_1797699720987
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 104.dp)
                    ) {
                        items(filtered, key = { it.id }) { conv ->
                            ConversationRow(
                                conversation = conv,
                                onClick = { onOpenConversation(conv) },
                                onLongClick = { selectedForActions = conv }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }

    selectedForActions?.let { conv ->
        ModalBottomSheet(onDismissRequest = { selectedForActions = null }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = conv.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text(if (conv.pinnedFlag) strings.unpin else strings.pin) },
                    leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                    modifier = Modifier.combinedClickable(onClick = {
                        onTogglePin(conv)
                        selectedForActions = null
                    })
                )
                ListItem(
                    headlineContent = { Text(if (conv.favoriteFlag) strings.unfavorite else strings.favorite) },
                    leadingContent = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null) },
                    modifier = Modifier.combinedClickable(onClick = {
                        onToggleFavorite(conv)
                        selectedForActions = null
                    })
                )
                ListItem(
                    headlineContent = { Text(if (conv.mutedFlag) strings.unmute else strings.mute) },
                    leadingContent = { Icon(Icons.AutoMirrored.Outlined.VolumeOff, contentDescription = null) },
                    modifier = Modifier.combinedClickable(onClick = {
                        onToggleMute(conv)
                        selectedForActions = null
                    })
                )
                ListItem(
                    headlineContent = { Text(if (conv.archivedFlag) strings.unarchive else strings.archive) },
                    leadingContent = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                    modifier = Modifier.combinedClickable(onClick = {
                        onToggleArchive(conv)
                        selectedForActions = null
                    })
                )
                if (conv.unreadCount > 0) {
                    ListItem(
                        headlineContent = { Text(strings.markRead) },
                        leadingContent = { Icon(Icons.Outlined.DoneAll, contentDescription = null) },
                        modifier = Modifier.combinedClickable(onClick = {
                            onMarkRead(conv)
                            selectedForActions = null
                        })
                    )
                }
                if (conv.inviteCode.isNotBlank()) {
                    ListItem(
                        headlineContent = { Text("${strings.copyBtn} ${strings.inviteCodeLabel}: ${conv.inviteCode}") },
                        leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.combinedClickable(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Invite Code", conv.inviteCode))
                            Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                            selectedForActions = null
                        })
                    )
                }
                ListItem(
                    headlineContent = { Text(strings.report) },
                    leadingContent = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                    modifier = Modifier.combinedClickable(onClick = {
                        onReportConversation(conv)
                        selectedForActions = null
                    })
                )
                if (conv.creatorUid == currentUserId) {
                    ListItem(
                        headlineContent = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                        leadingContent = {
                            Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        },
                        modifier = Modifier.combinedClickable(onClick = {
                            onDeleteConversation(conv)
                            selectedForActions = null
                        })
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    conversation: Conversation,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val extras = DarkChatThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("conversation_row_${conversation.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InitialsAvatar(
            name = conversation.title,
            colorHex = conversation.avatarColorHex,
            size = 52.dp,
            onlineDot = conversation.conversationType == "direct"
        )
        Spacer(Modifier.width(12.dp))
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
                            tint = MaterialTheme.colorScheme.primary,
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
                }
                Text(
                    text = formatTimestamp(conversation.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (conversation.unreadCount > 0) extras.unreadBadge else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.lastMessageText.ifBlank { conversation.description.ifBlank { "Dark Chat" } },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (conversation.favoriteFlag) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                    }
                    if (conversation.mutedFlag) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    }
                    if (conversation.pinnedFlag) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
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
                    }
                }
            }
        }
    }
}
