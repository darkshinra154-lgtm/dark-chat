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
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.digitalchat.admin.data.AdminChat
import com.digitalchat.admin.data.AdminUser
import com.digitalchat.admin.ui.components.ConfirmActionDialog
import com.digitalchat.admin.ui.components.TextInputDialog
import com.digitalchat.admin.ui.theme.DangerRed
import com.digitalchat.admin.ui.theme.EmeraldPrimary
import com.digitalchat.admin.ui.theme.GoldAccent
import com.digitalchat.admin.ui.theme.WarningAmber

@Composable
fun UsersScreen(
    users: List<AdminUser>,
    chats: List<AdminChat> = emptyList(),
    onOpenLiveChat: (String) -> Unit = {},
    onUpdateStatus: (userId: String, status: String, reason: String) -> Unit,
    onSendDirectMessage: (userId: String, text: String) -> Unit,
    onDeleteUser: (userId: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }

    var inspectTarget by remember { mutableStateOf<AdminUser?>(null) }
    var msgTarget by remember { mutableStateOf<AdminUser?>(null) }
    var statusTarget by remember { mutableStateOf<Pair<AdminUser, String>?>(null) }
    var deleteTarget by remember { mutableStateOf<AdminUser?>(null) }

    val filtered = remember(users, query, filter) {
        users.filter { u ->
            val matchFilter = filter == "all" || u.accountStatus == filter
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                u.displayName.lowercase().contains(q) ||
                u.email.lowercase().contains(q)
            matchFilter && matchQuery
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
                placeholder = { Text("ابحث بالاسم أو البريد الإلكتروني...") },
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
                        label = { Text("الكل (${users.size})") },
                    )
                }
                item {
                    FilterChip(
                        selected = filter == "active",
                        onClick = { filter = "active" },
                        label = { Text("نشط") },
                    )
                }
                item {
                    FilterChip(
                        selected = filter == "suspended",
                        onClick = { filter = "suspended" },
                        label = { Text("مجمّد") },
                    )
                }
                item {
                    FilterChip(
                        selected = filter == "banned",
                        onClick = { filter = "banned" },
                        label = { Text("محظور") },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filtered, key = { it.userId }) { user ->
                val statusColor = when (user.accountStatus) {
                    "banned" -> DangerRed
                    "suspended" -> WarningAmber
                    else -> EmeraldPrimary
                }
                val statusLabel = when (user.accountStatus) {
                    "banned" -> "محظور"
                    "suspended" -> "مجمّد"
                    else -> "نشط"
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inspectTarget = user },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(statusColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = user.displayName.take(1).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = user.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (user.isOwner) {
                                        Icon(
                                            Icons.Rounded.Shield,
                                            contentDescription = "المالك",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                color = statusColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = statusLabel,
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { msgTarget = user }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Message,
                                    contentDescription = "مراسلة المستخدم",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (!user.isOwner) {
                                if (user.accountStatus != "active") {
                                    IconButton(onClick = { statusTarget = user to "active" }) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "تفعيل الحساب",
                                            tint = EmeraldPrimary,
                                        )
                                    }
                                }
                                if (user.accountStatus != "suspended") {
                                    IconButton(onClick = { statusTarget = user to "suspended" }) {
                                        Icon(
                                            Icons.Rounded.PauseCircle,
                                            contentDescription = "تجميد الحساب",
                                            tint = WarningAmber,
                                        )
                                    }
                                }
                                if (user.accountStatus != "banned") {
                                    IconButton(onClick = { statusTarget = user to "banned" }) {
                                        Icon(
                                            Icons.Rounded.Block,
                                            contentDescription = "حظر المستخدم",
                                            tint = DangerRed,
                                        )
                                    }
                                }
                                IconButton(onClick = { deleteTarget = user }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "حذف الحساب",
                                        tint = DangerRed,
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "حساب المالك المحمي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    msgTarget?.let { target ->
        TextInputDialog(
            title = "رسالة مباشرة إلى ${target.displayName}",
            label = "نص الرسالة من الإدارة",
            confirmText = "إرسال",
            onConfirm = { text -> onSendDirectMessage(target.userId, text) },
            onDismiss = { msgTarget = null },
        )
    }

    statusTarget?.let { (target, newStatus) ->
        val actionTitle = when (newStatus) {
            "banned" -> "حظر ${target.displayName}"
            "suspended" -> "تجميد ${target.displayName}"
            else -> "تفعيل ${target.displayName}"
        }
        TextInputDialog(
            title = actionTitle,
            label = "سبب الإجراء (اختياري)",
            initialValue = if (newStatus == "active") "إعادة تفعيل الحساب" else "مخالفة السياسات",
            confirmText = "تنفيذ",
            onConfirm = { reason -> onUpdateStatus(target.userId, newStatus, reason) },
            onDismiss = { statusTarget = null },
        )
    }

    inspectTarget?.let { target ->
        val userChats = remember(chats, target.userId) {
            chats.filter { c -> c.members.any { it.userId == target.userId } }
        }
        AlertDialog(
            onDismissRequest = { inspectTarget = null },
            title = { Text("تفاصيل المستخدم: ${target.displayName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("البريد: ${target.email}", style = MaterialTheme.typography.bodySmall)
                    Text("المعرّف: ${target.userId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (target.bio.isNotBlank()) {
                        Text("النبذة: ${target.bio}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "المحادثات والمجموعات (${userChats.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary,
                    )
                    if (userChats.isEmpty()) {
                        Text("لا توجد محادثات مسجلة لهذا المستخدم.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        userChats.take(8).forEach { c ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        inspectTarget = null
                                        onOpenLiveChat(c.id)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(c.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.Rounded.Visibility, contentDescription = "عرض مباشر", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectTarget = null }) { Text("إغلاق") }
            },
        )
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = "حذف حساب المستخدم نهائياً",
            message = "سيتم حذف حساب ${target.displayName} (${target.email}) وإزالة جميع جلساته نهائياً.",
            confirmText = "حذف نهائي",
            onConfirm = { onDeleteUser(target.userId) },
            onDismiss = { deleteTarget = null },
        )
    }
}
