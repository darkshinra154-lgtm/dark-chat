package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GlobalSearchResult
import kotlinx.coroutines.delay

/**
 * Real server-backed Global Search across conversations, messages, channels, and events.
 */
@Composable
fun GlobalSearchDialog(
    isAr: Boolean,
    onSearch: suspend (String) -> Result<GlobalSearchResult>,
    onOpenConversation: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GlobalSearchResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "بحث شامل في الخادم" else "Global Server Search")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (isAr) "ابحث في الرسائل، الدردشات، القنوات، الفعاليات..." else "Search messages, chats, channels, events...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )
                if (searching) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(if (isAr) "جاري البحث..." else "Searching...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                val res = result
                if (res != null) {
                    val empty = res.conversations.isEmpty() && res.messages.isEmpty() && res.channels.isEmpty() && res.events.isEmpty()
                    if (empty) {
                        Text(
                            if (isAr) "لا توجد نتائج مطابقة." else "No matching results found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (res.conversations.isNotEmpty()) {
                                Text(if (isAr) "المحادثات" else "Chats", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                res.conversations.forEach { c ->
                                    SearchResultRow(Icons.Outlined.Forum, c.title, c.lastMessageText) {
                                        onOpenConversation(c.id)
                                        onDismiss()
                                    }
                                }
                                HorizontalDivider()
                            }
                            if (res.messages.isNotEmpty()) {
                                Text(if (isAr) "الرسائل" else "Messages", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                res.messages.forEach { m ->
                                    SearchResultRow(Icons.Outlined.ChatBubbleOutline, m.senderName, m.body.ifBlank { m.pollQuestion }) {
                                        if (m.conversationId.isNotBlank()) onOpenConversation(m.conversationId)
                                        onDismiss()
                                    }
                                }
                                HorizontalDivider()
                            }
                            if (res.channels.isNotEmpty()) {
                                Text(if (isAr) "القنوات" else "Channels", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                res.channels.forEach { ch ->
                                    SearchResultRow(Icons.Outlined.Campaign, ch.name, ch.description) {
                                        onOpenChannel(ch.id)
                                        onDismiss()
                                    }
                                }
                                HorizontalDivider()
                            }
                            if (res.events.isNotEmpty()) {
                                Text(if (isAr) "الفعاليات" else "Events", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                res.events.forEach { ev ->
                                    SearchResultRow(Icons.Outlined.Event, ev.title, ev.location.ifBlank { ev.description }) {
                                        if (ev.conversationId.isNotBlank()) onOpenConversation(ev.conversationId)
                                        onDismiss()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}

@Composable
private fun SearchResultRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
