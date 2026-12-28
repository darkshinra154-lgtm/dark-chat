package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.VoiceNoteRecorder
import com.example.data.*
import com.example.ui.components.ConnectionBanner
import com.example.ui.components.EmeraldAvatar
import com.example.ui.components.MessageBubbleCard
import com.example.ui.components.formatClock
import com.example.ui.theme.LocalChatPalette
import com.example.ui.theme.WallpaperOptions
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatsTabScreen(
    connected: Boolean,
    banner: String,
    chats: List<ChatItem>,
    customLists: List<CustomList>,
    broadcasts: List<BroadcastListItem> = emptyList(),
    activeFilter: String,
    directoryUsers: List<UserProfile>,
    onFilter: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStarred: () -> Unit,
    onStartDirect: (String) -> Unit,
    onCreateGroup: (title: String, desc: String, members: List<String>) -> Unit,
    onCreateList: (name: String, chatIds: List<String>) -> Unit,
    onCreateBroadcast: (name: String, recipientIds: List<String>) -> Unit = { _, _ -> },
    onSendBroadcast: (broadcastId: String, text: String) -> Unit = { _, _ -> },
    onOpenVault: () -> Unit = {},
    onOpenThemes: () -> Unit = {},
    onOpenBusiness: () -> Unit = {},
    invitePreview: GroupInvitePreview? = null,
    onPreviewInvite: (String) -> Unit = {},
    onJoinInvite: (String) -> Unit = {},
    onDismissInvite: () -> Unit = {},
    onChatOption: (chatId: String, key: String, value: Any) -> Unit
) {
    val palette = LocalChatPalette.current
    var showOverflow by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var showNewListDialog by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var showJoinInviteDialog by remember { mutableStateOf(false) }
    var contextChat by remember { mutableStateOf<ChatItem?>(null) }

    val archivedChats = chats.filter { it.archived && !it.locked }
    val lockedCount = chats.count { it.locked }
    val visibleChats = remember(chats, activeFilter, showArchived, customLists) {
        val pool = if (showArchived) archivedChats else chats.filter { !it.archived && !it.locked }
        when (activeFilter) {
            "unread" -> pool.filter { it.unreadCount > 0 }
            "favorites" -> pool.filter { it.favorite }
            "groups" -> pool.filter { it.type == "group" }
            "all" -> pool
            else -> {
                val cl = customLists.find { it.id == activeFilter }
                if (cl != null) pool.filter { it.id in cl.chatIds } else pool
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // App Bar Type 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(60.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showArchived) {
                    IconButton(onClick = { showArchived = false }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Text("المؤرشفة", style = MaterialTheme.typography.titleLarge)
                } else {
                    Text("ديجيتال شات", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            Row {
                IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("open_search_btn")) {
                    Icon(Icons.Rounded.Search, contentDescription = "بحث")
                }
                Box {
                    IconButton(onClick = { showOverflow = true }, modifier = Modifier.testTag("chats_overflow_btn")) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "المزيد")
                    }
                    DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                        DropdownMenuItem(text = { Text("مجموعة جديدة") }, leadingIcon = { Icon(Icons.Rounded.GroupAdd, null) }, onClick = { showOverflow = false; showNewGroupDialog = true })
                        DropdownMenuItem(text = { Text("الانضمام برابط دعوة") }, leadingIcon = { Icon(Icons.Rounded.Link, null) }, onClick = { showOverflow = false; showJoinInviteDialog = true })
                        DropdownMenuItem(text = { Text("رسالة بث جماعي") }, leadingIcon = { Icon(Icons.Rounded.Campaign, null) }, onClick = { showOverflow = false; showBroadcastDialog = true })
                        DropdownMenuItem(text = { Text("قائمة مخصصة جديدة") }, leadingIcon = { Icon(Icons.Rounded.FilterList, null) }, onClick = { showOverflow = false; showNewListDialog = true })
                        DropdownMenuItem(text = { Text("المحادثات المقفلة ($lockedCount)") }, leadingIcon = { Icon(Icons.Rounded.Lock, null) }, onClick = { showOverflow = false; onOpenVault() })
                        DropdownMenuItem(text = { Text("الثيمات والفقاعات") }, leadingIcon = { Icon(Icons.Rounded.Palette, null) }, onClick = { showOverflow = false; onOpenThemes() })
                        DropdownMenuItem(text = { Text("أدوات الأعمال والكتالوج") }, leadingIcon = { Icon(Icons.Rounded.Storefront, null) }, onClick = { showOverflow = false; onOpenBusiness() })
                        DropdownMenuItem(text = { Text("الرسائل المميزة") }, leadingIcon = { Icon(Icons.Rounded.Star, null) }, onClick = { showOverflow = false; onOpenStarred() })
                        DropdownMenuItem(text = { Text("الإعدادات") }, leadingIcon = { Icon(Icons.Rounded.Settings, null) }, onClick = { showOverflow = false; onOpenSettings() })
                    }
                }
            }
        }

        ConnectionBanner(!connected)

        if (banner.isNotBlank()) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(banner, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        // List Filter Chips
        if (!showArchived) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val baseFilters = listOf(
                    "all" to "الكل",
                    "unread" to "غير المقروءة",
                    "favorites" to "المفضلة",
                    "groups" to "المجموعات"
                )
                (baseFilters + customLists.map { it.id to it.name }).forEach { (id, label) ->
                    val selected = activeFilter == id
                    FilterChip(
                        selected = selected,
                        onClick = { onFilter(id) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
                AssistChip(
                    onClick = { showNewListDialog = true },
                    label = { Text("+") },
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (visibleChats.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_emerald_empty_chats) else null
                    AsyncImage(
                        model = R.drawable.img_emerald_empty_chats,
                        contentDescription = "لا توجد محادثات",
                        placeholder = preview,
                        error = preview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(240.dp).aspectRatio(4f / 3f).clip(RoundedCornerShape(22.dp))
                    )
                    Spacer(Modifier.height(18.dp))
                    Text("لا توجد محادثات بعد", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("ابدأ محادثة جديدة أو أنشئ مجموعة مع أصدقائك.", color = palette.mutedText, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { showNewChatSheet = true }, shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Rounded.Chat, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("بدء محادثة")
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
                    if (!showArchived && lockedCount > 0) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenVault() }
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(14.dp))
                                Text("المحادثات المقفلة", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text("$lockedCount", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (!showArchived && archivedChats.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showArchived = true }
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(14.dp))
                                Text("المؤرشفة", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text("${archivedChats.size}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    items(visibleChats, key = { it.id }) { chat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onOpenChat(chat.id) },
                                    onLongClick = { contextChat = chat }
                                )
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EmeraldAvatar(
                                name = chat.title,
                                imageUrl = chat.avatarUrl,
                                size = 52.dp,
                                isOnline = chat.peer?.isOnline == true,
                                isGroup = chat.type == "group"
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(chat.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(
                                        text = formatClock(chat.lastMessage?.createdAt ?: chat.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (chat.unreadCount > 0) MaterialTheme.colorScheme.primary else palette.mutedText
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = when {
                                            chat.draft.isNotBlank() -> "مسودة: ${chat.draft}"
                                            chat.lastMessage != null -> chat.lastMessage.text
                                            else -> "اضغط لبدء المحادثة"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (chat.draft.isNotBlank()) MaterialTheme.colorScheme.primary else palette.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (chat.pinned) Icon(Icons.Rounded.PushPin, null, tint = palette.mutedText, modifier = Modifier.size(15.dp))
                                        if (chat.mutedUntil > System.currentTimeMillis()) Icon(Icons.Rounded.VolumeOff, null, tint = palette.mutedText, modifier = Modifier.size(15.dp))
                                        if (chat.unreadCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                                    .padding(horizontal = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${chat.unreadCount}", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = palette.divider.copy(alpha = 0.5f), modifier = Modifier.padding(start = 80.dp))
                    }
                }
            }

            // FAB + New Chat
            FloatingActionButton(
                onClick = { showNewChatSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 92.dp)
                    .testTag("new_chat_fab")
            ) {
                Icon(Icons.Rounded.AddComment, contentDescription = "محادثة جديدة")
            }
        }
    }

    // New Chat Bottom Sheet
    if (showNewChatSheet) {
        ModalBottomSheet(onDismissRequest = { showNewChatSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
                Text("محادثة جديدة", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                ListItem(
                    headlineContent = { Text("مجموعة جديدة") },
                    leadingContent = { Icon(Icons.Rounded.GroupAdd, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { showNewChatSheet = false; showNewGroupDialog = true }
                )
                HorizontalDivider(color = palette.divider)
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(directoryUsers, key = { it.id }) { u ->
                        ListItem(
                            headlineContent = { Text(u.displayName) },
                            supportingContent = { Text(u.about.ifEmpty { "@${u.username}" }, maxLines = 1) },
                            leadingContent = { EmeraldAvatar(u.displayName, u.avatarUrl, size = 40.dp, isOnline = u.isOnline) },
                            modifier = Modifier.clickable { showNewChatSheet = false; onStartDirect(u.id) }
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Context Menu for Long-Pressed Chat
    contextChat?.let { c ->
        ModalBottomSheet(onDismissRequest = { contextChat = null }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(c.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                ListItem(headlineContent = { Text(if (c.pinned) "إلغاء التثبيت" else "تثبيت المحادثة") }, leadingContent = { Icon(Icons.Rounded.PushPin, null) }, modifier = Modifier.clickable { onChatOption(c.id, "pinned", !c.pinned); contextChat = null })
                ListItem(headlineContent = { Text(if (c.locked) "إلغاء قفل المحادثة" else "قفل في الخزنة") }, leadingContent = { Icon(Icons.Rounded.Lock, null) }, modifier = Modifier.clickable { onChatOption(c.id, "locked", !c.locked); contextChat = null })
                ListItem(headlineContent = { Text(if (c.favorite) "إزالة من المفضلة" else "إضافة إلى المفضلة") }, leadingContent = { Icon(Icons.Rounded.Favorite, null) }, modifier = Modifier.clickable { onChatOption(c.id, "favorite", !c.favorite); contextChat = null })
                ListItem(headlineContent = { Text(if (c.archived) "إلغاء الأرشفة" else "أرشفة المحادثة") }, leadingContent = { Icon(Icons.Rounded.Archive, null) }, modifier = Modifier.clickable { onChatOption(c.id, "archived", !c.archived); contextChat = null })
                ListItem(headlineContent = { Text(if (c.mutedUntil > 0L) "إلغاء الكتم" else "كتم 8 ساعات") }, leadingContent = { Icon(Icons.Rounded.VolumeOff, null) }, modifier = Modifier.clickable { onChatOption(c.id, "mutedUntil", if (c.mutedUntil > 0L) 0L else System.currentTimeMillis() + 8 * 3600_000L); contextChat = null })
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showJoinInviteDialog || invitePreview != null) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinInviteDialog = false; onDismissInvite() },
            title = { Text("الانضمام إلى مجموعة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("كود أو رابط الدعوة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (invitePreview != null) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(invitePreview.title, fontWeight = FontWeight.Bold)
                                Text("${invitePreview.membersCount} عضو${if (invitePreview.approvalRequired) " • يتطلب موافقة المشرف" else ""}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (invitePreview != null) {
                    Button(onClick = { onJoinInvite(invitePreview.inviteCode); showJoinInviteDialog = false }) {
                        Text(if (invitePreview.approvalRequired) "إرسال طلب انضمام" else "انضمام الآن")
                    }
                } else {
                    Button(onClick = { if (code.isNotBlank()) onPreviewInvite(code) }) { Text("معاينة") }
                }
            },
            dismissButton = { TextButton(onClick = { showJoinInviteDialog = false; onDismissInvite() }) { Text("إلغاء") } }
        )
    }

    if (showNewGroupDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewGroupDialog = false },
            title = { Text("إنشاء مجموعة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم المجموعة") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف (اختياري)") })
                }
            },
            confirmButton = {
                Button(onClick = { if (title.trim().length >= 2) { onCreateGroup(title.trim(), desc.trim(), emptyList()); showNewGroupDialog = false } }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showNewGroupDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showNewListDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewListDialog = false },
            title = { Text("قائمة مخصصة جديدة") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("مثال: العمل، العائلة") }, singleLine = true) },
            confirmButton = {
                Button(onClick = { if (name.isNotBlank()) { onCreateList(name.trim(), emptyList()); showNewListDialog = false } }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showNewListDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showBroadcastDialog) {
        var bName by remember { mutableStateOf("") }
        var bMessage by remember { mutableStateOf("") }
        var selectedIds by remember { mutableStateOf(setOf<String>()) }
        var activeBroadcastId by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text("قوائم البث الجماعي") },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (broadcasts.isNotEmpty()) {
                        Text("القوائم المحفوظة:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        broadcasts.forEach { b ->
                            Surface(
                                color = if (activeBroadcastId == b.id) MaterialTheme.colorScheme.primaryContainer else palette.surfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().clickable { activeBroadcastId = b.id }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${b.name} (${b.recipientIds.size})", style = MaterialTheme.typography.bodyMedium)
                                    Icon(Icons.Rounded.Campaign, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (activeBroadcastId != null) {
                            OutlinedTextField(value = bMessage, onValueChange = { bMessage = it }, label = { Text("رسالة البث") }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                if (bMessage.isNotBlank()) {
                                    onSendBroadcast(activeBroadcastId!!, bMessage.trim())
                                    showBroadcastDialog = false
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text("إرسال للبث") }
                        }
                        HorizontalDivider(color = palette.divider)
                    }
                    Text("إنشاء قائمة جديدة:", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text("اسم القائمة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyColumn(modifier = Modifier.heightIn(max = 120.dp)) {
                        items(directoryUsers.take(15), key = { it.id }) { u ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedIds = if (u.id in selectedIds) selectedIds - u.id else selectedIds + u.id
                                }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = u.id in selectedIds, onCheckedChange = {
                                    selectedIds = if (it) selectedIds + u.id else selectedIds - u.id
                                })
                                Text(u.displayName, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (bName.isNotBlank() && selectedIds.isNotEmpty()) {
                        onCreateBroadcast(bName.trim(), selectedIds.toList())
                        bName = ""
                        selectedIds = emptySet()
                    }
                }) { Text("إنشاء قائمة") }
            },
            dismissButton = { TextButton(onClick = { showBroadcastDialog = false }) { Text("إغلاق") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    chat: ChatItem,
    myUserId: String,
    messages: List<MessageItem>,
    typingName: String?,
    stickerPacks: List<StickerPack>,
    absoluteUrl: (String) -> String,
    onBack: () -> Unit,
    onOpenInfo: () -> Unit,
    onStartCall: (type: String) -> Unit,
    onSend: (text: String, type: String, mediaUrl: String, replyTo: ReplyPreview?, viewOnce: Boolean, sendAt: Long?) -> Unit,
    onTyping: (Boolean) -> Unit,
    onReact: (messageId: String, emoji: String) -> Unit,
    onAction: (messageId: String, action: String) -> Unit,
    onEdit: (messageId: String, text: String) -> Unit,
    onDelete: (messageId: String, everyone: Boolean) -> Unit,
    onCreatePoll: (q: String, opts: List<String>, multi: Boolean, anon: Boolean) -> Unit,
    onVotePoll: (pollId: String, optId: String) -> Unit,
    onCreateEvent: (title: String, location: String, desc: String) -> Unit,
    onRsvp: (eventId: String, status: String) -> Unit,
    onCreateCustomSticker: (label: String, bg: String, onDone: (StickerItem) -> Unit) -> Unit,
    quickReplies: List<QuickReplyItem> = emptyList(),
    catalogItems: List<CatalogItem> = emptyList(),
    onSendVoiceNote: (fileName: String, base64: String, durationSec: Int, replyTo: ReplyPreview?) -> Unit = { _, _, _, _ -> },
    onSendCatalogProduct: (CatalogItem) -> Unit = {}
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<ReplyPreview?>(null) }
    var editingMsg by remember { mutableStateOf<MessageItem?>(null) }
    var selectedMsg by remember { mutableStateOf<MessageItem?>(null) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showCatalogSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showEventDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showCustomStickerDialog by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSec by remember { mutableStateOf(0) }
    val recorder = remember { VoiceNoteRecorder(context) }
    val listState = rememberLazyListState()

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && recorder.start()) {
            isRecording = true
            recordingSec = 0
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                delay(1000)
                recordingSec += 1
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { recorder.stopAndDiscard() }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val wpSpec = WallpaperOptions.find { it.id == palette.chatWallpaper } ?: WallpaperOptions.first()
    val wpBgColor = if (palette.isDark) wpSpec.tintDark else wpSpec.tintLight

    Box(modifier = Modifier.fillMaxSize().background(wpBgColor)) {
        if (wpSpec.usesPattern) {
            val wpPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_emerald_wallpaper) else null
            AsyncImage(
                model = R.drawable.img_emerald_wallpaper,
                contentDescription = null,
                placeholder = wpPreview,
                error = wpPreview,
                contentScale = ContentScale.Crop,
                alpha = palette.wallpaperOpacity,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            // Chat Room Top Bar
            Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(62.dp).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Row(
                        modifier = Modifier.weight(1f).clickable { onOpenInfo() }.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmeraldAvatar(chat.title, chat.avatarUrl, size = 40.dp, isOnline = chat.peer?.isOnline == true, isGroup = chat.type == "group")
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(chat.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = when {
                                    !typingName.isNullOrBlank() -> "يكتب الآن…"
                                    chat.type == "group" -> "${chat.memberIds.size} عضو"
                                    chat.peer?.isOnline == true -> "متصل الآن"
                                    else -> "اضغط لمعلومات جهة الاتصال"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!typingName.isNullOrBlank() || chat.peer?.isOnline == true) MaterialTheme.colorScheme.primary else palette.mutedText
                            )
                        }
                    }
                    IconButton(onClick = { onStartCall("video") }, modifier = Modifier.testTag("video_call_btn")) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "مكالمة فيديو")
                    }
                    IconButton(onClick = { onStartCall("audio") }, modifier = Modifier.testTag("audio_call_btn")) {
                        Icon(Icons.Rounded.Call, contentDescription = "مكالمة صوتية")
                    }
                }
            }

            // Pinned Message Bar
            chat.pinnedMessages.firstOrNull()?.let { pin ->
                Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("مثبتة: ${pin.text}", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(messages, key = { it.id }) { m ->
                    MessageBubbleCard(
                        msg = m,
                        isMine = m.senderId == myUserId,
                        isGroup = chat.type == "group",
                        myUserId = myUserId,
                        absoluteUrl = absoluteUrl,
                        onLongPress = { selectedMsg = m },
                        onReactTap = { emoji -> onReact(m.id, emoji) },
                        onVotePoll = onVotePoll,
                        onRsvp = onRsvp,
                        onViewOnce = { onAction(m.id, "view_once") }
                    )
                }
            }

            // Reply / Edit Banner
            if (replyTo != null || editingMsg != null) {
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (editingMsg != null) Icons.Rounded.Edit else Icons.Rounded.Reply, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (editingMsg != null) "تعديل الرسالة" else "الرد على ${replyTo?.senderName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(editingMsg?.text ?: replyTo?.text.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                        }
                        IconButton(onClick = { replyTo = null; editingMsg = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "إلغاء")
                        }
                    }
                }
            }

            // Quick replies slash-autocomplete strip
            val matchingReplies = remember(draft, quickReplies) {
                if (draft.startsWith("/")) {
                    val q = draft.removePrefix("/").trim().lowercase()
                    quickReplies.filter { q.isEmpty() || it.shortcut.lowercase().contains(q) }
                } else emptyList()
            }
            if (matchingReplies.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    matchingReplies.forEach { qr ->
                        AssistChip(
                            onClick = { draft = qr.message },
                            label = { Text("/${qr.shortcut}", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = { Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                }
            }

            // @ai quick mention chip
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { draft = if (draft.contains("@ai")) draft else "@ai $draft" },
                    label = { Text("@ai المساعد", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(14.dp)) }
                )
                if (quickReplies.isNotEmpty() && !draft.startsWith("/")) {
                    AssistChip(
                        onClick = { draft = "/" },
                        label = { Text("الردود السريعة", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(14.dp)) }
                    )
                }
            }

            // Composer Bar or Live Voice Note Recorder Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isRecording) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(palette.danger))
                            Text(
                                "جارٍ التسجيل %d:%02d".format(recordingSec / 60, recordingSec % 60),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                recorder.stopAndDiscard()
                                isRecording = false
                                recordingSec = 0
                            }) { Text("إلغاء", color = palette.danger) }
                        }
                    }
                    FloatingActionButton(
                        onClick = {
                            val recorded = recorder.stopAndRead()
                            isRecording = false
                            recordingSec = 0
                            if (recorded != null) {
                                onSendVoiceNote(recorded.fileName, recorded.base64, recorded.durationSec, replyTo)
                                replyTo = null
                            } else {
                                onSend("رسالة صوتية", "audio", "", replyTo, false, null)
                            }
                        },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال التسجيل")
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(26.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                            IconButton(onClick = { showStickerSheet = true }, modifier = Modifier.testTag("sticker_picker_btn")) {
                                Icon(Icons.Rounded.SentimentSatisfiedAlt, contentDescription = "ملصقات", tint = palette.mutedText)
                            }
                            TextField(
                                value = draft,
                                onValueChange = {
                                    draft = it
                                    onTyping(it.isNotBlank())
                                },
                                placeholder = { Text("اكتب رسالة…", color = palette.mutedText) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                maxLines = 5,
                                modifier = Modifier.weight(1f).testTag("message_input")
                            )
                            IconButton(onClick = { showAttachSheet = true }, modifier = Modifier.testTag("attach_btn")) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = "مرفقات", tint = palette.mutedText)
                            }
                            IconButton(onClick = { showScheduleDialog = true }, modifier = Modifier.testTag("schedule_btn")) {
                                Icon(Icons.Rounded.ScheduleSend, contentDescription = "جدولة", tint = palette.mutedText)
                            }
                        }
                    }
                    FloatingActionButton(
                        onClick = {
                            val t = draft.trim()
                            if (t.isNotEmpty()) {
                                if (editingMsg != null) {
                                    onEdit(editingMsg!!.id, t)
                                    editingMsg = null
                                } else {
                                    onSend(t, "text", "", replyTo, false, null)
                                    replyTo = null
                                }
                                draft = ""
                                onTyping(false)
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    if (recorder.start()) {
                                        isRecording = true
                                        recordingSec = 0
                                    } else {
                                        onSend("رسالة صوتية", "audio", "", replyTo, false, null)
                                    }
                                } else {
                                    audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(50.dp).testTag("send_message_btn")
                    ) {
                        Icon(
                            imageVector = if (draft.isNotBlank()) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                            contentDescription = if (draft.isNotBlank()) "إرسال" else "تسجيل صوتي"
                        )
                    }
                }
            }
        }
    }

    // Message Long-Press Context Menu with Quick Reactions
    selectedMsg?.let { m ->
        ModalBottomSheet(onDismissRequest = { selectedMsg = null }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("👍", "❤️", "😂", "😮", "😢", "🙏").forEach { e ->
                        Text(
                            text = e,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onReact(m.id, e); selectedMsg = null }
                                .padding(8.dp)
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.divider)
                ListItem(headlineContent = { Text("رد") }, leadingContent = { Icon(Icons.Rounded.Reply, null) }, modifier = Modifier.clickable { replyTo = ReplyPreview(m.id, m.senderName, m.text.ifEmpty { m.type }); selectedMsg = null })
                ListItem(headlineContent = { Text("تثبيت الرسالة") }, leadingContent = { Icon(Icons.Rounded.PushPin, null) }, modifier = Modifier.clickable { onAction(m.id, "pin"); selectedMsg = null })
                ListItem(headlineContent = { Text("تمييز بنجمة") }, leadingContent = { Icon(Icons.Rounded.Star, null) }, modifier = Modifier.clickable { onAction(m.id, "star"); selectedMsg = null })
                if (m.senderId == myUserId && m.type == "text" && !m.deletedForEveryone) {
                    ListItem(headlineContent = { Text("تعديل (15 دقيقة)") }, leadingContent = { Icon(Icons.Rounded.Edit, null) }, modifier = Modifier.clickable { editingMsg = m; draft = m.text; selectedMsg = null })
                }
                ListItem(headlineContent = { Text("حذف لي", color = palette.danger) }, leadingContent = { Icon(Icons.Rounded.Delete, null, tint = palette.danger) }, modifier = Modifier.clickable { onDelete(m.id, false); selectedMsg = null })
                if (m.senderId == myUserId || myUserId in chat.adminIds) {
                    ListItem(headlineContent = { Text("حذف للجميع", color = palette.danger) }, leadingContent = { Icon(Icons.Rounded.DeleteForever, null, tint = palette.danger) }, modifier = Modifier.clickable { onDelete(m.id, true); selectedMsg = null })
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // Real Image Sticker Picker Sheet (Actual SVG Packs + Custom Sticker Creator!)
    if (showStickerSheet) {
        ModalBottomSheet(onDismissRequest = { showStickerSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(max = 430.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("الملصقات الحقيقية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showStickerSheet = false; showCustomStickerDialog = true }) {
                        Icon(Icons.Rounded.AddCircleOutline, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إنشاء ملصق")
                    }
                }
                Spacer(Modifier.height(8.dp))
                val allStickers = stickerPacks.flatMap { it.stickers }
                LazyVerticalGrid(columns = GridCells.Fixed(3), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(allStickers, key = { it.id }) { st ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceElevated)
                                .clickable {
                                    onSend(st.label, "sticker", st.imageUrl, replyTo, false, null)
                                    replyTo = null
                                    showStickerSheet = false
                                }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(model = absoluteUrl(st.imageUrl), contentDescription = st.label, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Attachments Sheet
    if (showAttachSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Text("إرفاق محتوى", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    AttachChip("استطلاع", Icons.Rounded.Poll) { showAttachSheet = false; showPollDialog = true }
                    AttachChip("حدث", Icons.Rounded.Event) { showAttachSheet = false; showEventDialog = true }
                    AttachChip("منتج", Icons.Rounded.Storefront) { showAttachSheet = false; showCatalogSheet = true }
                    AttachChip("فيديو دائري", Icons.Rounded.RadioButtonChecked) { showAttachSheet = false; onSend("فيديو دائري", "video_note", "", null, false, null) }
                    AttachChip("عرض مرة", Icons.Rounded.LooksOne) { showAttachSheet = false; onSend("صورة لمرة واحدة", "view_once", "", null, true, null) }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showCatalogSheet) {
        ModalBottomSheet(onDismissRequest = { showCatalogSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(max = 360.dp)) {
                Text("مشاركة منتج من الكتالوج", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                if (catalogItems.isEmpty()) {
                    Text("الكتالوج فارغ — يمكنك إضافة منتجات من أدوات الأعمال.", color = palette.mutedText, modifier = Modifier.padding(vertical = 16.dp))
                } else {
                    LazyColumn {
                        items(catalogItems, key = { it.id }) { item ->
                            ListItem(
                                headlineContent = { Text(item.title, fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text("${item.price} ${item.currency} • ${item.category}", color = MaterialTheme.colorScheme.primary) },
                                leadingContent = { Icon(Icons.Rounded.Storefront, null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.clickable { onSendCatalogProduct(item); showCatalogSheet = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showPollDialog) {
        var q by remember { mutableStateOf("") }
        var o1 by remember { mutableStateOf("") }
        var o2 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text("إنشاء استطلاع رأي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("السؤال") })
                    OutlinedTextField(value = o1, onValueChange = { o1 = it }, label = { Text("الخيار الأول") })
                    OutlinedTextField(value = o2, onValueChange = { o2 = it }, label = { Text("الخيار الثاني") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val opts = listOf(o1.trim(), o2.trim()).filter { it.isNotEmpty() }
                    if (q.isNotBlank() && opts.size >= 2) { onCreatePoll(q.trim(), opts, false, false); showPollDialog = false }
                }) { Text("نشر") }
            },
            dismissButton = { TextButton(onClick = { showPollDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showEventDialog) {
        var title by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEventDialog = false },
            title = { Text("إنشاء حدث جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الحدث") })
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("المكان أو الرابط") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("تفاصيل قصيرة") })
                }
            },
            confirmButton = {
                Button(onClick = { if (title.isNotBlank()) { onCreateEvent(title.trim(), loc.trim(), desc.trim()); showEventDialog = false } }) { Text("نشر الحدث") }
            },
            dismissButton = { TextButton(onClick = { showEventDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showScheduleDialog) {
        var text by remember { mutableStateOf(draft) }
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            title = { Text("جدولة رسالة (بعد 15 دقيقة)") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("نص الرسالة المجدولة") }) },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) {
                        onSend(text.trim(), "text", "", null, false, System.currentTimeMillis() + 15 * 60_000L)
                        draft = ""
                        showScheduleDialog = false
                    }
                }) { Text("جدولة") }
            },
            dismissButton = { TextButton(onClick = { showScheduleDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showCustomStickerDialog) {
        var label by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomStickerDialog = false },
            title = { Text("إنشاء ملصق ديجيتال شات خاص") },
            text = { OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("الكلمة على الملصق") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (label.isNotBlank()) {
                        onCreateCustomSticker(label.trim(), "#065F46") { st ->
                            onSend(st.label, "sticker", st.imageUrl, null, false, null)
                        }
                        showCustomStickerDialog = false
                    }
                }) { Text("إنشاء وإرسال") }
            },
            dismissButton = { TextButton(onClick = { showCustomStickerDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun AttachChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onClick() }.padding(6.dp)) {
        Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
