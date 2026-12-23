package com.digitalchat.admin.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.digitalchat.admin.data.LiveChatSnapshot
import com.digitalchat.admin.ui.components.ConfirmActionDialog
import com.digitalchat.admin.ui.components.formatTimestamp
import com.digitalchat.admin.ui.theme.DangerRed
import com.digitalchat.admin.ui.theme.EmeraldPrimary
import com.digitalchat.admin.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveChatViewerScreen(
    snapshot: LiveChatSnapshot?,
    loading: Boolean,
    ownerUid: String,
    onBack: () -> Unit,
    onSendMessage: (text: String, asSystem: Boolean) -> Unit,
    onDeleteMessage: (msgId: String) -> Unit,
    onToggleGroupLock: (groupId: String, lock: Boolean) -> Unit,
    onRemoveMember: (groupId: String, memberUid: String, banUser: Boolean) -> Unit,
    onBanUser: (userId: String, reason: String) -> Unit,
) {
    BackHandler { onBack() }

    var draft by remember { mutableStateOf("") }
    var asSystem by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var msgToDelete by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    LaunchedEffect(snapshot?.messages?.size) {
        val count = snapshot?.messages?.size ?: 0
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "live_alpha",
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = snapshot?.title ?: "العرض المباشر",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Surface(
                                color = DangerRed.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .alpha(pulseAlpha)
                                            .clip(CircleShape)
                                            .background(DangerRed),
                                    )
                                    Text(
                                        text = "مباشر",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DangerRed,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${snapshot?.members?.size ?: 0} عضو • تحديث لحظي كل 2.5 ثانية",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    if (snapshot?.conversationType == "group") {
                        IconButton(
                            onClick = { onToggleGroupLock(snapshot.conversationId, !snapshot.adminOnlyMessages) },
                        ) {
                            Icon(
                                imageVector = if (snapshot.adminOnlyMessages) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = "قفل أو فتح المجموعة",
                                tint = if (snapshot.adminOnlyMessages) GoldAccent else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    IconButton(onClick = { showMembersDialog = true }) {
                        Icon(Icons.Rounded.Group, contentDescription = "الأعضاء وإدارة الحظر")
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 4.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !asSystem,
                            onClick = { asSystem = false },
                            label = { Text("إرسال كـ المالك") },
                        )
                        FilterChip(
                            selected = asSystem,
                            onClick = { asSystem = true },
                            label = { Text("إشعار إدارة رسمي") },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val templates = listOf(
                            "⚠️ تنبيه: يرجى الالتزام بقواعد المجموعة",
                            "🔒 سيتم إغلاق المحادثة مؤقتاً للمراجعة",
                            "✅ تمت مراجعة البلاغ من قِبل الإدارة",
                        )
                        templates.forEach { tpl ->
                            Surface(
                                color = GoldAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                onClick = {
                                    draft = tpl
                                    asSystem = true
                                },
                            ) {
                                Text(
                                    text = tpl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("اكتب رسالة داخل هذه المحادثة...") },
                            maxLines = 4,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            enabled = draft.isNotBlank(),
                            onClick = {
                                val text = draft.trim()
                                draft = ""
                                onSendMessage(text, asSystem)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (draft.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                ),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "إرسال الرسالة",
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        when {
            loading && snapshot == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            snapshot == null || snapshot.messages.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "لا توجد رسائل في هذه المحادثة حتى الآن.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(snapshot.messages, key = { it.id }) { msg ->
                        val isSystem = msg.senderUid == "system" || msg.kind == "system"
                        val isOwnerMsg = msg.senderUid == ownerUid
                        val bubbleColor = when {
                            isSystem -> GoldAccent.copy(alpha = 0.14f)
                            isOwnerMsg -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = bubbleColor),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSystem) GoldAccent else EmeraldPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (msg.senderStatus == "banned") {
                                            Surface(
                                                color = DangerRed.copy(alpha = 0.18f),
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    "محظور",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DangerRed,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = formatTimestamp(msg.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        IconButton(onClick = { msgToDelete = msg.id }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "حذف الرسالة",
                                                tint = DangerRed.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (msg.senderEmail.isNotBlank()) {
                                    Text(
                                        text = msg.senderEmail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMembersDialog && snapshot != null) {
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            title = { Text("أعضاء المحادثة (${snapshot.members.size})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.members.forEach { m ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.displayName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        m.email.ifBlank { m.userId },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (m.userId != ownerUid) {
                                    Row {
                                        if (snapshot.conversationType == "group") {
                                            IconButton(
                                                onClick = { onRemoveMember(snapshot.conversationId, m.userId, false) },
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PersonRemove,
                                                    contentDescription = "إزالة من المجموعة",
                                                    tint = GoldAccent,
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onBanUser(m.userId, "حظر من شاشة المراقبة المباشرة") },
                                        ) {
                                            Icon(
                                                Icons.Rounded.Block,
                                                contentDescription = "حظر المستخدم",
                                                tint = DangerRed,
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
                TextButton(onClick = { showMembersDialog = false }) { Text("إغلاق") }
            },
        )
    }

    msgToDelete?.let { id ->
        ConfirmActionDialog(
            title = "حذف الرسالة",
            message = "هل تريد حذف هذه الرسالة فوراً من المحادثة لدى جميع الأعضاء؟",
            confirmText = "حذف",
            onConfirm = { onDeleteMessage(id) },
            onDismiss = { msgToDelete = null },
        )
    }
}
