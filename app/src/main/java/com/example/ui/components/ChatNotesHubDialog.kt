package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PersonalNoteItem

/**
 * Private "Message Yourself" style personal notes hub.
 * Supports categories, color accents, pinning, search, copy, and share.
 */
@Composable
fun ChatNotesHubDialog(
    notes: List<PersonalNoteItem>,
    isAr: Boolean,
    onSaveNotes: (List<PersonalNoteItem>) -> Unit,
    onSendNoteToChat: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("all") }
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("idea") }
    var selectedColor by remember { mutableStateOf("#00A884") }
    var showComposer by remember { mutableStateOf(false) }

    val categories = listOf(
        "idea" to (if (isAr) "💡 فكرة" else "💡 Idea"),
        "todo" to (if (isAr) "✅ قائمة" else "✅ Todo"),
        "link" to (if (isAr) "🔗 رابط" else "🔗 Link"),
        "quote" to (if (isAr) "❝ اقتباس" else "❝ Quote")
    )
    val accentColors = listOf("#00A884", "#0284C7", "#7C3AED", "#D97706", "#E11D48")

    val filtered = remember(notes, search, categoryFilter) {
        val q = search.trim().lowercase()
        notes
            .filter { note ->
                val matchesCat = categoryFilter == "all" || note.category == categoryFilter
                val matchesQuery = q.isEmpty() ||
                    note.title.lowercase().contains(q) ||
                    note.body.lowercase().contains(q)
                matchesCat && matchesQuery
            }
            .sortedWith(compareByDescending<PersonalNoteItem> { it.pinned }.thenByDescending { it.updatedAtMillis })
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
                    Icon(Icons.Outlined.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(if (isAr) "ملاحظاتي الشخصية" else "My Personal Notes", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isAr) "مساحتك الخاصة على غرار مراسلة نفسك" else "Private message-yourself scratchpad",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { showComposer = !showComposer },
                    modifier = Modifier.testTag("notes_toggle_composer")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = if (isAr) "ملاحظة جديدة" else "New note", tint = MaterialTheme.colorScheme.primary)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showComposer) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, parseHexColor(selectedColor).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                label = { Text(if (isAr) "عنوان مختصر" else "Short title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("notes_title_input")
                            )
                            OutlinedTextField(
                                value = bodyInput,
                                onValueChange = { bodyInput = it },
                                label = { Text(if (isAr) "اكتب ملاحظتك أو رابطك هنا..." else "Write your note or link...") },
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("notes_body_input")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                categories.forEach { (key, label) ->
                                    FilterChip(
                                        selected = selectedCategory == key,
                                        onClick = { selectedCategory = key },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    accentColors.forEach { hex ->
                                        val c = parseHexColor(hex)
                                        val sel = selectedColor == hex
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .clickable { selectedColor = hex },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (sel) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.surface)
                                                )
                                            }
                                        }
                                    }
                                }
                                Button(
                                    enabled = titleInput.isNotBlank() || bodyInput.isNotBlank(),
                                    shape = RoundedCornerShape(999.dp),
                                    onClick = {
                                        val next = PersonalNoteItem(
                                            id = "note_${System.currentTimeMillis()}",
                                            title = titleInput.trim().ifBlank { bodyInput.trim().take(42) },
                                            body = bodyInput.trim(),
                                            category = selectedCategory,
                                            colorHex = selectedColor,
                                            pinned = false,
                                            updatedAtMillis = System.currentTimeMillis()
                                        )
                                        onSaveNotes(listOf(next) + notes)
                                        titleInput = ""
                                        bodyInput = ""
                                        showComposer = false
                                    },
                                    modifier = Modifier.testTag("notes_save_button")
                                ) {
                                    Text(if (isAr) "حفظ" else "Save")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text(if (isAr) "بحث في الملاحظات..." else "Search notes...") },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = categoryFilter == "all",
                        onClick = { categoryFilter = "all" },
                        label = { Text(if (isAr) "الكل (${notes.size})" else "All (${notes.size})") }
                    )
                    categories.forEach { (key, label) ->
                        FilterChip(
                            selected = categoryFilter == key,
                            onClick = { categoryFilter = key },
                            label = { Text(label) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                                Text(
                                    text = if (isAr) "لا توجد ملاحظات بعد — اضغط + للبدء" else "No notes yet — tap + to add one",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { note ->
                            val accent = parseHexColor(note.colorHex)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accent.copy(alpha = 0.09f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(8.dp).clip(CircleShape).background(accent)
                                        )
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (note.pinned) {
                                            Icon(
                                                Icons.Rounded.PushPin,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    if (note.body.isNotBlank() && note.body != note.title) {
                                        Text(
                                            text = note.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (onSendNoteToChat != null) {
                                            TextButton(onClick = {
                                                val payload = if (note.body.isNotBlank()) "${note.title}\n${note.body}" else note.title
                                                onSendNoteToChat(payload)
                                                onDismiss()
                                            }) {
                                                Text(if (isAr) "إرسال للدردشة" else "Insert")
                                            }
                                        }
                                        IconButton(onClick = {
                                            val updated = notes.map {
                                                if (it.id == note.id) it.copy(pinned = !it.pinned, updatedAtMillis = System.currentTimeMillis()) else it
                                            }
                                            onSaveNotes(updated)
                                        }) {
                                            Icon(
                                                if (note.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = if (isAr) "تثبيت" else "Pin",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = {
                                            val text = if (note.body.isNotBlank()) "${note.title}\n${note.body}" else note.title
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Personal Note", text))
                                            Toast.makeText(context, if (isAr) "تم النسخ" else "Copied", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = if (isAr) "نسخ" else "Copy", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = {
                                            val text = if (note.body.isNotBlank()) "${note.title}\n${note.body}" else note.title
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(share, note.title)) }
                                        }) {
                                            Icon(Icons.Outlined.Share, contentDescription = if (isAr) "مشاركة" else "Share", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = {
                                            onSaveNotes(notes.filterNot { it.id == note.id })
                                        }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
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
