package com.digitalchat.admin.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.digitalchat.admin.data.AdminChannel
import com.digitalchat.admin.data.AdminChannelPost
import com.digitalchat.admin.data.AdminGroup
import com.digitalchat.admin.ui.components.ConfirmActionDialog
import com.digitalchat.admin.ui.components.EditGroupDialog
import com.digitalchat.admin.ui.components.formatTimestamp
import com.digitalchat.admin.ui.theme.DangerRed
import com.digitalchat.admin.ui.theme.EmeraldPrimary
import com.digitalchat.admin.ui.theme.GoldAccent

@Composable
fun CommunitiesAdminScreen(
    groups: List<AdminGroup>,
    channels: List<AdminChannel>,
    onOpenGroupLive: (String) -> Unit,
    onEditGroup: (groupId: String, title: String, description: String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onToggleChannelVerified: (AdminChannel) -> Unit,
    onOpenChannelPosts: (AdminChannel) -> Unit,
    onDeleteChannel: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var editGroupTarget by remember { mutableStateOf<AdminGroup?>(null) }
    var deleteGroupTarget by remember { mutableStateOf<AdminGroup?>(null) }
    var deleteChannelTarget by remember { mutableStateOf<AdminChannel?>(null) }

    val filteredGroups = remember(groups, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) groups else groups.filter {
            it.title.lowercase().contains(q) || it.description.lowercase().contains(q) || it.inviteCode.lowercase().contains(q)
        }
    }
    val filteredChannels = remember(channels, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) channels else channels.filter {
            it.name.lowercase().contains(q) || it.description.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("المجموعات (${filteredGroups.size})") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("القنوات (${filteredChannels.size})") },
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (selectedTab == 0) "ابحث في المجموعات أو كود الدعوة..." else "ابحث في القنوات أو التصنيف...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredGroups, key = { it.id }) { g ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(GoldAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Group, contentDescription = null, tint = GoldAccent)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        g.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${g.memberCount} عضو • ${g.adminCount} مشرف",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (g.lastMessageText.isNotBlank()) {
                                Text(
                                    "آخر رسالة: ${g.lastMessageText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                if (g.inviteCode.isNotBlank()) {
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("invite", g.inviteCode))
                                        Toast.makeText(context, "تم نسخ كود الدعوة: ${g.inviteCode}", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ كود الدعوة")
                                    }
                                }
                                IconButton(onClick = { onOpenGroupLive(g.id) }) {
                                    Icon(
                                        Icons.Rounded.Visibility,
                                        contentDescription = "عرض مباشر للمجموعة",
                                        tint = EmeraldPrimary,
                                    )
                                }
                                IconButton(onClick = { editGroupTarget = g }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل المجموعة")
                                }
                                IconButton(onClick = { deleteGroupTarget = g }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "حذف المجموعة",
                                        tint = DangerRed,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredChannels, key = { it.id }) { ch ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = EmeraldPrimary)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            ch.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (ch.verifiedFlag) {
                                            Icon(
                                                Icons.Rounded.Verified,
                                                contentDescription = "موثقة",
                                                tint = EmeraldPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        "${ch.category} • ${ch.followerCount} متابع",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                IconButton(onClick = { onOpenChannelPosts(ch) }) {
                                    Icon(
                                        Icons.Rounded.Visibility,
                                        contentDescription = "منشورات القناة",
                                        tint = EmeraldPrimary,
                                    )
                                }
                                IconButton(onClick = { onToggleChannelVerified(ch) }) {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = "توثيق أو إلغاء التوثيق",
                                        tint = if (ch.verifiedFlag) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { deleteChannelTarget = ch }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "حذف القناة",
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

    editGroupTarget?.let { g ->
        EditGroupDialog(
            initialTitle = g.title,
            initialDescription = g.description,
            onSave = { title, desc -> onEditGroup(g.id, title, desc) },
            onDismiss = { editGroupTarget = null },
        )
    }

    deleteGroupTarget?.let { g ->
        ConfirmActionDialog(
            title = "حذف المجموعة",
            message = "هل تريد حذف مجموعة «${g.title}» وجميع رسائلها نهائياً؟",
            confirmText = "حذف",
            onConfirm = { onDeleteGroup(g.id) },
            onDismiss = { deleteGroupTarget = null },
        )
    }

    deleteChannelTarget?.let { ch ->
        ConfirmActionDialog(
            title = "حذف القناة",
            message = "هل تريد حذف قناة «${ch.name}» وجميع منشوراتها نهائياً؟",
            confirmText = "حذف",
            onConfirm = { onDeleteChannel(ch.id) },
            onDismiss = { deleteChannelTarget = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelPostsViewerScreen(
    channel: AdminChannel,
    posts: List<AdminChannelPost>,
    loading: Boolean,
    onBack: () -> Unit,
    onCreatePost: (text: String, asOfficial: Boolean) -> Unit,
    onDeletePost: (postId: String) -> Unit,
) {
    BackHandler { onBack() }

    var draft by remember { mutableStateOf("") }
    var asOfficial by remember { mutableStateOf(true) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Column {
                        Text(channel.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "إدارة منشورات القناة (${posts.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = asOfficial,
                        onClick = { asOfficial = true },
                        label = { Text("باسم إدارة ديجيتال شات") },
                    )
                    FilterChip(
                        selected = !asOfficial,
                        onClick = { asOfficial = false },
                        label = { Text("باسم المالك") },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("نشر منشور جديد في القناة...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        enabled = draft.isNotBlank(),
                        onClick = {
                            val text = draft.trim()
                            draft = ""
                            onCreatePost(text, asOfficial)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "نشر المنشور",
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        },
    ) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (posts.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("لا توجد منشورات في هذه القناة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(posts, key = { it.id }) { p ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(p.authorName, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        formatTimestamp(p.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(onClick = { onDeletePost(p.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف المنشور", tint = DangerRed)
                                    }
                                }
                            }
                            Text(p.body, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
