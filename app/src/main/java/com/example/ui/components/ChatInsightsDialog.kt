package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Conversation

/**
 * 100% real local workspace analytics computed strictly from actual
 * conversations, tasks, notes, and scheduled items — zero mocked metrics.
 */
@Composable
fun ChatInsightsDialog(
    conversations: List<Conversation>,
    manualUnreadCount: Int,
    lockedCount: Int,
    activeTasksCount: Int,
    notesCount: Int,
    scheduledMessagesCount: Int,
    scheduledCallsCount: Int,
    broadcastListsCount: Int,
    isAr: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val total = conversations.size
    val groups = conversations.count { it.conversationType == "group" || it.conversationType == "announcement" }
    val directs = (total - groups).coerceAtLeast(0)
    val pinned = conversations.count { it.pinnedFlag }
    val archived = conversations.count { it.archivedFlag }
    val favorites = conversations.count { it.favoriteFlag }
    val muted = conversations.count { it.mutedFlag }
    val unread = conversations.count { it.unreadCount > 0 } + manualUnreadCount

    val summaryText = buildString {
        appendLine(if (isAr) "ملخص إحصائيات ديجيتال شات (بيانات حقيقية محلية):" else "Digital Chat Live Insights (real local data):")
        appendLine(if (isAr) "• إجمالي المحادثات: $total (فردية: $directs | مجموعات: $groups)" else "• Total chats: $total (Direct: $directs | Groups: $groups)")
        appendLine(if (isAr) "• غير مقروءة: $unread | مثبتة: $pinned | مؤرشفة: $archived" else "• Unread: $unread | Pinned: $pinned | Archived: $archived")
        appendLine(if (isAr) "• مفضلة: $favorites | مكتومة: $muted | مقفلة: $lockedCount" else "• Favorites: $favorites | Muted: $muted | Locked: $lockedCount")
        appendLine(if (isAr) "• مهام نشطة: $activeTasksCount | ملاحظات: $notesCount" else "• Active tasks: $activeTasksCount | Notes: $notesCount")
        appendLine(if (isAr) "• رسائل مجدولة: $scheduledMessagesCount | مكالمات مجدولة: $scheduledCallsCount | بث: $broadcastListsCount" else "• Scheduled msgs: $scheduledMessagesCount | Calls: $scheduledCallsCount | Broadcasts: $broadcastListsCount")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(if (isAr) "إحصائيات المحادثات والنشاط" else "Chat Activity Insights", fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isAr) "محسوبة لحظياً من بياناتك الحقيقية" else "Computed live from your real workspace data",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InsightMetricCard(
                        value = total.toString(),
                        label = if (isAr) "محادثة" else "Chats",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    InsightMetricCard(
                        value = unread.toString(),
                        label = if (isAr) "غير مقروء" else "Unread",
                        accent = Color(0xFF0284C7),
                        modifier = Modifier.weight(1f)
                    )
                    InsightMetricCard(
                        value = activeTasksCount.toString(),
                        label = if (isAr) "مهمة" else "Tasks",
                        accent = Color(0xFFD97706),
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InsightBarRow(
                            label = if (isAr) "المحادثات الفردية" else "Direct Chats",
                            count = directs,
                            max = total.coerceAtLeast(1),
                            color = MaterialTheme.colorScheme.primary
                        )
                        InsightBarRow(
                            label = if (isAr) "المجموعات والإعلانات" else "Groups & Announcements",
                            count = groups,
                            max = total.coerceAtLeast(1),
                            color = Color(0xFF0284C7)
                        )
                        InsightBarRow(
                            label = if (isAr) "مثبتة ومفضلة" else "Pinned & Favorites",
                            count = pinned + favorites,
                            max = (total * 2).coerceAtLeast(1),
                            color = Color(0xFF7C3AED)
                        )
                        InsightBarRow(
                            label = if (isAr) "مؤرشفة ومكتومة" else "Archived & Muted",
                            count = archived + muted,
                            max = (total * 2).coerceAtLeast(1),
                            color = Color(0xFFD97706)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            if (isAr) "الأدوات الشخصية المنظمة" else "Personal Organization Tools",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        InsightMiniStatRow(if (isAr) "المحادثات المقفلة" else "Locked chats", lockedCount)
                        InsightMiniStatRow(if (isAr) "ملاحظاتك الخاصة" else "Personal notes", notesCount)
                        InsightMiniStatRow(if (isAr) "الرسائل المجدولة" else "Scheduled messages", scheduledMessagesCount)
                        InsightMiniStatRow(if (isAr) "تذكيرات المكالمات" else "Scheduled calls", scheduledCallsCount)
                        InsightMiniStatRow(if (isAr) "قوائم البث الجماعي" else "Broadcast lists", broadcastListsCount)
                    }
                }
            }
        },
        dismissButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, summaryText)
                    }
                    runCatching { context.startActivity(Intent.createChooser(share, if (isAr) "مشاركة الإحصائيات" else "Share insights")) }
                }
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(if (isAr) " مشاركة" else " Share")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
private fun InsightMetricCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InsightBarRow(
    label: String,
    count: Int,
    max: Int,
    color: Color
) {
    val targetFraction = (count.toFloat() / max.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animated by animateFloatAsState(targetValue = targetFraction, animationSpec = tween(420), label = "insight_bar")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(count.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceAtLeast(if (count > 0) 0.04f else 0f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.72f), color)))
            )
        }
    }
}

@Composable
private fun InsightMiniStatRow(label: String, count: Int) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(count.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(1.dp))
}
