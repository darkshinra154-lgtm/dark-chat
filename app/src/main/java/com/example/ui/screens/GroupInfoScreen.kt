package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.SecurityUtils
import com.example.core.ServerApiClient
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.GroupMemberInfo
import com.example.data.JoinRequest
import com.example.data.PublicProfile
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.WhatsAppSectionGap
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

    val fullInviteUrl = liveConv.inviteLink.ifBlank {
        ServerApiClient.buildInviteUrl(
            baseUrl = ServerApiClient.DEFAULT_SERVER_URL,
            targetType = "group",
            rawCode = liveConv.inviteCode
        )
    }

    fun shareInviteCode(urlOrCode: String) {
        val shareText = if (isAr) {
            "انضم إلى مجموعة \"${liveConv.title}\" في ديجيتال شات عبر الرابط:\n$urlOrCode"
        } else {
            "Join \"${liveConv.title}\" on Digital Chat using this link:\n$urlOrCode"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, if (isAr) "مشاركة رابط دعوة المجموعة" else "Share Group Invite Link"))
        }.onFailure {
            Toast.makeText(context, if (isAr) "المشاركة غير متاحة" else "Share unavailable", Toast.LENGTH_SHORT).show()
        }
    }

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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Text(
                            text = if (liveConv.conversationType == "direct") {
                                if (isAr) "معلومات المحادثة" else "Chat Info"
                            } else {
                                if (isAr) "معلومات المجموعة" else "Group Info"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("group_info_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                WhatsAppHairlineDivider()
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (activeTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                divider = { WhatsAppHairlineDivider() }
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(if (isAr) "الأعضاء" else "Members", fontWeight = if (activeTab == 0) FontWeight.SemiBold else FontWeight.Normal) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(if (isAr) "الصلاحيات" else "Settings", fontWeight = if (activeTab == 1) FontWeight.SemiBold else FontWeight.Normal) }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(if (isAr) "الوسائط" else "Media", fontWeight = if (activeTab == 2) FontWeight.SemiBold else FontWeight.Normal) }
                )
            }

            when (activeTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        // Official WhatsApp Centered Hero Header
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                InitialsAvatar(
                                    name = liveConv.title,
                                    colorHex = liveConv.avatarColorHex,
                                    size = 92.dp
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = liveConv.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (liveConv.conversationType == "direct") {
                                        if (isAr) "محادثة مباشرة" else "Direct chat"
                                    } else {
                                        "${if (isAr) "مجموعة" else "Group"} • ${members.size} ${if (isAr) "عضو" else "members"}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (liveConv.description.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = liveConv.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(20.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    if (liveConv.conversationType != "direct" && (isAdmin || !liveConv.onlyAdminsAddMembers)) {
                                        GroupQuickActionTile(
                                            icon = Icons.Outlined.PersonAdd,
                                            label = if (isAr) "إضافة" else "Add",
                                            onClick = { showAddMemberDialog = true }
                                        )
                                    }
                                    GroupQuickActionTile(
                                        icon = Icons.Outlined.Sell,
                                        label = if (isAr) "وسمي" else "My Tag",
                                        onClick = { showTagDialog = true }
                                    )
                                    if (liveConv.inviteCode.isNotBlank()) {
                                        GroupQuickActionTile(
                                            icon = Icons.Outlined.ContentCopy,
                                            label = if (isAr) "نسخ الرابط" else "Copy link",
                                            onClick = {
                                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cb.setPrimaryClip(ClipData.newPlainText("Group Invite Link", fullInviteUrl))
                                                Toast.makeText(context, if (isAr) "تم نسخ رابط الدعوة" else "Invite link copied", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        GroupQuickActionTile(
                                            icon = Icons.Outlined.Share,
                                            label = if (isAr) "مشاركة" else "Share",
                                            onClick = { shareInviteCode(fullInviteUrl) }
                                        )
                                    }
                                }
                            }
                        }

                        // Invite Code Row
                        if (liveConv.inviteCode.isNotBlank()) {
                            item { WhatsAppSectionGap() }
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Group Invite Link", fullInviteUrl))
                                            Toast.makeText(context, if (isAr) "تم نسخ رابط الدعوة" else "Invite link copied", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Outlined.Link,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isAr) "رابط الدعوة للمجموعة" else "Group Invite Link",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = fullInviteUrl,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { shareInviteCode(fullInviteUrl) }) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Share Invite", tint = MaterialTheme.colorScheme.primary)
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
                                            Icon(Icons.Outlined.Refresh, contentDescription = "Rotate invite", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }

                        // Pending Join Requests Section
                        if (isAdmin && pendingRequests.isNotEmpty()) {
                            item { WhatsAppSectionGap() }
                            item {
                                Text(
                                    text = if (isAr) "طلبات انضمام معلّقة (${pendingRequests.size})" else "Pending Requests (${pendingRequests.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                                )
                            }
                            items(pendingRequests, key = { it.id }) { req ->
                                Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        InitialsAvatar(name = req.requesterName, colorHex = "#00A884", size = 40.dp)
                                        Text(
                                            text = req.requesterName,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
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
                                    WhatsAppHairlineDivider(startIndent = 68.dp)
                                }
                            }
                        } else if (isAdmin && pendingCount > 0) {
                            item { WhatsAppSectionGap() }
                            item {
                                Text(
                                    text = if (isAr) "طلبات معلّقة: $pendingCount" else "Pending requests: $pendingCount",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(16.dp)
                                )
                            }
                        }

                        // Members Section
                        item { WhatsAppSectionGap() }
                        item {
                            Text(
                                text = if (isAr) "${members.size} عضو" else "${members.size} members",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }

                        items(members, key = { it.userId }) { m ->
                            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    InitialsAvatar(
                                        name = m.displayName,
                                        colorHex = m.avatarColorHex,
                                        size = 44.dp,
                                        onlineDot = m.onlineState == "online"
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = if (m.userId == currentUserId) {
                                                    if (isAr) "${m.displayName} (أنت)" else "${m.displayName} (You)"
                                                } else m.displayName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (m.isAdmin) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = if (isAr) "مشرف" else "Admin",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        val sub = buildString {
                                            if (m.memberTag.isNotBlank()) append("🏷 ${m.memberTag}")
                                            else if (m.username.isNotBlank()) append("@${m.username}")
                                        }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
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
                                            Icon(
                                                Icons.Rounded.PersonRemove,
                                                contentDescription = "Remove",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                WhatsAppHairlineDivider(startIndent = 72.dp)
                            }
                        }

                        if (liveConv.conversationType != "direct") {
                            item { WhatsAppSectionGap() }
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable {
                                            scope.launch {
                                                onRemoveMember(currentUserId).onSuccess { onBack() }
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ExitToApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = if (isAr) "مغادرة المجموعة" else "Exit group",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.error
                                    )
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

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isAr) "وصف المجموعة" else "Description",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                OutlinedTextField(
                                    value = desc,
                                    onValueChange = { desc = it },
                                    placeholder = { Text(if (isAr) "أضف وصفاً واضحاً للمجموعة..." else "Add a group description...") },
                                    enabled = isAdmin || liveConv.conversationType == "direct",
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    maxLines = 3
                                )
                            }
                        }
                        item { WhatsAppSectionGap() }
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isAr) "الرسائل المختفية" else "Disappearing Messages",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        0L to if (isAr) "إيقاف" else "Off",
                                        24L to "24h",
                                        168L to "7d",
                                        2160L to "90d"
                                    ).forEach { (h, label) ->
                                        FilterChip(
                                            selected = disHours == h,
                                            onClick = { disHours = h },
                                            shape = RoundedCornerShape(999.dp),
                                            border = null,
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.primary
                                            ),
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }
                        item { WhatsAppSectionGap() }
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                Text(
                                    text = if (isAr) "صلاحيات المجموعة" else "Group Permissions",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
                                )
                                SettingToggleRow(if (isAr) "المشرفون فقط يرسلون" else "Only admins send messages", onlyAdminsPost, isAdmin) { onlyAdminsPost = it }
                                WhatsAppHairlineDivider(startIndent = 16.dp)
                                SettingToggleRow(if (isAr) "المشرفون فقط يضيفون أعضاء" else "Only admins add members", onlyAdminsAdd, isAdmin) { onlyAdminsAdd = it }
                                WhatsAppHairlineDivider(startIndent = 16.dp)
                                SettingToggleRow(if (isAr) "موافقة الإدارة لطلبات الانضمام" else "Approve new members", requireApproval, isAdmin) { requireApproval = it }
                                WhatsAppHairlineDivider(startIndent = 16.dp)
                                SettingToggleRow(if (isAr) "قصر @all على المشرفين" else "Restrict @all to admins", allAdminsOnly, isAdmin) { allAdminsOnly = it }
                            }
                        }
                        if (isAdmin || liveConv.conversationType == "direct") {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onUpdateSettings(disHours, onlyAdminsPost, onlyAdminsAdd, requireApproval, allAdminsOnly, desc)
                                            Toast.makeText(context, if (isAr) "تم حفظ الصلاحيات" else "Settings saved", Toast.LENGTH_SHORT).show()
                                            scope.launch { refreshAll() }
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text(if (isAr) "حفظ الصلاحيات" else "Save Settings", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            Text(
                                text = if (isAr) "الصور والملفات (${galleryMedia.size})" else "Media & Docs (${galleryMedia.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
                            )
                        }
                        if (galleryMedia.isEmpty()) {
                            item {
                                Text(
                                    text = if (isAr) "لا توجد وسائط محفوظة بعد." else "No shared media yet.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 16.dp, vertical = 18.dp)
                                )
                            }
                        } else {
                            items(galleryMedia, key = { it.id }) { m ->
                                Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { if (m.mediaId.isNotBlank()) onOpenMedia(m) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (m.kind == "image") Color(0xFF8B5CF6).copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    if (m.kind == "image") Icons.Outlined.Image else Icons.Outlined.Description,
                                                    contentDescription = null,
                                                    tint = if (m.kind == "image") Color(0xFF8B5CF6) else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = m.mediaName.ifBlank { m.body },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "${m.kind} • ${SecurityUtils.formatBytes(m.mediaSize)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    WhatsAppHairlineDivider(startIndent = 72.dp)
                                }
                            }
                        }
                        item { WhatsAppSectionGap() }
                        item {
                            Text(
                                text = if (isAr) "الروابط (${galleryLinks.size})" else "Links (${galleryLinks.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
                            )
                        }
                        if (galleryLinks.isEmpty()) {
                            item {
                                Text(
                                    text = if (isAr) "لا توجد روابط مشتركة." else "No shared links yet.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 16.dp, vertical = 18.dp)
                                )
                            }
                        } else {
                            items(galleryLinks) { url ->
                                Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cb.setPrimaryClip(ClipData.newPlainText("Link", url))
                                                Toast.makeText(context, if (isAr) "تم نسخ الرابط" else "Link copied", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Outlined.Link,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = url,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    WhatsAppHairlineDivider(startIndent = 66.dp)
                                }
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        scope.launch {
                            onSetMyTag(tagDraft).onSuccess { refreshAll() }
                            showTagDialog = false
                        }
                    }
                ) { Text(if (isAr) "حفظ" else "Save") }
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
                if (candidates.isEmpty()) {
                    Text(if (isAr) "لا يوجد أعضاء متاحون للإضافة." else "No available users to add.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        candidates.take(12).forEach { u ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        scope.launch {
                                            onAddMember(u.userId)
                                                .onSuccess { refreshAll() }
                                                .onFailure { Toast.makeText(context, it.localizedMessage, Toast.LENGTH_SHORT).show() }
                                            showAddMemberDialog = false
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InitialsAvatar(name = u.displayName, colorHex = u.avatarColorHex, size = 38.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, fontWeight = FontWeight.Medium)
                                    if (u.username.isNotBlank()) {
                                        Text("@${u.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddMemberDialog = false }) { Text(if (isAr) "إغلاق" else "Close") } }
        )
    }
}

@Composable
private fun GroupQuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
