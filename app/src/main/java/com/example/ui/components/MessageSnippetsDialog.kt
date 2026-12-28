package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MessageSnippetItem
import com.example.ui.theme.JetBrainsMonoFamily

/**
 * Reusable quick-message snippets library with optional starter packs
 * and one-tap insert directly into the active chat composer.
 */
@Composable
fun MessageSnippetsDialog(
    snippets: List<MessageSnippetItem>,
    isAr: Boolean,
    onSaveSnippets: (List<MessageSnippetItem>) -> Unit,
    onInsertSnippet: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var shortcut by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var filterCat by remember { mutableStateOf("all") }

    val cats = listOf(
        "general" to (if (isAr) "عام" else "General"),
        "work" to (if (isAr) "عمل" else "Work"),
        "greeting" to (if (isAr) "ترحيب" else "Greeting"),
        "support" to (if (isAr) "دعم" else "Support")
    )
    var selectedCat by remember { mutableStateOf("general") }

    val filtered = remember(snippets, filterCat) {
        snippets.filter { filterCat == "all" || it.category == filterCat }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(if (isAr) "القوالب والردود السريعة" else "Message Snippets", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isAr) "إدراج فوري داخل المحرر أو نسخ بلمسة" else "One-tap insert into composer or copy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { showAdd = !showAdd },
                    modifier = Modifier.testTag("snippets_add_toggle")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = if (isAr) "إضافة قالب" else "Add snippet", tint = MaterialTheme.colorScheme.primary)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showAdd) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = shortcut,
                                    onValueChange = { shortcut = it },
                                    label = { Text(if (isAr) "اختصار" else "Key") },
                                    placeholder = { Text("/hi") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.4f)
                                )
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text(if (isAr) "العنوان" else "Title") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                            }
                            OutlinedTextField(
                                value = body,
                                onValueChange = { body = it },
                                label = { Text(if (isAr) "نص الرسالة الجاهز" else "Template message body") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("snippets_body_input")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                cats.forEach { (key, label) ->
                                    FilterChip(
                                        selected = selectedCat == key,
                                        onClick = { selectedCat = key },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Button(
                                enabled = body.isNotBlank(),
                                shape = RoundedCornerShape(999.dp),
                                onClick = {
                                    val newItem = MessageSnippetItem(
                                        id = "snip_${System.currentTimeMillis()}",
                                        shortcut = shortcut.trim().ifBlank { "/msg" },
                                        title = title.trim().ifBlank { body.trim().take(28) },
                                        body = body.trim(),
                                        category = selectedCat
                                    )
                                    onSaveSnippets(listOf(newItem) + snippets)
                                    shortcut = ""
                                    title = ""
                                    body = ""
                                    showAdd = false
                                },
                                modifier = Modifier.align(Alignment.End).testTag("snippets_save_button")
                            ) {
                                Text(if (isAr) "حفظ القالب" else "Save snippet")
                            }
                        }
                    }
                }

                if (snippets.isEmpty()) {
                    OutlinedButton(
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            val now = System.currentTimeMillis()
                            val starters = if (isAr) listOf(
                                MessageSnippetItem("st_1_$now", "/hi", "ترحيب لطيف", "أهلاً بك! كيف يمكنني مساعدتك اليوم؟ 😊", "greeting"),
                                MessageSnippetItem("st_2_$now", "/brb", "سأعود حالاً", "شكراً لرسالتك، أنا مشغول قليلاً وسأرد عليك خلال دقائق.", "work"),
                                MessageSnippetItem("st_3_$now", "/ok", "تأكيد الاستلام", "تم الاستلام بنجاح ✅ سأراجع التفاصيل وأوافيك بالتحديث.", "support"),
                                MessageSnippetItem("st_4_$now", "/meet", "تأكيد موعد", "تمام، نلتقي في الموعد المحدد إن شاء الله. 📅", "work")
                            ) else listOf(
                                MessageSnippetItem("st_1_$now", "/hi", "Warm greeting", "Hey there! How can I help you today? 😊", "greeting"),
                                MessageSnippetItem("st_2_$now", "/brb", "Be right back", "Thanks for reaching out! I'll reply in a few minutes.", "work"),
                                MessageSnippetItem("st_3_$now", "/ok", "Confirmed", "Got it ✅ I'll review and update you shortly.", "support"),
                                MessageSnippetItem("st_4_$now", "/meet", "Meeting confirm", "Sounds great, looking forward to our scheduled call. 📅", "work")
                            )
                            onSaveSnippets(starters)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("snippets_load_starters")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            if (isAr) " تحميل باقة قوالب جاهزة" else " Load starter templates",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterCat == "all",
                        onClick = { filterCat = "all" },
                        label = { Text(if (isAr) "الكل" else "All") }
                    )
                    cats.forEach { (key, label) ->
                        FilterChip(
                            selected = filterCat == key,
                            onClick = { filterCat = key },
                            label = { Text(label) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (onInsertSnippet != null) {
                                        onInsertSnippet(item.body)
                                        onDismiss()
                                    } else {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("Snippet", item.body))
                                        Toast.makeText(context, if (isAr) "تم نسخ القالب" else "Snippet copied", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = item.shortcut,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("Snippet", item.body))
                                        Toast.makeText(context, if (isAr) "تم النسخ" else "Copied", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = if (isAr) "نسخ" else "Copy", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onSaveSnippets(snippets.filterNot { it.id == item.id }) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}
