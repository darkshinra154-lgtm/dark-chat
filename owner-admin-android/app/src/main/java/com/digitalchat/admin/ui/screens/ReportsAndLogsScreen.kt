package com.digitalchat.admin.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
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
    onRestoreUser: (userId: String) -> Unit = {},
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var reportFilter by remember { mutableStateOf("open") }
    var decisionTarget by remember { mutableStateOf<AdminReport?>(null) }

    val filteredReports = remember(reports, reportFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        reports.filter { r ->
            val matchStatus = reportFilter == "all" || r.reviewStatus == reportFilter ||
                (reportFilter == "open" && r.reviewStatus == "reviewing")
            val matchQ = q.isEmpty() || r.targetLabel.lowercase().contains(q) ||
                r.reason.lowercase().contains(q) || r.details.lowercase().contains(q)
            matchStatus && matchQ
        }
    }
    val filteredLogs = remember(logs, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) logs else logs.filter {
            it.action.lowercase().contains(q) || it.note.lowercase().contains(q) || it.actorEmail.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("البلاغات (${filteredReports.size})") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("سجل التدقيق (${filteredLogs.size})") },
            )
        }
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (selectedTab == 0) "ابحث في البلاغات..." else "ابحث في سجل التدقيق...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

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

                    val targetTypeLabel = when (rpt.targetType) {
                        "appeal" -> "طلب مراجعة حساب"
                        "user" -> "مستخدم"
                        "group" -> "مجموعة"
                        "channel" -> "قناة"
                        "message" -> "رسالة"
                        else -> rpt.targetType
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
                                    text = "$targetTypeLabel: ${rpt.targetLabel.ifBlank { rpt.targetId }}",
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
                                if (rpt.targetType == "appeal" && rpt.targetId.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            onRestoreUser(rpt.targetId)
                                            onResolveReport(rpt.id, "resolved", "تمت مراجعة الطلب وإعادة تفعيل الحساب.")
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldPrimary),
                                    ) {
                                        Text("تفعيل الحساب")
                                    }
                                    Spacer(Modifier.width(8.dp))
                                } else if (rpt.targetType == "user" && rpt.targetId.isNotBlank()) {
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
                items(filteredLogs, key = { it.id }) { log ->
                    val logSummary = "${log.action} | ${log.actorEmail} | ${log.targetType}/${log.targetId} | ${log.note}"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("log", logSummary))
                                Toast.makeText(context, "تم نسخ تفاصيل السجل", Toast.LENGTH_SHORT).show()
                            },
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
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(log.action, fontWeight = FontWeight.Bold, color = EmeraldPrimary, modifier = Modifier.weight(1f))
                                Text(
                                    formatTimestamp(log.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("log", logSummary))
                                        Toast.makeText(context, "تم نسخ تفاصيل السجل", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ السجل", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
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
