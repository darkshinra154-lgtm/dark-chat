package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import com.example.data.CallLog
import com.example.data.PublicProfile
import com.example.data.ScheduledCallItem
import com.example.data.UiState
import com.example.ui.components.CallRemindersDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.WhatsAppSectionGap
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.DarkChatThemeDefaults

private enum class CallFilter { ALL, MISSED, VOICE, VIDEO, FAVORITES }

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

@Composable
fun CallsTab(
    callLogsState: UiState<List<CallLog>>,
    directory: List<PublicProfile>,
    language: AppLanguage,
    onStartLiveCall: (peerName: String, callType: String, roomName: String, peerUid: String) -> Unit,
    onDeleteCall: (callId: String) -> Unit,
    onRetry: () -> Unit,
    showNewCallDialog: Boolean,
    onDismissNewCallDialog: () -> Unit,
    onOpenNewCallDialog: () -> Unit,
    serverApi: com.example.core.ServerApiClient? = null,
    favoriteUids: Set<String> = emptySet(),
    onToggleFavoriteUid: (String) -> Unit = {},
    scheduledCalls: List<ScheduledCallItem> = emptyList(),
    onSaveScheduledCalls: (List<ScheduledCallItem>) -> Unit = {}
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val extras = DarkChatThemeDefaults.colors
    val isAr = language == AppLanguage.AR
    var filter by remember { mutableStateOf(CallFilter.ALL) }
    var selectedLogForActions by remember { mutableStateOf<CallLog?>(null) }
    var showCallLinksDialog by remember { mutableStateOf(false) }
    var showCallRemindersDialog by remember { mutableStateOf(false) }

    val allLogs = (callLogsState as? UiState.Success)?.data ?: emptyList()
    val filtered by remember(allLogs, filter, favoriteUids) {
        derivedStateOf {
            when (filter) {
                CallFilter.ALL -> allLogs
                CallFilter.MISSED -> allLogs.filter {
                    it.statusLabel.contains("miss", ignoreCase = true) ||
                        it.statusLabel.contains("reject", ignoreCase = true) ||
                        it.statusLabel.contains("فائت", ignoreCase = true)
                }
                CallFilter.VOICE -> allLogs.filter { it.callType != "video" }
                CallFilter.VIDEO -> allLogs.filter { it.callType == "video" }
                CallFilter.FAVORITES -> allLogs.filter { it.peerUid in favoriteUids }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Authentic WhatsApp flat "Create call link" action row
        item(key = "calls_summary_strip") {
            val missedCount = allLogs.count {
                it.statusLabel.contains("miss", ignoreCase = true) ||
                    it.statusLabel.contains("reject", ignoreCase = true) ||
                    it.statusLabel.contains("فائت", ignoreCase = true)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(allLogs.size.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Text(if (isAr) "المكالمات" else "Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = if (missedCount > 0) 0.55f else 0.25f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(missedCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.error)
                        Text(if (isAr) "فائتة" else "Missed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f).clickable { showCallRemindersDialog = true }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(scheduledCalls.size.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                        Text(if (isAr) "مجدولة" else "Scheduled", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item(key = "create_call_link") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (serverApi != null) {
                            showCallLinksDialog = true
                        } else {
                            val room = "digitalchat-link-${(System.currentTimeMillis() % 1000000).toString(36)}"
                            onStartLiveCall(if (isAr) "رابط مكالمة جماعية" else "Group Call Link", "video", room, "")
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("create_call_link_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "إنشاء رابط مكالمة" else "Create call link",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isAr) "شارك رابطاً لمكالمة صوتية أو مرئية" else "Share a link for your audio or video call",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        if (serverApi != null) {
                            showCallLinksDialog = true
                        } else {
                            val room = "digitalchat-link-${(System.currentTimeMillis() % 1000000).toString(36)}"
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    if (isAr) "انضم لمكالمتي على ديجيتال شات — غرفة: $room" else "Join my Digital Chat call — room: $room"
                                )
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, if (isAr) "مشاركة رابط المكالمة" else "Share call link")) }
                        }
                    },
                    modifier = Modifier.testTag("share_call_link_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = if (isAr) "مشاركة الرابط" else "Share link", tint = MaterialTheme.colorScheme.primary)
                }
            }
            WhatsAppHairlineDivider(startIndent = 78.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCallRemindersDialog = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("schedule_call_reminder_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "جدولة وتذكيرات المكالمات" else "Schedule call reminder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (scheduledCalls.isEmpty()) (if (isAr) "تنظيم مكالماتك القادمة بسهولة" else "Keep upcoming calls organized")
                        else (if (isAr) "${scheduledCalls.size} مكالمة مجدولة" else "${scheduledCalls.size} upcoming reminders"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (scheduledCalls.isNotEmpty()) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = "${scheduledCalls.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            if (showCallRemindersDialog) {
                CallRemindersDialog(
                    items = scheduledCalls,
                    directory = directory,
                    isAr = isAr,
                    onSaveItems = onSaveScheduledCalls,
                    onStartCallNow = { item ->
                        onStartLiveCall(item.peerName.ifBlank { item.title }, item.callType, "", item.peerUid)
                    },
                    onDismiss = { showCallRemindersDialog = false }
                )
            }
        }

        // Official WhatsApp Favorites / Quick Contacts circular avatar strip
        if (directory.isNotEmpty()) {
            item(key = "favorites_strip") {
                WhatsAppSectionGap()
                Text(
                    text = if (isAr) "المفضلة والاتصال السريع" else "Favorites & Quick Call",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val sortedStrip = remember(directory, favoriteUids) {
                        directory.sortedWith(
                            compareByDescending<PublicProfile> { it.userId in favoriteUids }
                                .thenByDescending { it.onlineState.equals("online", ignoreCase = true) }
                        ).take(12)
                    }
                    sortedStrip.forEach { person ->
                        val isFav = person.userId in favoriteUids
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(64.dp)
                                .combinedClickable(
                                    onClick = { onStartLiveCall(person.displayName, "voice", "", person.userId) },
                                    onLongClick = { onToggleFavoriteUid(person.userId) }
                                )
                        ) {
                            InitialsAvatar(
                                name = person.displayName,
                                colorHex = person.avatarColorHex,
                                size = 54.dp,
                                onlineDot = person.onlineState.equals("online", ignoreCase = true),
                                ringColor = if (isFav) Color(0xFFF5C451) else null
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (isFav) "★ ${person.displayName}" else person.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isFav) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item(key = "recent_header") {
            WhatsAppSectionGap()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "الأخيرة" else "Recent",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    CallFilter.ALL to strings.callFilterAll,
                    CallFilter.MISSED to (if (isAr) "الفائتة" else "Missed"),
                    CallFilter.VOICE to strings.callFilterVoice,
                    CallFilter.VIDEO to strings.callFilterVideo,
                    CallFilter.FAVORITES to (if (isAr) "المفضلة" else "Favorites")
                ).forEach { (f, label) ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = extras.searchPill,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = null
                    )
                }
            }
        }

        when (callLogsState) {
            is UiState.Loading -> item { LoadingStatePanel() }
            is UiState.Error -> item { ErrorRetryPanel(message = callLogsState.message, onRetry = onRetry) }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = strings.callsTitle,
                            subtitle = strings.noCalls,
                            icon = Icons.Outlined.Call
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { log ->
                        val isMissed = log.statusLabel.contains("miss", ignoreCase = true) ||
                            log.statusLabel.contains("reject", ignoreCase = true) ||
                            log.statusLabel.contains("فائت", ignoreCase = true)
                        val isIncoming = log.direction.equals("incoming", ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onStartLiveCall(log.peerName, log.callType, "", log.peerUid) },
                                    onLongClick = { selectedLogForActions = log }
                                )
                                .padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialsAvatar(
                                name = log.peerName,
                                colorHex = if (log.callType == "video") "#008069" else "#1DAA61",
                                size = 50.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.peerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isMissed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isIncoming) Icons.AutoMirrored.Rounded.CallReceived else Icons.AutoMirrored.Rounded.CallMade,
                                        contentDescription = null,
                                        tint = if (isMissed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${formatTimestamp(log.createdAt)} • ${log.statusLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onStartLiveCall(log.peerName, log.callType, "", log.peerUid) }
                            ) {
                                Icon(
                                    imageVector = if (log.callType == "video") Icons.Outlined.Videocam else Icons.Outlined.Call,
                                    contentDescription = log.callType,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        WhatsAppHairlineDivider(startIndent = 80.dp)
                    }
                }
            }
        }
    }

    selectedLogForActions?.let { log ->
        ModalBottomSheet(onDismissRequest = { selectedLogForActions = null }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = log.peerName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                WhatsAppHairlineDivider()
                ListItem(
                    headlineContent = { Text(if (isAr) "مكالمة صوتية" else "Voice Call") },
                    leadingContent = { Icon(Icons.Outlined.Call, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable {
                        onStartLiveCall(log.peerName, "voice", "", log.peerUid)
                        selectedLogForActions = null
                    }
                )
                ListItem(
                    headlineContent = { Text(if (isAr) "مكالمة فيديو" else "Video Call") },
                    leadingContent = { Icon(Icons.Outlined.Videocam, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable {
                        onStartLiveCall(log.peerName, "video", "", log.peerUid)
                        selectedLogForActions = null
                    }
                )
                if (log.peerUid.isNotBlank()) {
                    val isFav = log.peerUid in favoriteUids
                    ListItem(
                        headlineContent = {
                            Text(
                                if (isAr) {
                                    if (isFav) "إزالة من مفضلة المكالمات" else "إضافة لمفضلة المكالمات"
                                } else {
                                    if (isFav) "Remove from call favorites" else "Add to call favorites"
                                }
                            )
                        },
                        leadingContent = {
                            Icon(Icons.Rounded.Call, null, tint = Color(0xFFF5C451))
                        },
                        modifier = Modifier.clickable {
                            onToggleFavoriteUid(log.peerUid)
                            selectedLogForActions = null
                        }
                    )
                }
                ListItem(
                    headlineContent = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                    leadingContent = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                    modifier = Modifier.clickable {
                        onDeleteCall(log.id)
                        selectedLogForActions = null
                    }
                )
            }
        }
    }

    if (showNewCallDialog) {
        var peerName by remember { mutableStateOf("") }
        var roomDraft by remember { mutableStateOf("") }
        var callType by remember { mutableStateOf("voice") }
        AlertDialog(
            onDismissRequest = onDismissNewCallDialog,
            title = { Text(strings.logCallHint) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = peerName,
                        onValueChange = { peerName = it },
                        label = { Text(strings.displayNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roomDraft,
                        onValueChange = { roomDraft = it },
                        label = { Text(if (isAr) "اسم غرفة المكالمة (اختياري)" else "Call room name (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (directory.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            directory.take(10).forEach { user ->
                                FilterChip(
                                    selected = peerName == user.displayName,
                                    onClick = { peerName = user.displayName },
                                    label = { Text(user.displayName) }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = callType == "voice",
                            onClick = { callType = "voice" },
                            leadingIcon = { Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.callFilterVoice) }
                        )
                        FilterChip(
                            selected = callType == "video",
                            onClick = { callType = "video" },
                            leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.callFilterVideo) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        val target = peerName.trim().ifBlank { if (isAr) "مكالمة جديدة" else "New Call" }
                        onStartLiveCall(target, callType, roomDraft.trim(), "")
                        onDismissNewCallDialog()
                    }
                ) { Text(if (isAr) "اتصال الآن" else "Call Now") }
            },
            dismissButton = {
                TextButton(onClick = onDismissNewCallDialog) { Text(strings.cancel) }
            }
        )
    }

    if (showCallLinksDialog && serverApi != null) {
        com.example.ui.components.CallLinksDialog(
            api = serverApi,
            isAr = isAr,
            onJoinRoom = { title, type, room ->
                onStartLiveCall(title, type, room, "")
            },
            onDismiss = { showCallLinksDialog = false }
        )
    }
}
