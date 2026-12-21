package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminLog
import com.example.data.Channel
import com.example.data.ModerationReport
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults
import com.example.ui.theme.JetBrainsMonoFamily

private data class PendingAdminAction(
    val title: String,
    val defaultNote: String,
    val onConfirm: (String) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCenterScreen(
    usersState: UiState<List<UserProfile>>,
    reportsState: UiState<List<ModerationReport>>,
    channelsState: UiState<List<Channel>>,
    logsState: UiState<List<AdminLog>>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onUpdateUserStatus: (uid: String, status: String, reason: String) -> Unit,
    onResolveReport: (reportId: String, status: String, note: String) -> Unit,
    onToggleChannelVerified: (channelId: String, verified: Boolean) -> Unit,
    onDeleteChannel: (channelId: String) -> Unit = {},
    onDeleteUser: (uid: String) -> Unit = {}
) {
    BackHandler { onBack() }
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingAction by remember { mutableStateOf<PendingAdminAction?>(null) }

    val usersCount = (usersState as? UiState.Success)?.data?.size ?: 0
    val openReportsCount = (reportsState as? UiState.Success)?.data?.count { it.reviewStatus == "open" || it.reviewStatus == "reviewing" } ?: 0
    val verifiedChannelsCount = (channelsState as? UiState.Success)?.data?.count { it.verifiedFlag } ?: 0
    val logsCount = (logsState as? UiState.Success)?.data?.size ?: 0

    val tabs = listOf(
        "${strings.adminUsersTab} ($usersCount)",
        "${strings.adminReportsTab} ($openReportsCount)",
        strings.adminChannelsTab,
        strings.adminLogsTab
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                        }
                    },
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(strings.adminCenter, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Owner Only • darkshinra154@gmail.com",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
                WhatsAppHairlineDivider()
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Borderless tonal KPI strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminKpiTile(strings.adminUsersTab, usersCount.toString(), Modifier.weight(1f))
                AdminKpiTile(strings.adminReportsTab, openReportsCount.toString(), Modifier.weight(1f), highlight = openReportsCount > 0)
                AdminKpiTile(strings.verifiedChannel, verifiedChannelsCount.toString(), Modifier.weight(1f))
                AdminKpiTile(strings.adminLogsTab, logsCount.toString(), Modifier.weight(1f))
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = { WhatsAppHairlineDivider() }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Normal) }
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminUsersPane(
                    state = usersState,
                    onRetry = onRetry,
                    onRequestAction = { uid, status, defaultNote, label ->
                        pendingAction = PendingAdminAction(label, defaultNote) { note ->
                            onUpdateUserStatus(uid, status, note)
                        }
                    },
                    onDeleteUser = onDeleteUser
                )
                1 -> AdminReportsPane(reportsState, onRetry) { repId, status, defaultNote, label ->
                    pendingAction = PendingAdminAction(label, defaultNote) { note ->
                        onResolveReport(repId, status, note)
                    }
                }
                2 -> AdminChannelsPane(channelsState, onRetry, onToggleChannelVerified, onDeleteChannel)
                3 -> AdminLogsPane(logsState, onRetry)
            }
        }
    }

    pendingAction?.let { action ->
        var note by remember { mutableStateOf(action.defaultNote) }
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(action.title, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.adminNoteLabel) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        action.onConfirm(note.trim().ifBlank { action.defaultNote })
                        pendingAction = null
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun AdminKpiTile(label: String, value: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminSearchPill(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    val extras = DarkChatThemeDefaults.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = extras.searchPill,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AdminUsersPane(
    state: UiState<List<UserProfile>>,
    onRetry: () -> Unit,
    onRequestAction: (uid: String, status: String, defaultNote: String, label: String) -> Unit,
    onDeleteUser: (uid: String) -> Unit
) {
    val strings = LocalStrings.current
    var query by remember { mutableStateOf("") }
    var confirmDeleteUser by remember { mutableStateOf<UserProfile?>(null) }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        AdminSearchPill(query, strings.searchPlaceholder) { query = it }
        when (state) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> ErrorRetryPanel(state.message, onRetry = onRetry)
            is UiState.Success -> {
                val filtered = state.data.filter {
                    val q = query.trim().lowercase()
                    q.isEmpty() || it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q) || it.email.lowercase().contains(q)
                }
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(filtered, key = { it.userId }) { u ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialsAvatar(name = u.displayName, colorHex = u.avatarColorHex, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("@${u.username} • ${u.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when (u.accountStatus) {
                                        "active" -> MaterialTheme.colorScheme.primaryContainer
                                        "suspended" -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                        else -> MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Text(
                                        text = u.accountStatus.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (u.accountStatus != "active") {
                                    Button(
                                        shape = RoundedCornerShape(999.dp),
                                        onClick = { onRequestAction(u.userId, "active", "Admin restored account", strings.restoreBtn) }
                                    ) { Text(strings.restoreBtn) }
                                }
                                if (u.accountStatus != "suspended") {
                                    OutlinedButton(
                                        shape = RoundedCornerShape(999.dp),
                                        onClick = { onRequestAction(u.userId, "suspended", "Suspended by admin", strings.suspendBtn) }
                                    ) { Text(strings.suspendBtn) }
                                }
                                if (u.accountStatus != "banned") {
                                    OutlinedButton(
                                        shape = RoundedCornerShape(999.dp),
                                        onClick = { onRequestAction(u.userId, "banned", "Banned by admin", strings.banBtn) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) { Text(strings.banBtn) }
                                }
                                if (!u.email.equals("darkshinra154@gmail.com", ignoreCase = true)) {
                                    IconButton(
                                        onClick = { confirmDeleteUser = u },
                                        modifier = Modifier.testTag("admin_delete_user_${u.userId}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete account",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                        WhatsAppHairlineDivider(startIndent = 72.dp)
                    }
                }
            }
        }
    }
    confirmDeleteUser?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteUser = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (strings.filterAll == "الكل") "حذف الحساب نهائياً؟" else "Delete account permanently?", fontWeight = FontWeight.Bold) },
            text = { Text("${target.displayName} (${target.email})") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(target.userId)
                        confirmDeleteUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(999.dp)
                ) { Text(if (strings.filterAll == "الكل") "حذف" else "Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteUser = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun AdminReportsPane(
    state: UiState<List<ModerationReport>>,
    onRetry: () -> Unit,
    onRequestAction: (reportId: String, status: String, defaultNote: String, label: String) -> Unit
) {
    val strings = LocalStrings.current
    var query by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        AdminSearchPill(query, strings.searchPlaceholder) { query = it }
        when (state) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> ErrorRetryPanel(state.message, onRetry = onRetry)
            is UiState.Success -> {
                val filtered = state.data.filter {
                    val q = query.trim().lowercase()
                    q.isEmpty() || it.targetLabel.lowercase().contains(q) || it.reason.lowercase().contains(q) || it.reporterName.lowercase().contains(q)
                }
                if (filtered.isEmpty()) {
                    EmptyStateCard(title = strings.adminReportsTab, subtitle = strings.noReports)
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(filtered, key = { it.id }) { report ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${report.targetType.uppercase()}: ${report.targetLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text(
                                            text = report.reviewStatus.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text("Reason: ${report.reason} • By ${report.reporterName}", style = MaterialTheme.typography.bodySmall)
                                if (report.attachedSnippet.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                                        Text(report.attachedSnippet, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                    }
                                }
                                if (report.details.isNotBlank()) {
                                    Text(report.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (report.reviewStatus == "open" || report.reviewStatus == "reviewing") {
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            shape = RoundedCornerShape(999.dp),
                                            onClick = { onRequestAction(report.id, "resolved", "Reviewed and resolved", strings.resolveBtn) }
                                        ) { Text(strings.resolveBtn) }
                                        OutlinedButton(
                                            shape = RoundedCornerShape(999.dp),
                                            onClick = { onRequestAction(report.id, "dismissed", "No violation found", strings.dismissBtn) }
                                        ) { Text(strings.dismissBtn) }
                                    }
                                }
                            }
                            WhatsAppHairlineDivider(startIndent = 16.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminChannelsPane(
    state: UiState<List<Channel>>,
    onRetry: () -> Unit,
    onToggleVerified: (String, Boolean) -> Unit,
    onDeleteChannel: (String) -> Unit
) {
    val strings = LocalStrings.current
    var confirmDeleteChannel by remember { mutableStateOf<Channel?>(null) }
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        when (state) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> ErrorRetryPanel(state.message, onRetry = onRetry)
            is UiState.Success -> {
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(state.data, key = { it.id }) { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialsAvatar(name = ch.name, colorHex = "#00A884", size = 44.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(ch.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (ch.verifiedFlag) Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                                Text("${ch.followerCount} ${strings.followersLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (ch.verifiedFlag) {
                                OutlinedButton(
                                    shape = RoundedCornerShape(999.dp),
                                    onClick = { onToggleVerified(ch.id, false) }
                                ) { Text(strings.unverifyChannel) }
                            } else {
                                Button(
                                    shape = RoundedCornerShape(999.dp),
                                    onClick = { onToggleVerified(ch.id, true) }
                                ) { Text(strings.verifiedChannel) }
                            }
                            IconButton(
                                onClick = { confirmDeleteChannel = ch },
                                modifier = Modifier.testTag("admin_delete_channel_${ch.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete channel",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        WhatsAppHairlineDivider(startIndent = 72.dp)
                    }
                }
            }
        }
    }
    confirmDeleteChannel?.let { ch ->
        AlertDialog(
            onDismissRequest = { confirmDeleteChannel = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (strings.filterAll == "الكل") "حذف القناة نهائياً؟" else "Delete channel permanently?", fontWeight = FontWeight.Bold) },
            text = { Text(ch.name) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChannel(ch.id)
                        confirmDeleteChannel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(999.dp)
                ) { Text(if (strings.filterAll == "الكل") "حذف" else "Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteChannel = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun AdminLogsPane(state: UiState<List<AdminLog>>, onRetry: () -> Unit) {
    val strings = LocalStrings.current
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        when (state) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> ErrorRetryPanel(state.message, onRetry = onRetry)
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyStateCard(title = strings.adminLogsTab, subtitle = strings.noAdminLogs)
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(state.data, key = { it.id }) { log ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                    Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${log.targetType} • ${log.targetId}", style = MaterialTheme.typography.bodySmall)
                                if (log.note.isNotBlank()) Text(log.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            WhatsAppHairlineDivider(startIndent = 16.dp)
                        }
                    }
                }
            }
        }
    }
}
