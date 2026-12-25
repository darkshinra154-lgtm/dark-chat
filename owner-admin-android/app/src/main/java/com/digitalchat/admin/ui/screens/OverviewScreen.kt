package com.digitalchat.admin.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.digitalchat.admin.data.AdminLogItem
import com.digitalchat.admin.data.AdminOverview
import com.digitalchat.admin.ui.components.formatTimestamp
import com.digitalchat.admin.ui.theme.DangerRed
import com.digitalchat.admin.ui.theme.EmeraldPrimary
import com.digitalchat.admin.ui.theme.GoldAccent
import com.digitalchat.admin.ui.theme.InfoBlue
import com.digitalchat.admin.ui.theme.WarningAmber

@Composable
fun OverviewScreen(
    ownerEmail: String,
    overview: AdminOverview,
    recentLogs: List<AdminLogItem>,
    onOpenBroadcast: () -> Unit,
    onNavigateTab: (Int) -> Unit,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Executive welcome banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column {
                        Text(
                            text = "لوحة تحكم المالك",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = ownerEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "مدة تشغيل الخادم: ${formatUptime(overview.uptimeSec)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onOpenBroadcast,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إعلان عام")
                        }
                        OutlinedButton(
                            onClick = {
                                val reportText = buildString {
                                    appendLine("تقرير إدارة ديجيتال شات")
                                    appendLine("المالك: $ownerEmail")
                                    appendLine("المستخدمون: ${overview.totalUsers} (نشط: ${overview.activeUsers} • مجمّد: ${overview.suspendedUsers} • محظور: ${overview.bannedUsers})")
                                    appendLine("المحادثات الخاصة: ${overview.directChats} | المجموعات: ${overview.groups}")
                                    appendLine("القنوات: ${overview.channels} | المجتمعات: ${overview.communities}")
                                    appendLine("إجمالي الرسائل: ${overview.messages}")
                                    appendLine("البلاغات المفتوحة: ${overview.openReports}")
                                    appendLine("مدة تشغيل الخادم: ${formatUptime(overview.uptimeSec)}")
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "تقرير ديجيتال شات")
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "مشاركة التقرير"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير التقرير")
                        }
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "إجمالي المستخدمين",
                        value = overview.totalUsers.toString(),
                        subtitle = "${overview.activeUsers} نشط",
                        icon = Icons.Rounded.People,
                        accent = EmeraldPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(2) },
                    )
                    KpiCard(
                        title = "محظور / مجمّد",
                        value = "${overview.bannedUsers + overview.suspendedUsers}",
                        subtitle = "${overview.bannedUsers} محظور",
                        icon = Icons.Rounded.Block,
                        accent = DangerRed,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(2) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "الدردشات المباشرة",
                        value = "${overview.directChats + overview.groups}",
                        subtitle = "${overview.messages} رسالة",
                        icon = Icons.Rounded.Forum,
                        accent = InfoBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(1) },
                    )
                    KpiCard(
                        title = "المجموعات والقنوات",
                        value = "${overview.groups + overview.channels}",
                        subtitle = "${overview.channels} قناة",
                        icon = Icons.Rounded.Group,
                        accent = GoldAccent,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(3) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "البلاغات المفتوحة",
                        value = overview.openReports.toString(),
                        subtitle = if (overview.openReports > 0) "تحتاج مراجعة" else "لا توجد بلاغات",
                        icon = Icons.Rounded.ReportProblem,
                        accent = if (overview.openReports > 0) WarningAmber else EmeraldPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(4) },
                    )
                    KpiCard(
                        title = "المجتمعات",
                        value = overview.communities.toString(),
                        subtitle = "${overview.directChats} خاص",
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        accent = EmeraldPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(3) },
                    )
                }
            }
        }

        // Service status chips
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "حالة خدمات الخادم",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ServicePill("الذكاء", overview.aiReady, Icons.Rounded.SmartToy, Modifier.weight(1f))
                        ServicePill("البريد", overview.emailReady, Icons.Rounded.MarkEmailRead, Modifier.weight(1f))
                        ServicePill("المكالمات", overview.callsReady, Icons.Rounded.PhoneInTalk, Modifier.weight(1f))
                    }
                }
            }
        }

        // Recent Audit Logs preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "آخر عمليات الإدارة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "عرض السجل الكامل",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateTab(4) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }

        if (recentLogs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Text(
                        text = "لا توجد عمليات مسجلة بعد.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(recentLogs.take(6).size) { idx ->
                val log = recentLogs[idx]
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.action,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = formatTimestamp(log.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ServicePill(label: String, ready: Boolean, icon: ImageVector, modifier: Modifier = Modifier) {
    val tint = if (ready) EmeraldPrimary else WarningAmber
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.13f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$label ${if (ready) "• يعمل" else "• متوقف"}",
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatUptime(sec: Long): String {
    val hours = sec / 3600
    val minutes = (sec % 3600) / 60
    return if (hours > 0) "${hours}س ${minutes}د" else "${minutes} دقيقة"
}
