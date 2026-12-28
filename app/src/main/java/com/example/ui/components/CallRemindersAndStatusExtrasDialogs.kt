package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PublicProfile
import com.example.data.ScheduledCallItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CallRemindersDialog(
    items: List<ScheduledCallItem>,
    directory: List<PublicProfile>,
    isAr: Boolean,
    onSaveItems: (List<ScheduledCallItem>) -> Unit,
    onStartCallNow: (ScheduledCallItem) -> Unit,
    onDismiss: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault()) }
    var title by remember { mutableStateOf("") }
    var selectedPeer by remember { mutableStateOf<PublicProfile?>(directory.firstOrNull()) }
    var callType by remember { mutableStateOf("voice") }
    var delayMs by remember { mutableLongStateOf(3_600_000L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "جدولة وتذكيرات المكالمات" else "Call Reminders", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isAr) "عنوان المكالمة" else "Call title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("schedule_call_title_input")
                )
                if (directory.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        directory.take(10).forEach { p ->
                            FilterChip(
                                selected = selectedPeer?.userId == p.userId,
                                onClick = { selectedPeer = p },
                                label = { Text(p.displayName, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = callType == "voice",
                        onClick = { callType = "voice" },
                        leadingIcon = { Icon(Icons.Outlined.Call, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isAr) "صوتية" else "Voice") },
                        shape = RoundedCornerShape(999.dp)
                    )
                    FilterChip(
                        selected = callType == "video",
                        onClick = { callType = "video" },
                        leadingIcon = { Icon(Icons.Outlined.Videocam, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isAr) "مرئية" else "Video") },
                        shape = RoundedCornerShape(999.dp)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        900_000L to (if (isAr) "+15 د" else "+15m"),
                        3_600_000L to (if (isAr) "+1 س" else "+1h"),
                        10_800_000L to (if (isAr) "+3 س" else "+3h"),
                        86_400_000L to (if (isAr) "غداً" else "Tomorrow")
                    ).forEach { (ms, label) ->
                        FilterChip(
                            selected = delayMs == ms,
                            onClick = { delayMs = ms },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(999.dp)
                        )
                    }
                }
                Button(
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        val item = ScheduledCallItem(
                            id = "sc_${System.currentTimeMillis()}",
                            title = title.trim(),
                            peerUid = selectedPeer?.userId.orEmpty(),
                            peerName = selectedPeer?.displayName ?: title.trim(),
                            callType = callType,
                            scheduledForMillis = System.currentTimeMillis() + delayMs
                        )
                        onSaveItems(listOf(item) + items)
                        title = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_scheduled_call_button")
                ) {
                    Text(if (isAr) "إضافة تذكير مكالمة" else "Schedule reminder")
                }

                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (items.isEmpty()) {
                        item {
                            Text(
                                if (isAr) "لا توجد مكالمات مجدولة حالياً." else "No upcoming call reminders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(items, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${item.peerName} • ${fmt.format(Date(item.scheduledForMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = {
                                        onDismiss()
                                        onStartCallNow(item)
                                    }) {
                                        Icon(
                                            if (item.callType == "video") Icons.Outlined.Videocam else Icons.Outlined.Call,
                                            contentDescription = if (isAr) "اتصال الآن" else "Call now",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onSaveItems(items.filterNot { it.id == item.id }) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") } }
    )
}

@Composable
fun StatusTemplatesDialog(
    isAr: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val templates = if (isAr) {
        listOf(
            "الحمد لله دائماً وأبداً ✨",
            "في العمل — سأرد قريباً 💼",
            "صباح الخير، يومكم سعيد ☀️",
            "متاح للمكالمات المهمة فقط 📞",
            "لحظات هادئة تستحق الامتنان 🌙",
            "إجازة سريعة والعودة أقوى 🚀"
        )
    } else {
        listOf(
            "Grateful for today ✨",
            "At work — will reply soon 💼",
            "Good morning, have a bright day ☀️",
            "Urgent calls only right now 📞",
            "Taking a calm break 🌙",
            "Back stronger soon 🚀"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "قوالب نصوص الحالة" else "Status Templates", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(templates) { tpl ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Status", tpl))
                                Toast.makeText(context, if (isAr) "تم نسخ القالب" else "Template copied", Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tpl, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, tpl)
                                }
                                runCatching { context.startActivity(Intent.createChooser(intent, if (isAr) "مشاركة" else "Share")) }
                            }) {
                                Icon(Icons.Outlined.Share, contentDescription = if (isAr) "مشاركة" else "Share", modifier = Modifier.size(18.dp))
                            }
                            Icon(Icons.Outlined.ContentCopy, contentDescription = if (isAr) "نسخ" else "Copy", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") } }
    )
}
