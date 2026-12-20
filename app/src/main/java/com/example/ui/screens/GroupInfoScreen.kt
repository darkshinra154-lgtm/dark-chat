package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SecurityUtils
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.GroupMemberInfo
import com.example.data.JoinRequest
import com.example.data.PublicProfile
import com.example.ui.components.InitialsAvatar
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupInfoScreen(
    conversation: Conversation,
    currentUserId: String,
    directory: List<PublicProfile>,
    isAr: Boolean,
    onBack: () -> Unit,
    onLoadDetails: suspend () -> Result<Triple<Conversation, List<GroupMemberInfo>, Int>>,
    onLoadJoinRequests: suspend () -> Result<List<JoinRequest>>,
    onDecideJoinRequest: suspend (String, Boolean) -> Result<Unit>,
    onAddMember: suspend (String) -> Result<Unit>,
    onRemoveMember: suspend (String) -> Result<Unit>,
    onSetAdmin: suspend (String, Boolean) -> Result<Unit>,
    onSetMyTag: suspend (String) -> Result<String>,
    onRotateInvite: suspend () -> Result<String>,
    onUpdateSettings: (disappearingHours: Long, onlyAdminsPost: Boolean, onlyAdminsAdd: Boolean, requireApproval: Boolean, allAdminsOnly: Boolean, description: String) -> Unit,
    onLoadGallery: suspend () -> Result<Pair<List<ChatMessage>, List<String>>>,
    onOpenMedia: (ChatMessage) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var liveConv by remember { mutableStateOf(conversation) }
    var members by remember { mutableStateOf<List<GroupMemberInfo>>(emptyList()) }
    var pendingCount by remember { mutableIntStateOf(0) }
    var pendingRequests by remember { mutableStateOf<List<JoinRequest>>(emptyList()) }
    var galleryMedia by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var galleryLinks by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeTab by remember { mutableIntStateOf(0) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }

    val isAdmin = currentUserId in liveConv.adminUids || liveConv.creatorUid == currentUserId

    suspend fun refreshAll() {
        onLoadDetails().onSuccess { (c, m, p) ->
            liveConv = c
            members = m
            pendingCount = p
        }
        if (isAdmin) {
            onLoadJoinRequests().onSuccess { pendingRequests = it }
        }
        onLoadGallery().onSuccess { (med, lnk) ->
            galleryMedia = med
            galleryLinks = lnk
        }
    }

    LaunchedEffect(conversation.id) { refreshAll() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isAr) "معلومات المجموعة" else "Group Info") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text(if (isAr) "الأعضاء" else "Members") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text(if (isAr) "الصلاحيات" else "Settings") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text(if (isAr) "الوسائط" else "Media") })
            }

            when (activeTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    InitialsAvatar(name = liveConv.title, colorHex = liveConv.avatarColorHex, size = 68.dp)
                                    Text(liveConv.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("${members.size} ${if (isAr) "عضو" else "members"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (liveConv.description.isNotBlank()) {
                                        Text(liveConv.description, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { showTagDialog = true }) {
                                            Icon(Icons.Outlined.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isAr) "وسمي في المجموعة" else "My Tag")
                                        }
                                        if (liveConv.conversationType != "direct" && (isAdmin || !liveConv.onlyAdminsAddMembers)) {
                                            Button(onClick = { showAddMemberDialog = true }) {
                                                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isAr) "إضافة" else "Add")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (liveConv.inviteCode.isNotBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(liveConv.inviteCode, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        IconButton(onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Group Invite", liveConv.inviteCode))
                                            Toast.makeText(context, if (isAr) "تم النسخ" else "Copied", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy")
                                        }
                                        if (isAdmin) {
                                            IconButton(onClick = {
                                                scope.launch {
                                                    onRotateInvite().onSuccess {
                                                        Toast.makeText(context, if (isAr) "تم تغيير رمز الدعوة" else "Invite rotated", Toast.LENGTH_SHORT).show()
                                                        refreshAll()
                                                    }.onFailure { Toast.makeText(context, it.localizedMessage, Toast.LENGTH_SHORT).show() }
                                                }
                                            }) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = "Rotate invite")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isAdmin && pendingRequests.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isAr) "طلبات انضمام معلّقة (${pendingRequests.size})" else "Pending Requests (${pendingRequests.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(pendingRequests, key = { it.id }) { req ->
                                Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(req.requesterName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                        IconButton(onClick = {
                                            scope.launch {
                                                onDecideJoinRequest(req.id, true)
                                                refreshAll()
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Approve", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = {
                                            scope.launch {
                                                onDecideJoinRequest(req.id, false)
                                                refreshAll()
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Reject", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        } else if (isAdmin && pendingCount > 0) {
                            item {
                                Text(if (isAr) "طلبات معلّقة: $pendingCount" else "Pending requests: $pendingCount")
                            }
                        }

                        items(members, key = { it.userId }) { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InitialsAvatar(name = m.displayName, colorHex = m.avatarColorHex, size = 42.dp, onlineDot = m.onlineState == "online")
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(m.displayName, fontWeight = FontWeight.SemiBold)
                                        if (m.isAdmin) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text(
                                                    if (isAr) "مشرف" else "Admin",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    val sub = buildString {
                                        if (m.memberTag.isNotBlank()) append("🏷 ${m.memberTag}")
                                        else if (m.username.isNotBlank()) append("@${m.username}")
                                    }
                                    if (sub.isNotBlank()) {
                                        Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (isAdmin && m.userId != currentUserId && !m.isCreator) {
                                    IconButton(onClick = {
                                        scope.launch {
                                            onSetAdmin(m.userId, !m.isAdmin)
                                            refreshAll()
                                        }
                                    }) {
                                        Icon(
                                            Icons.Outlined.AdminPanelSettings,
                                            contentDescription = "Toggle Admin",
                                            tint = if (m.isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            onRemoveMember(m.userId)
                                            refreshAll()
                                        }
                                    }) {
                                        Icon(Icons.Rounded.PersonRemove, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        if (liveConv.conversationType != "direct") {
                            item {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            onRemoveMember(currentUserId).onSuccess { onBack() }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isAr) "مغادرة المجموعة" else "Leave Group", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    var onlyAdminsPost by remember(liveConv) { mutableStateOf(liveConv.onlyAdminsPost) }
                    var onlyAdminsAdd by remember(liveConv) { mutableStateOf(liveConv.onlyAdminsAddMembers) }
                    var requireApproval by remember(liveConv) { mutableStateOf(liveConv.requireApproval) }
                    var allAdminsOnly by remember(liveConv) { mutableStateOf(liveConv.allowAllMentionAdminsOnly) }
                    var disHours by remember(liveConv) { mutableLongStateOf(liveConv.disappearingHours) }
                    var desc by remember(liveConv) { mutableStateOf(liveConv.description) }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            OutlinedTextField(
                                value = desc,
                                onValueChange = { desc = it },
                                label = { Text(if (isAr) "وصف المجموعة" else "Description") },
                                enabled = isAdmin || liveConv.conversationType == "direct",
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3
                            )
                        }
                        item {
                            Text(if (isAr) "الرسائل المختفية" else "Disappearing Messages", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0L to if (isAr) "إيقاف" else "Off", 24L to "24h", 168L to "7d", 2160L to "90d").forEach { (h, label) ->
                                    FilterChip(selected = disHours == h, onClick = { disHours = h }, label = { Text(label) })
                                }
                            }
                        }
                        item {
                            SettingToggleRow(if (isAr) "المشرفون فقط يرسلون" else "Only admins send", onlyAdminsPost, isAdmin) { onlyAdminsPost = it }
                            SettingToggleRow(if (isAr) "المشرفون فقط يضيفون أعضاء" else "Only admins add members", onlyAdminsAdd, isAdmin) { onlyAdminsAdd = it }
                            SettingToggleRow(if (isAr) "موافقة الإدارة لطلبات الانضمام" else "Approve new members", requireApproval, isAdmin) { requireApproval = it }
                            SettingToggleRow(if (isAr) "قصر @all على المشرفين" else "Restrict @all to admins", allAdminsOnly, isAdmin) { allAdminsOnly = it }
                        }
                        if (isAdmin || liveConv.conversationType == "direct") {
                            item {
                                Button(
                                    onClick = {
                                        onUpdateSettings(disHours, onlyAdminsPost, onlyAdminsAdd, requireApproval, allAdminsOnly, desc)
                                        scope.launch { refreshAll() }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isAr) "حفظ الصلاحيات" else "Save Settings")
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Text(if (isAr) "الصور والملفات (${galleryMedia.size})" else "Media & Docs (${galleryMedia.size})", style = MaterialTheme.typography.titleSmall)
                        }
                        if (galleryMedia.isEmpty()) {
                            item { Text(if (isAr) "لا توجد وسائط محفوظة بعد." else "No shared media yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(galleryMedia, key = { it.id }) { m ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { if (m.mediaId.isNotBlank()) onOpenMedia(m) }
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(
                                            if (m.kind == "image") Icons.Outlined.Image else Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.mediaName.ifBlank { m.body }, maxLines = 1, fontWeight = FontWeight.Medium)
                                            Text("${m.kind} • ${SecurityUtils.formatBytes(m.mediaSize)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(8.dp))
                            Text(if (isAr) "الروابط (${galleryLinks.size})" else "Links (${galleryLinks.size})", style = MaterialTheme.typography.titleSmall)
                        }
                        items(galleryLinks) { url ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTagDialog) {
        val currentTag = members.firstOrNull { it.userId == currentUserId }?.memberTag.orEmpty()
        var tagDraft by remember { mutableStateOf(currentTag) }
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            title = { Text(if (isAr) "وسمك داخل المجموعة" else "Your Group Tag") },
            text = {
                OutlinedTextField(
                    value = tagDraft,
                    onValueChange = { tagDraft = it.take(28) },
                    label = { Text(if (isAr) "مثال: المدرب / المصمم / المسؤول" else "e.g. Coach / Designer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        onSetMyTag(tagDraft).onSuccess { refreshAll() }
                        showTagDialog = false
                    }
                }) { Text(if (isAr) "حفظ" else "Save") }
            },
            dismissButton = { TextButton(onClick = { showTagDialog = false }) { Text(if (isAr) "إلغاء" else "Cancel") } }
        )
    }

    if (showAddMemberDialog) {
        val existingIds = members.map { it.userId }.toSet()
        val candidates = directory.filter { it.userId !in existingIds }
        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            title = { Text(if (isAr) "إضافة عضو للمجموعة" else "Add Group Member") },
            text = {
                if (candidates.isEmpty()) Text(if (isAr) "لا يوجد أعضاء متاحون للإضافة." else "No available users to add.")
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    candidates.take(12).forEach { u ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        onAddMember(u.userId)
                                            .onSuccess { refreshAll() }
                                            .onFailure { Toast.makeText(context, it.localizedMessage, Toast.LENGTH_SHORT).show() }
                                        showAddMemberDialog = false
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InitialsAvatar(name = u.displayName, colorHex = u.avatarColorHex, size = 34.dp)
                            Text(u.displayName, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddMemberDialog = false }) { Text(if (isAr) "إغلاق" else "Close") } }
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
