package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GlobalSearchResult
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.theme.DarkChatThemeDefaults
import kotlinx.coroutines.delay

/**
 * Real server-backed Global Search across conversations, messages, channels, and events
 * with official WhatsApp pill search bar and category filter chips.
 */
@Composable
fun GlobalSearchDialog(
    isAr: Boolean,
    onSearch: suspend (String) -> Result<GlobalSearchResult>,
    onOpenConversation: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val extras = DarkChatThemeDefaults.colors
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GlobalSearchResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf("all") }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            result = null
            errorMsg = null
            searching = false
            return@LaunchedEffect
        }
        delay(280L)
        searching = true
        errorMsg = null
        onSearch(q)
            .onSuccess { result = it }
            .onFailure { errorMsg = it.localizedMessage }
        searching = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "بحث شامل في الخادم" else "Global Search", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // WhatsApp-style pill search input
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extras.searchPill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = if (isAr) "ابحث في الرسائل والدردشات..." else "Search messages, chats...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("global_search_input")
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Category filter chips
                val res = result
                val filters = listOf(
                    Triple("all", if (isAr) "الكل" else "All", res?.let { it.conversations.size + it.messages.size + it.channels.size + it.events.size }),
                    Triple("chats", if (isAr) "الدردشات" else "Chats", res?.conversations?.size),
                    Triple("messages", if (isAr) "الرسائل" else "Messages", res?.messages?.size),
                    Triple("channels", if (isAr) "القنوات" else "Channels", res?.channels?.size),
                    Triple("events", if (isAr) "الفعاليات" else "Events", res?.events?.size)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filters.forEach { (key, label, count) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            shape = RoundedCornerShape(999.dp),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            label = {
                                Text(
                                    text = if (count != null && res != null) "$label ($count)" else label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (category == key) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }

                if (searching) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        Text(if (isAr) "جاري البحث..." else "Searching...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                if (res != null) {
                    val showChats = (category == "all" || category == "chats") && res.conversations.isNotEmpty()
                    val showMsgs = (category == "all" || category == "messages") && res.messages.isNotEmpty()
                    val showChannels = (category == "all" || category == "channels") && res.channels.isNotEmpty()
                    val showEvents = (category == "all" || category == "events") && res.events.isNotEmpty()

                    if (!showChats && !showMsgs && !showChannels && !showEvents) {
                        Text(
                            text = if (isAr) "لا توجد نتائج مطابقة." else "No matching results found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (showChats) {
                                SearchSectionLabel(if (isAr) "المحادثات" else "Chats")
                                res.conversations.forEach { c ->
                                    SearchResultRow(Icons.Outlined.Forum, c.title, c.lastMessageText) {
                                        onOpenConversation(c.id)
                                        onDismiss()
                                    }
                                    WhatsAppHairlineDivider(startIndent = 48.dp)
                                }
                            }
                            if (showMsgs) {
                                SearchSectionLabel(if (isAr) "الرسائل" else "Messages")
                                res.messages.forEach { m ->
                                    SearchResultRow(Icons.Outlined.ChatBubbleOutline, m.senderName, m.body.ifBlank { m.pollQuestion }) {
                                        if (m.conversationId.isNotBlank()) onOpenConversation(m.conversationId)
                                        onDismiss()
                                    }
                                    WhatsAppHairlineDivider(startIndent = 48.dp)
                                }
                            }
                            if (showChannels) {
                                SearchSectionLabel(if (isAr) "القنوات" else "Channels")
                                res.channels.forEach { ch ->
                                    SearchResultRow(Icons.Outlined.Campaign, ch.name, ch.description) {
                                        onOpenChannel(ch.id)
                                        onDismiss()
                                    }
                                    WhatsAppHairlineDivider(startIndent = 48.dp)
                                }
                            }
                            if (showEvents) {
                                SearchSectionLabel(if (isAr) "الفعاليات" else "Events")
                                res.events.forEach { ev ->
                                    SearchResultRow(Icons.Outlined.Event, ev.title, ev.location.ifBlank { ev.description }) {
                                        if (ev.conversationId.isNotBlank()) onOpenConversation(ev.conversationId)
                                        onDismiss()
                                    }
                                    WhatsAppHairlineDivider(startIndent = 48.dp)
                                }
                            }
                        }
                    }
                } else if (query.trim().length < 2) {
                    Text(
                        text = if (isAr) "اكتب حرفين على الأقل للبحث الفوري عبر الخادم." else "Type at least 2 characters to search across your server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}

@Composable
private fun SearchSectionLabel(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun SearchResultRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
