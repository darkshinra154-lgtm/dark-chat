package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.ui.theme.JetBrainsMonoFamily
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun ChatExportDialog(
    conversationTitle: String,
    messages: List<ChatMessage>,
    isAr: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var asJson by remember { mutableStateOf(false) }
    var includeTimestamps by remember { mutableStateOf(true) }
    var includeSenders by remember { mutableStateOf(true) }

    val exportable = remember(messages) { messages.filter { !it.deletedForAll } }
    val formatted = remember(exportable, asJson, includeTimestamps, includeSenders, conversationTitle) {
        if (asJson) {
            val root = JSONObject().apply {
                put("conversation", conversationTitle)
                put("exportedAt", System.currentTimeMillis())
                put("messageCount", exportable.size)
                val arr = JSONArray()
                exportable.forEach { msg ->
                    val content = msg.body.ifBlank { msg.pollQuestion.ifBlank { "[${msg.kind}] ${msg.mediaName}".trim() } }
                    arr.put(JSONObject().apply {
                        if (includeTimestamps) put("timestamp", formatTimestamp(msg.createdAt))
                        if (includeSenders) put("sender", msg.senderName)
                        put("kind", msg.kind)
                        put("content", content)
                    })
                }
                put("messages", arr)
            }
            root.toString(2)
        } else {
            exportable.joinToString("\n") { msg ->
                val content = msg.body.ifBlank { msg.pollQuestion.ifBlank { "[${msg.kind}] ${msg.mediaName}".trim() } }
                buildString {
                    if (includeTimestamps) append("[${formatTimestamp(msg.createdAt)}] ")
                    if (includeSenders) append("${msg.senderName}: ")
                    append(content)
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "تصدير المحادثة" else "Export Chat", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "$conversationTitle • ${exportable.size} رسالة متاحة" else "$conversationTitle • ${exportable.size} messages",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !asJson,
                        onClick = { asJson = false },
                        label = { Text(if (isAr) "نص (.txt)" else "Plain Text (.txt)") },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("export_format_txt_chip")
                    )
                    FilterChip(
                        selected = asJson,
                        onClick = { asJson = true },
                        label = { Text("JSON (.json)") },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("export_format_json_chip")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isAr) "تضمين التوقيت" else "Include timestamps", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = includeTimestamps, onCheckedChange = { includeTimestamps = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isAr) "تضمين اسم المرسل" else "Include sender names", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = includeSenders, onCheckedChange = { includeSenders = it })
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (formatted.isBlank()) (if (isAr) "لا توجد رسائل للتصدير." else "No messages to export.")
                        else formatted.take(650) + if (formatted.length > 650) "\n…" else "",
                        fontFamily = if (asJson) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = formatted.isNotBlank(),
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText(conversationTitle, formatted))
                            Toast.makeText(context, if (isAr) "تم نسخ سجل المحادثة" else "Chat transcript copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).testTag("export_copy_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "نسخ" else "Copy")
                    }
                    Button(
                        enabled = formatted.isNotBlank(),
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = if (asJson) "application/json" else "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, conversationTitle)
                                putExtra(Intent.EXTRA_TEXT, formatted)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(shareIntent, if (isAr) "تصدير المحادثة" else "Export chat")
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("export_share_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "مشاركة" else "Share")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
fun PinnedAndStarredHubDialog(
    conversations: List<Conversation>,
    activeChatMessages: List<ChatMessage>,
    currentUserId: String,
    isAr: Boolean,
    onOpenConversation: (Conversation) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) } // 0 = Pinned/Favorites, 1 = Starred Messages
    val q = query.trim().lowercase()

    val pinnedOrFav = remember(conversations, q) {
        conversations.filter { conv ->
            (conv.pinnedFlag || conv.favoriteFlag) &&
                (q.isEmpty() || conv.title.lowercase().contains(q) || conv.lastMessageText.lowercase().contains(q))
        }.sortedByDescending { it.pinnedFlag }
    }
    val starredMessages = remember(activeChatMessages, currentUserId, q) {
        activeChatMessages.filter { msg ->
            !msg.deletedForAll &&
                currentUserId in msg.starredBy &&
                (q.isEmpty() || msg.body.lowercase().contains(q) || msg.senderName.lowercase().contains(q))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "المثبتة والمميزة بنجمة" else "Pinned & Starred Hub", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text(if (isAr) "محادثات (${pinnedOrFav.size})" else "Chats (${pinnedOrFav.size})") },
                        shape = RoundedCornerShape(999.dp)
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text(if (isAr) "رسائل (${starredMessages.size})" else "Messages (${starredMessages.size})") },
                        shape = RoundedCornerShape(999.dp)
                    )
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (isAr) "بحث سريع..." else "Quick search...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().testTag("starred_hub_search")
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (tab == 0) {
                        if (pinnedOrFav.isEmpty()) {
                            item {
                                Text(
                                    text = if (isAr) "لا توجد محادثات مثبتة أو مفضلة حالياً." else "No pinned or favorite chats yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        } else {
                            items(pinnedOrFav, key = { it.id }) { conv ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onDismiss()
                                            onOpenConversation(conv)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        InitialsAvatar(name = conv.title, colorHex = conv.avatarColorHex, size = 38.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(conv.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(conv.lastMessageText.ifBlank { if (isAr) "محادثة" else "Conversation" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (conv.pinnedFlag) {
                                            Icon(Icons.Outlined.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        }
                                        if (conv.favoriteFlag) {
                                            Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (starredMessages.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.StarOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = if (isAr) "افتح أي محادثة واضغط مطولاً على رسالة لتمييزها بنجمة لتظهر هنا."
                                        else "Open a chat and long-press a message to star it — starred items appear here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(starredMessages, key = { it.id }) { msg ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(msg.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Text(formatTimestamp(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            text = msg.body.ifBlank { msg.pollQuestion.ifBlank { msg.mediaName } },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(top = 2.dp), thickness = 0.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}
