package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.data.CallLog
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults

private enum class CallFilter { ALL, VOICE, VIDEO }

@Composable
fun CallsTab(
    callLogsState: UiState<List<CallLog>>,
    directory: List<PublicProfile>,
    onLogCall: (peerName: String, callType: String) -> Unit,
    onDeleteCall: (callId: String) -> Unit,
    onRetry: () -> Unit
) {
    val strings = LocalStrings.current
    val extras = DarkChatThemeDefaults.colors
    var showLogDialog by remember { mutableStateOf(false) }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = extras.warning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, extras.warning.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = extras.warning)
                        Text(
                            text = strings.webrtcBannerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = strings.webrtcBannerBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = { showLogDialog = true },
                        modifier = Modifier.testTag("log_call_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.logCallHint)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter == CallFilter.ALL,
                    onClick = { filter = CallFilter.ALL },
                    label = { Text("${strings.callFilterAll} (${allLogs.size})") }
                )
                FilterChip(
                    selected = filter == CallFilter.VOICE,
                    onClick = { filter = CallFilter.VOICE },
                    label = { Text(strings.callFilterVoice) }
                )
                FilterChip(
                    selected = filter == CallFilter.VIDEO,
                    onClick = { filter = CallFilter.VIDEO },
                    label = { Text(strings.callFilterVideo) }
                )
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
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialsAvatar(name = log.peerName, colorHex = if (log.callType == "video") "#8B5CF6" else "#0EA5E9", size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.peerName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${log.statusLabel} • ${formatTimestamp(log.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (log.callType == "video") Icons.Outlined.Videocam else Icons.Outlined.Call,
                                    contentDescription = log.callType,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = { onDeleteCall(log.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var peerName by remember { mutableStateOf("") }
        var callType by remember { mutableStateOf("voice") }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text(strings.logCallHint) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = peerName,
                        onValueChange = { peerName = it },
                        label = { Text(strings.displayNameLabel) },
                        singleLine = true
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
                Button(onClick = {
                    if (peerName.isNotBlank()) {
                        onLogCall(peerName.trim(), callType)
                        showLogDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
