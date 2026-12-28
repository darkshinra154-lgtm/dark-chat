package com.example.ui.components

import android.content.Intent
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DataAndAccessibilityConfig
import com.example.data.SecurityAuditEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecurityAuditLogDialog(
    entries: List<SecurityAuditEntry>,
    isAr: Boolean,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val fmt = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "سجل الأمان والنشاط" else "Security Audit Log", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "يسجل محلياً أهم إجراءات الأمان والخصوصية (آخر 50 حدثاً)."
                    else "Tracks recent local privacy & security events (last 50 entries).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (entries.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (isAr) "لا توجد أحداث أمنية مسجلة بعد." else "No security events recorded yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(entries, key = { it.id }) { e ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(e.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        Text(fmt.format(Date(e.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (e.detail.isNotBlank()) {
                                        Text(e.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                if (entries.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            shape = RoundedCornerShape(999.dp),
                            onClick = {
                                val text = entries.joinToString("\n") { "[${fmt.format(Date(it.timestampMillis))}] ${it.action} — ${it.detail}" }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                runCatching { context.startActivity(Intent.createChooser(intent, if (isAr) "مشاركة سجل الأمان" else "Share security log")) }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "مشاركة" else "Share")
                        }
                        OutlinedButton(
                            shape = RoundedCornerShape(999.dp),
                            onClick = onClear,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "مسح" else "Clear")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}

@Composable
fun DataSaverAccessibilityDialog(
    current: DataAndAccessibilityConfig,
    isAr: Boolean,
    onSave: (DataAndAccessibilityConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var dataSaver by remember(current) { mutableStateOf(current.dataSaverEnabled) }
    var hdUpload by remember(current) { mutableStateOf(current.hdMediaUpload) }
    var highContrast by remember(current) { mutableStateOf(current.highContrastEnabled) }
    var reduceMotion by remember(current) { mutableStateOf(current.reduceMotionEnabled) }
    var compactBubbles by remember(current) { mutableStateOf(current.compactBubblesEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "توفير البيانات وسهولة الوصول" else "Data Saver & Accessibility", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToggleRowItem(
                    title = if (isAr) "الوضع الاقتصادي للبيانات" else "Data Saver mode",
                    subtitle = if (isAr) "تقليل استهلاك الشبكة أثناء المكالمات والتنزيلات" else "Reduce network use for media and calls",
                    checked = dataSaver,
                    onChange = { dataSaver = it }
                )
                ToggleRowItem(
                    title = if (isAr) "رفع الصور بدقة عالية (HD)" else "HD media uploads by default",
                    subtitle = if (isAr) "إيقافها يسرّع الإرسال ويحفظ الباقة" else "Disable for faster uploads on slow networks",
                    checked = hdUpload,
                    onChange = { hdUpload = it }
                )
                HorizontalDivider()
                ToggleRowItem(
                    title = if (isAr) "تباين ألوان مرتفع" else "High contrast text & borders",
                    subtitle = if (isAr) "يحسّن وضوح القراءة في الإضاءة القوية" else "Improves readability in bright light",
                    checked = highContrast,
                    onChange = { highContrast = it }
                )
                ToggleRowItem(
                    title = if (isAr) "تقليل الحركات والانتقالات" else "Reduce animations",
                    subtitle = if (isAr) "تجربة أسرع وأكثر هدوءاً للعين" else "Calmer transitions across screens",
                    checked = reduceMotion,
                    onChange = { reduceMotion = it }
                )
                ToggleRowItem(
                    title = if (isAr) "فقاعات دردشة مدمجة (أكثر كثافة)" else "Compact chat density",
                    subtitle = if (isAr) "إظهار عدد أكبر من الرسائل على الشاشة" else "Show more messages per screen",
                    checked = compactBubbles,
                    onChange = { compactBubbles = it }
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") } },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    onSave(
                        DataAndAccessibilityConfig(
                            dataSaverEnabled = dataSaver,
                            hdMediaUpload = hdUpload,
                            highContrastEnabled = highContrast,
                            reduceMotionEnabled = reduceMotion,
                            compactBubblesEnabled = compactBubbles
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("save_data_accessibility_button")
            ) {
                Text(if (isAr) "حفظ" else "Save")
            }
        }
    )
}

@Composable
private fun ToggleRowItem(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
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
