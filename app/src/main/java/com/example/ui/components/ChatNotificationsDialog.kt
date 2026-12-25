package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatNotificationPref
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val EIGHT_HOURS_MS = 8L * 60L * 60L * 1000L
private const val ONE_WEEK_MS = 7L * 24L * 60L * 60L * 1000L

@Composable
fun ChatNotificationsDialog(
    conversationTitle: String,
    conversationId: String,
    currentPref: ChatNotificationPref,
    isAr: Boolean,
    onSave: (ChatNotificationPref) -> Unit,
    onDismiss: () -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    var muteUntil by remember(currentPref) { mutableLongStateOf(currentPref.muteUntilMillis) }
    var highPriority by remember(currentPref) { mutableStateOf(currentPref.highPriority) }
    var vibrate by remember(currentPref) { mutableStateOf(currentPref.vibrate) }
    var showPreview by remember(currentPref) { mutableStateOf(currentPref.showPreview) }

    val isMutedNow = muteUntil == -1L || (muteUntil > 0L && muteUntil > now)
    val muteSummary = when {
        muteUntil == -1L -> if (isAr) "مكتوم دائماً" else "Muted always"
        muteUntil > now -> {
            val fmt = SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault()).format(Date(muteUntil))
            if (isAr) "مكتوم حتى $fmt" else "Muted until $fmt"
        }
        else -> if (isAr) "الإشعارات مفعّلة" else "Notifications active"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isMutedNow) Icons.Outlined.NotificationsOff else Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = if (isMutedNow) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = if (isAr) "إشعارات المحادثة" else "Chat notifications",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = conversationTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isMutedNow) MaterialTheme.colorScheme.surfaceContainerHigh
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMutedNow) Icons.Outlined.NotificationsOff else Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = if (isMutedNow) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = muteSummary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMutedNow) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text(
                    text = if (isAr) "مدة الكتم" else "Mute duration",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isMutedNow,
                            onClick = { muteUntil = 0L },
                            label = { Text(if (isAr) "إلغاء الكتم" else "Unmuted") },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).testTag("mute_off_chip")
                        )
                        FilterChip(
                            selected = muteUntil > now && muteUntil <= now + EIGHT_HOURS_MS + 60_000L,
                            onClick = { muteUntil = System.currentTimeMillis() + EIGHT_HOURS_MS },
                            label = { Text(if (isAr) "8 ساعات" else "8 hours") },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).testTag("mute_8h_chip")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = muteUntil > now + EIGHT_HOURS_MS + 60_000L,
                            onClick = { muteUntil = System.currentTimeMillis() + ONE_WEEK_MS },
                            label = { Text(if (isAr) "أسبوع واحد" else "1 week") },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).testTag("mute_1w_chip")
                        )
                        FilterChip(
                            selected = muteUntil == -1L,
                            onClick = { muteUntil = -1L },
                            label = { Text(if (isAr) "دائماً" else "Always") },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).testTag("mute_always_chip")
                        )
                    }
                }

                HorizontalDivider()

                ChatNotifToggleRow(
                    title = if (isAr) "إشعارات عالية الأولوية" else "High-priority alerts",
                    subtitle = if (isAr) "إظهار المعاينة في أعلى الشاشة" else "Show banner notifications at top of screen",
                    checked = highPriority,
                    onCheckedChange = { highPriority = it },
                    enabled = !isMutedNow
                )
                ChatNotifToggleRow(
                    title = if (isAr) "الاهتزاز لهذه المحادثة" else "Vibrate for this chat",
                    subtitle = if (isAr) "تفعيل الاهتزاز عند وصول رسالة" else "Vibrate when messages arrive",
                    checked = vibrate,
                    onCheckedChange = { vibrate = it },
                    enabled = !isMutedNow
                )
                ChatNotifToggleRow(
                    title = if (isAr) "إظهار نص الرسالة" else "Show message preview",
                    subtitle = if (isAr) "إخفاؤها يحمي خصوصيتك على شاشة القفل" else "Hide text on lock screen for extra privacy",
                    checked = showPreview,
                    onCheckedChange = { showPreview = it },
                    enabled = !isMutedNow
                )
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("save_chat_notifs_button"),
                onClick = {
                    onSave(
                        ChatNotificationPref(
                            conversationId = conversationId,
                            muteUntilMillis = muteUntil,
                            highPriority = highPriority,
                            vibrate = vibrate,
                            showPreview = showPreview
                        )
                    )
                    onDismiss()
                }
            ) {
                Text(if (isAr) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إلغاء" else "Cancel")
            }
        }
    )
}

@Composable
private fun ChatNotifToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
