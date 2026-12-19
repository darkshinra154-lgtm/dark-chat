package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminLog
import com.example.data.Channel
import com.example.data.ModerationReport
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryPanel
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCenterScreen(
    usersState: UiState<List<UserProfile>>,
    reportsState: UiState<List<ModerationReport>>,
    channelsState: UiState<List<Channel>>,
    logsState: UiState<List<AdminLog>>,
    onBack: () -> Unit,
    onUpdateUserStatus: (uid: String, status: String, reason: String) -> Unit,
    onResolveReport: (reportId: String, status: String, note: String) -> Unit,
    onToggleChannelVerified: (channelId: String, verified: Boolean) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        strings.adminUsersTab,
        strings.adminReportsTab,
        strings.adminChannelsTab,
        strings.adminLogsTab
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.adminCenter, style = MaterialTheme.typography.titleLarge)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminUsersPane(usersState, onUpdateUserStatus)
                1 -> AdminReportsPane(reportsState, onResolveReport)
                2 -> AdminChannelsPane(channelsState, onToggleChannelVerified)
                3 -> AdminLogsPane(logsState)
            }
        }
    }
}

@Composable
private fun AdminUsersPane(
    state: UiState<List<UserProfile>>,
    onUpdateStatus: (String, String, String) -> Unit
) {
    val strings = LocalStrings.current
    when (state) {
        is UiState.Loading -> LoadingStatePanel()
        is UiState.Error -> ErrorRetryPanel(state.message, onRetry = {})
        is UiState.Success -> {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.data, key = { it.userId }) { u ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("@${u.username} • ${u.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when (u.accountStatus) {
                                        "active" -> MaterialTheme.colorScheme.primaryContainer
                                        "suspended" -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                        else -> MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Text(
                                        text = u.accountStatus.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (u.accountStatus != "active") {
                                    Button(onClick = { onUpdateStatus(u.userId, "active", "Admin restored account") }) {
                                        Text(strings.restoreBtn)
                                    }
                                }
                                if (u.accountStatus != "suspended") {
                                    OutlinedButton(onClick = { onUpdateStatus(u.userId, "suspended", "Suspended by admin") }) {
                                        Text(strings.suspendBtn)
                                    }
                                }
                                if (u.accountStatus != "banned") {
                                    OutlinedButton(
                                        onClick = { onUpdateStatus(u.userId, "banned", "Banned by admin") },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text(strings.banBtn)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReportsPane(
    state: UiState<List<ModerationReport>>,
    onResolve: (String, String, String) -> Unit
) {
    val strings = LocalStrings.current
    when (state) {
        is UiState.Loading -> LoadingStatePanel()
        is UiState.Error -> ErrorRetryPanel(state.message, onRetry = {})
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyStateCard(title = strings.adminReportsTab, subtitle = strings.noReports)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { report ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${report.targetType.uppercase()}: ${report.targetLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(report.reviewStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("Reason: ${report.reason} • By ${report.reporterName}", style = MaterialTheme.typography.bodySmall)
                                if (report.attachedSnippet.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                                        Text(report.attachedSnippet, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                                    }
                                }
                                if (report.details.isNotBlank()) {
                                    Text(report.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (report.reviewStatus == "open" || report.reviewStatus == "reviewing") {
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onResolve(report.id, "resolved", "Reviewed and resolved") }) {
                                            Text(strings.resolveBtn)
                                        }
                                        OutlinedButton(onClick = { onResolve(report.id, "dismissed", "No violation found") }) {
                                            Text(strings.dismissBtn)
                                        }
                                    }
                                }
                            }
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
    onToggleVerified: (String, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    when (state) {
        is UiState.Loading -> LoadingStatePanel()
        is UiState.Error -> ErrorRetryPanel(state.message, onRetry = {})
        is UiState.Success -> {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.data, key = { it.id }) { ch ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(ch.name, style = MaterialTheme.typography.titleMedium)
                                    if (ch.verifiedFlag) Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Text("${ch.followerCount} ${strings.followersLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(onClick = { onToggleVerified(ch.id, !ch.verifiedFlag) }) {
                                Text(if (ch.verifiedFlag) strings.unpin else strings.verifiedChannel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLogsPane(state: UiState<List<AdminLog>>) {
    val strings = LocalStrings.current
    when (state) {
        is UiState.Loading -> LoadingStatePanel()
        is UiState.Error -> ErrorRetryPanel(state.message, onRetry = {})
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyStateCard(title = strings.adminLogsTab, subtitle = strings.noAdminLogs)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.data, key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${log.targetType} • ${log.targetId}", style = MaterialTheme.typography.bodySmall)
                                if (log.note.isNotBlank()) Text(log.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
