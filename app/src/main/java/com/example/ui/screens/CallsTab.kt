package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.WhatsAppSectionGap
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DarkChatThemeDefaults

private enum class CallFilter { ALL, VOICE, VIDEO }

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
    onOpenNewCallDialog: () -> Unit
) {
    val strings = LocalStrings.current
    val extras = DarkChatThemeDefaults.colors
    val isAr = language == AppLanguage.AR
    var filter by remember { mutableStateOf(CallFilter.ALL) }

    val allLogs = (callLogsState as? UiState.Success)?.data ?: emptyList()
    val filtered by remember(allLogs, filter) {
        derivedStateOf {
            when (filter) {
                CallFilter.ALL -> allLogs
                CallFilter.VOICE -> allLogs.filter { it.callType != "video" }
                CallFilter.VIDEO -> allLogs.filter { it.callType == "video" }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Authentic WhatsApp "Create call link" row
        item(key = "create_call_link") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val room = "darkchat-link-${(System.currentTimeMillis() % 1000000).toString(36)}"
                        onStartLiveCall(if (isAr) "رابط مكالمة جماعية" else "Group Call Link", "video", room, "")
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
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
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "إنشاء رابط مكالمة LiveKit" else "Create LiveKit call link",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isAr) "شارك غرفة صوتية أو مرئية موقّعة عبر الخادم" else "Share a server-signed audio or video room",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                    directory.take(10).forEach { person ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(64.dp)
                                .clickable {
                                    onStartLiveCall(person.displayName, "voice", "", person.userId)
                                }
                        ) {
                            InitialsAvatar(
                                name = person.displayName,
                                colorHex = person.avatarColorHex,
                                size = 54.dp,
                                onlineDot = true
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = person.displayName,
                                style = MaterialTheme.typography.labelSmall,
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        CallFilter.ALL to strings.callFilterAll,
                        CallFilter.VOICE to strings.callFilterVoice,
                        CallFilter.VIDEO to strings.callFilterVideo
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStartLiveCall(log.peerName, log.callType, "", log.peerUid) }
                                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialsAvatar(
                                name = log.peerName,
                                colorHex = if (log.callType == "video") "#008069" else "#1DAA61",
                                size = 50.dp
                            )
                            Spacer(Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.peerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.CallMade,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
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
                            IconButton(onClick = { onDeleteCall(log.id) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        WhatsAppHairlineDivider(startIndent = 79.dp)
                    }
                }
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
                        label = { Text(if (isAr) "اسم غرفة LiveKit (اختياري)" else "LiveKit room name (optional)") },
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
}
