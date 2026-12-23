package com.digitalchat.admin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.digitalchat.admin.data.AdminLogItem
import com.digitalchat.admin.data.AdminReport
import com.digitalchat.admin.ui.components.ReportDecisionDialog
import com.digitalchat.admin.ui.components.formatTimestamp
import com.digitalchat.admin.ui.theme.DangerRed
import com.digitalchat.admin.ui.theme.EmeraldPrimary
import com.digitalchat.admin.ui.theme.WarningAmber

@Composable
fun ReportsAndLogsScreen(
    reports: List<AdminReport>,
    logs: List<AdminLogItem>,
    onResolveReport: (reportId: String, status: String, note: String) -> Unit,
    onBanUser: (userId: String, reason: String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var reportFilter by remember { mutableStateOf("open") }
    var decisionTarget by remember { mutableStateOf<AdminReport?>(null) }

    val filteredReports = remember(reports, reportFilter) {
        if (reportFilter == "all") reports
        else reports.filter { it.reviewStatus == reportFilter || (reportFilter == "open" && it.reviewStatus == "reviewing") }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("البلاغات (${reports.size})") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("سجل التدقيق (${logs.size})") },
            )
        }

        if (selectedTab == 0) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = reportFilter == "open",
                        onClick = { reportFilter = "open" },
                        label = { Text("المفتوحة") },
                    )
                }
                item {
                    FilterChip(
                        selected = reportFilter == "resolved",
                        onClick = { reportFilter = "resolved" },
                        label = { Text("تم الحل") },
                    )
                }
                item {
                    FilterChip(
                        selected = reportFilter == "dismissed",
                        onClick = { reportFilter = "dismissed" },
                        label = { Text("المرفوضة") },
                    )
                }
                item {
                    FilterChip(
                        selected = reportFilter == "all",
                        onClick = { reportFilter = "all" },
                        label = { Text("الكل") },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredReports, key = { it.id }) { rpt ->
                    val statusTint = when (rpt.reviewStatus) {
                        "resolved" -> EmeraldPrimary
                        "dismissed" -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> WarningAmber
                    }
                    val statusText = when (rpt.reviewStatus) {
                        "resolved" -> "تم الحل"
                        "dismissed" -> "مرفوض"
                        "reviewing" -> "قيد المراجعة"
                        else -> "مفتوح"
                    }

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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${rpt.targetType}: ${rpt.targetLabel.ifBlank { rpt.targetId }}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    color = statusTint.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = statusText,
                                        color = statusTint,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = "السبب: ${rpt.reason} • من: ${rpt.reporterName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (rpt.details.isNotBlank()) {
                                Text(rpt.details, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (rpt.attachedSnippet.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        "«${rpt.attachedSnippet}»",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                            if (rpt.decisionNote.isNotBlank()) {
                                Text(
                                    "قرار الإدارة: ${rpt.decisionNote}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPrimary,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                if (rpt.targetType == "user" && rpt.targetId.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onBanUser(rpt.targetId, "بناءً على بلاغ: ${rpt.reason}") },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                    ) {
                                        Icon(Icons.Rounded.Block, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("حظر المستخدم")
                                    }
                                    Spacer(Modifier.width(8.dp))
                                }
                                Button(onClick = { decisionTarget = rpt }) {
                                    Icon(Icons.Rounded.Gavel, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("اتخاذ قرار")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(logs, key = { it.id }) { log ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(log.action, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                Text(
                                    formatTimestamp(log.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (log.note.isNotBlank()) {
                                Text(log.note, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "${log.actorEmail} • ${log.targetType}/${log.targetId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    decisionTarget?.let { rpt ->
        ReportDecisionDialog(
            reportTitle = "${rpt.targetType}: ${rpt.targetLabel.ifBlank { rpt.targetId }} — ${rpt.reason}",
            onSave = { status, note -> onResolveReport(rpt.id, status, note) },
            onDismiss = { decisionTarget = null },
        )
    }
}
