package com.digitalchat.admin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.digitalchat.admin.data.AdminChat
import com.digitalchat.admin.ui.components.ConfirmActionDialog
import com.digitalchat.admin.ui.components.formatTimestamp
import com.digitalchat.admin.ui.theme.DangerRed
import com.digitalchat.admin.ui.theme.EmeraldPrimary
import com.digitalchat.admin.ui.theme.GoldAccent
import com.digitalchat.admin.ui.theme.InfoBlue

@Composable
fun ChatsMonitorScreen(
    chats: List<AdminChat>,
    onOpenLiveChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var deleteTarget by remember { mutableStateOf<AdminChat?>(null) }

    val filtered = remember(chats, query, filter) {
        chats.filter { c ->
            val matchType = when (filter) {
                "group" -> c.conversationType == "group"
                "direct" -> c.conversationType != "group"
                else -> true
            }
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                c.title.lowercase().contains(q) ||
                c.lastMessageText.lowercase().contains(q) ||
                c.members.any { it.displayName.lowercase().contains(q) || it.email.lowercase().contains(q) }
            matchType && matchQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث في جميع المحادثات والرسائل والأعضاء...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filter == "all",
                        onClick = { filter = "all" },
                        label = { Text("الكل (${chats.size})") },
                    )
                }
                item {
                    FilterChip(
                        selected = filter == "direct",
                        onClick = { filter = "direct" },
                        label = { Text("خاصة") },
                    )
                }
                item {
                    FilterChip(
                        selected = filter == "group",
                        onClick = { filter = "group" },
                        label = { Text("مجموعات") },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "لا توجد محادثات مطابقة حالياً.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { chat ->
                    val isGroup = chat.conversationType == "group"
                    val accent = if (isGroup) GoldAccent else InfoBlue

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLiveChat(chat.id) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isGroup) Icons.Rounded.Group else Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = null,
                                    tint = accent,
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = chat.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (chat.adminOnlyMessages) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = "مغلقة للمشرفين",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = chat.lastMessageText.ifBlank { "لا توجد رسائل بعد" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        color = EmeraldPrimary.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = "${chat.messageCount} رسالة • ${chat.memberCount} عضو",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        text = formatTimestamp(chat.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = { onOpenLiveChat(chat.id) }) {
                                    Icon(
                                        Icons.Rounded.Visibility,
                                        contentDescription = "عرض مباشر",
                                        tint = EmeraldPrimary,
                                    )
                                }
                                IconButton(onClick = { deleteTarget = chat }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "حذف المحادثة",
                                        tint = DangerRed,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = "حذف المحادثة نهائياً",
            message = "هل تريد حذف «${target.title}» وجميع رسائلها (${target.messageCount}) نهائياً؟",
            confirmText = "حذف",
            onConfirm = { onDeleteChat(target.id) },
            onDismiss = { deleteTarget = null },
        )
    }
}
