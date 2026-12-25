package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.ScheduledMessageItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun ScheduledMessagesDialog(
    items: List<ScheduledMessageItem>,
    conversations: List<Conversation>,
    isAr: Boolean,
    onSaveItems: (List<ScheduledMessageItem>) -> Unit,
    onSendNow: (ScheduledMessageItem) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedConvId by remember { mutableStateOf(conversations.firstOrNull()?.id.orEmpty()) }
    var draftBody by remember { mutableStateOf("") }
    var offsetMinutes by remember { mutableLongStateOf(60L) }
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    val now = System.currentTimeMillis()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "الرسائل المجدولة والتذكيرات" else "Scheduled Messages", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "تُحفظ محلياً وتُرسل تلقائياً عند فتح التطبيق بعد حلول الموعد، أو اضغط إرسال فوراً."
                    else "Stored locally and sent when due while the app is open, or tap Send anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (conversations.isEmpty()) {
                    Text(
                        text = if (isAr) "ابدأ محادثة أولاً لتتمكن من جدولة رسالة." else "Start a conversation first to schedule a message.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        conversations.take(15).forEach { conv ->
                            FilterChip(
                                selected = selectedConvId == conv.id,
                                onClick = { selectedConvId = conv.id },
                                label = { Text(conv.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draftBody,
                        onValueChange = { draftBody = it },
                        placeholder = { Text(if (isAr) "نص الرسالة المجدولة..." else "Message text to schedule...") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("scheduled_message_input")
                    )

                    val presets = listOf(
                        15L to (if (isAr) "بعد 15 د" else "In 15m"),
                        60L to (if (isAr) "بعد ساعة" else "In 1h"),
                        180L to (if (isAr) "بعد 3 س" else "In 3h"),
                        1440L to (if (isAr) "غداً" else "Tomorrow")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (mins, label) ->
                            FilterChip(
                                selected = offsetMinutes == mins,
                                onClick = { offsetMinutes = mins },
                                label = { Text(label) }
                            )
                        }
                    }

                    Button(
                        enabled = selectedConvId.isNotBlank() && draftBody.isNotBlank(),
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            val conv = conversations.firstOrNull { it.id == selectedConvId } ?: return@Button
                            val targetMs = System.currentTimeMillis() + offsetMinutes * 60_000L
                            val newItem = ScheduledMessageItem(
                                id = UUID.randomUUID().toString(),
                                conversationId = conv.id,
                                conversationTitle = conv.title,
                                body = draftBody.trim(),
                                scheduledForMillis = targetMs
                            )
                            onSaveItems((items + newItem).sortedBy { it.scheduledForMillis })
                            draftBody = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("scheduled_add_button")
                    ) {
                        Text(if (isAr) "جدولة الرسالة" else "Schedule Message")
                    }
                }

                if (items.isNotEmpty()) {
                    HorizontalDivider()
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 210.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items.sortedBy { it.scheduledForMillis }, key = { it.id }) { item ->
                            val isDue = item.scheduledForMillis <= now
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDue) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.conversationTitle.ifBlank { if (isAr) "محادثة" else "Chat" },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isDue) {
                                                if (isAr) "حان موعد الإرسال • اضغط إرسال" else "Due now • tap send"
                                            } else {
                                                fmt.format(Date(item.scheduledForMillis))
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isDue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(onClick = { onSendNow(item) }) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = if (isAr) "إرسال الآن" else "Send now", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onSaveItems(items.filterNot { it.id == item.id }) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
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
