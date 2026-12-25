package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BroadcastList
import com.example.data.PublicProfile
import java.util.UUID

@Composable
fun BroadcastListsDialog(
    lists: List<BroadcastList>,
    directory: List<PublicProfile>,
    isAr: Boolean,
    onSaveLists: (List<BroadcastList>) -> Unit,
    onSendBroadcast: (BroadcastList, String) -> Unit,
    onDismiss: () -> Unit
) {
    var creating by remember { mutableStateOf(lists.isEmpty()) }
    var newName by remember { mutableStateOf("") }
    var selectedUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeSendList by remember { mutableStateOf<BroadcastList?>(null) }
    var broadcastBody by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "قوائم البث الجماعي" else "Broadcast Lists", fontWeight = FontWeight.Bold)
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
                    text = if (isAr) "أرسل نفس الرسالة إلى عدة مستلمين دفعة واحدة عبر محادثاتهم الفردية."
                    else "Send one message to multiple recipients through their direct chats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val sendTarget = activeSendList
                if (sendTarget != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${if (isAr) "بث إلى" else "Broadcast to"}: ${sendTarget.name} (${sendTarget.recipientUids.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            OutlinedTextField(
                                value = broadcastBody,
                                onValueChange = { broadcastBody = it },
                                placeholder = { Text(if (isAr) "اكتب رسالة البث..." else "Type your broadcast message...") },
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("broadcast_message_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { activeSendList = null; broadcastBody = "" }) {
                                    Text(if (isAr) "إلغاء" else "Cancel")
                                }
                                Spacer(Modifier.width(4.dp))
                                Button(
                                    enabled = broadcastBody.isNotBlank() && sendTarget.recipientUids.isNotEmpty(),
                                    shape = RoundedCornerShape(999.dp),
                                    onClick = {
                                        val msg = broadcastBody.trim()
                                        onSendBroadcast(sendTarget, msg)
                                        val updated = lists.map {
                                            if (it.id == sendTarget.id) {
                                                it.copy(lastSentAt = System.currentTimeMillis(), lastMessagePreview = msg.take(80))
                                            } else it
                                        }
                                        onSaveLists(updated)
                                        activeSendList = null
                                        broadcastBody = ""
                                    },
                                    modifier = Modifier.testTag("broadcast_send_now_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "إرسال البث" else "Send")
                                }
                            }
                        }
                    }
                } else if (creating) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(36) },
                        label = { Text(if (isAr) "اسم قائمة البث (مثال: العملاء)" else "List name (e.g. Clients)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("broadcast_name_input")
                    )
                    Text(
                        text = if (isAr) "اختر المستلمين (${selectedUids.size}):" else "Select recipients (${selectedUids.size}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    if (directory.isEmpty()) {
                        Text(
                            text = if (isAr) "لا يوجد مستخدمون متاحون حالياً." else "No contacts available yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            directory.take(24).forEach { person ->
                                val picked = person.userId in selectedUids
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        selectedUids = if (picked) selectedUids - person.userId else selectedUids + person.userId
                                    },
                                    label = { Text(person.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = if (picked) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (lists.isNotEmpty()) {
                            TextButton(onClick = { creating = false; newName = ""; selectedUids = emptySet() }) {
                                Text(if (isAr) "رجوع" else "Back")
                            }
                        }
                        Button(
                            enabled = newName.isNotBlank() && selectedUids.isNotEmpty(),
                            shape = RoundedCornerShape(999.dp),
                            onClick = {
                                val next = lists + BroadcastList(
                                    id = UUID.randomUUID().toString(),
                                    name = newName.trim(),
                                    recipientUids = selectedUids
                                )
                                onSaveLists(next)
                                newName = ""
                                selectedUids = emptySet()
                                creating = false
                            },
                            modifier = Modifier.testTag("broadcast_create_save_button")
                        ) {
                            Text(if (isAr) "حفظ القائمة" else "Save List")
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = { creating = true },
                            modifier = Modifier.testTag("broadcast_new_list_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "قائمة جديدة" else "New list")
                        }
                    }
                }

                if (lists.isNotEmpty()) {
                    HorizontalDivider()
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(lists, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeSendList = item
                                        creating = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = buildString {
                                                append(if (isAr) "${item.recipientUids.size} مستلم" else "${item.recipientUids.size} recipients")
                                                if (item.lastMessagePreview.isNotBlank()) {
                                                    append(" • ")
                                                    append(item.lastMessagePreview)
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { activeSendList = item; creating = false }) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = if (isAr) "إرسال" else "Send", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onSaveLists(lists.filterNot { it.id == item.id }) }) {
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
