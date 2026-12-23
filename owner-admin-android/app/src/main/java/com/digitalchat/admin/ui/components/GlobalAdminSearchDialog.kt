package com.digitalchat.admin.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.digitalchat.admin.data.AdminChannel
import com.digitalchat.admin.data.AdminChat
import com.digitalchat.admin.data.AdminGroup
import com.digitalchat.admin.data.AdminLogItem
import com.digitalchat.admin.data.AdminReport
import com.digitalchat.admin.data.AdminUser
import com.digitalchat.admin.ui.theme.EmeraldPrimary
import com.digitalchat.admin.ui.theme.GoldAccent
import com.digitalchat.admin.ui.theme.WarningAmber

private data class GlobalHit(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun GlobalAdminSearchDialog(
    users: List<AdminUser>,
    chats: List<AdminChat>,
    groups: List<AdminGroup>,
    channels: List<AdminChannel>,
    reports: List<AdminReport>,
    logs: List<AdminLogItem>,
    onOpenChat: (String) -> Unit,
    onOpenChannelPosts: (AdminChannel) -> Unit,
    onJumpTab: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }

    val results = remember(query, users, chats, groups, channels, reports, logs) {
        val q = query.trim().lowercase()
        if (q.length < 2) emptyList()
        else buildList {
            users.filter {
                it.displayName.lowercase().contains(q) || it.email.lowercase().contains(q) || it.userId.lowercase().contains(q)
            }.take(6).forEach { u ->
                add(
                    GlobalHit("u_${u.userId}", u.displayName, "مستخدم • ${u.email} (${u.accountStatus})", Icons.Rounded.Person) {
                        onJumpTab(2)
                        onDismiss()
                    }
                )
            }
            chats.filter {
                it.title.lowercase().contains(q) || it.lastMessageText.lowercase().contains(q)
            }.take(6).forEach { c ->
                add(
                    GlobalHit("c_${c.id}", c.title, "عرض مباشر • ${c.messageCount} رسالة", Icons.AutoMirrored.Rounded.Chat) {
                        onOpenChat(c.id)
                        onDismiss()
                    }
                )
            }
            groups.filter {
                it.title.lowercase().contains(q) || it.inviteCode.lowercase().contains(q)
            }.take(5).forEach { g ->
                add(
                    GlobalHit("g_${g.id}", g.title, "مجموعة • ${g.memberCount} عضو", Icons.Rounded.Group) {
                        onOpenChat(g.id)
                        onDismiss()
                    }
                )
            }
            channels.filter {
                it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
            }.take(5).forEach { ch ->
                add(
                    GlobalHit("ch_${ch.id}", ch.name, "قناة • ${ch.followerCount} متابع", Icons.Rounded.Campaign) {
                        onOpenChannelPosts(ch)
                        onDismiss()
                    }
                )
            }
            reports.filter {
                it.targetLabel.lowercase().contains(q) || it.reason.lowercase().contains(q) || it.details.lowercase().contains(q)
            }.take(5).forEach { r ->
                add(
                    GlobalHit("r_${r.id}", r.targetLabel.ifBlank { r.targetId }, "بلاغ • ${r.reason} (${r.reviewStatus})", Icons.Rounded.ReportProblem) {
                        onJumpTab(4)
                        onDismiss()
                    }
                )
            }
            logs.filter {
                it.action.lowercase().contains(q) || it.note.lowercase().contains(q) || it.actorEmail.lowercase().contains(q)
            }.take(4).forEach { l ->
                add(
                    GlobalHit("l_${l.id}", l.action, "سجل • ${l.note}", Icons.Rounded.History) {
                        onJumpTab(4)
                        onDismiss()
                    }
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("البحث الشامل في الإدارة", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث عن مستخدم، دردشة، مجموعة، قناة، بلاغ...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (query.trim().length < 2) {
                    Text(
                        "اكتب حرفين على الأقل للبحث الفوري في كل أقسام التطبيق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (results.isEmpty()) {
                    Text(
                        "لا توجد نتائج مطابقة لـ «$query».",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(results, key = { it.id }) { hit ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = hit.onClick),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        hit.icon,
                                        contentDescription = null,
                                        tint = if (hit.id.startsWith("g_") || hit.id.startsWith("r_")) GoldAccent else EmeraldPrimary,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            hit.title,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            hit.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        },
    )
}
