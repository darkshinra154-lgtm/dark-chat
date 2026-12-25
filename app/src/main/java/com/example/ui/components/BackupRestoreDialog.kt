package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun BackupRestoreDialog(
    isAr: Boolean,
    onExportJson: suspend () -> String,
    onRestoreJson: suspend (String) -> Result<Int>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var jsonText by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "النسخ الاحتياطي والاستعادة" else "Backup & Restore", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "صدّر نسخة محلية آمنة من إعداداتك، القوائم المخصصة، التصنيفات، الردود السريعة وبيانات الأعمال (دون مفاتيح الجلسة أو كلمة المرور)."
                    else "Export a safe local snapshot of preferences, custom lists, labels, quick replies, and business data (excludes auth tokens and PINs).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                val exported = onExportJson()
                                jsonText = exported
                                statusMsg = if (isAr) "تم إنشاء النسخة (${exported.length} حرف)" else "Backup ready (${exported.length} chars)"
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "تصدير" else "Export")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                if (jsonText.isBlank()) {
                                    statusMsg = if (isAr) "ألصق بيانات النسخة أولاً" else "Paste backup JSON first"
                                } else {
                                    val res = onRestoreJson(jsonText)
                                    res.onSuccess { count ->
                                        statusMsg = if (isAr) "تمت الاستعادة بنجاح ($count عنصر)" else "Restored successfully ($count sections)"
                                        Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        statusMsg = if (isAr) "تعذرت الاستعادة: ${err.message}" else "Restore failed: ${err.message}"
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "استعادة" else "Restore")
                    }
                }
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    label = { Text(if (isAr) "محتوى النسخة الاحتياطية (JSON)" else "Backup snapshot (JSON)") },
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 200.dp)
                )
                if (jsonText.isNotBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("DigitalChat Backup", jsonText))
                            Toast.makeText(context, if (isAr) "تم النسخ" else "Copied", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "نسخ" else "Copy")
                        }
                        TextButton(onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, jsonText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, if (isAr) "حفظ النسخة الاحتياطية" else "Save Backup")) }
                        }) {
                            Icon(Icons.Outlined.Share, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "مشاركة" else "Share")
                        }
                    }
                }
                statusMsg?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}
