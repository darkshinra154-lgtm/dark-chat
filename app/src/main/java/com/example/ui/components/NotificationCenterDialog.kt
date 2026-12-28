package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NotificationCenterConfig
import java.util.Calendar

@Composable
fun NotificationCenterDialog(
    current: NotificationCenterConfig,
    isAr: Boolean,
    onSave: (NotificationCenterConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var dndEnabled by remember(current) { mutableStateOf(current.dndEnabled) }
    var startHour by remember(current) { mutableIntStateOf(current.dndStartHour) }
    var endHour by remember(current) { mutableIntStateOf(current.dndEndHour) }
    var reactionsEnabled by remember(current) { mutableStateOf(current.reactionsEnabled) }
    var mentionsAllEnabled by remember(current) { mutableStateOf(current.mentionsAllEnabled) }
    var channelsEnabled by remember(current) { mutableStateOf(current.channelsEnabled) }
    var statusesEnabled by remember(current) { mutableStateOf(current.statusesEnabled) }
    var hideLockscreen by remember(current) { mutableStateOf(current.hideLockscreenContent) }

    val nowHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val activeNow = NotificationCenterConfig(dndEnabled, startHour, endHour).isInQuietHours(nowHour)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "مركز الإشعارات والهدوء" else "Notification Center & DND", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (activeNow) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CenterToggleRow(
                            title = if (isAr) "ساعات عدم الإزعاج (DND)" else "Quiet Hours (Do Not Disturb)",
                            subtitle = if (activeNow) (if (isAr) "مفعّلة الآن — الإشعارات صامتة" else "Active now — alerts silenced")
                            else (if (isAr) "كتم الإشعارات تلقائياً أثناء النوم" else "Auto-silence alerts overnight"),
                            checked = dndEnabled,
                            onChange = { dndEnabled = it }
                        )
                        if (dndEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HourStepper(
                                    label = if (isAr) "من" else "From",
                                    hour = startHour,
                                    onChange = { startHour = (it + 24) % 24 }
                                )
                                HourStepper(
                                    label = if (isAr) "إلى" else "Until",
                                    hour = endHour,
                                    onChange = { endHour = (it + 24) % 24 }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                CenterToggleRow(
                    title = if (isAr) "إخفاء النص من شاشة القفل" else "Hide message previews globally",
                    subtitle = if (isAr) "يعرض فقط «رسالة جديدة» لخصوصية أعلى" else "Shows only \"New message\" in alerts",
                    checked = hideLockscreen,
                    onChange = { hideLockscreen = it }
                )
                CenterToggleRow(
                    title = if (isAr) "إشعارات @all في المجموعات" else "Group @all mentions",
                    subtitle = if (isAr) "فصل تنبيهات الإشارة الجماعية" else "Control bulk mention alerts separately",
                    checked = mentionsAllEnabled,
                    onChange = { mentionsAllEnabled = it }
                )
                CenterToggleRow(
                    title = if (isAr) "تنبيهات التفاعلات (Reactions)" else "Reaction alerts",
                    subtitle = if (isAr) "الإشعار عند تفاعل شخص مع رسالتك" else "Alert when someone reacts to your message",
                    checked = reactionsEnabled,
                    onChange = { reactionsEnabled = it }
                )
                CenterToggleRow(
                    title = if (isAr) "تحديثات القنوات" else "Channel updates",
                    subtitle = if (isAr) "إشعارات المنشورات الجديدة في القنوات المتابَعة" else "Alerts for new posts in followed channels",
                    checked = channelsEnabled,
                    onChange = { channelsEnabled = it }
                )
                CenterToggleRow(
                    title = if (isAr) "تحديثات الحالات" else "Status updates",
                    subtitle = if (isAr) "تنبيه عند نشر حالات جديدة من جهات اتصالك" else "Alert when contacts share new statuses",
                    checked = statusesEnabled,
                    onChange = { statusesEnabled = it }
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") } },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("save_notif_center_button"),
                onClick = {
                    onSave(
                        NotificationCenterConfig(
                            dndEnabled = dndEnabled,
                            dndStartHour = startHour,
                            dndEndHour = endHour,
                            reactionsEnabled = reactionsEnabled,
                            mentionsAllEnabled = mentionsAllEnabled,
                            channelsEnabled = channelsEnabled,
                            statusesEnabled = statusesEnabled,
                            hideLockscreenContent = hideLockscreen
                        )
                    )
                    onDismiss()
                }
            ) {
                Text(if (isAr) "حفظ" else "Save")
            }
        }
    )
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(hour - 1) }) {
                Icon(Icons.Outlined.Remove, contentDescription = null)
            }
            Text(
                text = String.format("%02d:00", hour),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { onChange(hour + 1) }) {
                Icon(Icons.Outlined.Add, contentDescription = null)
            }
        }
    }
}

@Composable
private fun CenterToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
